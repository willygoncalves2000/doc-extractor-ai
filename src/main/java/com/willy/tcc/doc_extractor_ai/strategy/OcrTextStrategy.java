package com.willy.tcc.doc_extractor_ai.strategy;

import com.willy.tcc.doc_extractor_ai.entity.Document;
import com.willy.tcc.doc_extractor_ai.enums.ExtractionApproach;
import com.willy.tcc.doc_extractor_ai.enums.ExtractionInputType;
import com.willy.tcc.doc_extractor_ai.input.ExtractionInput;
import com.willy.tcc.doc_extractor_ai.ocr.OcrPreparedContent;
import com.willy.tcc.doc_extractor_ai.service.OcrService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

/**
 * Abordagem OCR_TEXT.
 *
 * Converte o PDF em texto corrido antes de enviar para a LLM. E a abordagem
 * mais economica em tokens quando o documento possui uma boa camada textual.
 */
@Component
@RequiredArgsConstructor
public class OcrTextStrategy implements ExtractionInputStrategy {

    private final OcrService ocrService;

    @Override
    public ExtractionApproach getApproach() {
        return ExtractionApproach.OCR_TEXT;
    }

    @Override
    public ExtractionInput prepareInput(Document document) {
        // A extracao fica isolada no servico de PDF para manter a strategy pequena e focada.
        OcrPreparedContent extractedText = ocrService.extractText(document);

        return new ExtractionInput(
                ExtractionInputType.TEXT,
                extractedText.content(),
                null,
                null,
                null,
                extractedText.provider(),
                extractedText.cacheHit()
        );
    }
}
