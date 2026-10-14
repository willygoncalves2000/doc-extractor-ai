package com.willy.tcc.doc_extractor_ai.controller;

import com.willy.tcc.doc_extractor_ai.dto.ExtractionEvaluationResponse;
import com.willy.tcc.doc_extractor_ai.enums.DocumentType;
import com.willy.tcc.doc_extractor_ai.service.ExtractionEvaluationService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

/** API para comparar resultados de extracao com gabaritos cadastrados. */
@RestController
@RequestMapping("/evaluations")
@RequiredArgsConstructor
public class ExtractionEvaluationController {

    private final ExtractionEvaluationService evaluationService;

    /** Gera o relatorio de um tipo, podendo restringi-lo a documento ou execucao. */
    @GetMapping
    public ExtractionEvaluationResponse evaluate(
            @RequestParam DocumentType documentType,
            @RequestParam(required = false) UUID documentId,
            @RequestParam(required = false) UUID executionId
    ) {
        return evaluationService.evaluate(documentType, documentId, executionId);
    }
}
