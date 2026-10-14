package com.willy.tcc.doc_extractor_ai.profile;

import com.willy.tcc.doc_extractor_ai.enums.DocumentType;

import java.util.List;

/**
 * Perfil de extracao de um tipo de documento.
 *
 * Ele define o conjunto fechado de campos que a LLM deve buscar.
 * Exemplo: CNH/RG incluem RG; CPF mantém apenas nome, CPF e dataNascimento.
 */
public record ExtractionProfile(
        /**
         * Tipo de documento ao qual o perfil pertence.
         */
        DocumentType documentType,

        /**
         * Campos permitidos na resposta final da LLM.
         */
        List<ExtractionFieldSpec> fields
) {
}
