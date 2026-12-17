package xyz.orioportfolio.contaai.modules.documents.infrastructure.tokens;

import org.springframework.stereotype.Component;

import com.knuddels.jtokkit.Encodings;
import com.knuddels.jtokkit.api.Encoding;
import com.knuddels.jtokkit.api.EncodingType;

import xyz.orioportfolio.contaai.modules.documents.domain.port.TokenCounter;

/**
 * Cuenta tokens con {@code cl100k_base}. Gemini no expone un tokenizer local: es una aproximación suficiente para
 * dimensionar los chunks. Los textos con forma de token especial ({@code <|endoftext|>}) se cuentan como texto.
 */
@Component
public class JtokkitTokenCounter implements TokenCounter {

	private final Encoding encoding = Encodings.newDefaultEncodingRegistry().getEncoding(EncodingType.CL100K_BASE);

	@Override
	public int count(String text) {
		return text == null || text.isEmpty() ? 0 : encoding.countTokensOrdinary(text);
	}
}
