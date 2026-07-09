package com.willy.tcc.doc_extractor_ai.controller;

import com.willy.tcc.doc_extractor_ai.dto.ExtractionExecutionResponse;
import com.willy.tcc.doc_extractor_ai.dto.ExtractionMetricsResponse;
import com.willy.tcc.doc_extractor_ai.dto.ExtractionPreparedInputResponse;
import com.willy.tcc.doc_extractor_ai.dto.ExtractionRequest;
import com.willy.tcc.doc_extractor_ai.dto.ExtractionResultResponse;
import com.willy.tcc.doc_extractor_ai.service.ExtractionMetricsService;
import com.willy.tcc.doc_extractor_ai.service.ExtractionService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/documents/{documentId}/extractions")
@RequiredArgsConstructor
public class ExtractionController {

    private final ExtractionService extractionService;
    private final ExtractionMetricsService extractionMetricsService;

    @PostMapping
    public ExtractionExecutionResponse execute(
            @PathVariable UUID documentId,
            @Valid @RequestBody(required = false) ExtractionRequest request
    ) {
        return extractionService.execute(documentId, request);
    }

    @GetMapping
    public List<ExtractionResultResponse> listByDocument(@PathVariable UUID documentId) {
        return extractionService.listResultsByDocument(documentId);
    }

    @GetMapping("/metrics")
    public ExtractionMetricsResponse getMetrics(
            @PathVariable UUID documentId,
            @RequestParam(required = false) UUID executionId
    ) {
        return extractionMetricsService.getMetrics(documentId, executionId);
    }

    @GetMapping("/{resultId}/input")
    public ExtractionPreparedInputResponse getPreparedInput(
            @PathVariable UUID documentId,
            @PathVariable UUID resultId
    ) {
        return extractionService.getPreparedInput(documentId, resultId);
    }
}
