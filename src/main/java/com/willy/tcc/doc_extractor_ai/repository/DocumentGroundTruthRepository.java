package com.willy.tcc.doc_extractor_ai.repository;

import com.willy.tcc.doc_extractor_ai.entity.DocumentGroundTruth;
import com.willy.tcc.doc_extractor_ai.enums.DocumentType;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

/**
 * Acesso aos gabaritos manuais vinculados a documentos.
 */
public interface DocumentGroundTruthRepository extends JpaRepository<DocumentGroundTruth, UUID> {

    List<DocumentGroundTruth> findByDocumentIdOrderByCreatedAtDesc(UUID documentId);

    List<DocumentGroundTruth> findByDocumentType(DocumentType documentType);
}
