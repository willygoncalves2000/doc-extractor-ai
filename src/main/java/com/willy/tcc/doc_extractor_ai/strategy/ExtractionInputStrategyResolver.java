package com.willy.tcc.doc_extractor_ai.strategy;

import com.willy.tcc.doc_extractor_ai.enums.ExtractionApproach;
import com.willy.tcc.doc_extractor_ai.exception.BadRequestException;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
public class ExtractionInputStrategyResolver {

    private final List<ExtractionInputStrategy> strategies;

    public ExtractionInputStrategyResolver(List<ExtractionInputStrategy> strategies) {
        this.strategies = strategies;
    }

    public ExtractionInputStrategy resolve(ExtractionApproach approach) {
        return strategies.stream()
                .filter(strategy -> strategy.getApproach() == approach)
                .findFirst()
                .orElseThrow(() -> new BadRequestException("Estrategia nao encontrada para a abordagem: " + approach));
    }
}
