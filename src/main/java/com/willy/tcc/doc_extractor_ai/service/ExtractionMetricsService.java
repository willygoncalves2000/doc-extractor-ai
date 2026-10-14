package com.willy.tcc.doc_extractor_ai.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.willy.tcc.doc_extractor_ai.dto.ExtractionMetricsGroupResponse;
import com.willy.tcc.doc_extractor_ai.dto.ExtractionMetricsResponse;
import com.willy.tcc.doc_extractor_ai.dto.ExtractionResultMetricsResponse;
import com.willy.tcc.doc_extractor_ai.entity.ExtractionResult;
import com.willy.tcc.doc_extractor_ai.enums.ExtractionApproach;
import com.willy.tcc.doc_extractor_ai.enums.ExtractionResultStatus;
import com.willy.tcc.doc_extractor_ai.enums.LlmModel;
import com.willy.tcc.doc_extractor_ai.repository.ExtractionResultRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.DoubleSummaryStatistics;
import java.util.IntSummaryStatistics;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;
import java.util.stream.Collectors;

/**
 * Calcula métricas técnicas e estruturais a partir dos resultados salvos.
 *
 * Esta camada não chama LLM. Ela transforma resultados persistidos em dados úteis
 * para análise experimental: tempo, tamanho do input, quantidade de campos,
 * warnings, evidências ausentes e agrupamentos por modelo/abordagem.
 */
@Service
@RequiredArgsConstructor
public class ExtractionMetricsService {

    private final DocumentService documentService;
    private final ExtractionResultRepository extractionResultRepository;
    private final ObjectMapper objectMapper;

    /**
     * Retorna métricas de um documento inteiro ou de uma execução específica.
     */
    public ExtractionMetricsResponse getMetrics(UUID documentId, UUID executionId) {
        documentService.findById(documentId);

        List<ExtractionResult> results = executionId == null
                ? extractionResultRepository.findByDocumentId(documentId)
                : extractionResultRepository.findByDocumentIdAndExecutionId(documentId, executionId);

        List<ExtractionResultMetricsResponse> resultMetrics = results.stream()
                .sorted(Comparator.comparing(ExtractionResult::getCreatedAt).reversed())
                .map(this::toMetrics)
                .toList();

        int successfulResults = (int) resultMetrics.stream()
                .filter(result -> result.status() == ExtractionResultStatus.SUCCESS)
                .count();
        int failedResults = resultMetrics.size() - successfulResults;

        return new ExtractionMetricsResponse(
                documentId,
                executionId,
                resultMetrics.size(),
                successfulResults,
                failedResults,
                averageInteger(resultMetrics.stream().map(ExtractionResultMetricsResponse::responseTimeMs).toList()),
                averageInteger(resultMetrics.stream().map(ExtractionResultMetricsResponse::preparedInputSize).toList()),
                buildGroups(resultMetrics),
                resultMetrics
        );
    }

    private ExtractionResultMetricsResponse toMetrics(ExtractionResult result) {
        JsonNode root = parseResultJson(result.getResultJson());
        JsonNode data = objectOrEmpty(root, "data");
        JsonNode evidence = objectOrEmpty(root, "evidence");
        JsonNode confidence = objectOrEmpty(root, "confidence");

        return new ExtractionResultMetricsResponse(
                result.getId(),
                result.getExecution() == null ? null : result.getExecution().getId(),
                result.getModel(),
                result.getApproach(),
                result.getStatus(),
                result.getInputType(),
                result.getOcrProvider(),
                result.getOcrCacheHit(),
                result.getResponseTimeMs(),
                result.getPreparedInputSize(),
                result.getResultJson() == null ? null : result.getResultJson().length(),
                textOrNull(root, "documentType"),
                doubleOrNull(root, "documentTypeConfidence"),
                data.size(),
                arrayOrEmpty(root, "warnings").size(),
                countFieldsWithoutEvidence(data, evidence),
                countFieldsWithNullValue(data),
                averageFieldConfidence(confidence),
                result.getErrorMessage(),
                result.getCreatedAt()
        );
    }

    private List<ExtractionMetricsGroupResponse> buildGroups(List<ExtractionResultMetricsResponse> metrics) {
        // Agrupar por modelo e abordagem facilita comparar GPT/Gemini/DeepSeek e as três estratégias.
        Map<GroupKey, List<ExtractionResultMetricsResponse>> groups = metrics.stream()
                .collect(Collectors.groupingBy(result -> new GroupKey(result.model(), result.approach())));

        return groups.entrySet().stream()
                .map(entry -> buildGroup(entry.getKey(), entry.getValue()))
                .sorted(Comparator
                        .comparing(ExtractionMetricsGroupResponse::model)
                        .thenComparing(ExtractionMetricsGroupResponse::approach))
                .toList();
    }

