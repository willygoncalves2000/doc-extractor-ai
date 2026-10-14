package com.willy.tcc.doc_extractor_ai.mapper;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.willy.tcc.doc_extractor_ai.dto.DocumentGroundTruthResponse;
import com.willy.tcc.doc_extractor_ai.entity.DocumentGroundTruth;

import java.util.Map;

/**
 * Converte DocumentGroundTruth para resposta de API.
 *
 * O gabarito e persistido como texto para simplicidade, mas retorna como Map
 * para ser serializado sem conflito entre Jackson 2 e Jackson 3 no Spring Boot.
 */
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
                groundTruth.getDocumentType(),
                groundTruth.getName(),
                groundTruth.getDescription(),
                parseJson(groundTruth.getGroundTruthJson(), objectMapper),
                groundTruth.getCreatedAt(),
                groundTruth.getUpdatedAt()
        );
    }

    private static Map<String, Object> parseJson(String value, ObjectMapper objectMapper) {
        try {
            return objectMapper.readValue(value, new TypeReference<>() {
            });
        } catch (Exception exception) {
            return Map.of();
        }
    }
}
