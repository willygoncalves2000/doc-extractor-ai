package com.willy.tcc.doc_extractor_ai.exception;

/**
 * Exceção lançada quando a resposta da LLM não respeita o contrato JSON esperado.
 */
public class InvalidLlmResponseException extends RuntimeException {

    public InvalidLlmResponseException(String message) {
        super(message);
    }

    public InvalidLlmResponseException(String message, Throwable cause) {
        super(message, cause);
    }
}
