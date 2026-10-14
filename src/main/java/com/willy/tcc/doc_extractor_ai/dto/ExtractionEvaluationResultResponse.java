package com.willy.tcc.doc_extractor_ai.dto;

import com.willy.tcc.doc_extractor_ai.enums.ExtractionApproach;
import com.willy.tcc.doc_extractor_ai.enums.ExtractionResultStatus;
import com.willy.tcc.doc_extractor_ai.enums.LlmModel;

import java.util.Map;
import java.util.UUID;

/** Avaliacao de uma unica resposta de uma combinacao modelo-abordagem. */
public record ExtractionEvaluationResultResponse(
        UUID resultId,
        UUID documentId,
        UUID executionId,
        LlmModel model,
        ExtractionApproach approach,
        ExtractionResultStatus extractionStatus,
        int matchedFieldCount,
        int evaluatedFieldCount,
        Boolean exactMatch,
        Map<String, FieldComparisonResponse> fields
) {
}
