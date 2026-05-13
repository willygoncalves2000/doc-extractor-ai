package com.willy.tcc.doc_extractor_ai.service;


import com.willy.tcc.doc_extractor_ai.dto.ExtractionExecutionResponse;
import com.willy.tcc.doc_extractor_ai.dto.ExtractionRequest;
import com.willy.tcc.doc_extractor_ai.dto.ExtractionResultResponse;
import com.willy.tcc.doc_extractor_ai.entity.Document;
import com.willy.tcc.doc_extractor_ai.entity.ExtractionResult;
import com.willy.tcc.doc_extractor_ai.enums.ExtractionApproach;
import com.willy.tcc.doc_extractor_ai.enums.LlmModel;
import com.willy.tcc.doc_extractor_ai.mapper.ExtractionResultMapper;
import com.willy.tcc.doc_extractor_ai.repository.DocumentRepository;
import com.willy.tcc.doc_extractor_ai.repository.ExtractionResultRepository;
import com.willy.tcc.doc_extractor_ai.strategy.ExtractionInpuStrategyResolver;
import com.willy.tcc.doc_extractor_ai.strategy.ExtractionInputStrategy;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.Arrays;
import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class ExtractionService {

    private final DocumentRepository documentRepository;
    private final ExtractionResultRepository extractionResultRepository;

    private final ExtractionInpuStrategyResolver strategyResolver;

    public ExtractionExecutionResponse execute(UUID documentId, ExtractionRequest request) {

        // Busca o documento no Banco de Dados
        Document document = documentRepository.findById(documentId)
                .orElseThrow(() -> new RuntimeException("Documento não encontrado"));

        List<LlmModel> models = resolveModels(request.models());
        List<ExtractionApproach> approaches = resolveApproaches(request.approaches());

        List<ExtractionResultResponse> results = models.stream()
                .flatMap(model -> approaches.stream()
                        .map(approach -> executeSingleExtraction(document, model, approach)))
                .map(ExtractionResultMapper::toResponse)
                .toList();

        return new ExtractionExecutionResponse(
                document.getId(),
                results.size(),
                results
        );
    }

    private ExtractionResult executeSingleExtraction(
            Document document,
            LlmModel model,
            ExtractionApproach approach
    ) {
        long start = System.currentTimeMillis();

        ExtractionInputStrategy strategy = strategyResolver.resolve(approach);

        String preparedInput = strategy.prepareInput(document);

        String fakeJson = """
                {
                  "message": "Resultado simulado de extração",
                  "model": "%s",
                  "approach": "%s",
                  "preparedInput": "%s"
                }
                """.formatted(
                        model,
                        approach,
                        preparedInput.replace("\n", "\\n").replace("\"","\\\"")
                );
        int responseTimeMs = (int) (System.currentTimeMillis() - start);

        ExtractionResult result = ExtractionResult.builder()
                .id(UUID.randomUUID())
                .document(document)
                .model(model)
                .approach(approach)
                .resultJson(fakeJson)
                .responseTimeMs(responseTimeMs)
                .createdAt(LocalDateTime.now())
                .build();

        return extractionResultRepository.save(result);
    }

    private List<LlmModel> resolveModels(List<LlmModel> models) {
        if (models == null || models.isEmpty()) {
            return Arrays.asList(LlmModel.values());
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
