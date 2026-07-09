package com.willy.tcc.doc_extractor_ai.mapper;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.willy.tcc.doc_extractor_ai.dto.DocumentGroundTruthResponse;
import com.willy.tcc.doc_extractor_ai.entity.DocumentGroundTruth;

public class DocumentGroundTruthMapper {

    private DocumentGroundTruthMapper() {
    }

    public static DocumentGroundTruthResponse toResponse(
            DocumentGroundTruth groundTruth,
            ObjectMapper objectMapper
    ) {
        return new DocumentGroundTruthResponse(
                groundTruth.getId(),
                groundTruth.getDocument().getId(),
                groundTruth.getName(),
                groundTruth.getDescription(),
                parseJson(groundTruth.getGroundTruthJson(), objectMapper),
                groundTruth.getCreatedAt(),
                groundTruth.getUpdatedAt()
        );
    }

    private static JsonNode parseJson(String value, ObjectMapper objectMapper) {
        try {
            return objectMapper.readTree(value);
        } catch (Exception exception) {
            return objectMapper.createObjectNode();
        }
    }
}
