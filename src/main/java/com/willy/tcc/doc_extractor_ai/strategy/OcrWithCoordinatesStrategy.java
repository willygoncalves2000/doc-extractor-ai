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
 * Abordagem OCR_WITH_COORDINATES.
 *
 * Converte o documento em texto enriquecido com coordenadas.
 *
 * O formato padrao agrupa tokens em linhas visuais para preservar layout sem
 * enviar uma lista JSON extensa e dificil para modelos locais.
 */
@Component
@RequiredArgsConstructor
public class OcrWithCoordinatesStrategy implements ExtractionInputStrategy {

    private final OcrService ocrService;

    @Override
    public ExtractionApproach getApproach() {
        return ExtractionApproach.OCR_WITH_COORDINATES;
    }

    @Override
    public ExtractionInput prepareInput(Document document) {
        // O conteudo estruturado preserva texto e posicao para o prompt usar relacoes visuais.
        OcrPreparedContent structuredContent = ocrService.extractTextWithCoordinates(document);

        return new ExtractionInput(
                ExtractionInputType.TEXT_WITH_COORDINATES,
                null,
                null,
                null,
                structuredContent.content(),
                structuredContent.provider(),
                structuredContent.cacheHit()
        );
    }
}
