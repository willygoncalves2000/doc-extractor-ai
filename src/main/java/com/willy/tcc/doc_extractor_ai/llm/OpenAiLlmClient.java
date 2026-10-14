package com.willy.tcc.doc_extractor_ai.llm;

import com.willy.tcc.doc_extractor_ai.enums.LlmModel;
import com.willy.tcc.doc_extractor_ai.service.VisualDocumentMediaService;
import org.springframework.ai.chat.client.ChatClient;

/**
 * Cliente real para chamadas ao GPT via Spring AI/OpenAI.
 *
 * Ele fica separado dos clientes fake para que possamos testar o pipeline sem
 * gastar tokens e habilitar chamadas reais apenas por configuracao.
 */
public class OpenAiLlmClient extends SpringAiMultimodalLlmClient {

    /**
     * O Spring AI fornece o builder quando a dependencia e a API key estao configuradas.
     */
    public OpenAiLlmClient(ChatClient.Builder builder, VisualDocumentMediaService visualDocumentMediaService) {
        super(builder.build(), visualDocumentMediaService);
    }

    @Override
    public LlmModel getModel() {
        return LlmModel.GPT;
    }
}
