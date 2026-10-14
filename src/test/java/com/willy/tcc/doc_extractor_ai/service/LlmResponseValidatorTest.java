package com.willy.tcc.doc_extractor_ai.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.willy.tcc.doc_extractor_ai.enums.DocumentType;
import com.willy.tcc.doc_extractor_ai.exception.InvalidLlmResponseException;
import com.willy.tcc.doc_extractor_ai.profile.ExtractionFieldSpec;
import com.willy.tcc.doc_extractor_ai.profile.ExtractionProfile;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class LlmResponseValidatorTest {

    private final LlmResponseValidator validator = new LlmResponseValidator(new ObjectMapper());
    private final ExtractionProfile profile = new ExtractionProfile(
            DocumentType.CNH,
            List.of(
                    new ExtractionFieldSpec("nome", "Nome", "text", true),
                    new ExtractionFieldSpec("cpf", "CPF", "identifier", true),
                    new ExtractionFieldSpec("dataNascimento", "Data de nascimento", "date", true)
            )
    );

    @Test
    void shouldValidateAndNormalizeValidDirectedResponse() {
        String response = """
                {
                  "documentType": "CNH",
                  "documentTypeConfidence": 0.91,
                  "data": {
                    "nome": "Maria Silva",
                    "cpf": "52998224725",
                    "dataNascimento": "10-01-1990"
                  },
                  "evidence": {
                    "nome": "Nome: Maria Silva",
                    "cpf": "CPF 529.982.247-25",
                    "dataNascimento": "Nascimento 10/01/1990"
                  },
                  "confidence": {
                    "nome": 0.99,
                    "cpf": 0.98,
                    "dataNascimento": 0.97
                  },
                  "warnings": []
                }
                """;

        String normalizedResponse = validator.validateAndNormalize(response, profile);

        assertThat(normalizedResponse)
                .contains("\"documentType\":\"CNH\"")
                .contains("\"data\"")
                .contains("\"cpf\":\"52998224725\"")
                .contains("\"dataNascimento\":\"10-01-1990\"");
    }

    @Test
    void shouldValidateResponseInsideMarkdownCodeBlock() {
        String response = """
                ```json
                {
                  "documentType": "CNH",
                  "documentTypeConfidence": 0.91,
                  "data": {
                    "nome": null,
                    "cpf": null,
                    "dataNascimento": null
                  },
                  "evidence": {
                    "nome": null,
                    "cpf": null,
                    "dataNascimento": null
                  },
                  "confidence": {
                    "nome": 0.0,
                    "cpf": 0.0,
                    "dataNascimento": 0.0
                  },
                  "warnings": []
                }
                ```
                """;

        String normalizedResponse = validator.validateAndNormalize(response, profile);

        assertThat(normalizedResponse)
                .contains("\"documentType\":\"CNH\"")
                .contains("\"warnings\":[]");
    }

    @Test
    void shouldRejectResponseWithoutJsonObject() {
        assertThatThrownBy(() -> validator.validateAndNormalize("Nao encontrei informacoes relevantes.", profile))
                .isInstanceOf(InvalidLlmResponseException.class)
                .hasMessageContaining("objeto JSON");
    }

    @Test
    void shouldRejectResponseWithoutRequiredRootField() {
        String response = """
                {
                  "documentType": "CNH",
                  "data": {},
                  "evidence": {},
                  "confidence": {},
                  "warnings": []
                }
                """;

        assertThatThrownBy(() -> validator.validateAndNormalize(response, profile))
                .isInstanceOf(InvalidLlmResponseException.class)
                .hasMessageContaining("documentTypeConfidence");
    }

    @Test
    void shouldRejectResponseWithoutExpectedProfileField() {
        String response = """
                {
                  "documentType": "CNH",
                  "documentTypeConfidence": 0.91,
                  "data": {
                    "nome": "Maria Silva",
                    "cpf": "12345678901"
                  },
                  "evidence": {
                    "nome": "Nome: Maria Silva",
                    "cpf": "CPF 123.456.789-01",
                    "dataNascimento": null
                  },
                  "confidence": {
                    "nome": 0.99,
                    "cpf": 0.98,
                    "dataNascimento": 0.0
                  },
                  "warnings": []
                }
                """;

        assertThatThrownBy(() -> validator.validateAndNormalize(response, profile))
                .isInstanceOf(InvalidLlmResponseException.class)
                .hasMessageContaining("dataNascimento");
    }

    @Test
    void shouldNormalizeCpfWithPunctuation() {
        String response = """
                {
                  "documentType": "CNH",
                  "documentTypeConfidence": 0.91,
                  "data": {
                    "nome": "Maria Silva",
                    "cpf": "529.982.247-25",
                    "dataNascimento": "10-01-1990"
                  },
                  "evidence": {
                    "nome": "Nome: Maria Silva",
                    "cpf": "CPF 529.982.247-25",
                    "dataNascimento": "Nascimento 10/01/1990"
                  },
                  "confidence": {
                    "nome": 0.99,
                    "cpf": 0.98,
                    "dataNascimento": 0.97
                  },
                  "warnings": []
                }
                """;

        String normalizedResponse = validator.validateAndNormalize(response, profile);

        assertThat(normalizedResponse)
                .contains("\"cpf\":\"52998224725\"")
                .contains("\"warnings\":[]");
    }

    @Test
    void shouldInvalidateCpfWhenItDoesNotHaveElevenDigits() {
        String response = """
                {
                  "documentType": "CNH",
                  "documentTypeConfidence": 0.91,
                  "data": {
                    "nome": "Renato Bruno Tavares",
                    "cpf": "1550320952",
                    "dataNascimento": "28-12-1986"
                  },
                  "evidence": {
                    "nome": "RENATO BRUNO TAVARES",
                    "cpf": "1550320952",
                    "dataNascimento": "28/12/1986"
                  },
                  "confidence": {
                    "nome": 0.99,
                    "cpf": 1.0,
                    "dataNascimento": 0.97
                  },
                  "warnings": []
                }
                """;

        String normalizedResponse = validator.validateAndNormalize(response, profile);

        assertThat(normalizedResponse)
                .contains("\"cpf\":null")
                .contains("\"confidence\":{\"nome\":0.99,\"cpf\":0.0")
                .contains("CPF invalidado pelo sistema")
                .contains("1550320952");
    }

    @Test
    void shouldKeepCpfWhenCheckDigitsAreInvalidButItHasElevenDigits() {
        String response = """
                {
                  "documentType": "CNH",
                  "documentTypeConfidence": 0.91,
                  "data": {
                    "nome": "Cezar Roberto Menegat",
                    "cpf": "90377878649",
                    "dataNascimento": "01-02-1971"
                  },
                  "evidence": {
                    "nome": "CEZAR ROBERTO MENEGAT",
                    "cpf": "90377878649",
                    "dataNascimento": "01/02/1971"
                  },
                  "confidence": {
                    "nome": 0.99,
                    "cpf": 1.0,
                    "dataNascimento": 0.97
                  },
                  "warnings": []
                }
                """;

        String normalizedResponse = validator.validateAndNormalize(response, profile);

        assertThat(normalizedResponse)
                .contains("\"cpf\":\"90377878649\"")
                .contains("nao passou na validacao oficial de CPF")
                .contains("90377878649");
    }

    @Test
    void shouldNormalizeBirthDateWithSlashFormat() {
        String response = """
                {
                  "documentType": "CNH",
                  "documentTypeConfidence": 0.91,
                  "data": {
                    "nome": "Cezar Roberto Menegat",
                    "cpf": "529.982.247-25",
                    "dataNascimento": "01/02/1971"
                  },
                  "evidence": {
                    "nome": "CEZAR ROBERTO MENEGAT",
                    "cpf": "CPF 529.982.247-25",
                    "dataNascimento": "01/02/1971"
                  },
                  "confidence": {
                    "nome": 0.99,
                    "cpf": 0.98,
                    "dataNascimento": 0.97
                  },
                  "warnings": []
                }
                """;

        String normalizedResponse = validator.validateAndNormalize(response, profile);

        assertThat(normalizedResponse)
                .contains("\"cpf\":\"52998224725\"")
                .contains("\"dataNascimento\":\"01-02-1971\"")
                .contains("\"evidence\":{\"nome\":\"CEZAR ROBERTO MENEGAT\",\"cpf\":\"CPF 529.982.247-25\",\"dataNascimento\":\"01/02/1971\"}");
    }

    @Test
    void shouldNormalizeCnpjAndAddressIssueDate() {
        ExtractionProfile crlvProfile = new ExtractionProfile(
                DocumentType.CRLV,
                List.of(
                        new ExtractionFieldSpec("nome", "Nome", "text", true),
                        new ExtractionFieldSpec("cpfCnpj", "CPF/CNPJ", "identifier", true),
                        new ExtractionFieldSpec("dataEmissao", "Data de emissao", "date", true)
                )
        );
        String response = """
                {
                  "documentType": "CRLV",
                  "documentTypeConfidence": 0.9,
                  "data": {"nome":"Empresa","cpfCnpj":"00.000.000/0001-91","dataEmissao":"3/9/2026"},
                  "evidence": {"nome":"Empresa","cpfCnpj":"00.000.000/0001-91","dataEmissao":"Emissao 3/9/2026"},
                  "confidence": {"nome":0.9,"cpfCnpj":0.9,"dataEmissao":0.9},
                  "warnings": []
                }
                """;

        String normalized = validator.validateAndNormalize(response, crlvProfile);

        assertThat(normalized)
                .contains("\"cpfCnpj\":\"00000000000191\"")
                .contains("\"dataEmissao\":\"03-09-2026\"")
                .contains("\"evidence\":{\"nome\":\"Empresa\",\"cpfCnpj\":\"00.000.000/0001-91\",\"dataEmissao\":\"Emissao 3/9/2026\"}");
    }

    @Test
    void shouldRejectCpfCnpjWithInvalidDigitCount() {
        ExtractionProfile crlvProfile = new ExtractionProfile(
                DocumentType.CRLV,
                List.of(new ExtractionFieldSpec("cpfCnpj", "CPF/CNPJ", "identifier", true))
        );
        String response = """
                {"documentType":"CRLV","documentTypeConfidence":0.9,
                 "data":{"cpfCnpj":"12345"},"evidence":{"cpfCnpj":"CPF 12345"},
                 "confidence":{"cpfCnpj":0.9},"warnings":[]}
                """;

        String normalized = validator.validateAndNormalize(response, crlvProfile);

        assertThat(normalized)
                .contains("\"cpfCnpj\":null")
                .contains("\"confidence\":{\"cpfCnpj\":0.0}")
                .contains("CPF/CNPJ invalidado pelo sistema");
    }
}
