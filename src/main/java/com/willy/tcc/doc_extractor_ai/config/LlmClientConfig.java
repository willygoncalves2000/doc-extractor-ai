package com.willy.tcc.doc_extractor_ai.config;

import com.willy.tcc.doc_extractor_ai.llm.FakeGptClient;
import com.willy.tcc.doc_extractor_ai.llm.LlmClient;
import com.willy.tcc.doc_extractor_ai.llm.OpenAiLlmClient;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Configuração responsável por decidir qual implementação de GPT será usada.
 *
 * Durante o desenvolvimento, podemos usar FakeGptClient para evitar consumo
 * de tokens da API da OpenAI.
 *
 * Quando quisermos testar a integração real, ativamos:
 * app.llm.openai.enabled=true
 */
@Configuration
public class LlmClientConfig {

    @Value("${app.llm.openai.enabled:false}")
    private boolean openAiEnabled;

    /**
     * Registra um LlmClient para o modelo GPT.
     *
     * Se app.llm.openai.enabled=true, usa OpenAiLlmClient.
     * Caso contrário, usa FakeGptClient.
     */
    @Bean
    public LlmClient gptLlmClient(ChatClient.Builder chatClientBuilder) {
        if (openAiEnabled) {
            return new OpenAiLlmClient(chatClientBuilder);
        }

        return new FakeGptClient();
    }
}