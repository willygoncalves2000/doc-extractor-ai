package com.willy.tcc.doc_extractor_ai.service;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.willy.tcc.doc_extractor_ai.exception.InvalidLlmResponseException;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.util.List;

@Service
@RequiredArgsConstructor
public class LlmResponseValidator {

    private static final List<String> ROOT_REQUIRED_FIELDS = List.of(
            "documentType",
            "documentTypeConfidence",
            "summary",
            "fields",
            "tables",
            "relationships",
            "warnings"
    );

    private static final List<String> FIELD_REQUIRED_FIELDS = List.of(
            "name",
            "label",
            "value",
            "type",
            "confidence",
            "evidence",
            "page"
    );

    private final ObjectMapper objectMapper;

    public String validateAndNormalize(String rawResponse) {
        if (!StringUtils.hasText(rawResponse)) {
            throw new InvalidLlmResponseException("Resposta da LLM vazia");
        }

        JsonNode root = parseJson(rawResponse);

        if (!root.isObject()) {
            throw new InvalidLlmResponseException("Resposta da LLM deve ser um objeto JSON");
        }

        requireRootFields(root);
        requireNumber(root, "documentTypeConfidence");
        requireArray(root, "fields");
        requireArray(root, "tables");
        requireArray(root, "relationships");
        requireArray(root, "warnings");
        validateFields(root.get("fields"));

        try {
            return objectMapper.writeValueAsString(root);
        } catch (JsonProcessingException exception) {
            throw new InvalidLlmResponseException("Nao foi possivel normalizar a resposta JSON", exception);
        }
    }

    private JsonNode parseJson(String rawResponse) {
        String jsonCandidate = extractJsonObject(rawResponse.trim());

        try {
            return objectMapper.readTree(jsonCandidate);
        } catch (JsonProcessingException exception) {
            throw new InvalidLlmResponseException("Resposta da LLM nao e um JSON valido", exception);
        }
    }

    private String extractJsonObject(String rawResponse) {
        int start = rawResponse.indexOf('{');
        int end = rawResponse.lastIndexOf('}');

        if (start < 0 || end < 0 || end <= start) {
            throw new InvalidLlmResponseException("Resposta da LLM nao contem um objeto JSON");
        }

        return rawResponse.substring(start, end + 1);
    }

    private void requireRootFields(JsonNode root) {
        for (String field : ROOT_REQUIRED_FIELDS) {
            if (!root.has(field)) {
                throw new InvalidLlmResponseException("Campo obrigatorio ausente na raiz: " + field);
            }
        }
    }

    private void validateFields(JsonNode fields) {
        for (int i = 0; i < fields.size(); i++) {
            JsonNode field = fields.get(i);

            if (!field.isObject()) {
                throw new InvalidLlmResponseException("Item de fields deve ser objeto na posicao: " + i);
            }

            for (String requiredField : FIELD_REQUIRED_FIELDS) {
                if (!field.has(requiredField)) {
                    throw new InvalidLlmResponseException(
                            "Campo obrigatorio ausente em fields[" + i + "]: " + requiredField
                    );
                }
            }

            requireText(field, "name", "fields[" + i + "]");
            requireText(field, "label", "fields[" + i + "]");
            requireText(field, "type", "fields[" + i + "]");
            requireNumber(field, "confidence", "fields[" + i + "]");
        }
    }

    private void requireArray(JsonNode root, String field) {
        if (!root.get(field).isArray()) {
            throw new InvalidLlmResponseException("Campo deve ser array: " + field);
        }
    }

    private void requireNumber(JsonNode root, String field) {
        requireNumber(root, field, "root");
    }

    private void requireNumber(JsonNode root, String field, String context) {
        if (!root.get(field).isNumber()) {
            throw new InvalidLlmResponseException("Campo deve ser numerico em " + context + ": " + field);
        }
    }

    private void requireText(JsonNode root, String field, String context) {
        if (!root.get(field).isTextual() || !StringUtils.hasText(root.get(field).asText())) {
            throw new InvalidLlmResponseException("Campo deve ser texto nao vazio em " + context + ": " + field);
        }
    }
}
