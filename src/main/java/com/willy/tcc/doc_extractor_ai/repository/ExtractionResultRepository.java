package com.willy.tcc.doc_extractor_ai.repository;

import com.willy.tcc.doc_extractor_ai.entity.ExtractionResult;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface ExtractionResultRepository extends JpaRepository<ExtractionResult, UUID> {

    // Vamos precisar buscar todos os resultados de um documento
    List<ExtractionResult> findByDocumentId(UUID documentId);

    List<ExtractionResult> findByDocumentIdAndExecutionId(UUID documentId, UUID executionId);

    List<ExtractionResult> findByExecutionId(UUID executionId);
}