    private ExtractionMetricsGroupResponse buildGroup(
            GroupKey key,
            List<ExtractionResultMetricsResponse> results
    ) {
        int successfulResults = (int) results.stream()
                .filter(result -> result.status() == ExtractionResultStatus.SUCCESS)
                .count();

        return new ExtractionMetricsGroupResponse(
                key.model(),
                key.approach(),
                results.size(),
                successfulResults,
                results.size() - successfulResults,
                averageInteger(results.stream().map(ExtractionResultMetricsResponse::responseTimeMs).toList()),
                averageInteger(results.stream().map(ExtractionResultMetricsResponse::preparedInputSize).toList()),
                averageInteger(results.stream().map(ExtractionResultMetricsResponse::fieldCount).toList()),
                averageInteger(results.stream().map(ExtractionResultMetricsResponse::warningCount).toList()),
                averageDouble(results.stream().map(ExtractionResultMetricsResponse::averageFieldConfidence).toList())
        );
    }

    private JsonNode parseResultJson(String resultJson) {
        if (!StringUtils.hasText(resultJson)) {
            return objectMapper.createObjectNode();
        }

        try {
            return objectMapper.readTree(resultJson);
        } catch (Exception exception) {
            // Resultados antigos ou inválidos não derrubam a tela de métricas; apenas ficam sem campos parseados.
            return objectMapper.createObjectNode();
        }
    }

    private JsonNode arrayOrEmpty(JsonNode root, String field) {
        JsonNode value = root.get(field);

        if (value == null || !value.isArray()) {
            return objectMapper.createArrayNode();
        }

        return value;
    }

    private JsonNode objectOrEmpty(JsonNode root, String field) {
        JsonNode value = root.get(field);

        if (value == null || !value.isObject()) {
            return objectMapper.createObjectNode();
        }

        return value;
    }

    private String textOrNull(JsonNode root, String field) {
        JsonNode value = root.get(field);

        if (value == null || value.isNull()) {
            return null;
        }

        return value.asText();
    }

    private Double doubleOrNull(JsonNode root, String field) {
        JsonNode value = root.get(field);

        if (value == null || !value.isNumber()) {
            return null;
        }

        return value.asDouble();
    }

    private int countFieldsWithoutEvidence(JsonNode data, JsonNode evidence) {
        int count = 0;

        var fieldNames = data.fieldNames();

        while (fieldNames.hasNext()) {
            String fieldName = fieldNames.next();
            JsonNode value = data.get(fieldName);
            JsonNode evidenceValue = evidence.get(fieldName);

            if (value == null || value.isNull()) {
                continue;
            }

            if (evidenceValue == null || evidenceValue.isNull() || !StringUtils.hasText(evidenceValue.asText())) {
                count++;
            }
        }

        return count;
    }

    private int countFieldsWithNullValue(JsonNode data) {
        int count = 0;
        var fieldNames = data.fieldNames();

        while (fieldNames.hasNext()) {
            JsonNode value = data.get(fieldNames.next());

            if (value == null || value.isNull()) {
                count++;
            }
        }

        return count;
    }

    private Double averageFieldConfidence(JsonNode confidence) {
        List<Double> confidences = new ArrayList<>();
        var fieldNames = confidence.fieldNames();

        while (fieldNames.hasNext()) {
            JsonNode confidenceValue = confidence.get(fieldNames.next());

            if (confidenceValue != null && confidenceValue.isNumber()) {
                confidences.add(confidenceValue.asDouble());
            }
        }

        return averageDouble(confidences);
    }

    private Double averageInteger(List<Integer> values) {
        IntSummaryStatistics statistics = values.stream()
                .filter(Objects::nonNull)
                .mapToInt(Integer::intValue)
                .summaryStatistics();

        if (statistics.getCount() == 0) {
            return null;
        }

        return statistics.getAverage();
    }

    private Double averageDouble(List<Double> values) {
        DoubleSummaryStatistics statistics = values.stream()
                .filter(Objects::nonNull)
                .mapToDouble(Double::doubleValue)
                .summaryStatistics();

        if (statistics.getCount() == 0) {
            return null;
        }

        return statistics.getAverage();
    }

    private record GroupKey(LlmModel model, ExtractionApproach approach) {
    }
}
