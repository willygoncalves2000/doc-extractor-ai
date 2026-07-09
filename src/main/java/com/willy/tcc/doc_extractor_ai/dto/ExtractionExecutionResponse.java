package com.willy.tcc.doc_extractor_ai.dto;

import com.willy.tcc.doc_extractor_ai.enums.ExtractionExecutionStatus;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

public record ExtractionExecutionResponse(
        UUID executionId,
        UUID documentId,
        ExtractionExecutionStatus status,
        int totalResults,
        int successfulResults,
        int failedResults,
        LocalDateTime startedAt,
        LocalDateTime completedAt,
        List<ExtractionResultResponse> results
) {
}
