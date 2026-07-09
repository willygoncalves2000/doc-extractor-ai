package com.willy.tcc.doc_extractor_ai.exception;

public class InvalidLlmResponseException extends RuntimeException {

    public InvalidLlmResponseException(String message) {
        super(message);
    }

    public InvalidLlmResponseException(String message, Throwable cause) {
        super(message, cause);
    }
}
