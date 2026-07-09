package com.willy.tcc.doc_extractor_ai.entity;

import com.willy.tcc.doc_extractor_ai.enums.ExtractionApproach;
import com.willy.tcc.doc_extractor_ai.enums.ExtractionInputType;
import com.willy.tcc.doc_extractor_ai.enums.ExtractionResultStatus;
import com.willy.tcc.doc_extractor_ai.enums.LlmModel;
import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDateTime;
import java.util.UUID;

@Entity
@Table(name = "extraction_result")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ExtractionResult {

    @Id
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "document_id", nullable = false)
    private Document document;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "execution_id")
    private ExtractionExecution execution;

    @Enumerated(EnumType.STRING)
    @Column(name = "model", nullable = false)
    private LlmModel model;

    @Enumerated(EnumType.STRING)   // Para salvar no banco o texto em vez de numero do index
    @Column(name = "approach", nullable = false)
    private ExtractionApproach approach;

    @Enumerated(EnumType.STRING)
    @Column(name = "status")
    private ExtractionResultStatus status;

    @Enumerated(EnumType.STRING)
    @Column(name = "input_type")
    private ExtractionInputType inputType;

    @Column(name = "prompt", columnDefinition = "TEXT")
    private String prompt;

    @Column(name = "prepared_input", columnDefinition = "TEXT")
    private String preparedInput;

    @Column(name = "prepared_input_preview", columnDefinition = "TEXT")
    private String preparedInputPreview;

    @Column(name = "prepared_input_size")
    private Integer preparedInputSize;

    @Column(name = "result_json", columnDefinition = "TEXT")
    private String resultJson;

    @Column(name = "error_message", columnDefinition = "TEXT")
    private String errorMessage;

    @Column(name = "response_time_ms")
    private Integer responseTimeMs;

    @Column(name = "created_at")
    private LocalDateTime createdAt;
}
