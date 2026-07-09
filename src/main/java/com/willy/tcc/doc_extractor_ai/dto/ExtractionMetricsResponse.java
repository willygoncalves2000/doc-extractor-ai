package com.willy.tcc.doc_extractor_ai.dto;

import java.util.List;
import java.util.UUID;

public record ExtractionMetricsResponse(
        UUID documentId,
        UUID executionId,
        int totalResults,
        int successfulResults,
        int failedResults,
        Double averageResponseTimeMs,
        Double averagePreparedInputSize,
        List<ExtractionMetricsGroupResponse> groups,
        List<ExtractionResultMetricsResponse> results
) {
}
