package com.willy.tcc.doc_extractor_ai.service;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class TextNormalizationServiceTest {

    private final TextNormalizationService service = new TextNormalizationService();

    @Test
    void shouldFixCommonPortugueseMojibake() {
        String normalized = service.normalize("Willy Gon\u00c3\u00a7alves - Educa\u00c3\u00a7\u00c3\u00a3o - Ingl\u00c3\u00aas Avan\u00c3\u00a7ado");

        assertThat(normalized).isEqualTo("Willy Gon\u00e7alves - Educa\u00e7\u00e3o - Ingl\u00eas Avan\u00e7ado");
    }

    @Test
    void shouldFixWindows1252PunctuationMojibake() {
        String normalized = service.normalize("Redes sociais \u00e2\u20ac\u201c github.com \u00e2\u20ac\u00a2 item");

        assertThat(normalized).isEqualTo("Redes sociais \u2013 github.com \u2022 item");
    }

    @Test
    void shouldFixDoubleEncodedMojibake() {
        String normalized = service.normalize("Willy Gon\u00c3\u0192\u00c2\u00a7alves");

        assertThat(normalized).isEqualTo("Willy Gon\u00e7alves");
    }
}
