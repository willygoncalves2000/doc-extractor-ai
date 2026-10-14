package com.willy.tcc.doc_extractor_ai.dto;

import com.willy.tcc.doc_extractor_ai.enums.DocumentType;

import java.time.LocalDateTime;
import java.util.Map;
import java.util.UUID;

/**
 * Resposta da API para um gabarito manual salvo.
 */
public record DocumentGroundTruthResponse(
        UUID id,
        UUID documentId,
        DocumentType documentType,
        String name,
        String description,
        Map<String, Object> groundTruthJson,
        LocalDateTime createdAt,
        LocalDateTime updatedAt
) {
}
