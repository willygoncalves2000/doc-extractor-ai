package com.willy.tcc.doc_extractor_ai.enums;

/**
 * Representa o tipo de entrada preparada para envio à LLM.
 *
 * Cada abordagem de extração pode gerar uma entrada diferente:
 * - arquivo bruto
 * - texto OCR
 * - texto com coordenadas
 */
public enum ExtractionInputType {
    RAW_FILE,
    TEXT,
    TEXT_WITH_COORDINATES
}
