package com.willy.tcc.doc_extractor_ai.repository;

import com.willy.tcc.doc_extractor_ai.entity.DocumentGroundTruth;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface DocumentGroundTruthRepository extends JpaRepository<DocumentGroundTruth, UUID> {

    List<DocumentGroundTruth> findByDocumentIdOrderByCreatedAtDesc(UUID documentId);
}
