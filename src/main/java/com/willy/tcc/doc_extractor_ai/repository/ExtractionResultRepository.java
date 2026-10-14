package com.willy.tcc.doc_extractor_ai.repository;

import com.willy.tcc.doc_extractor_ai.entity.ExtractionResult;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

/**
 * Acesso aos resultados individuais de extração.
 */
public interface ExtractionResultRepository extends JpaRepository<ExtractionResult, UUID> {

    List<ExtractionResult> findByDocumentId(UUID documentId);

    List<ExtractionResult> findByDocumentIdIn(List<UUID> documentIds);

    List<ExtractionResult> findByDocumentIdAndExecutionId(UUID documentId, UUID executionId);

    List<ExtractionResult> findByExecutionId(UUID executionId);
}
