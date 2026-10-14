package com.willy.tcc.doc_extractor_ai.service;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.willy.tcc.doc_extractor_ai.exception.BadRequestException;
import com.willy.tcc.doc_extractor_ai.ocr.OcrToken;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * Cria uma representacao compacta dos tokens OCR com coordenadas.
 *
 * Diferente do OcrLayoutTextBuilder, este builder nao tenta reconstruir linhas
 * ou interpretar o layout. Ele apenas ordena os tokens e remove nomes de campos
 * verbosos do JSON. A intencao e preservar a informacao crua de coordenadas,
 * mas com um input menor que o RAW_JSON.
 */
@Service
@RequiredArgsConstructor
public class OcrCompactTokenTextBuilder {

    private final ObjectMapper objectMapper;

    /**
     * Formato gerado:
     *
     * Formato: x|y|w|h|texto
     * Pagina 1
     * 120|340|35|10|CPF
     * 160|340|90|10|123.456.789-00
     */
    public String build(String tokensJson) {
        List<OcrToken> tokens = parseTokens(tokensJson).stream()
                .filter(token -> StringUtils.hasText(token.text()))
                .toList();

        if (tokens.isEmpty()) {
            return "Nenhum token com coordenadas foi detectado.";
        }

        Map<Integer, List<OcrToken>> tokensByPage = tokens.stream()
                .collect(Collectors.groupingBy(OcrToken::page));

        StringBuilder output = new StringBuilder();
        output.append("Tokens OCR compactos com coordenadas.\n");
        output.append("Formato de cada linha: x|y|largura|altura|texto\n");
        output.append("Use x/y para avaliar proximidade visual. Nao una tokens distantes sem evidencia.\n\n");

        tokensByPage.keySet().stream().sorted().forEach(page -> {
            output.append("Pagina ").append(page).append('\n');

            tokensByPage.get(page).stream()
                    .sorted(Comparator
                            .comparingDouble(OcrToken::y)
                            .thenComparingDouble(OcrToken::x))
                    .forEach(token -> output
                            .append(round(token.x())).append('|')
                            .append(round(token.y())).append('|')
                            .append(round(token.width())).append('|')
                            .append(round(token.height())).append('|')
                            .append(sanitize(token.text()))
                            .append('\n'));

            output.append('\n');
        });

        return output.toString().trim();
    }

    private List<OcrToken> parseTokens(String tokensJson) {
        try {
            return objectMapper.readValue(tokensJson, new TypeReference<>() {
            });
        } catch (JsonProcessingException exception) {
            throw new BadRequestException("Nao foi possivel interpretar tokens OCR com coordenadas");
        }
    }

    private int round(double value) {
        return (int) Math.round(value);
    }

    /**
     * Evita quebrar o formato delimitado por pipe caso o OCR detecte o proprio
     * caractere separador.
     */
    private String sanitize(String text) {
        return text.replace('|', '/').replaceAll("\\s+", " ").trim();
    }
}
