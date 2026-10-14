package com.willy.tcc.doc_extractor_ai.entity;

import com.willy.tcc.doc_extractor_ai.enums.ExtractionExecutionStatus;
import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDateTime;
import java.util.UUID;

/**
 * Representa uma rodada de extração de um documento.
 *
 * Uma execução pode gerar vários ExtractionResult, pois combina modelos e abordagens
 * diferentes na mesma chamada.
 */
@Entity
@Table(name = "extraction_execution")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ExtractionExecution {

    @Id
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "document_id", nullable = false)
    private Document document;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false)
    private ExtractionExecutionStatus status;

    @Column(name = "requested_models", columnDefinition = "TEXT")
    private String requestedModels;

    @Column(name = "requested_approaches", columnDefinition = "TEXT")
    private String requestedApproaches;

    @Column(name = "total_results")
    private Integer totalResults;

    @Column(name = "successful_results")
    private Integer successfulResults;

    @Column(name = "failed_results")
    private Integer failedResults;

    @Column(name = "started_at", nullable = false)
    private LocalDateTime startedAt;

    @Column(name = "completed_at")
    private LocalDateTime completedAt;
}
