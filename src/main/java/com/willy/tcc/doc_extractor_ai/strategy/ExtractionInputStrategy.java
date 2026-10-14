package com.willy.tcc.doc_extractor_ai.strategy;

import com.willy.tcc.doc_extractor_ai.entity.Document;
import com.willy.tcc.doc_extractor_ai.enums.ExtractionApproach;
import com.willy.tcc.doc_extractor_ai.input.ExtractionInput;

/**
 * Contrato para as estrategias que transformam um documento em entrada para a LLM.
 *
 * Cada implementacao representa uma abordagem do experimento:
 * arquivo bruto, texto extraido ou texto com coordenadas.
 */
public interface ExtractionInputStrategy {

    /**
     * Identifica qual abordagem esta strategy implementa.
     */
    ExtractionApproach getApproach();

    /**
     * Prepara a entrada que sera enviada ao prompt/cliente LLM.
     */
    ExtractionInput prepareInput(Document document);
}
