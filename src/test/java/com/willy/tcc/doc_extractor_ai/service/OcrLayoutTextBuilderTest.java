package com.willy.tcc.doc_extractor_ai.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.willy.tcc.doc_extractor_ai.ocr.OcrToken;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class OcrLayoutTextBuilderTest {

    private final ObjectMapper objectMapper = new ObjectMapper();
    private final OcrLayoutTextBuilder builder = new OcrLayoutTextBuilder(objectMapper);

    @Test
    void shouldGroupTokensIntoVisualLinesOrderedByCoordinates() throws Exception {
        String tokensJson = objectMapper.writeValueAsString(List.of(
                new OcrToken(1, "SILVA", 95, 101, 40, 10, 0.99),
                new OcrToken(1, "MARIA", 50, 100, 40, 10, 0.99),
                new OcrToken(1, "CPF", 50, 150, 20, 10, 0.99),
                new OcrToken(1, "123.456.789-01", 90, 151, 100, 10, 0.99)
        ));

        String layoutText = builder.build(tokensJson);

        assertThat(layoutText)
                .contains("Pagina 1")
                .contains("MARIA | SILVA")
                .contains("CPF | 123.456.789-01");
    }

    @Test
    void shouldGroupTokensWithDifferentFontHeightsWhenBoxesAreClose() throws Exception {
        String tokensJson = objectMapper.writeValueAsString(List.of(
                new OcrToken(1, "719268606-91", 190, 630, 90, 30, 0.99),
                new OcrToken(1, "CPF", 160, 659, 22, 8, 0.99)
        ));

        String layoutText = builder.build(tokensJson);

        assertThat(layoutText)
                .contains("CPF | 719268606-91");
    }

    @Test
    void shouldSplitVisualLineWhenHorizontalGapIsTooLarge() throws Exception {
        String tokensJson = objectMapper.writeValueAsString(List.of(
                new OcrToken(1, "CPF", 160, 650, 20, 8, 0.99),
                new OcrToken(1, "2210", 190, 650, 28, 8, 0.99),
                new OcrToken(1, "JACQUELINE", 310, 650, 80, 8, 0.99),
                new OcrToken(1, "ASSINATURA", 400, 650, 80, 8, 0.99)
        ));

        String layoutText = builder.build(tokensJson);

        assertThat(layoutText)
                .contains("CPF | 2210")
                .contains("JACQUELINE | ASSINATURA")
                .doesNotContain("2210 | JACQUELINE");
    }

    @Test
    void shouldNotLetTallTokenMakeLineSwallowDistantRows() throws Exception {
        String tokensJson = objectMapper.writeValueAsString(List.of(
                new OcrToken(1, "REGISTRO", 100, 100, 60, 10, 0.99),
                new OcrToken(1, "GERAL", 165, 100, 45, 10, 0.99),
                new OcrToken(1, "4.336.291", 215, 96, 80, 30, 0.99),
                new OcrToken(1, "NOME", 100, 145, 45, 10, 0.99),
                new OcrToken(1, "MARIA", 150, 145, 50, 10, 0.99)
        ));

        String layoutText = builder.build(tokensJson);

        assertThat(layoutText)
                .contains("REGISTRO | GERAL | 4.336.291")
                .contains("NOME | MARIA")
                .doesNotContain("4.336.291 | NOME");
    }

    @Test
    void shouldSplitSegmentWhenItBecomesTooWideEvenWithoutLargeGap() throws Exception {
        String tokensJson = objectMapper.writeValueAsString(List.of(
                new OcrToken(1, "A", 10, 100, 30, 10, 0.99),
                new OcrToken(1, "B", 55, 100, 30, 10, 0.99),
                new OcrToken(1, "C", 100, 100, 30, 10, 0.99),
                new OcrToken(1, "D", 145, 100, 30, 10, 0.99),
                new OcrToken(1, "E", 190, 100, 30, 10, 0.99),
                new OcrToken(1, "F", 235, 100, 30, 10, 0.99),
                new OcrToken(1, "G", 280, 100, 30, 10, 0.99),
                new OcrToken(1, "H", 325, 100, 30, 10, 0.99),
                new OcrToken(1, "I", 370, 100, 30, 10, 0.99)
        ));

        String layoutText = builder.build(tokensJson);

        assertThat(layoutText)
                .contains("A | B | C | D | E | F | G | H")
                .contains("I");
    }
}
