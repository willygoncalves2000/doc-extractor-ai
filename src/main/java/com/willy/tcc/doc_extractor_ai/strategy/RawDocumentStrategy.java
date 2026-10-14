package com.willy.tcc.doc_extractor_ai.strategy;

import com.willy.tcc.doc_extractor_ai.entity.Document;
import com.willy.tcc.doc_extractor_ai.enums.ExtractionApproach;
import com.willy.tcc.doc_extractor_ai.enums.ExtractionInputType;
import com.willy.tcc.doc_extractor_ai.input.ExtractionInput;
import org.springframework.stereotype.Component;

/**
 * Abordagem RAW_DOCUMENT.
 *
 * Representa o envio do arquivo original. A strategy registra caminho e MIME type;
 * cada cliente LLM decide se consegue transformar esses metadados em uma chamada
 * multimodal real, como a Gemma local faz com imagens e PDFs renderizados.
 */
@Component
public class RawDocumentStrategy implements ExtractionInputStrategy {

    @Override
    public ExtractionApproach getApproach() {
        return ExtractionApproach.RAW_DOCUMENT;
    }

    @Override
    public ExtractionInput prepareInput(Document document) {
        return new ExtractionInput(
                ExtractionInputType.RAW_FILE,
                null,
                document.getFilePath(),
                document.getContentType(),
                null,
                null,
                null
        );
    }
}
