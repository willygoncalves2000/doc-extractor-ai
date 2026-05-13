package com.willy.tcc.doc_extractor_ai.strategy;

import com.willy.tcc.doc_extractor_ai.entity.Document;
import com.willy.tcc.doc_extractor_ai.enums.ExtractionApproach;

/*
Interface que define um contrato para qualquer abordagem de extração
De modo a preparar a entrada que será enviada para a LLM
 */
public interface ExtractionInputStrategy {

    ExtractionApproach getApproach();

    String prepareInput(Document document);
}