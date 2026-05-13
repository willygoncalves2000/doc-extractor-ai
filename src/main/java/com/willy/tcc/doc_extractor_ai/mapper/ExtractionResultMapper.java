package com.willy.tcc.doc_extractor_ai.mapper;

import com.willy.tcc.doc_extractor_ai.dto.ExtractionResultResponse;
import com.willy.tcc.doc_extractor_ai.entity.ExtractionResult;

public class ExtractionResultMapper {

    public static ExtractionResultResponse toResponse(ExtractionResult result) {
        return new ExtractionResultResponse(
                result.getId(),
                result.getDocument().getId(),
                result.getModel(),
                result.getApproach(),
                result.getResultJson(),
                result.getResponseTimeMs(),
                result.getCreatedAt()
        );
    }
}
