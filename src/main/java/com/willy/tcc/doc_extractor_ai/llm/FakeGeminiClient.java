package com.willy.tcc.doc_extractor_ai.llm;

import com.willy.tcc.doc_extractor_ai.enums.LlmModel;
import org.springframework.stereotype.Component;

/**
 * Implementação simulada do cliente Gemini.
 *
 * Futuramente essa classe poderá ser substituída ou adaptada para chamar o modelo Gemini real via Spring AI
 */
@Component
public class FakeGeminiClient implements LlmClient {

    @Override
    public LlmModel getModel() {
        return LlmModel.GEMINI;
    }

    @Override
    public String extract(String input) {
        return """
                {
                  "provider": "GEMINI",
                  "message": "Resposta simulada do modelo Gemini",
                  "inputReceived": "%s"
                }
                """.formatted(input.replace("\n", "\\n").replace("\"", "\\\""));
    }
}
