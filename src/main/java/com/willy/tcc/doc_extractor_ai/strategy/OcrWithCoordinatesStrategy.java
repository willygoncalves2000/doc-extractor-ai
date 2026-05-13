package com.willy.tcc.doc_extractor_ai.strategy;

import com.willy.tcc.doc_extractor_ai.entity.Document;
import com.willy.tcc.doc_extractor_ai.enums.ExtractionApproach;
import org.springframework.stereotype.Component;

/*
Classe responsável pela abordagem "OCR_WITH_COORDINATES"  -> extrair texto e coordenadas e enviar a LLM
 */
@Component
public class OcrWithCoordinatesStrategy implements ExtractionInputStrategy {

    @Override
    public ExtractionApproach getApproach() {
        return ExtractionApproach.OCR_WITH_COORDINATES;
    }

    @Override
    public String prepareInput(Document document) {
        return """
                Entrada simulada para abordagem OCR_WITH_COORDINATES.
                Texto e coordenadas simuladas do documento: %s
                
                [
                  { "text": "Nome", "x": 10, "y": 20 },
                  { "text": "Willy Gonçalves", "x": 80, "y": 20 }
                ]
                """.formatted(document.getName());
    }
}
