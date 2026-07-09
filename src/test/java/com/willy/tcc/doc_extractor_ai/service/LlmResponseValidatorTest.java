package com.willy.tcc.doc_extractor_ai.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.willy.tcc.doc_extractor_ai.exception.InvalidLlmResponseException;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class LlmResponseValidatorTest {

    private final LlmResponseValidator validator = new LlmResponseValidator(new ObjectMapper());

    @Test
    void shouldValidateAndNormalizeValidGenericResponse() {
        String response = """
                {
                  "documentType": "curriculo",
                  "documentTypeConfidence": 0.91,
                  "summary": "Curriculo profissional",
                  "fields": [
                    {
                      "name": "email",
                      "label": "E-mail",
                      "value": "willy@example.com",
                      "type": "email",
                      "confidence": 0.99,
                      "evidence": "Contato: willy@example.com",
                      "page": 1
                    }
                  ],
                  "tables": [],
                  "relationships": [],
                  "warnings": []
                }
                """;

        String normalizedResponse = validator.validateAndNormalize(response);

        assertThat(normalizedResponse)
                .contains("\"documentType\":\"curriculo\"")
                .contains("\"fields\"");
    }

    @Test
    void shouldValidateResponseInsideMarkdownCodeBlock() {
        String response = """
                ```json
                {
                  "documentType": "curriculo",
                  "documentTypeConfidence": 0.91,
                  "summary": "Curriculo profissional",
                  "fields": [],
                  "tables": [],
                  "relationships": [],
                  "warnings": []
                }
                ```
                """;

        String normalizedResponse = validator.validateAndNormalize(response);

        assertThat(normalizedResponse)
                .contains("\"documentType\":\"curriculo\"")
                .contains("\"warnings\":[]");
    }

    @Test
    void shouldRejectResponseWithoutJsonObject() {
        assertThatThrownBy(() -> validator.validateAndNormalize("Nao encontrei informacoes relevantes."))
                .isInstanceOf(InvalidLlmResponseException.class)
                .hasMessageContaining("objeto JSON");
    }

    @Test
    void shouldRejectResponseWithoutRequiredRootField() {
        String response = """
                {
                  "documentType": "curriculo",
                  "summary": "Curriculo profissional",
                  "fields": [],
                  "tables": [],
                  "relationships": [],
                  "warnings": []
                }
                """;

        assertThatThrownBy(() -> validator.validateAndNormalize(response))
                .isInstanceOf(InvalidLlmResponseException.class)
                .hasMessageContaining("documentTypeConfidence");
    }

    @Test
    void shouldRejectFieldWithoutRequiredAttribute() {
        String response = """
                {
                  "documentType": "curriculo",
                  "documentTypeConfidence": 0.91,
                  "summary": "Curriculo profissional",
                  "fields": [
                    {
                      "name": "email",
                      "label": "E-mail",
                      "value": "willy@example.com",
                      "confidence": 0.99,
                      "evidence": "Contato: willy@example.com",
                      "page": 1
                    }
                  ],
                  "tables": [],
                  "relationships": [],
                  "warnings": []
                }
                """;

        assertThatThrownBy(() -> validator.validateAndNormalize(response))
                .isInstanceOf(InvalidLlmResponseException.class)
                .hasMessageContaining("type");
    }
}
