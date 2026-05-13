package com.willy.tcc.doc_extractor_ai.strategy;

import com.willy.tcc.doc_extractor_ai.entity.Document;
import com.willy.tcc.doc_extractor_ai.enums.ExtractionApproach;
import org.springframework.stereotype.Component;

/*
Classe responsável pela abordagem "RAW_DOCUMENT" -> Enviar documento "puro" para a LLM
 */

@Component
public class RawDocumentStrategy implements ExtractionInputStrategy {

    @Override
    public ExtractionApproach getApproach() {
        return ExtractionApproach.RAW_DOCUMENT;
    }

    @Override
    public String prepareInput(Document document) {
        return """
                Entrada simulada para abordagem RAW_DOCUMENT.
                Documento original: %s
                Caminho do arquivo: %s
                """.formatted(document.getName(), document.getFilePath());
    }
}