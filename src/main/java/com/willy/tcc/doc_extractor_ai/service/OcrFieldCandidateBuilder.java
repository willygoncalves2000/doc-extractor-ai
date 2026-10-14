package com.willy.tcc.doc_extractor_ai.service;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.willy.tcc.doc_extractor_ai.exception.BadRequestException;
import com.willy.tcc.doc_extractor_ai.ocr.OcrToken;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.text.Normalizer;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

/**
 * Gera uma secao compacta de candidatos por campo a partir dos tokens OCR.
 *
 * O layout completo ainda e enviado para a LLM, mas esta classe cria uma
 * "pista" mais objetiva: quais trechos parecem estar perto de rotulos como CPF,
 * NOME, REGISTRO GERAL e DATA DE NASCIMENTO. Isso reduz a chance de a LLM usar
 * um numero correto no formato, mas associado ao rotulo errado.
 */
@Service
@RequiredArgsConstructor
public class OcrFieldCandidateBuilder {

    private static final int MAX_CANDIDATES_PER_FIELD = 4;
    private static final int MAX_CONTEXT_CHARS = 220;
    private static final double DEFAULT_LABEL_VERTICAL_PADDING = 55.0;

    private static final Pattern CPF_PATTERN = Pattern.compile("\\b\\d[\\d.\\-]{9,15}\\b");
    private static final Pattern CPF_CNPJ_PATTERN = Pattern.compile("\\b\\d[\\d.\\-/]{9,20}\\b");
    private static final Pattern DATE_PATTERN = Pattern.compile("\\b\\d{1,2}/\\d{1,2}/\\d{2,4}\\b");
    private static final Pattern RG_WITH_UF_PATTERN = Pattern.compile("\\b[A-Z]{2}\\s*-?\\s*\\d[\\d.]{3,}\\b");

    private final ObjectMapper objectMapper;

