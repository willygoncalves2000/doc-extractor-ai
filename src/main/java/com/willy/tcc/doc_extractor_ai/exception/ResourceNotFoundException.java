package com.willy.tcc.doc_extractor_ai.exception;

/**
 * Exceção usada quando um recurso solicitado não existe no banco.
 */
public class ResourceNotFoundException extends RuntimeException {

    public ResourceNotFoundException(String message) {
        super(message);
    }
}
