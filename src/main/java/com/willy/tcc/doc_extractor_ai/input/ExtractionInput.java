package com.willy.tcc.doc_extractor_ai.input;

import com.willy.tcc.doc_extractor_ai.enums.ExtractionInputType;
import com.willy.tcc.doc_extractor_ai.enums.OcrProvider;

/**
 * Representa a entrada preparada que sera enviada para uma LLM.
 *
 * O record suporta os tres formatos do experimento:
 * arquivo bruto, texto extraido e texto estruturado com coordenadas.
 */
public record ExtractionInput(
        ExtractionInputType type,
        String text,
        String filePath,
        String mimeType,
        String structuredContent,
        OcrProvider ocrProvider,
        Boolean ocrCacheHit
) {
}
