package com.willy.tcc.doc_extractor_ai.dto;

import com.willy.tcc.doc_extractor_ai.enums.FieldComparisonStatus;

/** Resultado detalhado da avaliacao de um campo. */
public record FieldComparisonResponse(
        String expectedValue,
        String extractedValue,
        FieldComparisonStatus status
) {
}
