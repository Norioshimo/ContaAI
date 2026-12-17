package xyz.orioportfolio.contaai;

import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.classes;
import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noClasses;

import com.tngtech.archunit.core.domain.Dependency;
import com.tngtech.archunit.core.domain.JavaClass;
import com.tngtech.archunit.core.importer.ImportOption;
import com.tngtech.archunit.junit.AnalyzeClasses;
import com.tngtech.archunit.junit.ArchTest;
import com.tngtech.archunit.lang.ArchCondition;
import com.tngtech.archunit.lang.ArchRule;
import com.tngtech.archunit.lang.ConditionEvents;
import com.tngtech.archunit.lang.SimpleConditionEvent;

/**
 * Hace cumplir la Clean Architecture por módulo (ver .claude/rules/backend-*.md).
 * allowEmptyShould: las reglas pasan mientras todavía no existan clases en esa capa.
 */
@AnalyzeClasses(packages = "xyz.orioportfolio.contaai", importOptions = ImportOption.DoNotIncludeTests.class)
class ArchitectureTest {

	@ArchTest
	static final ArchRule domainEsPuro = noClasses()
			.that().resideInAPackage("..modules..domain..")
			.should().dependOnClassesThat().resideInAnyPackage(
					"jakarta.persistence..", "org.springframework..", "org.hibernate..",
					"org.apache.tika..", "com.knuddels.jtokkit..", "com.google.genai..",
					"..application..", "..infrastructure..", "..presentation..")
			.allowEmptyShould(true)
			.because("el dominio no conoce frameworks ni otras capas");

	@ArchTest
	static final ArchRule applicationNoConoceDetalles = noClasses()
			.that().resideInAPackage("..modules..application..")
			.should().dependOnClassesThat().resideInAnyPackage(
					"jakarta.persistence..", "org.springframework.data..", "org.springframework.web..",
					"org.springframework.ai..", "org.hibernate..", "org.apache.tika..", "com.knuddels.jtokkit..",
					"com.google.genai..", "..infrastructure..", "..presentation..")
			.allowEmptyShould(true)
			.because("los casos de uso dependen solo del dominio y de sus puertos (Spring AI, Tika y jtokkit"
					+ " quedan en adaptadores)");

	@ArchTest
	static final ArchRule infrastructureNoConocePresentation = noClasses()
			.that().resideInAPackage("..modules..infrastructure..")
			.should().dependOnClassesThat().resideInAPackage("..presentation..")
			.allowEmptyShould(true);

	@ArchTest
	static final ArchRule presentationNoConoceInfrastructure = noClasses()
			.that().resideInAPackage("..modules..presentation..")
			.should().dependOnClassesThat().resideInAnyPackage("..infrastructure..", "jakarta.persistence..")
			.allowEmptyShould(true)
			.because("los controllers usan casos de uso y DTO, nunca repositorios ni entidades JPA");

	@ArchTest
	static final ArchRule sharedNoConoceModulos = noClasses()
			.that().resideInAPackage("..shared..")
			.should().dependOnClassesThat().resideInAPackage("..modules..")
			.allowEmptyShould(true);

	@ArchTest
	static final ArchRule modulosSeUsanSoloPorSuApplication = classes()
			.that().resideInAPackage("..modules..")
			.should(useOtherModulesOnlyThroughApplication())
			.allowEmptyShould(true)
			.because("un módulo usa otro solo a través de sus casos de uso (backend-architecture.md)");

	private static ArchCondition<JavaClass> useOtherModulesOnlyThroughApplication() {
		return new ArchCondition<>("usar otros módulos solo a través de su capa application") {
			@Override
			public void check(JavaClass origin, ConditionEvents events) {
				String originModule = moduleOf(origin.getPackageName());
				for (Dependency dependency : origin.getDirectDependenciesFromSelf()) {
					String targetPackage = dependency.getTargetClass().getPackageName();
					String targetModule = moduleOf(targetPackage);
					boolean otherModule = targetModule != null && !targetModule.equals(originModule);
					if (otherModule && !targetPackage.contains(MODULES + targetModule + ".application")) {
						events.add(SimpleConditionEvent.violated(dependency, dependency.getDescription()));
					}
				}
			}
		};
	}

	private static final String MODULES = ".modules.";

	/** Nombre del módulo de un paquete ({@code ...modules.auth.domain} → {@code auth}), o null si no es de un módulo. */
	private static String moduleOf(String packageName) {
		int start = packageName.indexOf(MODULES);
		if (start < 0) {
			return null;
		}
		String rest = packageName.substring(start + MODULES.length());
		int end = rest.indexOf('.');
		return end < 0 ? rest : rest.substring(0, end);
	}
}
