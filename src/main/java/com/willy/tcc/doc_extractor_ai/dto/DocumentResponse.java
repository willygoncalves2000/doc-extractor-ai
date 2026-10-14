package com.willy.tcc.doc_extractor_ai.dto;

import java.time.LocalDateTime;
import java.util.UUID;

/**
 * Metadados de um documento ja cadastrado.
 */
public record DocumentResponse(
        UUID id,
        String originalFileName,
        String storedFileName,
        String contentType,
        Long sizeBytes,
        LocalDateTime createdAt
) {
}
