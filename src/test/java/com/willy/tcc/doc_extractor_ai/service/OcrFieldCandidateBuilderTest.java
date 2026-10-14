package com.willy.tcc.doc_extractor_ai.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.willy.tcc.doc_extractor_ai.ocr.OcrToken;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class OcrFieldCandidateBuilderTest {

    private final ObjectMapper objectMapper = new ObjectMapper();
    private final OcrFieldCandidateBuilder builder = new OcrFieldCandidateBuilder(objectMapper);

    @Test
    void shouldCreateCandidatesNearExpectedLabels() throws Exception {
        String tokensJson = objectMapper.writeValueAsString(List.of(
                new OcrToken(1, "REGISTRO", 31, 96, 45, 9, 0.99),
                new OcrToken(1, "GERAL", 82, 96, 35, 9, 0.99),
                new OcrToken(1, "MG", 123, 96, 18, 9, 0.99),
                new OcrToken(1, "-", 146, 96, 5, 9, 0.99),
                new OcrToken(1, "4.336.291", 156, 96, 74, 9, 0.99),
                new OcrToken(1, "2149-1", 700, 96, 52, 9, 0.99),

                new OcrToken(1, "ODAILZA", 30, 132, 70, 11, 0.99),
                new OcrToken(1, "NOME", 104, 132, 40, 8, 0.99),
                new OcrToken(1, "MARIA", 119, 142, 50, 12, 0.99),
                new OcrToken(1, "OLIVEIRA", 178, 142, 80, 12, 0.99),

                new OcrToken(1, "SANTO", 29, 270, 44, 9, 0.99),
                new OcrToken(1, "567759976-04", 85, 270, 100, 12, 0.99),
                new OcrToken(1, "CPF", 29, 296, 18, 6, 0.99),

                new OcrToken(1, "16/4/1941", 302, 225, 76, 12, 0.99),
                new OcrToken(1, "DATA", 386, 225, 30, 7, 0.99),
                new OcrToken(1, "DE", 420, 225, 15, 7, 0.99),
                new OcrToken(1, "NASCIMENTO", 440, 225, 85, 7, 0.99)
        ));

        String candidates = builder.build(tokensJson);

        assertThat(candidates)
                .contains("Candidatos por campo")
                .contains("Campo nome")
                .contains("ODAILZA")
                .contains("MARIA")
                .contains("OLIVEIRA")
                .contains("Campo cpf")
                .contains("567759976-04")
                .contains("rotulo CPF")
                .contains("Campo rg")
                .contains("MG - 4.336.291")
                .contains("REGISTRO GERAL")
                .contains("Campo dataNascimento")
                .contains("16/4/1941");
    }

    @Test
    void shouldReturnEmptyTextWhenThereAreNoUsefulTokens() throws Exception {
        String tokensJson = objectMapper.writeValueAsString(List.of(
                new OcrToken(1, "", 10, 10, 10, 10, null)
        ));

        assertThat(builder.build(tokensJson)).isEmpty();
    }

    @Test
    void shouldSuggestCandidatesForVehicleAndAddressFields() throws Exception {
        String tokensJson = objectMapper.writeValueAsString(List.of(
                new OcrToken(1, "RENAVAM", 10, 10, 50, 8, 0.99),
                new OcrToken(1, "01234567890", 65, 10, 70, 8, 0.99),
                new OcrToken(1, "PLACA", 10, 30, 35, 8, 0.99),
                new OcrToken(1, "ABC1D23", 50, 30, 55, 8, 0.99),
                new OcrToken(1, "CHASSI", 10, 50, 40, 8, 0.99),
                new OcrToken(1, "9BWZZZ377VT004251", 55, 50, 110, 8, 0.99),
                new OcrToken(1, "CPF/CNPJ", 10, 70, 55, 8, 0.99),
                new OcrToken(1, "00123456789012", 70, 70, 95, 8, 0.99),
                new OcrToken(1, "DATA EMISSAO", 10, 90, 90, 8, 0.99),
                new OcrToken(1, "03/10/2026", 105, 90, 65, 8, 0.99),
                new OcrToken(1, "ENDERECO", 10, 110, 55, 8, 0.99),
                new OcrToken(1, "Rua das Flores, 123", 70, 110, 130, 8, 0.99)
        ));

        String candidates = builder.build(tokensJson);

        assertThat(candidates)
                .contains("Campo renavam")
                .contains("Campo placa")
                .contains("Campo chassi")
                .contains("Campo cpfCnpj")
                .contains("Campo dataEmissao")
                .contains("Campo endereco");
    }
}
