package com.willy.tcc.doc_extractor_ai.dto;

import java.util.UUID;

/** Resultado do processamento de uma linha do CSV. */
public record DocumentGroundTruthImportRowResponse(
        int rowNumber,
        String sourceFileName,
        String status,
        UUID documentId,
        UUID groundTruthId,
        String message
) {
}
