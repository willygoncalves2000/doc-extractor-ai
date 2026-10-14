package com.willy.tcc.doc_extractor_ai.service;

import com.willy.tcc.doc_extractor_ai.dto.ExtractionExecutionResponse;
import com.willy.tcc.doc_extractor_ai.dto.ExtractionPreparedInputResponse;
import com.willy.tcc.doc_extractor_ai.dto.ExtractionPromptResponse;
import com.willy.tcc.doc_extractor_ai.dto.ExtractionRequest;
import com.willy.tcc.doc_extractor_ai.dto.ExtractionResultResponse;
import com.willy.tcc.doc_extractor_ai.entity.Document;
import com.willy.tcc.doc_extractor_ai.entity.ExtractionExecution;
import com.willy.tcc.doc_extractor_ai.entity.ExtractionResult;
import com.willy.tcc.doc_extractor_ai.enums.ExtractionApproach;
import com.willy.tcc.doc_extractor_ai.enums.ExtractionExecutionStatus;
import com.willy.tcc.doc_extractor_ai.enums.ExtractionResultStatus;
import com.willy.tcc.doc_extractor_ai.enums.LlmModel;
import com.willy.tcc.doc_extractor_ai.exception.InvalidLlmResponseException;
import com.willy.tcc.doc_extractor_ai.exception.ResourceNotFoundException;
import com.willy.tcc.doc_extractor_ai.input.ExtractionInput;
import com.willy.tcc.doc_extractor_ai.llm.LlmClient;
import com.willy.tcc.doc_extractor_ai.llm.LlmClientResolver;
import com.willy.tcc.doc_extractor_ai.mapper.ExtractionResultMapper;
import com.willy.tcc.doc_extractor_ai.prompt.ExtractionPromptBuilder;
import com.willy.tcc.doc_extractor_ai.profile.ExtractionProfile;
import com.willy.tcc.doc_extractor_ai.profile.ExtractionProfileService;
import com.willy.tcc.doc_extractor_ai.repository.ExtractionExecutionRepository;
import com.willy.tcc.doc_extractor_ai.repository.ExtractionResultRepository;
import com.willy.tcc.doc_extractor_ai.strategy.ExtractionInputStrategy;
import com.willy.tcc.doc_extractor_ai.strategy.ExtractionInputStrategyResolver;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.time.LocalDateTime;
import java.util.Arrays;
import java.util.List;
import java.util.UUID;

/**
 * Orquestra o ciclo completo de uma extração.
 *
 * Fluxo principal:
 * 1. localizar o documento;
 * 2. resolver modelos e abordagens solicitados;
 * 3. preparar a entrada conforme a abordagem;
 * 4. montar o prompt;
 * 5. chamar o cliente LLM;
 * 6. validar e persistir o resultado.
 */
@Service
@RequiredArgsConstructor
public class ExtractionService {

    private static final int PREPARED_INPUT_PREVIEW_LIMIT = 1000;
    private static final int RAW_LLM_RESPONSE_ERROR_LIMIT = 2000;

    private final DocumentService documentService;
    private final ExtractionExecutionRepository extractionExecutionRepository;
    private final ExtractionResultRepository extractionResultRepository;
    private final ExtractionInputStrategyResolver strategyResolver;
    private final LlmClientResolver llmClientResolver;
    private final ExtractionPromptBuilder promptBuilder;
    private final LlmResponseValidator llmResponseValidator;
    private final TextNormalizationService textNormalizationService;
    private final ExtractionProfileService extractionProfileService;

