package com.willy.tcc.doc_extractor_ai.dto;

import com.willy.tcc.doc_extractor_ai.enums.ExtractionApproach;
import com.willy.tcc.doc_extractor_ai.enums.ExtractionInputType;
import com.willy.tcc.doc_extractor_ai.enums.LlmModel;

import java.util.UUID;

/**
 * Resposta usada para auditar o prompt completo enviado para a LLM.
 *
 * Esse DTO existe separado do input preparado porque o prompt contem tambem as
 * instrucoes, o schema esperado e as regras de validacao que guiam o modelo.
 */
public record ExtractionPromptResponse(
        UUID resultId,
        UUID executionId,
        UUID documentId,
        LlmModel model,
        ExtractionApproach approach,
        ExtractionInputType inputType,
        Integer promptSize,
        String prompt
) {
}
