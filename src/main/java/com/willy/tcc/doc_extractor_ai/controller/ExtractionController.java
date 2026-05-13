package com.willy.tcc.doc_extractor_ai.controller;


import com.willy.tcc.doc_extractor_ai.dto.ExtractionExecutionResponse;
import com.willy.tcc.doc_extractor_ai.dto.ExtractionRequest;
import com.willy.tcc.doc_extractor_ai.dto.ExtractionResultResponse;
import com.willy.tcc.doc_extractor_ai.mapper.ExtractionResultMapper;
import com.willy.tcc.doc_extractor_ai.repository.ExtractionResultRepository;
import com.willy.tcc.doc_extractor_ai.service.ExtractionService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/documents/{documentId}/extractions")
@RequiredArgsConstructor
public class ExtractionController {

    private final ExtractionService extractionService;
    private final ExtractionResultRepository extractionResultRepository;

    /*
      POST /documents/{documentId}/extractions
      Executa extrações. Usado pelo frontend quando o usuário clicar em algo como: Extrair Dados
     */
    @PostMapping
    public ExtractionExecutionResponse execute(
            @PathVariable UUID documentId,
            @RequestBody ExtractionRequest request
    ) {
        return extractionService.execute(documentId, request);
    }

    /*
      GET /documents/{documentId}/extractions
      Listar resultados. Usado pelo frontend para mostrar os resultados já processados daquele documento.
     */
    @GetMapping
    public List<ExtractionResultResponse> listByDocument(@PathVariable UUID documentId) {
        return extractionResultRepository.findByDocumentId(documentId)
                .stream()
                .map(ExtractionResultMapper::toResponse)
                .toList();
    }


}
