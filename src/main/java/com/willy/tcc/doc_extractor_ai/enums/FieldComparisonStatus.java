package com.willy.tcc.doc_extractor_ai.enums;

/** Resultado da comparacao de um campo com seu valor de referencia. */
public enum FieldComparisonStatus {
    MATCH,
    MISMATCH,
    MISSING,
    INVALID,
    EXTRACTION_FAILED,
    NOT_EVALUATED
}
