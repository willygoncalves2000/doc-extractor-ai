package com.willy.tcc.doc_extractor_ai.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.willy.tcc.doc_extractor_ai.ocr.OcrToken;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class OcrCompactTokenTextBuilderTest {

    private final ObjectMapper objectMapper = new ObjectMapper();
    private final OcrCompactTokenTextBuilder builder = new OcrCompactTokenTextBuilder(objectMapper);

    @Test
    void shouldCreateCompactTokensOrderedByPageYAndX() throws Exception {
        String tokensJson = objectMapper.writeValueAsString(List.of(
                new OcrToken(1, "SILVA", 210.4, 542.6, 39.7, 10.2, 0.99),
                new OcrToken(1, "NOME", 162.1, 542.2, 31.2, 7.6, 0.99),
                new OcrToken(1, "CPF", 168.2, 659.3, 18.4, 5.8, 0.99),
                new OcrToken(1, "719268606-91", 190.4, 630.6, 90.2, 29.7, 0.99)
        ));

        String compactText = builder.build(tokensJson);

        assertThat(compactText)
                .contains("Tokens OCR compactos com coordenadas")
                .contains("Formato de cada linha: x|y|largura|altura|texto")
                .contains("Pagina 1")
                .contains("162|542|31|8|NOME")
                .contains("210|543|40|10|SILVA")
                .contains("190|631|90|30|719268606-91")
                .contains("168|659|18|6|CPF");

        assertThat(compactText.indexOf("162|542|31|8|NOME"))
                .isLessThan(compactText.indexOf("210|543|40|10|SILVA"));
    }

    @Test
    void shouldKeepTokensSeparateInsteadOfCreatingLayoutLines() throws Exception {
        String tokensJson = objectMapper.writeValueAsString(List.of(
                new OcrToken(1, "CPF", 160, 659, 20, 8, 0.99),
                new OcrToken(1, "719268606-91", 190, 630, 90, 30, 0.99)
        ));

        String compactText = builder.build(tokensJson);

        assertThat(compactText)
                .contains("160|659|20|8|CPF")
                .contains("190|630|90|30|719268606-91")
                .doesNotContain("CPF | 719268606-91");
    }

    @Test
    void shouldSanitizePipeCharactersDetectedByOcr() throws Exception {
        String tokensJson = objectMapper.writeValueAsString(List.of(
                new OcrToken(1, "A|B", 10, 20, 30, 40, null)
        ));

        assertThat(builder.build(tokensJson))
                .contains("10|20|30|40|A/B");
    }
}
