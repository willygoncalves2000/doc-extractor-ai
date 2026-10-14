package com.willy.tcc.doc_extractor_ai.dto;

import com.willy.tcc.doc_extractor_ai.enums.DocumentType;

import java.util.List;

/** Resumo e resultados individuais da importacao em lote. */
public record DocumentGroundTruthImportResponse(
        DocumentType documentType,
        int totalRows,
        int createdRows,
        int failedRows,
        List<DocumentGroundTruthImportRowResponse> rows
) {
}
