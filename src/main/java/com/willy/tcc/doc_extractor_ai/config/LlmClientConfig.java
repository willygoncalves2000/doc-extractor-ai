package com.willy.tcc.doc_extractor_ai.config;

import com.google.genai.Client;
import com.willy.tcc.doc_extractor_ai.exception.BadRequestException;
import com.willy.tcc.doc_extractor_ai.llm.FakeDeepSeekClient;
import com.willy.tcc.doc_extractor_ai.llm.FakeGemmaClient;
import com.willy.tcc.doc_extractor_ai.llm.FakeGeminiClient;
import com.willy.tcc.doc_extractor_ai.llm.FakeGptClient;
import com.willy.tcc.doc_extractor_ai.llm.GemmaLlmClient;
import com.willy.tcc.doc_extractor_ai.llm.GeminiLlmClient;
import com.willy.tcc.doc_extractor_ai.llm.LlmClient;
import com.willy.tcc.doc_extractor_ai.llm.OpenAiLlmClient;
import com.willy.tcc.doc_extractor_ai.service.VisualDocumentMediaService;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.google.genai.GoogleGenAiChatModel;
import org.springframework.ai.google.genai.GoogleGenAiChatOptions;
import org.springframework.ai.ollama.OllamaChatModel;
import org.springframework.ai.ollama.api.OllamaApi;
import org.springframework.ai.ollama.api.OllamaChatOptions;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.util.StringUtils;

/**
 * Decide quais implementacoes de LLM serao registradas no Spring.
 *
 * Por padrao usamos clientes fake para validar o pipeline sem consumir tokens.
 * Cada provider real e ativado por uma flag propria.
 */
@Configuration
public class LlmClientConfig {

    @Value("${app.llm.openai.enabled:false}")
    private boolean openAiEnabled;

    @Value("${app.llm.gemini.enabled:false}")
    private boolean geminiEnabled;

    @Value("${app.llm.gemini.api-key:}")
    private String geminiApiKey;

    @Value("${app.llm.gemini.model:gemini-3.6-flash}")
    private String geminiModel;

    @Value("${app.llm.gemma.enabled:false}")
    private boolean gemmaEnabled;

    @Value("${app.llm.gemma.base-url:http://localhost:11434}")
    private String gemmaBaseUrl;

    @Value("${app.llm.gemma.model:gemma3:4b}")
    private String gemmaModel;

    /**
     * Registra um unico cliente GPT: fake em desenvolvimento ou OpenAI real em testes controlados.
     */
    @Bean
    public LlmClient gptLlmClient(
            ChatClient.Builder chatClientBuilder,
            VisualDocumentMediaService visualDocumentMediaService
    ) {
        if (openAiEnabled) {
            return new OpenAiLlmClient(chatClientBuilder, visualDocumentMediaService);
        }

        return new FakeGptClient();
    }

    /**
     * Registra um unico cliente Gemini.
     *
     * Quando app.llm.gemini.enabled=false, o fluxo usa resposta fake e nao chama
     * API externa. Quando true, usa a Gemini API real.
     */
    @Bean
    public LlmClient geminiLlmClient(VisualDocumentMediaService visualDocumentMediaService) {
        if (geminiEnabled) {
            validateGeminiConfig();
            return new GeminiLlmClient(geminiChatClient(), visualDocumentMediaService);
        }

        return new FakeGeminiClient();
    }

    /**
     * Registra a Gemma local via Ollama.
     *
     * O cliente real so e criado quando habilitado por configuracao, evitando
     * falhas em maquinas sem Ollama durante testes comuns da API.
     */
    @Bean
    public LlmClient gemmaLlmClient(VisualDocumentMediaService visualDocumentMediaService) {
        if (gemmaEnabled) {
            return new GemmaLlmClient(gemmaChatClient(), visualDocumentMediaService);
        }

        return new FakeGemmaClient();
    }

    /**
     * Mantem DeepSeek fake ate plugarmos a integracao real na proxima etapa.
     */
    @Bean
    public LlmClient deepSeekLlmClient() {
        return new FakeDeepSeekClient();
    }

    /**
     * Cria o ChatClient do Gemini de forma programatica para manter GPT e Gemini
     * disponiveis na mesma aplicacao sem depender de uma unica autoconfiguracao global.
     */
    private ChatClient geminiChatClient() {
        Client genAiClient = Client.builder()
                .apiKey(geminiApiKey)
                .build();

        GoogleGenAiChatOptions options = GoogleGenAiChatOptions.builder()
                .model(normalizeGeminiModel(geminiModel))
                .temperature(0.0)
                .responseMimeType("application/json")
                .build();

        GoogleGenAiChatModel chatModel = GoogleGenAiChatModel.builder()
                .genAiClient(genAiClient)
                .defaultOptions(options)
                .build();

        return ChatClient.builder(chatModel).build();
    }

    /**
     * Cria o ChatClient da Gemma local usando OllamaChatModel, mantendo o mesmo
     * padrao Spring AI usado nos clientes GPT e Gemini.
     */
    private ChatClient gemmaChatClient() {
        OllamaApi ollamaApi = OllamaApi.builder()
                .baseUrl(gemmaBaseUrl)
                .build();

        OllamaChatOptions options = OllamaChatOptions.builder()
                .model(gemmaModel)
                .temperature(0.0)
                .format("json")
                .build();

        OllamaChatModel chatModel = OllamaChatModel.builder()
                .ollamaApi(ollamaApi)
                .defaultOptions(options)
                .build();

        return ChatClient.builder(chatModel).build();
    }

    private String normalizeGeminiModel(String model) {
        if (!StringUtils.hasText(model)) {
            return "gemini-3.6-flash";
        }

        return model.startsWith("models/")
                ? model.substring("models/".length())
                : model;
    }

    private void validateGeminiConfig() {
        if (!StringUtils.hasText(geminiApiKey)) {
            throw new BadRequestException("GEMINI_API_KEY nao configurada");
        }
    }
}
