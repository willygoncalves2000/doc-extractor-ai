package com.willy.tcc.doc_extractor_ai.entity;

import com.willy.tcc.doc_extractor_ai.enums.OcrProvider;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDateTime;
import java.util.UUID;

/**
 * Cache persistido do OCR de um documento.
 *
 * A primeira extração com Google Vision salva texto corrido e tokens com
 * coordenadas. As próximas abordagens reaproveitam esse resultado, evitando
 * chamadas repetidas à API externa.
 */
@Entity
@Table(name = "document_ocr_cache")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class DocumentOcrCache {

    @Id
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "document_id", nullable = false)
    private Document document;

    @Enumerated(EnumType.STRING)
    @Column(name = "provider", nullable = false)
    private OcrProvider provider;

    @Column(name = "content_type")
    private String contentType;

    @Column(name = "plain_text", columnDefinition = "TEXT")
    private String plainText;

    @Column(name = "tokens_json", columnDefinition = "TEXT")
    private String tokensJson;

    @Column(name = "created_at")
    private LocalDateTime createdAt;
}
