package com.willy.tcc.doc_extractor_ai.service;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import com.willy.tcc.doc_extractor_ai.exception.InvalidLlmResponseException;
import com.willy.tcc.doc_extractor_ai.profile.ExtractionFieldSpec;
import com.willy.tcc.doc_extractor_ai.profile.ExtractionProfile;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.util.List;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.time.format.ResolverStyle;

/**
 * Valida e normaliza a resposta textual retornada pela LLM.
 *
 * A resposta esperada agora e direcionada: documentType, data, evidence,
 * confidence e warnings.
 */
@Service
@RequiredArgsConstructor
public class LlmResponseValidator {

    private static final String CPF_FIELD = "cpf";
    private static final List<DateTimeFormatter> ACCEPTED_DATE_FORMATS = List.of(
            DateTimeFormatter.ofPattern("d/M/uuuu").withResolverStyle(ResolverStyle.STRICT),
            DateTimeFormatter.ofPattern("d-M-uuuu").withResolverStyle(ResolverStyle.STRICT),
            DateTimeFormatter.ISO_LOCAL_DATE
    );

    private static final List<String> ROOT_REQUIRED_FIELDS = List.of(
            "documentType",
            "documentTypeConfidence",
            "data",
            "evidence",
            "confidence",
            "warnings"
    );

    private final ObjectMapper objectMapper;

    /**
     * Extrai o objeto JSON, valida campos obrigatorios e devolve JSON compactado.
     */
    public String validateAndNormalize(String rawResponse, ExtractionProfile profile) {
        if (!StringUtils.hasText(rawResponse)) {
            throw new InvalidLlmResponseException("Resposta da LLM vazia");
        }

        JsonNode root = parseJson(rawResponse);

        if (!root.isObject()) {
            throw new InvalidLlmResponseException("Resposta da LLM deve ser um objeto JSON");
        }

        requireRootFields(root);
        requireText(root, "documentType", "root");
        requireNumber(root, "documentTypeConfidence", "root");
        requireObject(root, "data");
        requireObject(root, "evidence");
        requireObject(root, "confidence");
        requireArray(root, "warnings");
        validateExpectedFields(root, profile);
        normalizeProfileFields(root, profile);

        try {
            return objectMapper.writeValueAsString(root);
        } catch (JsonProcessingException exception) {
            throw new InvalidLlmResponseException("Nao foi possivel normalizar a resposta JSON", exception);
        }
    }

    /** Normaliza valores de acordo com o campo definido no perfil do documento. */
    private void normalizeProfileFields(JsonNode root, ExtractionProfile profile) {
        for (ExtractionFieldSpec field : profile.fields()) {
            if ("cpf".equals(field.key())) {
                normalizeCpf(root);
            } else if ("cpfCnpj".equals(field.key())) {
                normalizeCpfCnpj(root);
            }

            if ("date".equals(field.type())) {
                normalizeDate(root, field.key());
            }
        }
    }

    private JsonNode parseJson(String rawResponse) {
        String jsonCandidate = extractJsonObject(rawResponse.trim());

        try {
            return objectMapper.readTree(jsonCandidate);
        } catch (JsonProcessingException exception) {
            throw new InvalidLlmResponseException("Resposta da LLM nao e um JSON valido", exception);
        }
    }

    private String extractJsonObject(String rawResponse) {
        int start = rawResponse.indexOf('{');
        int end = rawResponse.lastIndexOf('}');

        if (start < 0 || end < 0 || end <= start) {
            throw new InvalidLlmResponseException("Resposta da LLM nao contem um objeto JSON");
        }

        return rawResponse.substring(start, end + 1);
    }

    private void requireRootFields(JsonNode root) {
        for (String field : ROOT_REQUIRED_FIELDS) {
            if (!root.has(field)) {
                throw new InvalidLlmResponseException("Campo obrigatorio ausente na raiz: " + field);
            }
        }
    }

    private void validateExpectedFields(JsonNode root, ExtractionProfile profile) {
        for (ExtractionFieldSpec field : profile.fields()) {
            requireField(root.get("data"), "data", field.key());
            requireField(root.get("evidence"), "evidence", field.key());
            requireField(root.get("confidence"), "confidence", field.key());
            requireNullableJsonValue(root.get("data").get(field.key()), "data." + field.key());
            if ("text".equals(field.type()) || "identifier".equals(field.type()) || "date".equals(field.type())) {
                requireNullableText(root.get("data").get(field.key()), "data." + field.key());
            }
            requireNullableText(root.get("evidence").get(field.key()), "evidence." + field.key());
            requireNumberOrNull(root.get("confidence").get(field.key()), "confidence." + field.key());
        }
    }

    private void requireField(JsonNode root, String context, String field) {
        if (!root.has(field)) {
            throw new InvalidLlmResponseException("Campo obrigatorio ausente em " + context + ": " + field);
        }
    }

    private void requireObject(JsonNode root, String field) {
        if (!root.get(field).isObject()) {
            throw new InvalidLlmResponseException("Campo deve ser objeto: " + field);
        }
    }

    private void requireArray(JsonNode root, String field) {
        if (!root.get(field).isArray()) {
            throw new InvalidLlmResponseException("Campo deve ser array: " + field);
        }
    }

    private void requireNumber(JsonNode root, String field, String context) {
        if (!root.get(field).isNumber()) {
            throw new InvalidLlmResponseException("Campo deve ser numerico em " + context + ": " + field);
        }
    }

    private void requireText(JsonNode root, String field, String context) {
        if (!root.get(field).isTextual() || !StringUtils.hasText(root.get(field).asText())) {
            throw new InvalidLlmResponseException("Campo deve ser texto nao vazio em " + context + ": " + field);
        }
    }

