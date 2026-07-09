package com.willy.tcc.doc_extractor_ai.dto;

import com.willy.tcc.doc_extractor_ai.enums.ExtractionApproach;
import com.willy.tcc.doc_extractor_ai.enums.ExtractionInputType;
import com.willy.tcc.doc_extractor_ai.enums.ExtractionResultStatus;
import com.willy.tcc.doc_extractor_ai.enums.LlmModel;

import java.time.LocalDateTime;
import java.util.UUID;

public record ExtractionResultResponse(
        UUID id,
        UUID executionId,
        UUID documentId,
        LlmModel model,
        ExtractionApproach approach,
        ExtractionResultStatus status,
        ExtractionInputType inputType,
        String preparedInputPreview,
        Integer preparedInputSize,
        Object resultJson,
        String errorMessage,
        Integer responseTimeMs,
        LocalDateTime createdAt
) {
}
