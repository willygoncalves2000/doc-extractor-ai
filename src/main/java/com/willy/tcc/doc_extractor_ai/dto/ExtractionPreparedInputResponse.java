package com.willy.tcc.doc_extractor_ai.dto;

import com.willy.tcc.doc_extractor_ai.enums.ExtractionApproach;
import com.willy.tcc.doc_extractor_ai.enums.ExtractionInputType;
import com.willy.tcc.doc_extractor_ai.enums.LlmModel;

import java.util.UUID;

/**
 * Resposta usada para depurar o input preparado antes da chamada a LLM.
 */
public record ExtractionPreparedInputResponse(
        UUID resultId,
        UUID executionId,
        UUID documentId,
        LlmModel model,
        ExtractionApproach approach,
        ExtractionInputType inputType,
        Integer preparedInputSize,
        String preparedInput
) {
}
