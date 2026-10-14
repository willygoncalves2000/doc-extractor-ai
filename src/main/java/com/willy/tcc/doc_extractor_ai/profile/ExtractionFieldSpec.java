package com.willy.tcc.doc_extractor_ai.profile;

/**
 * Campo esperado para um tipo de documento.
 *
 * key e o nome tecnico que deve aparecer no JSON final da LLM.
 */
public record ExtractionFieldSpec(
        /**
         * Nome tecnico usado em data/evidence/confidence.
         */
        String key,

        /**
         * Nome legivel usado no prompt para orientar a LLM.
         */
        String label,

        /**
         * Tipo semantico esperado, por exemplo text, identifier ou date.
         */
        String type,

        /**
         * Indica se o campo e obrigatorio no perfil. Mesmo campos obrigatorios
         * podem voltar null quando nao forem encontrados no documento.
         */
        boolean required
) {
}
