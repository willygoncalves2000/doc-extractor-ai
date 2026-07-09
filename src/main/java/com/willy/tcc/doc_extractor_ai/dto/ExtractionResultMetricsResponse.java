package com.willy.tcc.doc_extractor_ai.dto;

import com.willy.tcc.doc_extractor_ai.enums.ExtractionApproach;
import com.willy.tcc.doc_extractor_ai.enums.ExtractionInputType;
import com.willy.tcc.doc_extractor_ai.enums.ExtractionResultStatus;
import com.willy.tcc.doc_extractor_ai.enums.LlmModel;

import java.time.LocalDateTime;
import java.util.UUID;

public record ExtractionResultMetricsResponse(
        UUID resultId,
        UUID executionId,
        LlmModel model,
        ExtractionApproach approach,
        ExtractionResultStatus status,
        ExtractionInputType inputType,
        Integer responseTimeMs,
        Integer preparedInputSize,
        Integer outputSize,
        String documentType,
        Double documentTypeConfidence,
        int fieldCount,
        int tableCount,
        int relationshipCount,
        int warningCount,
        int fieldsWithoutEvidence,
        int fieldsWithNullValue,
        Double averageFieldConfidence,
        String errorMessage,
        LocalDateTime createdAt
) {
}
