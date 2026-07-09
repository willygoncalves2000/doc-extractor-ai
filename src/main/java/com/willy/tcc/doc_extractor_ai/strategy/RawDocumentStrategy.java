package com.willy.tcc.doc_extractor_ai.strategy;

import com.willy.tcc.doc_extractor_ai.entity.Document;
import com.willy.tcc.doc_extractor_ai.enums.ExtractionApproach;
import com.willy.tcc.doc_extractor_ai.enums.ExtractionInputType;
import com.willy.tcc.doc_extractor_ai.input.ExtractionInput;
import org.springframework.stereotype.Component;

/**
 * Strategy responsável pela abordagem de documento bruto.
 *
 * Nesta abordagem, não extraímos texto previamente.
 * O arquivo original será enviado futuramente para uma LLM multimodal.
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
                "application/pdf",
                null
        );
    }
}