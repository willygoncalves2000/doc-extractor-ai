package com.willy.tcc.doc_extractor_ai.strategy;

import com.willy.tcc.doc_extractor_ai.enums.ExtractionApproach;
import org.springframework.stereotype.Component;

import java.util.List;

/*
Spring vai encontrar automaticamente todas as classes com @Component que implementam "ExtractionStrategy".
Ele vai montar uma lista com: RawDocumentStrategy, OcrTextStrategy, OcrWithCoordinatesStrategy.
Quando chamar resolve(ExtractionApproach.OCR_TEXT) ele retorna OcrTextStrategy
 */
@Component
public class ExtractionInpuStrategyResolver {

    private final List<ExtractionInputStrategy> strategies;

    public ExtractionInpuStrategyResolver(List<ExtractionInputStrategy> strategies) {
        this.strategies = strategies;
    }

    public ExtractionInputStrategy resolve(ExtractionApproach approach) {
        return strategies.stream()
                .filter(strategy -> strategy.getApproach() == approach)
                .findFirst()
                .orElseThrow(() -> new RuntimeException("Estratégia não encontrada para a abordagem: " + approach));
    }
}
