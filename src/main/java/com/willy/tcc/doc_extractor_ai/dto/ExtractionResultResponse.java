package com.willy.tcc.doc_extractor_ai.dto;

import com.willy.tcc.doc_extractor_ai.enums.ExtractionApproach;
import com.willy.tcc.doc_extractor_ai.enums.LlmModel;

import java.time.LocalDateTime;
import java.util.UUID;

// DTO que representa o formato da resposta da API para cada resultado de extração
public record ExtractionResultResponse(
        UUID id,
        UUID documentId,
        LlmModel model,
        ExtractionApproach approach,
        String resultJson,
        Integer responseTimeMs,
        LocalDateTime createdAt
) {
}