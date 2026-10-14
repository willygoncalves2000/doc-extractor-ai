package com.willy.tcc.doc_extractor_ai.service;

import org.springframework.stereotype.Service;

import java.nio.charset.Charset;
import java.nio.charset.StandardCharsets;

/**
 * Corrige problemas comuns de encoding no texto extraído dos PDFs.
 *
 * Durante os testes, alguns textos em português vinham como mojibake
 * (ex.: "Goncalves" codificado incorretamente). Centralizar essa regra evita enviar texto corrompido
 * para a LLM e melhora a legibilidade dos endpoints de debug.
 */
@Service
public class TextNormalizationService {

    private static final Charset WINDOWS_1252 = Charset.forName("windows-1252");

    public String normalize(String value) {
        if (value == null || value.isBlank()) {
            return value;
        }

        String normalized = value;

        // Duas passagens cobrem tanto textos quebrados uma vez quanto alguns casos duplamente codificados.
        for (int i = 0; i < 2 && looksMojibaked(normalized); i++) {
            String fixed = new String(normalized.getBytes(WINDOWS_1252), StandardCharsets.UTF_8);

            if (fixed.equals(normalized)) {
                break;
            }

            normalized = fixed;
        }

        return normalized;
    }

    private boolean looksMojibaked(String value) {
        return value.contains("\u00c3")
                || value.contains("\u00c2")
                || value.contains("\u00e2\u20ac")
                || value.contains("\u00e2\u20ac\u201c")
                || value.contains("\u00e2\u20ac\u00a2")
                || value.contains("\u00ef\u00bf\u00bd")
                || value.contains("\ufffd");
    }
}
