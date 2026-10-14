package com.willy.tcc.doc_extractor_ai.ocr;

import java.util.List;

/**
 * Resultado padronizado de OCR, independente do provedor usado.
 *
 * plainText e usado na abordagem OCR_TEXT.
 * tokens e usado na abordagem OCR_WITH_COORDINATES.
 */
public record OcrResult(
        /**
         * Texto completo detectado, preservando a ordem estimada pelo provedor.
         */
        String plainText,

        /**
         * Palavras detectadas com pagina, posicao, tamanho e confianca.
         */
        List<OcrToken> tokens
) {
}
