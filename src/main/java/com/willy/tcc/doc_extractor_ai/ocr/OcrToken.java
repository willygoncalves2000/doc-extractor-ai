package com.willy.tcc.doc_extractor_ai.ocr;

/**
 * Texto detectado com sua caixa aproximada na pagina.
 *
 * Esse e o menor item enviado para a LLM quando usamos OCR_WITH_COORDINATES.
 * Em vez de enviar apenas texto corrido, enviamos tambem onde cada palavra
 * apareceu visualmente no documento.
 */
public record OcrToken(
        /**
         * Pagina do documento, iniciando em 1.
         */
        int page,

        /**
         * Palavra ou trecho detectado pelo OCR.
         */
        String text,

        /**
         * Posicao horizontal da caixa.
         */
        double x,

        /**
         * Posicao vertical da caixa.
         */
        double y,

        /**
         * Largura da caixa.
         */
        double width,

        /**
         * Altura da caixa.
         */
        double height,

        /**
         * Confianca do OCR para a palavra, quando o provedor informa esse dado.
         */
        Double confidence
) {
}
