package com.willy.tcc.doc_extractor_ai.llm;

import com.willy.tcc.doc_extractor_ai.enums.LlmModel;
import org.springframework.stereotype.Component;

/**
 * Implementação simulada do cliente GPT.
 *
 * Neste momento, ela não chama uma API real.
 * Serve apenas para validar o fluxo completo da aplicação antes da integração com Spring AI.
 */
@Component
public class FakeGptClient implements LlmClient{

    @Override
    public LlmModel getModel() {
        return LlmModel.GPT;
    }

    @Override
    public String extract(String input) {
        return """
                {
                  "provider": "GPT",
                  "message": "Resposta simulada do modelo GPT",
                  "inputReceived": "%s"
                }
                """.formatted(input.replace("\n", "\\n").replace("\"", "\\\""));
    }
}
