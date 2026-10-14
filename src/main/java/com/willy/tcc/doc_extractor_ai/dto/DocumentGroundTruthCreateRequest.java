package com.willy.tcc.doc_extractor_ai.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.util.Map;

/**
 * Corpo da requisicao para cadastrar um gabarito manual de documento.
 */
public record DocumentGroundTruthCreateRequest(
        @NotBlank
        String name,

        String description,

        @NotNull
        Map<String, Object> groundTruthJson
) {
}
