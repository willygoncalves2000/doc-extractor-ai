package com.willy.tcc.doc_extractor_ai.llm;

import com.willy.tcc.doc_extractor_ai.enums.LlmModel;
import com.willy.tcc.doc_extractor_ai.service.VisualDocumentMediaService;
import org.springframework.ai.chat.client.ChatClient;

/**
 * Cliente real da Gemma rodando localmente pelo Ollama.
 *
 * A implementacao herda o fluxo multimodal comum dos clientes Spring AI. A
 * diferenca da Gemma fica na configuracao do ChatModel: usamos Ollama local em
 * vez de uma API externa.
 */
public class GemmaLlmClient extends SpringAiMultimodalLlmClient {

    public GemmaLlmClient(ChatClient chatClient, VisualDocumentMediaService visualDocumentMediaService) {
        super(chatClient, visualDocumentMediaService);
    }

    @Override
    public LlmModel getModel() {
        return LlmModel.GEMMA;
    }
}
