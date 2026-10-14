package com.willy.tcc.doc_extractor_ai.enums;

/**
 * Formatos possiveis para enviar OCR com coordenadas para a LLM.
 *
 * RAW_JSON preserva o comportamento antigo e serve como rollback rapido.
 * LAYOUT_TEXT transforma os tokens em linhas visuais mais legiveis para modelos.
 * COMPACT_TOKENS preserva tokens individuais, mas reduz o tamanho da entrada.
 */
public enum OcrCoordinatesFormat {
    RAW_JSON,
    LAYOUT_TEXT,
    COMPACT_TOKENS
}
