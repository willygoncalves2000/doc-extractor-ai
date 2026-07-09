package com.willy.tcc.doc_extractor_ai.dto;

import java.time.LocalDateTime;
import java.util.UUID;

public record DocumentUploadResponse(
        UUID documentId,
        String originalFileName,
        String storedFileName,
        String contentType,
        Long sizeBytes,
        LocalDateTime createdAt
) {
}
