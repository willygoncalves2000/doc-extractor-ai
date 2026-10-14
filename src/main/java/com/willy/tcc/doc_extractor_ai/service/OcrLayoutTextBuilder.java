package com.willy.tcc.doc_extractor_ai.service;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.willy.tcc.doc_extractor_ai.exception.BadRequestException;
import com.willy.tcc.doc_extractor_ai.ocr.OcrToken;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * Converte tokens OCR com coordenadas em um texto de layout mais legivel.
 *
 * O formato anterior enviava uma lista JSON extensa para a LLM. Esse servico
 * preserva a informacao espacial, mas agrupa palavras proximas em linhas,
 * reduzindo ruido e evitando que modelos locais copiem objetos JSON da entrada.
 */
@Service
@RequiredArgsConstructor
public class OcrLayoutTextBuilder {

    private static final double DEFAULT_LINE_THRESHOLD = 12.0;
    private static final double MIN_HORIZONTAL_GAP_THRESHOLD = 45.0;
    private static final double MAX_SEGMENT_WIDTH = 360.0;
    private static final int MAX_TOKENS_PER_SEGMENT = 14;

    private final ObjectMapper objectMapper;

    /**
     * Recebe o JSON bruto de OcrToken e devolve paginas/linhas ordenadas.
     */
    public String build(String tokensJson) {
        List<OcrToken> tokens = parseTokens(tokensJson);

        if (tokens.isEmpty()) {
            return "Nenhum token com coordenadas foi detectado.";
        }

        Map<Integer, List<OcrToken>> tokensByPage = tokens.stream()
                .filter(token -> StringUtils.hasText(token.text()))
                .collect(Collectors.groupingBy(OcrToken::page));

        StringBuilder layoutText = new StringBuilder();

        tokensByPage.keySet().stream().sorted().forEach(page -> {
            layoutText.append("Pagina ").append(page).append('\n');
            appendPageLines(layoutText, tokensByPage.get(page));
            layoutText.append('\n');
        });

        return layoutText.toString().trim();
    }

    private List<OcrToken> parseTokens(String tokensJson) {
        try {
            return objectMapper.readValue(tokensJson, new TypeReference<>() {
            });
        } catch (JsonProcessingException exception) {
            throw new BadRequestException("Nao foi possivel interpretar tokens OCR com coordenadas");
        }
    }

    private void appendPageLines(StringBuilder layoutText, List<OcrToken> pageTokens) {
        List<LayoutLine> lines = groupTokensIntoLines(pageTokens);

        for (LayoutLine line : lines) {
            for (LayoutSegment segment : splitLineIntoSegments(line)) {
                layoutText
                        .append(formatLineMetadata(segment))
                        .append(' ')
                        .append(joinTokenTexts(segment.tokens()))
                        .append('\n');
            }
        }
    }

    /**
     * Agrupa tokens em linhas visuais.
     *
     * A versao inicial usava apenas proximidade do centro Y. Isso falhava em
     * documentos com fontes de tamanhos diferentes, pois rotulo e valor podiam
     * aparecer com centros verticais afastados mesmo estando na mesma linha
     * semantica. Agora usamos tambem a caixa vertical e a altura dos tokens.
     */
    private List<LayoutLine> groupTokensIntoLines(List<OcrToken> tokens) {
        List<LayoutLine> lines = new ArrayList<>();
        List<OcrToken> sortedTokens = tokens.stream()
                .sorted(Comparator
                        .comparingDouble(this::centerY)
                        .thenComparingDouble(OcrToken::x))
                .toList();

        for (OcrToken token : sortedTokens) {
            LayoutLine matchingLine = findMatchingLine(lines, token);

            if (matchingLine == null) {
                lines.add(new LayoutLine(new ArrayList<>(List.of(token))));
            } else {
                matchingLine.tokens().add(token);
            }
        }

        return lines.stream()
                .sorted(Comparator.comparingDouble(LayoutLine::centerY))
                .toList();
    }

    private LayoutLine findMatchingLine(List<LayoutLine> lines, OcrToken token) {
        return lines.stream()
                .filter(line -> belongsToLine(line, token))
                .findFirst()
                .orElse(null);
    }

    /**
     * Decide se um token pertence a uma linha usando uma faixa vertical
     * representativa, baseada no centro e altura media da linha.
     *
     * Nao usamos o topo/rodape real da linha porque isso cria um efeito
     * corrente: a linha cresce ao receber tokens altos e passa a engolir quase
     * toda a pagina.
     */
    private boolean belongsToLine(LayoutLine line, OcrToken token) {
        double dynamicThreshold = Math.max(
                DEFAULT_LINE_THRESHOLD,
                Math.max(line.averageHeight(), token.height()) * 0.75
        );

        return representativeVerticalGap(line, token) <= dynamicThreshold
                || Math.abs(line.centerY() - centerY(token)) <= dynamicThreshold;
    }

