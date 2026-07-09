package com.willy.tcc.doc_extractor_ai.input;

import com.willy.tcc.doc_extractor_ai.enums.ExtractionInputType;

/**
 * Representa a entrada preparada que será enviada para uma LLM.
 *
 * Essa estrutura permite que o pipeline trabalhe com diferentes tipos de entrada,
 * sem assumir que tudo será apenas texto.
 */
public record ExtractionInput(
        ExtractionInputType type,
        String text,
        String filePath,
        String mimeType,
        String structuredContent
) {
}