    /**
     * Executa todas as combinações modelo x abordagem solicitadas.
     * Essa decisão permite comparar várias estratégias em uma única rodada experimental.
     */
    public ExtractionExecutionResponse execute(UUID documentId, ExtractionRequest request) {
        Document document = documentService.findById(documentId);
        ExtractionProfile profile = extractionProfileService.resolve(request == null ? null : request.documentType());
        List<LlmModel> models = resolveModels(request == null ? null : request.models());
        List<ExtractionApproach> approaches = resolveApproaches(request == null ? null : request.approaches());

        ExtractionExecution execution = extractionExecutionRepository.save(ExtractionExecution.builder()
                .id(UUID.randomUUID())
                .document(document)
                .status(ExtractionExecutionStatus.RUNNING)
                .requestedModels(models.toString())
                .requestedApproaches(approaches.toString())
                .totalResults(models.size() * approaches.size())
                .successfulResults(0)
                .failedResults(0)
                .startedAt(LocalDateTime.now())
                .build());

        // Cada combinação gera um resultado independente (chamando executeSingleExtraction), mas todos ficam ligados à mesma execução,
        // permitindo comparar abordagens diferentes da mesma execução
        List<ExtractionResult> results = models.stream()
                .flatMap(model -> approaches.stream()
                        .map(approach -> executeSingleExtraction(execution, document, model, approach, profile)))
                .toList();

        long successfulResults = results.stream()
                .filter(result -> result.getStatus() == ExtractionResultStatus.SUCCESS)
                .count();
        int failedResults = results.size() - (int) successfulResults;

        execution.setSuccessfulResults((int) successfulResults);
        execution.setFailedResults(failedResults);
        execution.setCompletedAt(LocalDateTime.now());
        execution.setStatus(resolveExecutionStatus(results.size(), (int) successfulResults, failedResults));
        extractionExecutionRepository.save(execution);

        List<ExtractionResultResponse> responseResults = results.stream()
                .map(ExtractionResultMapper::toResponse)
                .toList();

        return new ExtractionExecutionResponse(
                execution.getId(),
                document.getId(),
                execution.getStatus(),
                results.size(),
                execution.getSuccessfulResults(),
                execution.getFailedResults(),
                execution.getStartedAt(),
                execution.getCompletedAt(),
                responseResults
        );
    }

    public List<ExtractionResultResponse> listResultsByDocument(UUID documentId) {
        documentService.findById(documentId);

        return extractionResultRepository.findByDocumentId(documentId)
                .stream()
                .map(ExtractionResultMapper::toResponse)
                .toList();
    }

    public ExtractionPreparedInputResponse getPreparedInput(UUID documentId, UUID resultId) {
        ExtractionResult result = findResultFromDocument(documentId, resultId);

        // Normaliza também no momento da leitura para corrigir registros antigos com mojibake.
        String normalizedPreparedInput = textNormalizationService.normalize(result.getPreparedInput());

        return new ExtractionPreparedInputResponse(
                result.getId(),
                result.getExecution() == null ? null : result.getExecution().getId(),
                result.getDocument().getId(),
                result.getModel(),
                result.getApproach(),
                result.getInputType(),
                normalizedPreparedInput == null ? null : normalizedPreparedInput.length(),
                normalizedPreparedInput
        );
    }

    public ExtractionPromptResponse getPrompt(UUID documentId, UUID resultId) {
        ExtractionResult result = findResultFromDocument(documentId, resultId);
        String normalizedPrompt = textNormalizationService.normalize(result.getPrompt());

        return new ExtractionPromptResponse(
                result.getId(),
                result.getExecution() == null ? null : result.getExecution().getId(),
                result.getDocument().getId(),
                result.getModel(),
                result.getApproach(),
                result.getInputType(),
                normalizedPrompt == null ? null : normalizedPrompt.length(),
                normalizedPrompt
        );
    }

    private ExtractionResult findResultFromDocument(UUID documentId, UUID resultId) {
        documentService.findById(documentId);

        ExtractionResult result = extractionResultRepository.findById(resultId)
                .orElseThrow(() -> new ResourceNotFoundException("Resultado de extracao nao encontrado"));

        if (!result.getDocument().getId().equals(documentId)) {
            throw new ResourceNotFoundException("Resultado de extracao nao encontrado para este documento");
        }

        return result;
    }

    private ExtractionResult executeSingleExtraction(
            ExtractionExecution execution,
            Document document,
            LlmModel model,
            ExtractionApproach approach,
            ExtractionProfile profile
    ) {
        long start = System.currentTimeMillis();
        ExtractionInput preparedInput = null;
        String prompt = null;
        String llmResponse = null;

        try {
            // Escolhe a estratégia conforma abordagem
            ExtractionInputStrategy strategy = strategyResolver.resolve(approach);
            // Cria o prompt que será enviado
            preparedInput = strategy.prepareInput(document);
            preparedInput = normalizePreparedInput(preparedInput);
            prompt = promptBuilder.buildPrompt(model, approach, preparedInput, profile);

            // Escolhe o cliente com base no modelo
            LlmClient llmClient = llmClientResolver.resolve(model);
            llmResponse = llmClient.extract(prompt, preparedInput, profile);
            String validatedResponse = llmResponseValidator.validateAndNormalize(llmResponse, profile);

            return saveResult(
                    execution,
                    document,
                    model,
                    approach,
                    preparedInput,
                    prompt,
                    validatedResponse,
                    null,
                    ExtractionResultStatus.SUCCESS,
                    start
            );
        } catch (Exception exception) {
            // Falhas de uma combinação não interrompem a execução inteira.
            // Isso é importante para comparar abordagens mesmo quando uma delas falha.
            return saveResult(
                    execution,
                    document,
                    model,
                    approach,
                    preparedInput,
                    prompt,
                    null,
                    buildErrorMessage(exception, llmResponse),
                    ExtractionResultStatus.FAILED,
                    start
            );
        }
    }

