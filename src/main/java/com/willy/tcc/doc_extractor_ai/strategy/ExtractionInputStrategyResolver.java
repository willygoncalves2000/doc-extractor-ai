package com.willy.tcc.doc_extractor_ai.strategy;

import com.willy.tcc.doc_extractor_ai.enums.ExtractionApproach;
import com.willy.tcc.doc_extractor_ai.exception.BadRequestException;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * Seleciona a strategy correta para a abordagem solicitada.
 *
 * O Spring injeta todas as implementacoes de ExtractionInputStrategy, e o resolver
 * escolhe aquela que declara suporte ao enum recebido na requisicao.
 */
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
