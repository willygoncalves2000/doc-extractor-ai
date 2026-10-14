package com.willy.tcc.doc_extractor_ai.controller;

import com.willy.tcc.doc_extractor_ai.dto.ExtractionExecutionResponse;
import com.willy.tcc.doc_extractor_ai.dto.ExtractionMetricsResponse;
import com.willy.tcc.doc_extractor_ai.dto.ExtractionPreparedInputResponse;
import com.willy.tcc.doc_extractor_ai.dto.ExtractionPromptResponse;
import com.willy.tcc.doc_extractor_ai.dto.ExtractionRequest;
import com.willy.tcc.doc_extractor_ai.dto.ExtractionResultResponse;
import com.willy.tcc.doc_extractor_ai.service.ExtractionMetricsService;
import com.willy.tcc.doc_extractor_ai.service.ExtractionService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

/**
 * API de extrações de um documento.
 *
 * Este controller concentra os endpoints usados nos experimentos:
 * executar uma ou mais abordagens, listar resultados, consultar métricas
 * e inspecionar o input preparado enviado para a LLM.
 */
@RestController
@RequestMapping("/documents/{documentId}/extractions")
@RequiredArgsConstructor
public class ExtractionController {

    private final ExtractionService extractionService;
    private final ExtractionMetricsService extractionMetricsService;

    /**
     * Executa a matriz solicitada de modelos x abordagens para um documento.
     * Se o body vier vazio, o service aplica os defaults definidos para o MVP.
     */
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

    /**
     * Retorna métricas técnicas das extrações salvas.
     *
     * O filtro por executionId permite comparar abordagens dentro da mesma rodada,
     * evitando misturar testes antigos, fakes e execuções reais.
     */
    @GetMapping("/metrics")
    public ExtractionMetricsResponse getMetrics(
            @PathVariable UUID documentId,
            @RequestParam(required = false) UUID executionId
    ) {
        return extractionMetricsService.getMetrics(documentId, executionId);
    }

    /**
     * Exibe o input preparado usado em uma extração.
     * Esse endpoint é essencial para depurar OCR, coordenadas e custo de prompt.
     */
    @GetMapping("/{resultId}/input")
    public ExtractionPreparedInputResponse getPreparedInput(
            @PathVariable UUID documentId,
            @PathVariable UUID resultId
    ) {
        return extractionService.getPreparedInput(documentId, resultId);
    }

    /**
     * Exibe o prompt final enviado para a LLM.
     * Ajuda a reproduzir uma chamada manualmente no terminal ou em outra ferramenta.
     */
    @GetMapping("/{resultId}/prompt")
    public ExtractionPromptResponse getPrompt(
            @PathVariable UUID documentId,
            @PathVariable UUID resultId
    ) {
        return extractionService.getPrompt(documentId, resultId);
    }
}
