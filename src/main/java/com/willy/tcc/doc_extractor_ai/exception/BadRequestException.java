package com.willy.tcc.doc_extractor_ai.exception;

/**
 * Exceção usada para erros de entrada do usuário ou requisição inválida.
 */
public class BadRequestException extends RuntimeException {

    public BadRequestException(String message) {
        super(message);
    }
}
