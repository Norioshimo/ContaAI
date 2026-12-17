package xyz.orioportfolio.contaai.modules.chat.infrastructure.ai;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.regex.Pattern;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.ai.chat.messages.SystemMessage;
import org.springframework.ai.chat.messages.UserMessage;
import org.springframework.ai.chat.model.ChatModel;
import org.springframework.ai.chat.model.ChatResponse;
import org.springframework.ai.chat.prompt.Prompt;
import org.springframework.ai.chat.prompt.PromptTemplate;
import org.springframework.ai.google.genai.GoogleGenAiChatModel;
import org.springframework.ai.google.genai.GoogleGenAiChatOptions;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.core.io.ClassPathResource;
import org.springframework.core.retry.RetryPolicy;
import org.springframework.core.retry.RetryTemplate;
import org.springframework.stereotype.Component;

import com.google.genai.Client;
import com.google.genai.types.HttpOptions;

import xyz.orioportfolio.contaai.modules.chat.domain.exception.AssistantUnavailableException;
import xyz.orioportfolio.contaai.modules.chat.domain.model.AnswerModel;
import xyz.orioportfolio.contaai.modules.chat.domain.model.AnswerModelOption;
import xyz.orioportfolio.contaai.modules.chat.domain.model.ContextFragment;
import xyz.orioportfolio.contaai.modules.chat.domain.port.AnswerGenerator;
import xyz.orioportfolio.contaai.modules.chat.domain.port.AnswerModelCatalog;

/**
 * Respuestas con Gemini (API key) a través de Spring AI. Arma el prompt con {@code prompts/rag-system.st} y
 * {@code prompts/rag-user.st} y traduce cualquier error a {@link AssistantUnavailableException}. Hay alguien
 * esperando la respuesta, así que reintenta una sola vez y corta cada llamada a los 30 segundos.
 * <p>
 * El modelo se crea en la primera llamada: sin GEMINI_API_KEY la aplicación arranca igual.
 */
@Component
@EnableConfigurationProperties(ChatModelProperties.class)
public class GeminiAnswerAdapter implements AnswerGenerator, AnswerModelCatalog {

	private static final Logger log = LoggerFactory.getLogger(GeminiAnswerAdapter.class);

	private static final Duration TIMEOUT = Duration.ofSeconds(30);

	/** API keys de Google y parámetros {@code key=...} de una URL. */
	private static final Pattern SECRETS = Pattern.compile("AIza[0-9A-Za-z_\\-]{20,}|(?i)key=[^&\\s\"']+");

	private final ChatModelProperties properties;
	private final PromptTemplate systemPrompt = template("prompts/rag-system.st");
	private final PromptTemplate userPrompt = template("prompts/rag-user.st");
	private volatile ChatModel model;

	@Autowired
	public GeminiAnswerAdapter(ChatModelProperties properties) {
		this.properties = properties;
	}

	/** Para las pruebas: con un modelo ya creado. */
	GeminiAnswerAdapter(ChatModelProperties properties, ChatModel model) {
		this(properties);
		this.model = model;
	}

	@Override
	public List<AnswerModelOption> options() {
		return Arrays.stream(AnswerModel.values())
				.map(model -> new AnswerModelOption(model, properties.modelName(model),
						model == properties.defaultModel()))
				.toList();
	}

	@Override
	public String generate(String question, List<ContextFragment> context, AnswerModel choice) {
		try {
			Prompt prompt = new Prompt(List.of(new SystemMessage(systemPrompt.render()),
					new UserMessage(userPrompt.render(Map.of("context", numbered(context), "question", question)))),
						chatOptions(choice == null ? properties.defaultModel() : choice));
			ChatResponse response = model().call(prompt);
			String text = response.getResult() == null ? null : response.getResult().getOutput().getText();
			if (text == null || text.isBlank()) {
				throw new IllegalStateException("Gemini devolvió una respuesta vacía.");
			}
			return text;
		}
		catch (RuntimeException ex) {
			log.error("Falló la generación de la respuesta: {}: {}", ex.getClass().getSimpleName(),
					SECRETS.matcher(String.valueOf(ex.getMessage())).replaceAll("***"));
			throw new AssistantUnavailableException(ex);
		}
	}

	/** Cada fragmento precedido de su número, el archivo y la página. */
	static String numbered(List<ContextFragment> context) {
		List<String> blocks = new ArrayList<>(context.size());
		for (int i = 0; i < context.size(); i++) {
			ContextFragment fragment = context.get(i);
			String page = fragment.pageNumber() == null ? "" : ", página " + fragment.pageNumber();
			blocks.add("[" + (i + 1) + "] " + fragment.filename() + page + "\n" + fragment.content());
		}
		return String.join("\n\n", blocks);
	}

	/** Siempre en UTF-8: el charset por defecto de la JVM (Cp1252 en Windows) rompería los acentos. */
	private static PromptTemplate template(String path) {
		try {
			return new PromptTemplate(new ClassPathResource(path).getContentAsString(StandardCharsets.UTF_8));
		}
		catch (IOException ex) {
			throw new UncheckedIOException("No se pudo leer " + path, ex);
		}
	}

	private ChatModel model() {
		ChatModel current = model;
		if (current == null) {
			synchronized (this) {
				current = model;
				if (current == null) {
					current = createModel();
					model = current;
				}
			}
		}
		return current;
	}

	private GoogleGenAiChatOptions chatOptions(AnswerModel choice) {
		return GoogleGenAiChatOptions.builder()
				.model(properties.modelName(choice))
				.temperature(properties.temperature())
				.build();
	}

	private ChatModel createModel() {
		if (!properties.hasApiKey()) {
			throw new IllegalStateException("Falta GEMINI_API_KEY: no se puede generar la respuesta.");
		}
		Client client = Client.builder()
				.apiKey(properties.apiKey())
				.httpOptions(HttpOptions.builder().timeout((int) TIMEOUT.toMillis()).build())
				.build();
		return GoogleGenAiChatModel.builder()
				.genAiClient(client)
				.options(chatOptions(properties.defaultModel()))
				.retryTemplate(new RetryTemplate(
						RetryPolicy.builder().maxRetries(1).delay(Duration.ofSeconds(1)).build()))
				.build();
	}
}
