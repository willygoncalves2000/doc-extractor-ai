package com.willy.tcc.doc_extractor_ai.repository;

import com.willy.tcc.doc_extractor_ai.entity.DocumentOcrCache;
import com.willy.tcc.doc_extractor_ai.enums.OcrProvider;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;
import java.util.UUID;

/**
 * Acesso ao cache de OCR salvo por documento e provider.
 */
public interface DocumentOcrCacheRepository extends JpaRepository<DocumentOcrCache, UUID> {

    Optional<DocumentOcrCache> findFirstByDocumentIdAndProviderOrderByCreatedAtDesc(
            UUID documentId,
            OcrProvider provider
    );
}
