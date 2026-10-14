package com.willy.tcc.doc_extractor_ai.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.willy.tcc.doc_extractor_ai.dto.ExtractionEvaluationGroupResponse;
import com.willy.tcc.doc_extractor_ai.dto.ExtractionEvaluationResponse;
import com.willy.tcc.doc_extractor_ai.dto.ExtractionEvaluationResultResponse;
import com.willy.tcc.doc_extractor_ai.dto.FieldComparisonResponse;
import com.willy.tcc.doc_extractor_ai.entity.DocumentGroundTruth;
import com.willy.tcc.doc_extractor_ai.entity.ExtractionResult;
import com.willy.tcc.doc_extractor_ai.enums.DocumentType;
import com.willy.tcc.doc_extractor_ai.enums.ExtractionApproach;
import com.willy.tcc.doc_extractor_ai.enums.ExtractionResultStatus;
import com.willy.tcc.doc_extractor_ai.enums.FieldComparisonStatus;
import com.willy.tcc.doc_extractor_ai.enums.LlmModel;
import com.willy.tcc.doc_extractor_ai.exception.ResourceNotFoundException;
import com.willy.tcc.doc_extractor_ai.profile.ExtractionFieldSpec;
import com.willy.tcc.doc_extractor_ai.profile.ExtractionProfile;
import com.willy.tcc.doc_extractor_ai.profile.ExtractionProfileService;
import com.willy.tcc.doc_extractor_ai.repository.DocumentGroundTruthRepository;
import com.willy.tcc.doc_extractor_ai.repository.ExtractionResultRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.text.Normalizer;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.time.format.ResolverStyle;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import java.util.regex.Pattern;

/** Compara os resultados persistidos com os gabaritos manuais, sem chamar LLMs. */
@Service
@RequiredArgsConstructor
public class ExtractionEvaluationService {

    private static final List<DateTimeFormatter> ACCEPTED_DATE_FORMATS = List.of(
            dateFormatter("d-M-uuuu"),
            dateFormatter("d/M/uuuu"),
            dateFormatter("uuuu-MM-dd")
    );
    private static final Pattern NON_DIGIT = Pattern.compile("\\D");
    private static final Pattern NON_LETTER_OR_DIGIT = Pattern.compile("[^\\p{L}\\p{N}]");
    private static final Pattern EXTRA_WHITESPACE = Pattern.compile("\\s+");
    private static final Pattern DIACRITIC = Pattern.compile("\\p{M}+");

    private final DocumentGroundTruthRepository groundTruthRepository;
    private final ExtractionResultRepository extractionResultRepository;
    private final ExtractionProfileService profileService;
    private final DocumentService documentService;
    private final ObjectMapper objectMapper;

    /** Avalia todos os resultados do tipo ou aplica os filtros informados. */
    public ExtractionEvaluationResponse evaluate(
            DocumentType documentType,
            UUID documentId,
            UUID executionId
    ) {
        ExtractionProfile profile = profileService.resolve(documentType);
        if (documentId != null) {
            documentService.findById(documentId);
        }

        Map<UUID, DocumentGroundTruth> references = loadReferences(documentType, documentId);
        if (references.isEmpty()) {
            throw new ResourceNotFoundException("Nenhum gabarito encontrado para o tipo " + documentType);
        }

        List<ExtractionResult> results = extractionResultRepository
                .findByDocumentIdIn(List.copyOf(references.keySet()))
                .stream()
                .filter(result -> executionId == null || hasExecutionId(result, executionId))
                .sorted(Comparator.comparing(ExtractionResult::getCreatedAt,
                        Comparator.nullsLast(Comparator.naturalOrder())))
                .toList();

        List<ExtractionEvaluationResultResponse> evaluations = results.stream()
                .map(result -> evaluateResult(result, references.get(result.getDocument().getId()), profile))
                .toList();

        return new ExtractionEvaluationResponse(
                documentType,
                documentId,
                executionId,
                evaluations.size(),
                (int) evaluations.stream()
                        .filter(result -> result.extractionStatus() != ExtractionResultStatus.SUCCESS)
                        .count(),
                buildGroups(evaluations),
                evaluations
        );
    }

