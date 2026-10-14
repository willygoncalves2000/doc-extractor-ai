package com.willy.tcc.doc_extractor_ai.dto;

import com.willy.tcc.doc_extractor_ai.enums.ExtractionApproach;
import com.willy.tcc.doc_extractor_ai.enums.DocumentType;
import com.willy.tcc.doc_extractor_ai.enums.LlmModel;

import java.util.List;

/**
 * Corpo da requisicao de extracao.
 *
 * Permite escolher quais modelos e abordagens serao executados. Quando listas
 * vierem vazias ou nulas, o service aplica defaults para facilitar testes do MVP.
 */
public record ExtractionRequest(
        DocumentType documentType,
        List<LlmModel> models,
        List<ExtractionApproach> approaches
) {
}
