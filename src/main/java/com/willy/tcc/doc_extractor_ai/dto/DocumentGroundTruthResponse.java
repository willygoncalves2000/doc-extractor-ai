package com.willy.tcc.doc_extractor_ai.dto;

import com.fasterxml.jackson.databind.JsonNode;

import java.time.LocalDateTime;
import java.util.UUID;

public record DocumentGroundTruthResponse(
        UUID id,
        UUID documentId,
        String name,
        String description,
        JsonNode groundTruthJson,
        LocalDateTime createdAt,
        LocalDateTime updatedAt
) {
}
