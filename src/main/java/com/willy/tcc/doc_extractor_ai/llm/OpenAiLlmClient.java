package com.willy.tcc.doc_extractor_ai.llm;

import com.willy.tcc.doc_extractor_ai.enums.LlmModel;
import com.willy.tcc.doc_extractor_ai.input.ExtractionInput;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.context.annotation.Primary;
import org.springframework.stereotype.Component;

/**
 * Cliente real para chamadas ao modelo GPT via Spring AI.
 *
 * Esta implementação substitui o cliente fake do GPT e usa o ChatClient
 * do Sprint AI para enviar prompts à API da OpenAI.
 */
public class OpenAiLlmClient implements LlmClient {

    private final ChatClient chatClient;

    /**
     * O Spring AI fornece automaticamente um ChatClient.Builder
     * quando a dependência e a API key estão configuradas corretamente.
     */
    public OpenAiLlmClient(ChatClient.Builder builder) {
        this.chatClient = builder.build();
    }

    /**
     * Informa ao resolver que esta implementação atende ao modelo GPT.
     */
    @Override
    public LlmModel getModel() {
        return LlmModel.GPT;
    }

    /**
     * Envia o prompt textual para o modelo GPT.
     *
     * Neste primeiro momento, mesmo recebendo ExtractionInput,
     * usamos apenas o prompt textual. O envio de arquivo bruto
     * será tratado depois, quando implementarmos multimodal.
     */
    @Override
    public String extract(String prompt, ExtractionInput input) {
        return chatClient
                .prompt(prompt)
                .call()
                .content();
    }
}