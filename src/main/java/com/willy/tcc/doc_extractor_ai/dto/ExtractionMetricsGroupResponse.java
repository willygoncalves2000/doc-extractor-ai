package com.willy.tcc.doc_extractor_ai.dto;

import com.willy.tcc.doc_extractor_ai.enums.ExtractionApproach;
import com.willy.tcc.doc_extractor_ai.enums.LlmModel;

/**
 * Metricas agregadas por modelo e abordagem.
 */
public record ExtractionMetricsGroupResponse(
        LlmModel model,
        ExtractionApproach approach,
        int totalResults,
        int successfulResults,
        int failedResults,
        Double averageResponseTimeMs,
        Double averagePreparedInputSize,
        Double averageFieldCount,
        Double averageWarningCount,
        Double averageConfidence
) {
}
