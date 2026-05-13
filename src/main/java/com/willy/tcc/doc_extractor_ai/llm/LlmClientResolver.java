package com.willy.tcc.doc_extractor_ai.llm;

import com.willy.tcc.doc_extractor_ai.enums.LlmModel;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * Responsável por selecionar o cliente LLM correto de acordo com o modelo solicitado
 *
 * O Spring injeta automaticamente todas as classes que implementam LlmClient, como FakeGptClient, FakeGeminiClient,
 * e FakeDeepSeekClient.
 */
@Component
public class LlmClientResolver {

    private final List<LlmClient> clients;

    public LlmClientResolver(List<LlmClient> clients) {
        this.clients = clients;
    }

    /**
     * Localiza o cliente correspondente ao modelo informado.
     *
     * @param model modelo solicitado na extração
     * @return implementação de LlmClient correspondente
     */
    public LlmClient resolve(LlmModel model) {
        return clients.stream()
                .filter(client -> client.getModel() == model)
                .findFirst()
                .orElseThrow(() -> new RuntimeException("Cliente LLM não encontrado para o modelo: " + model));
    }
}
