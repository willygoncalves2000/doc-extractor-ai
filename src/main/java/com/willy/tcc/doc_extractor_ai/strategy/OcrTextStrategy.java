package com.willy.tcc.doc_extractor_ai.strategy;

import com.willy.tcc.doc_extractor_ai.entity.Document;
import com.willy.tcc.doc_extractor_ai.enums.ExtractionApproach;
import org.springframework.stereotype.Component;

/*
Classe responsável pela abordagem "OCR_TEXT" -> extrair texto do doc via OCR e enviar a LLM
 */
@Component
public class OcrTextStrategy implements ExtractionInputStrategy {

    @Override
    public ExtractionApproach getApproach() {
        return ExtractionApproach.OCR_TEXT;
    }

    @Override
    public String prepareInput(Document document) {
        return """
                Entrada simulada para abordagem OCR_TEXT.
                Texto extraído via OCR do documento: %s
                """.formatted(document.getName());
    }
}
