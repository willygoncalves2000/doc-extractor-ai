package com.willy.tcc.doc_extractor_ai.repository;

import com.willy.tcc.doc_extractor_ai.entity.Document;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

/**
 * Acesso aos documentos cadastrados.
 */
public interface DocumentRepository extends JpaRepository<Document, UUID> {

    List<Document> findByNameIgnoreCase(String name);
}
