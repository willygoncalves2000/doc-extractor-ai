package com.willy.tcc.doc_extractor_ai.mapper;

import com.willy.tcc.doc_extractor_ai.dto.DocumentResponse;
import com.willy.tcc.doc_extractor_ai.dto.DocumentUploadResponse;
import com.willy.tcc.doc_extractor_ai.entity.Document;

/**
 * Converte a entidade Document para DTOs expostos pela API.
 */
public class DocumentMapper {

    private DocumentMapper() {
    }

    public static DocumentResponse toResponse(Document document) {
        return new DocumentResponse(
                document.getId(),
                document.getName(),
                document.getStoredFileName(),
                document.getContentType(),
                document.getSizeBytes(),
                document.getCreatedAt()
        );
    }

    public static DocumentUploadResponse toUploadResponse(Document document) {
        return new DocumentUploadResponse(
                document.getId(),
                document.getName(),
                document.getStoredFileName(),
                document.getContentType(),
                document.getSizeBytes(),
                document.getCreatedAt()
        );
    }
}