    /**
     * Retorna texto legivel com os candidatos detectados.
     *
     * Quando nao houver tokens uteis, retornamos string vazia para nao poluir o
     * prompt com uma secao sem informacao.
     */
    public String build(String tokensJson) {
        List<OcrToken> tokens = parseTokens(tokensJson).stream()
                .filter(token -> StringUtils.hasText(token.text()))
                .toList();

        if (tokens.isEmpty()) {
            return "";
        }

        List<FieldCandidate> candidates = new ArrayList<>();
        addLabelCandidates(tokens, candidates);
        addPatternCandidates(tokens, candidates);

        Map<String, List<FieldCandidate>> candidatesByField = candidates.stream()
                .collect(Collectors.groupingBy(
                        FieldCandidate::field,
                        LinkedHashMap::new,
                        Collectors.collectingAndThen(Collectors.toList(), this::deduplicateAndLimit)
                ));

        if (candidatesByField.isEmpty()) {
            return "";
        }

        StringBuilder output = new StringBuilder();
        output.append("Candidatos por campo gerados a partir do OCR e das coordenadas.\n");
        output.append("Use estes candidatos como guia principal e o layout complementar apenas para conferencia.\n");

        appendField(output, candidatesByField, "nome");
        appendField(output, candidatesByField, "cpf");
        appendField(output, candidatesByField, "rg");
        appendField(output, candidatesByField, "dataNascimento");
        appendField(output, candidatesByField, "cpfCnpj");
        appendField(output, candidatesByField, "renavam");
        appendField(output, candidatesByField, "placa");
        appendField(output, candidatesByField, "chassi");
        appendField(output, candidatesByField, "especieTipo");
        appendField(output, candidatesByField, "marcaModelo");
        appendField(output, candidatesByField, "dataEmissao");
        appendField(output, candidatesByField, "endereco");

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

    private void addLabelCandidates(List<OcrToken> tokens, List<FieldCandidate> candidates) {
        for (OcrToken token : tokens) {
            String normalized = normalize(token.text());

            if ("NOME".equals(normalized) || normalized.startsWith("NOME ")
                    || normalized.contains("PROPRIETARIO") || normalized.contains("RAZAO SOCIAL")
                    || "TITULAR".equals(normalized)) {
                candidates.add(candidateNearLabel(
                        "nome",
                        token,
                        tokens,
                        "vizinhanca curta do rotulo NOME",
                        null,
                        100,
                        new ContextWindow(100.0, 220.0, 28.0)
                ));
            }

            if ("CPF".equals(normalized)) {
                String context = contextNear(token, tokens, new ContextWindow(35.0, 220.0, 34.0));
                candidates.add(new FieldCandidate(
                        "cpf",
                        firstMatch(CPF_PATTERN, context),
                        context,
                        "numero proximo do rotulo CPF",
                        110
                ));
            }

            if (normalized.contains("CPF") || normalized.contains("CNPJ")) {
                String context = contextNear(token, tokens, new ContextWindow(35.0, 220.0, 34.0));
                candidates.add(new FieldCandidate(
                        "cpfCnpj",
                        firstMatch(CPF_CNPJ_PATTERN, context),
                        context,
                        "valor proximo do rotulo CPF/CNPJ",
                        110
                ));
            }

            addVehicleFieldCandidate(normalized, token, tokens, candidates);

            if (normalized.contains("EMISSAO")) {
                addDateCandidate("dataEmissao", token, tokens, candidates,
                        "data proxima do rotulo DATA DE EMISSAO", 100);
            }

            if (isAddressLabel(normalized)) {
                candidates.add(candidateNearLabel(
                        "endereco", token, tokens, "texto proximo do rotulo de endereco", null, 95,
                        new ContextWindow(35.0, 300.0, 55.0)
                ));
            }

            if ("RG".equals(normalized) || normalized.contains("IDENTIDADE")) {
                candidates.add(candidateNearLabel(
                        "rg",
                        token,
                        tokens,
                        "vizinhanca de rotulo de identidade/RG",
                        null,
                        95,
                        new ContextWindow(90.0, 260.0, 35.0)
                ));
            }

            if (normalized.contains("NASCIMENTO")) {
                addDateCandidate("dataNascimento", token, tokens, candidates,
                        "data proxima do rotulo DATA DE NASCIMENTO", 100);
            }
        }

        addRegistroGeralCandidates(tokens, candidates);
    }

    private void addVehicleFieldCandidate(
            String label,
            OcrToken token,
            List<OcrToken> tokens,
            List<FieldCandidate> candidates
    ) {
        String field = switch (label) {
            case "RENAVAM" -> "renavam";
            case "PLACA" -> "placa";
            case "CHASSI", "CHASSIS" -> "chassi";
            case "ESPECIE", "TIPO", "ESPECIE/TIPO", "ESPECIE TIPO" -> "especieTipo";
            case "MARCA", "MODELO", "MARCA/MODELO", "MARCA MODELO" -> "marcaModelo";
            default -> null;
        };

        if (field != null) {
            candidates.add(candidateNearLabel(
                    field, token, tokens, "conteudo proximo do rotulo " + label,
                    null, 100, new ContextWindow(40.0, 240.0, 38.0)
            ));
        }
    }

    private void addDateCandidate(
            String field,
            OcrToken label,
            List<OcrToken> tokens,
            List<FieldCandidate> candidates,
            String reason,
            int priority
    ) {
        String context = contextNear(label, tokens, new ContextWindow(180.0, 160.0, 38.0));
        candidates.add(new FieldCandidate(field, firstMatch(DATE_PATTERN, context), context, reason, priority));
    }

    private boolean isAddressLabel(String label) {
        return "ENDERECO".equals(label) || "LOGRADOURO".equals(label)
                || "RUA".equals(label) || "AVENIDA".equals(label);
    }

    private void addRegistroGeralCandidates(List<OcrToken> tokens, List<FieldCandidate> candidates) {
        for (OcrToken token : tokens) {
            if (!"REGISTRO".equals(normalize(token.text()))) {
                continue;
            }

            boolean hasGeralNearby = tokens.stream()
                    .filter(other -> other.page() == token.page())
                    .anyMatch(other -> "GERAL".equals(normalize(other.text()))
                            && Math.abs(centerY(other) - centerY(token)) <= DEFAULT_LABEL_VERTICAL_PADDING
                            && Math.abs(other.x() - token.x()) <= 180.0);

            if (!hasGeralNearby) {
                continue;
            }

            String context = contextNear(token, tokens, new ContextWindow(35.0, 280.0, 30.0));
            candidates.add(new FieldCandidate(
                    "rg",
                    firstMatch(RG_WITH_UF_PATTERN, normalizeForRegex(context)),
                    context,
                    "valor proximo do rotulo REGISTRO GERAL",
                    115
            ));
        }
    }

    private void addPatternCandidates(List<OcrToken> tokens, List<FieldCandidate> candidates) {
        for (OcrToken token : tokens) {
            String text = token.text();

            if (CPF_PATTERN.matcher(text).find() && onlyDigits(text).length() == 11) {
                candidates.add(new FieldCandidate(
                        "cpf",
                        text,
                        contextNear(token, tokens, new ContextWindow(70.0, 90.0, 34.0)),
                        "numero com 11 digitos encontrado no OCR; validar pelo rotulo mais proximo",
                        60
                ));
            }

            if (CPF_CNPJ_PATTERN.matcher(text).find()
                    && (onlyDigits(text).length() == 11 || onlyDigits(text).length() == 14)) {
                candidates.add(new FieldCandidate(
                        "cpfCnpj",
                        text,
                        contextNear(token, tokens, new ContextWindow(70.0, 90.0, 34.0)),
                        "identificador com 11 ou 14 digitos; confirmar rotulo CPF/CNPJ",
                        60
                ));
            }

            if (DATE_PATTERN.matcher(text).find()) {
                candidates.add(new FieldCandidate(
                        "dataNascimento",
                        text,
                        contextNear(token, tokens, new ContextWindow(90.0, 180.0, 35.0)),
                        "data encontrada no OCR; validar se esta perto de DATA DE NASCIMENTO",
                        60
                ));
            }
        }
    }

    private FieldCandidate candidateNearLabel(
            String field,
            OcrToken labelToken,
            List<OcrToken> tokens,
            String reason,
            String value,
            int priority,
            ContextWindow window
    ) {
        return new FieldCandidate(field, value, contextNear(labelToken, tokens, window), reason, priority);
    }

    private String contextNear(OcrToken anchor, List<OcrToken> tokens, ContextWindow window) {
        List<OcrToken> nearbyTokens = tokens.stream()
                .filter(token -> token.page() == anchor.page())
                .filter(token -> token.x() >= anchor.x() - window.leftPadding())
                .filter(token -> token.x() <= anchor.x() + anchor.width() + window.rightPadding())
                .filter(token -> Math.abs(centerY(token) - centerY(anchor)) <= window.verticalPadding())
                .sorted(Comparator
                        .comparingDouble(OcrToken::x)
                        .thenComparingDouble(this::centerY))
                .toList();

        String context = nearbyTokens.stream()
                .map(OcrToken::text)
                .filter(StringUtils::hasText)
                .collect(Collectors.joining(" "));

        return abbreviate(context);
    }

    private List<FieldCandidate> deduplicateAndLimit(List<FieldCandidate> candidates) {
        Map<String, FieldCandidate> uniqueCandidates = new LinkedHashMap<>();

        candidates.stream()
                .sorted(Comparator.comparingInt(FieldCandidate::priority).reversed())
                .forEach(candidate -> uniqueCandidates.putIfAbsent(candidate.identity(), candidate));

        return uniqueCandidates.values()
                .stream()
                .limit(MAX_CANDIDATES_PER_FIELD)
                .toList();
    }

    private void appendField(
            StringBuilder output,
            Map<String, List<FieldCandidate>> candidatesByField,
            String field
    ) {
        List<FieldCandidate> fieldCandidates = candidatesByField.getOrDefault(field, List.of());

        if (fieldCandidates.isEmpty()) {
            return;
        }

        output.append("\nCampo ").append(field).append(":\n");

        for (FieldCandidate candidate : fieldCandidates) {
            output.append("- ");

            if (StringUtils.hasText(candidate.value())) {
                output.append("valor aproximado: ").append(candidate.value()).append('\n');
                output.append("  ");
            }

            output.append("contexto: \"").append(candidate.context()).append("\"\n");
            output.append("  motivo: ").append(candidate.reason()).append('\n');
        }
    }

    private String firstMatch(Pattern pattern, String text) {
        Matcher matcher = pattern.matcher(text);

        if (matcher.find()) {
            return matcher.group();
        }

        return null;
    }

    private String normalize(String text) {
        String withoutAccents = Normalizer.normalize(text, Normalizer.Form.NFD)
                .replaceAll("\\p{M}", "");

        return withoutAccents
                .toUpperCase(Locale.ROOT)
                .replace('?', ' ')
                .trim();
    }

    private String normalizeForRegex(String text) {
        return normalize(text).replaceAll("\\s+", " ");
    }

    private String onlyDigits(String text) {
        return text.replaceAll("\\D", "");
    }

    private double centerY(OcrToken token) {
        return token.y() + (token.height() / 2.0);
    }

    private String abbreviate(String text) {
        if (text.length() <= MAX_CONTEXT_CHARS) {
            return text;
        }

        return text.substring(0, MAX_CONTEXT_CHARS - 3) + "...";
    }

    private record FieldCandidate(
            String field,
            String value,
            String context,
            String reason,
            int priority
    ) {

        private String identity() {
            return "%s|%s|%s".formatted(field, value, context);
        }
    }

    private record ContextWindow(
            double leftPadding,
            double rightPadding,
            double verticalPadding
    ) {
    }
}