    private Map<UUID, DocumentGroundTruth> loadReferences(DocumentType type, UUID documentId) {
        Map<UUID, DocumentGroundTruth> references = new HashMap<>();
        groundTruthRepository.findByDocumentType(type).stream()
                .filter(reference -> documentId == null || reference.getDocument().getId().equals(documentId))
                .forEach(reference -> references.putIfAbsent(reference.getDocument().getId(), reference));
        return references;
    }

    private boolean hasExecutionId(ExtractionResult result, UUID executionId) {
        return result.getExecution() != null && executionId.equals(result.getExecution().getId());
    }

    private ExtractionEvaluationResultResponse evaluateResult(
            ExtractionResult result,
            DocumentGroundTruth reference,
            ExtractionProfile profile
    ) {
        JsonNode expected = parseJson(reference.getGroundTruthJson());
        JsonNode extracted = parseJson(result.getResultJson()).path("data");
        Map<String, FieldComparisonResponse> fields = new LinkedHashMap<>();
        int matchedCount = 0;
        int evaluatedCount = 0;

        for (ExtractionFieldSpec field : profile.fields()) {
            FieldComparisonResponse comparison = compareField(
                    field, expected.path(field.key()), extracted.path(field.key()), result.getStatus()
            );
            fields.put(field.key(), comparison);

            if (comparison.status() != FieldComparisonStatus.NOT_EVALUATED) {
                evaluatedCount++;
            }
            if (comparison.status() == FieldComparisonStatus.MATCH) {
                matchedCount++;
            }
        }

        Boolean exactMatch = evaluatedCount == 0 ? null : matchedCount == evaluatedCount;
        return new ExtractionEvaluationResultResponse(
                result.getId(),
                result.getDocument().getId(),
                result.getExecution() == null ? null : result.getExecution().getId(),
                result.getModel(),
                result.getApproach(),
                result.getStatus(),
                matchedCount,
                evaluatedCount,
                exactMatch,
                fields
        );
    }

    private FieldComparisonResponse compareField(
            ExtractionFieldSpec field,
            JsonNode expectedNode,
            JsonNode extractedNode,
            ExtractionResultStatus extractionStatus
    ) {
        String expected = valueOrNull(expectedNode);
        String extracted = valueOrNull(extractedNode);

        if (!StringUtils.hasText(expected)) {
            return new FieldComparisonResponse(expected, extracted, FieldComparisonStatus.NOT_EVALUATED);
        }
        if (extractionStatus != ExtractionResultStatus.SUCCESS) {
            return new FieldComparisonResponse(expected, extracted, FieldComparisonStatus.EXTRACTION_FAILED);
        }
        if (!StringUtils.hasText(extracted)) {
            return new FieldComparisonResponse(expected, null, FieldComparisonStatus.MISSING);
        }

        String normalizedExpected = normalize(field, expected);
        String normalizedExtracted = normalize(field, extracted);
        if (normalizedExpected == null || normalizedExtracted == null) {
            return new FieldComparisonResponse(expected, extracted, FieldComparisonStatus.INVALID);
        }

        FieldComparisonStatus status = normalizedExpected.equals(normalizedExtracted)
                ? FieldComparisonStatus.MATCH
                : FieldComparisonStatus.MISMATCH;
        return new FieldComparisonResponse(expected, extracted, status);
    }

    /** Aplica apenas normalizacoes de apresentacao definidas para cada campo. */
    private String normalize(ExtractionFieldSpec field, String value) {
        return switch (field.key()) {
            case "nome" -> normalizeName(value);
            case "cpf", "cpfCnpj", "renavam" -> normalizeCpf(value);
            case "rg", "placa", "chassi" -> normalizeRg(value);
            case "endereco" -> normalizeAddress(value);
            default -> "date".equals(field.type()) ? normalizeDate(value) : normalizeText(value);
        };
    }

    private String normalizeName(String value) {
        String withoutAccents = Normalizer.normalize(value, Normalizer.Form.NFD);
        return normalizeText(DIACRITIC.matcher(withoutAccents).replaceAll(""));
    }

    private String normalizeCpf(String value) {
        String digits = NON_DIGIT.matcher(value).replaceAll("");
        return digits.isEmpty() ? null : digits;
    }

