package com.willy.tcc.doc_extractor_ai.exception;

import java.time.LocalDateTime;

/**
 * Estrutura padronizada de erro retornada pela API.
 */
public record ApiErrorResponse(
        LocalDateTime timestamp,
        int status,
        String error,
        String message,
        String path
) {
}