    private ExtractionResult saveResult(
            ExtractionExecution execution,
            Document document,
            LlmModel model,
            ExtractionApproach approach,
            ExtractionInput input,
            String prompt,
            String resultJson,
            String errorMessage,
            ExtractionResultStatus status,
            long start
    ) {
        int responseTimeMs = (int) (System.currentTimeMillis() - start);
        String preparedInput = serializePreparedInput(input);

        // Persistimos prompt e input preparado para auditoria, depuração e comparação acadêmica.
        ExtractionResult result = ExtractionResult.builder()
                .id(UUID.randomUUID())
                .document(document)
                .execution(execution)
                .model(model)
                .approach(approach)
                .status(status)
                .inputType(input == null ? null : input.type())
                .prompt(prompt)
                .preparedInput(preparedInput)
                .preparedInputPreview(buildPreview(preparedInput))
                .preparedInputSize(preparedInput == null ? null : preparedInput.length())
                .ocrProvider(input == null ? null : input.ocrProvider())
                .ocrCacheHit(input == null ? null : input.ocrCacheHit())
                .resultJson(resultJson)
                .errorMessage(errorMessage)
                .responseTimeMs(responseTimeMs)
                .createdAt(LocalDateTime.now())
                .build();

        return extractionResultRepository.save(result);
    }

    private String serializePreparedInput(ExtractionInput input) {
        if (input == null) {
            return null;
        }

        return switch (input.type()) {
            // O banco guarda metadados do arquivo; a midia em bytes e anexada somente no cliente LLM.
            case RAW_FILE -> """
                    {
                      "type": "RAW_FILE",
                      "filePath": "%s",
                      "mimeType": "%s"
                    }
                    """.formatted(escapeJson(input.filePath()), escapeJson(input.mimeType()));

            case TEXT -> input.text();

            case TEXT_WITH_COORDINATES -> input.structuredContent();
        };
    }

    private ExtractionInput normalizePreparedInput(ExtractionInput input) {
        if (input == null) {
            return null;
        }

        return new ExtractionInput(
                input.type(),
                textNormalizationService.normalize(input.text()),
                input.filePath(),
                input.mimeType(),
                textNormalizationService.normalize(input.structuredContent()),
                input.ocrProvider(),
                input.ocrCacheHit()
        );
    }

    private String buildPreview(String value) {
        if (value == null || value.length() <= PREPARED_INPUT_PREVIEW_LIMIT) {
            return value;
        }

        return value.substring(0, PREPARED_INPUT_PREVIEW_LIMIT) + "...";
    }

    private String buildErrorMessage(Exception exception, String rawLlmResponse) {
        if (!(exception instanceof InvalidLlmResponseException) || !StringUtils.hasText(rawLlmResponse)) {
            return exception.getMessage();
        }

        return exception.getMessage()
                + "\n\nResposta bruta da LLM (preview):\n"
                + truncate(rawLlmResponse, RAW_LLM_RESPONSE_ERROR_LIMIT);
    }

    private String truncate(String value, int limit) {
        if (value == null || value.length() <= limit) {
            return value;
        }

        return value.substring(0, limit) + "...";
    }

    private String escapeJson(String value) {
        if (value == null) {
            return "";
        }

        return value
                .replace("\\", "\\\\")
                .replace("\"", "\\\"")
                .replace("\r", "\\r")
                .replace("\n", "\\n");
    }

    private ExtractionExecutionStatus resolveExecutionStatus(
            int totalResults,
            int successfulResults,
            int failedResults
    ) {
        if (successfulResults == totalResults) {
            return ExtractionExecutionStatus.COMPLETED;
        }

        if (failedResults == totalResults) {
            return ExtractionExecutionStatus.FAILED;
        }

        return ExtractionExecutionStatus.PARTIAL_SUCCESS;
    }

    private List<LlmModel> resolveModels(List<LlmModel> models) {
        if (models == null || models.isEmpty()) {
            return List.of(LlmModel.GPT);
        }

        return models;
    }

    private List<ExtractionApproach> resolveApproaches(List<ExtractionApproach> approaches) {
        if (approaches == null || approaches.isEmpty()) {
            return Arrays.asList(ExtractionApproach.values());
        }

        return approaches;
    }
}