    private String normalizeRg(String value) {
        String lettersAndDigits = NON_LETTER_OR_DIGIT.matcher(value).replaceAll("");
        return lettersAndDigits.isEmpty() ? null : lettersAndDigits.toUpperCase(Locale.ROOT);
    }

    private String normalizeDate(String value) {
        for (DateTimeFormatter formatter : ACCEPTED_DATE_FORMATS) {
            try {
                return LocalDate.parse(value.trim(), formatter).toString();
            } catch (DateTimeParseException ignored) {
                // Tenta o proximo formato permitido.
            }
        }
        return null;
    }

    private String normalizeText(String value) {
        return EXTRA_WHITESPACE.matcher(value.trim()).replaceAll(" ").toLowerCase(Locale.ROOT);
    }

    /** Enderecos ignoram acentos, caixa, pontuacao e espacos repetidos na comparacao. */
    private String normalizeAddress(String value) {
        String withoutAccents = Normalizer.normalize(value, Normalizer.Form.NFD);
        String plainText = DIACRITIC.matcher(withoutAccents).replaceAll("");
        String words = NON_LETTER_OR_DIGIT.matcher(plainText).replaceAll(" ").toLowerCase(Locale.ROOT);
        return EXTRA_WHITESPACE.matcher(words.trim()).replaceAll(" ");
    }

    private JsonNode parseJson(String value) {
        if (!StringUtils.hasText(value)) {
            return objectMapper.createObjectNode();
        }
        try {
            return objectMapper.readTree(value);
        } catch (Exception ignored) {
            return objectMapper.createObjectNode();
        }
    }

    private String valueOrNull(JsonNode value) {
        if (value == null || value.isMissingNode() || value.isNull()) {
            return null;
        }
        return value.isTextual() ? value.asText() : value.toString();
    }

    private List<ExtractionEvaluationGroupResponse> buildGroups(
            List<ExtractionEvaluationResultResponse> evaluations
    ) {
        Map<GroupKey, List<ExtractionEvaluationResultResponse>> grouped = new HashMap<>();
        evaluations.forEach(evaluation -> grouped
                .computeIfAbsent(new GroupKey(evaluation.model(), evaluation.approach()), ignored -> new ArrayList<>())
                .add(evaluation));

        return grouped.entrySet().stream()
                .map(entry -> buildGroup(entry.getKey(), entry.getValue()))
                .sorted(Comparator.comparing((ExtractionEvaluationGroupResponse group) -> group.model().name())
                        .thenComparing(group -> group.approach().name()))
                .toList();
    }

    private ExtractionEvaluationGroupResponse buildGroup(
            GroupKey key,
            List<ExtractionEvaluationResultResponse> evaluations
    ) {
        int matchedFields = evaluations.stream()
                .mapToInt(ExtractionEvaluationResultResponse::matchedFieldCount)
                .sum();
        int evaluatedFields = evaluations.stream()
                .mapToInt(ExtractionEvaluationResultResponse::evaluatedFieldCount)
                .sum();
        int exactMatches = (int) evaluations.stream()
                .filter(result -> Boolean.TRUE.equals(result.exactMatch()))
                .count();
        int evaluatedResults = (int) evaluations.stream()
                .filter(result -> result.exactMatch() != null)
                .count();
        int failedExtractions = (int) evaluations.stream()
                .filter(result -> result.extractionStatus() != ExtractionResultStatus.SUCCESS)
                .count();

        return new ExtractionEvaluationGroupResponse(
                key.model(),
                key.approach(),
                evaluations.size(),
                failedExtractions,
                matchedFields,
                evaluatedFields,
                percentage(matchedFields, evaluatedFields),
                evaluatedResults,
                exactMatches,
                percentage(exactMatches, evaluatedResults)
        );
    }

    private Double percentage(int numerator, int denominator) {
        return denominator == 0 ? null : numerator * 100.0 / denominator;
    }

    private static DateTimeFormatter dateFormatter(String pattern) {
        return DateTimeFormatter.ofPattern(pattern).withResolverStyle(ResolverStyle.STRICT);
    }

    private record GroupKey(LlmModel model, ExtractionApproach approach) {
    }
}
