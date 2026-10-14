package com.willy.tcc.doc_extractor_ai.enums;

/**
 * Tipos de documento suportados pelo extrator direcionado.
 *
 * Para adicionar um novo tipo, inclua o valor aqui e registre seus campos
 * em ExtractionProfileService.
 */
public enum DocumentType {
    /**
     * Carteira Nacional de Habilitacao.
     */
    CNH,

    /**
     * Registro Geral.
     */
    RG,

    /**
     * Cadastro de Pessoa Fisica.
     */
    CPF,

    /** Certificado de Registro e Licenciamento de Veiculo. */
    CRLV,

    /** Comprovante de endereco, como conta de consumo ou declaracao. */
    COMPROVANTE_ENDERECO
}
