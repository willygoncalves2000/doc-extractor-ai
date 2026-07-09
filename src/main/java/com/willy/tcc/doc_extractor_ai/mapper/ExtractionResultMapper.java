package com.willy.tcc.doc_extractor_ai.mapper;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.core.type.TypeReference;
import com.willy.tcc.doc_extractor_ai.dto.ExtractionResultResponse;
import com.willy.tcc.doc_extractor_ai.entity.ExtractionResult;

import java.util.Map;

public class ExtractionResultMapper {

    private static final ObjectMapper OBJECT_MAPPER = new ObjectMapper();

    private ExtractionResultMapper() {
    }

    public static ExtractionResultResponse toResponse(ExtractionResult result) {
        return new ExtractionResultResponse(
                result.getId(),
                result.getExecution() == null ? null : result.getExecution().getId(),
                result.getDocument().getId(),
                result.getModel(),
                result.getApproach(),
                result.getStatus(),
                result.getInputType(),
                result.getPreparedInputPreview(),
                result.getPreparedInputSize(),
                parseResultJson(result.getResultJson()),
                result.getErrorMessage(),
                result.getResponseTimeMs(),
                result.getCreatedAt()
        );
    }

    private static Object parseResultJson(String resultJson) {
        if (resultJson == null || resultJson.isBlank()) {
            return null;
        }

        try {
            return OBJECT_MAPPER.readValue(resultJson, new TypeReference<Map<String, Object>>() {
            });
        } catch (JsonProcessingException exception) {
            return Map.of(
                    "raw", resultJson,
                    "parseError", "Stored result is not valid JSON"
            );
        }
    }
}
