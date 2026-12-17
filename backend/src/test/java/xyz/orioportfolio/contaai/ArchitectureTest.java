package xyz.orioportfolio.contaai;

import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noClasses;

import com.tngtech.archunit.core.importer.ImportOption;
import com.tngtech.archunit.junit.AnalyzeClasses;
import com.tngtech.archunit.junit.ArchTest;
import com.tngtech.archunit.lang.ArchRule;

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
					"..application..", "..infrastructure..", "..presentation..")
			.allowEmptyShould(true)
			.because("el dominio no conoce frameworks ni otras capas");

	@ArchTest
	static final ArchRule applicationNoConoceDetalles = noClasses()
			.that().resideInAPackage("..modules..application..")
			.should().dependOnClassesThat().resideInAnyPackage(
					"jakarta.persistence..", "org.springframework.data..", "org.springframework.web..",
					"..infrastructure..", "..presentation..")
			.allowEmptyShould(true)
			.because("los casos de uso dependen solo del dominio y de sus puertos");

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
}
