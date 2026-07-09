package com.willy.tcc.doc_extractor_ai.dto;

import com.fasterxml.jackson.databind.JsonNode;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

public record DocumentGroundTruthCreateRequest(
        @NotBlank
        String name,

        String description,

        @NotNull
        JsonNode groundTruthJson
) {
}
