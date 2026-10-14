package com.willy.tcc.doc_extractor_ai.llm;

import com.willy.tcc.doc_extractor_ai.enums.ExtractionInputType;
import com.willy.tcc.doc_extractor_ai.input.ExtractionInput;
import com.willy.tcc.doc_extractor_ai.profile.ExtractionProfile;
import com.willy.tcc.doc_extractor_ai.service.VisualDocumentMediaService;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.content.Media;

import java.util.List;

/**
 * Base comum para clientes reais que usam Spring AI ChatClient.
 *
 * Ela centraliza a decisao mais importante do fluxo de LLM:
 * - entradas textuais sao enviadas como prompt simples;
 * - RAW_DOCUMENT e enviado como prompt + midias no mesmo UserMessage.
 *
 * Assim GPT, Gemini e Gemma seguem o mesmo padrao Spring AI, e as diferencas de
 * cada provedor ficam restritas a configuracao do ChatModel.
 */
public abstract class SpringAiMultimodalLlmClient implements LlmClient {

    private final ChatClient chatClient;
    protected final VisualDocumentMediaService visualDocumentMediaService;

    protected SpringAiMultimodalLlmClient(
            ChatClient chatClient,
            VisualDocumentMediaService visualDocumentMediaService
    ) {
        this.chatClient = chatClient;
        this.visualDocumentMediaService = visualDocumentMediaService;
    }

    @Override
    public String extract(String prompt, ExtractionInput input, ExtractionProfile profile) {
        if (input.type() == ExtractionInputType.RAW_FILE) {
            return extractFromRawDocument(prompt, input);
        }

        return extractFromText(prompt);
    }

    /**
     * Chamada textual padrao do Spring AI.
     */
    private String extractFromText(String prompt) {
        return chatClient
                .prompt(prompt)
                .call()
                .content();
    }

    /**
     * Chamada multimodal do Spring AI.
     *
     * O arquivo bruto nao passa por OCR. Imagens sao anexadas diretamente; PDFs
     * sao renderizados em imagens para manter o mesmo comportamento em GPT,
     * Gemini e modelos locais via Ollama.
     */
    private String extractFromRawDocument(String prompt, ExtractionInput input) {
        List<Media> media = prepareRawDocumentMedia(input);

        return chatClient
                .prompt()
                .user(user -> user
                        .text(prompt)
                        .media(media.toArray(Media[]::new)))
                .call()
                .content();
    }

    /**
     * Define como o arquivo bruto vira midia para o provider.
     *
     * O padrao renderiza PDFs como imagem, que funciona para OpenAI vision e
     * Ollama. Providers com suporte nativo a PDF, como Gemini, podem sobrescrever
     * este metodo.
     */
    protected List<Media> prepareRawDocumentMedia(ExtractionInput input) {
        return visualDocumentMediaService.prepareMedia(input);
    }
}
