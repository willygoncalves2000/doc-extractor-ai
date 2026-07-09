package com.willy.tcc.doc_extractor_ai.strategy;

import com.willy.tcc.doc_extractor_ai.entity.Document;
import com.willy.tcc.doc_extractor_ai.enums.ExtractionApproach;
import com.willy.tcc.doc_extractor_ai.enums.ExtractionInputType;
import com.willy.tcc.doc_extractor_ai.input.ExtractionInput;
import com.willy.tcc.doc_extractor_ai.service.PdfTextExtractionService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class OcrWithCoordinatesStrategy implements ExtractionInputStrategy {

    private final PdfTextExtractionService pdfTextExtractionService;

    @Override
    public ExtractionApproach getApproach() {
        return ExtractionApproach.OCR_WITH_COORDINATES;
    }

    @Override
    public ExtractionInput prepareInput(Document document) {
        String structuredContent = pdfTextExtractionService.extractTextWithCoordinates(document.getFilePath());

        return new ExtractionInput(
                ExtractionInputType.TEXT_WITH_COORDINATES,
                null,
                null,
                null,
                structuredContent
        );
    }
}
