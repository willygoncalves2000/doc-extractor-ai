package com.willy.tcc.doc_extractor_ai.llm;

import com.willy.tcc.doc_extractor_ai.enums.LlmModel;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * Seleciona o cliente LLM correto para o modelo solicitado.
 *
 * O Spring injeta todas as implementacoes de LlmClient; este resolver evita
 * condicionais espalhadas pelo codigo principal de extracao.
 */
@Component
public class LlmClientResolver {

    private final List<LlmClient> clients;

    public LlmClientResolver(List<LlmClient> clients) {
        this.clients = clients;
    }

    /**
     * Localiza o cliente correspondente ao modelo informado na requisicao.
     */
    public LlmClient resolve(LlmModel model) {
        return clients.stream()
                .filter(client -> client.getModel() == model)
                .findFirst()
                .orElseThrow(() -> new RuntimeException("Cliente LLM nao encontrado para o modelo: " + model));
    }
}
