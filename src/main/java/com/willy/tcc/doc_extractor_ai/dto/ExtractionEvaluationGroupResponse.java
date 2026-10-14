package com.willy.tcc.doc_extractor_ai.dto;

import com.willy.tcc.doc_extractor_ai.enums.ExtractionApproach;
import com.willy.tcc.doc_extractor_ai.enums.LlmModel;

/** Indicadores consolidados para um modelo e uma abordagem. */
public record ExtractionEvaluationGroupResponse(
        LlmModel model,
        ExtractionApproach approach,
        int resultCount,
        int failedExtractionCount,
        int matchedFieldCount,
        int evaluatedFieldCount,
        Double fieldAccuracyPercent,
        int evaluatedResultCount,
        int exactMatchCount,
        Double documentExactMatchPercent
) {
}
