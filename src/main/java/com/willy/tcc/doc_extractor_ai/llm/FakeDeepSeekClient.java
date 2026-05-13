package com.willy.tcc.doc_extractor_ai.llm;

import com.willy.tcc.doc_extractor_ai.enums.LlmModel;
import org.springframework.stereotype.Component;

/**
 * Implementação simulada do cliente DeepSeek.
 *
 * Mantemos essa classe separada para que cada provedor de LLM
 * possa evoluir de forma independente no futuro.
 */
@Component
public class FakeDeepSeekClient implements LlmClient {

    @Override
    public LlmModel getModel() {
        return LlmModel.DEEPSEEK;
    }

    @Override
    public String extract(String input) {
        return """
                {
                  "provider": "DEEPSEEK",
                  "message": "Resposta simulada do modelo DeepSeek",
                  "inputReceived": "%s"
                }
                """.formatted(input.replace("\n", "\\n").replace("\"", "\\\""));
    }
}
