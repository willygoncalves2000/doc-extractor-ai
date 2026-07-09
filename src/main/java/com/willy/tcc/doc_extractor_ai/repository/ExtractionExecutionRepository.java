package com.willy.tcc.doc_extractor_ai.repository;

import com.willy.tcc.doc_extractor_ai.entity.ExtractionExecution;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface ExtractionExecutionRepository extends JpaRepository<ExtractionExecution, UUID> {

    List<ExtractionExecution> findByDocumentIdOrderByStartedAtDesc(UUID documentId);
}
