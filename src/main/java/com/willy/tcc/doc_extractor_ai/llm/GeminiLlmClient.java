package com.willy.tcc.doc_extractor_ai.llm;

import com.willy.tcc.doc_extractor_ai.enums.LlmModel;
import com.willy.tcc.doc_extractor_ai.input.ExtractionInput;
import com.willy.tcc.doc_extractor_ai.service.VisualDocumentMediaService;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.content.Media;

import java.util.List;

/**
 * Cliente real do Gemini usando a abstracao ChatClient do Spring AI.
 *
 * Ele fica propositalmente parecido com OpenAiLlmClient: a diferenca entre
 * provedores fica na configuracao do ChatModel, e nao no fluxo de extracao.
 */
public class GeminiLlmClient extends SpringAiMultimodalLlmClient {

    public GeminiLlmClient(ChatClient chatClient, VisualDocumentMediaService visualDocumentMediaService) {
        super(chatClient, visualDocumentMediaService);
    }

    @Override
    public LlmModel getModel() {
        return LlmModel.GEMINI;
    }

    /**
     * Gemini entende PDF nativamente. Por isso, no RAW_DOCUMENT, enviamos o PDF
     * original como application/pdf em vez de renderizar pagina por pagina.
     */
    @Override
    protected List<Media> prepareRawDocumentMedia(ExtractionInput input) {
        return visualDocumentMediaService.prepareOriginalFileMedia(input);
    }
}