    private void requireNullableJsonValue(JsonNode node, String context) {
        if (node == null || node.isMissingNode()) {
            throw new InvalidLlmResponseException("Campo obrigatorio ausente em " + context);
        }
    }

    private void requireNullableText(JsonNode node, String context) {
        if (node.isNull() || node.isTextual()) {
            return;
        }

        throw new InvalidLlmResponseException("Campo deve ser texto ou null em " + context);
    }

    private void requireNumberOrNull(JsonNode node, String context) {
        if (node.isNull() || node.isNumber()) {
            return;
        }

        throw new InvalidLlmResponseException("Campo deve ser numerico ou null em " + context);
    }

    /**
     * Normaliza CPF sem apagar tentativas relevantes da LLM.
     *
     * Valores com tamanho diferente de 11 digitos continuam sendo anulados,
     * pois provavelmente nao representam CPF. Ja valores com 11 digitos sao
     * preservados mesmo quando falham nos digitos verificadores: isso permite
     * que o comparador com gabarito mostre exatamente o que a LLM/OCR extraiu.
     */
    private void normalizeCpf(JsonNode root) {
        JsonNode cpfNode = root.path("data").path(CPF_FIELD);

        if (cpfNode.isMissingNode() || cpfNode.isNull()) {
            return;
        }

        String rawCpf = cpfNode.asText();
        String digitsOnly = rawCpf.replaceAll("\\D", "");

        if (digitsOnly.length() != 11) {
            invalidateCpf(
                    root,
                    rawCpf,
                    "CPF invalidado pelo sistema: o valor extraido \"%s\" nao possui exatamente 11 digitos."
                            .formatted(rawCpf)
            );
            return;
        }

        if (isValidCpf(digitsOnly)) {
            ((ObjectNode) root.get("data")).put(CPF_FIELD, digitsOnly);
            return;
        }

        ((ObjectNode) root.get("data")).put(CPF_FIELD, digitsOnly);
        addWarning(
                root,
                "CPF extraido possui 11 digitos, mas nao passou na validacao oficial de CPF: \"%s\" (%s)."
                        .formatted(rawCpf, digitsOnly)
        );
    }

    /** Mantem CPF/CNPJ como texto e remove somente a formatacao visual. */
    private void normalizeCpfCnpj(JsonNode root) {
        JsonNode node = root.path("data").path("cpfCnpj");
        if (!node.isTextual()) {
            return;
        }

        String rawValue = node.asText();
        String digitsOnly = rawValue.replaceAll("\\D", "");
        if (digitsOnly.length() != 11 && digitsOnly.length() != 14) {
            invalidateField(root, "cpfCnpj", rawValue,
                    "CPF/CNPJ invalidado pelo sistema: o valor extraido deve possuir 11 ou 14 digitos.");
            return;
        }

        ((ObjectNode) root.get("data")).put("cpfCnpj", digitsOnly);
    }

    private void invalidateField(JsonNode root, String field, String rawValue, String warningTemplate) {
        ((ObjectNode) root.get("data")).putNull(field);
        ((ObjectNode) root.get("evidence")).putNull(field);
        ((ObjectNode) root.get("confidence")).put(field, 0.0);
        addWarning(root, warningTemplate + " Valor recebido: \"" + rawValue + "\".");
    }

    private void invalidateCpf(JsonNode root, String rawCpf, String warning) {
        ((ObjectNode) root.get("data")).putNull(CPF_FIELD);
        ((ObjectNode) root.get("evidence")).putNull(CPF_FIELD);
        ((ObjectNode) root.get("confidence")).put(CPF_FIELD, 0.0);
        addWarning(root, warning);
    }

    /**
     * Valida CPF usando os dois digitos verificadores oficiais.
     */
    private boolean isValidCpf(String cpf) {
        if (cpf.chars().distinct().count() == 1) {
            return false;
        }

        int firstCheckDigit = calculateCpfCheckDigit(cpf, 9);
        int secondCheckDigit = calculateCpfCheckDigit(cpf, 10);

        return firstCheckDigit == Character.getNumericValue(cpf.charAt(9))
                && secondCheckDigit == Character.getNumericValue(cpf.charAt(10));
    }

    private int calculateCpfCheckDigit(String cpf, int length) {
        int sum = 0;

        for (int index = 0; index < length; index++) {
            int digit = Character.getNumericValue(cpf.charAt(index));
            int weight = length + 1 - index;
            sum += digit * weight;
        }

        int remainder = sum % 11;
        return remainder < 2 ? 0 : 11 - remainder;
    }

    /** Normaliza qualquer campo de data definido no perfil, mantendo evidence literal. */
    private void normalizeDate(JsonNode root, String field) {
        JsonNode dateNode = root.path("data").path(field);
        if (!dateNode.isTextual()) {
            return;
        }

        String rawDate = dateNode.asText().trim();
        for (DateTimeFormatter formatter : ACCEPTED_DATE_FORMATS) {
            try {
                LocalDate parsed = LocalDate.parse(rawDate, formatter);
                ((ObjectNode) root.get("data")).put(field, parsed.format(DateTimeFormatter.ofPattern("dd-MM-uuuu")));
                return;
            } catch (DateTimeParseException ignored) {
                // Tenta outro formato conhecido sem alterar a evidencia literal.
            }
        }
    }

    private void addWarning(JsonNode root, String warning) {
        ArrayNode warnings = (ArrayNode) root.get("warnings");
        warnings.add(warning);
    }
}