    /**
     * Divide uma linha em segmentos quando ha uma lacuna horizontal grande.
     *
     * Isso evita que documentos densos juntem campos, assinaturas, texto legal e
     * codigos administrativos em uma unica linha semantica.
     */
    private List<LayoutSegment> splitLineIntoSegments(LayoutLine line) {
        List<OcrToken> orderedTokens = line.tokens().stream()
                .sorted(Comparator.comparingDouble(OcrToken::x))
                .toList();

        if (orderedTokens.isEmpty()) {
            return List.of();
        }

        double gapThreshold = horizontalGapThreshold(orderedTokens);
        List<LayoutSegment> segments = new ArrayList<>();
        List<OcrToken> currentSegment = new ArrayList<>();

        for (OcrToken token : orderedTokens) {
            if (!currentSegment.isEmpty()) {
                OcrToken previousToken = currentSegment.getLast();
                double gap = token.x() - (previousToken.x() + previousToken.width());

                if (gap > gapThreshold || exceedsSegmentLimits(currentSegment, token)) {
                    segments.add(new LayoutSegment(currentSegment));
                    currentSegment = new ArrayList<>();
                }
            }

            currentSegment.add(token);
        }

        if (!currentSegment.isEmpty()) {
            segments.add(new LayoutSegment(currentSegment));
        }

        return segments;
    }

    private double horizontalGapThreshold(List<OcrToken> orderedTokens) {
        double averageHeight = orderedTokens.stream()
                .mapToDouble(OcrToken::height)
                .average()
                .orElse(DEFAULT_LINE_THRESHOLD);

        return Math.max(MIN_HORIZONTAL_GAP_THRESHOLD, averageHeight * 4.0);
    }

    private boolean exceedsSegmentLimits(List<OcrToken> currentSegment, OcrToken nextToken) {
        if (currentSegment.size() >= MAX_TOKENS_PER_SEGMENT) {
            return true;
        }

        double minX = currentSegment.stream()
                .mapToDouble(OcrToken::x)
                .min()
                .orElse(nextToken.x());
        double nextMaxX = nextToken.x() + nextToken.width();

        return nextMaxX - minX > MAX_SEGMENT_WIDTH;
    }

    private String formatLineMetadata(LayoutSegment segment) {
        double minX = segment.tokens().stream().mapToDouble(OcrToken::x).min().orElse(0);
        double maxX = segment.tokens().stream().mapToDouble(token -> token.x() + token.width()).max().orElse(0);

        return "[y=%s, x=%s..%s]".formatted(
                format(segment.centerY()),
                format(minX),
                format(maxX)
        );
    }

    private String joinTokenTexts(List<OcrToken> orderedTokens) {
        return orderedTokens.stream()
                .map(OcrToken::text)
                .filter(StringUtils::hasText)
                .collect(Collectors.joining(" | "));
    }

    private double centerY(OcrToken token) {
        return token.y() + (token.height() / 2.0);
    }

    private double representativeVerticalGap(LayoutLine line, OcrToken token) {
        double lineTop = line.representativeTop();
        double lineBottom = line.representativeBottom();

        if (bottom(token) < lineTop) {
            return lineTop - bottom(token);
        }

        if (token.y() > lineBottom) {
            return token.y() - lineBottom;
        }

        return 0.0;
    }

    private double bottom(OcrToken token) {
        return token.y() + token.height();
    }

    private String format(double value) {
        return String.format(Locale.US, "%.1f", value);
    }

    private static class LayoutLine {

        private final List<OcrToken> tokens;

        private LayoutLine(List<OcrToken> tokens) {
            this.tokens = tokens;
        }

        private double centerY() {
            return tokens.stream()
                    .mapToDouble(token -> token.y() + (token.height() / 2.0))
                    .average()
                    .orElse(0.0);
        }

        private List<OcrToken> tokens() {
            return tokens;
        }

        private double representativeTop() {
            return centerY() - (averageHeight() / 2.0);
        }

        private double representativeBottom() {
            return centerY() + (averageHeight() / 2.0);
        }

        private double averageHeight() {
            return tokens.stream()
                    .mapToDouble(OcrToken::height)
                    .average()
                    .orElse(DEFAULT_LINE_THRESHOLD);
        }
    }

    private record LayoutSegment(List<OcrToken> tokens) {

        private double centerY() {
            return tokens.stream()
                    .mapToDouble(token -> token.y() + (token.height() / 2.0))
                    .average()
                    .orElse(0.0);
        }
    }
}
