package com.willy.tcc.doc_extractor_ai.dto;

import com.willy.tcc.doc_extractor_ai.enums.DocumentType;

import java.util.List;
import java.util.UUID;

/** Relatorio de comparacao entre as extracoes salvas e os gabaritos manuais. */
public record ExtractionEvaluationResponse(
        DocumentType documentType,
        UUID documentId,
        UUID executionId,
        int resultCount,
        int failedExtractionCount,
        List<ExtractionEvaluationGroupResponse> groups,
        List<ExtractionEvaluationResultResponse> results
) {
}
