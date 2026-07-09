package com.willy.tcc.doc_extractor_ai.strategy;

import com.willy.tcc.doc_extractor_ai.entity.Document;
import com.willy.tcc.doc_extractor_ai.enums.ExtractionApproach;
import com.willy.tcc.doc_extractor_ai.input.ExtractionInput;

/**
 * Contrato para estratégias responsáveis por preparar a entrada
 * que será enviada para a LLM.
 */
public interface ExtractionInputStrategy {

    /**
     * Informa qual abordagem essa strategy representa.
     */
    ExtractionApproach getApproach();

    /**
     * Prepara a entrada conforme a abordagem escolhida.
     *
     * RAW_DOCUMENT retorna arquivo bruto.
     * OCR_TEXT retorna texto.
     * OCR_WITH_COORDINATES retorna texto estruturado com posições.
     */
    ExtractionInput prepareInput(Document document);
}