package com.willy.tcc.doc_extractor_ai.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.willy.tcc.doc_extractor_ai.dto.ExtractionMetricsResponse;
import com.willy.tcc.doc_extractor_ai.entity.Document;
import com.willy.tcc.doc_extractor_ai.entity.ExtractionExecution;
import com.willy.tcc.doc_extractor_ai.entity.ExtractionResult;
import com.willy.tcc.doc_extractor_ai.enums.ExtractionApproach;
import com.willy.tcc.doc_extractor_ai.enums.ExtractionExecutionStatus;
import com.willy.tcc.doc_extractor_ai.enums.ExtractionInputType;
import com.willy.tcc.doc_extractor_ai.enums.ExtractionResultStatus;
import com.willy.tcc.doc_extractor_ai.enums.LlmModel;
import com.willy.tcc.doc_extractor_ai.repository.ExtractionResultRepository;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class ExtractionMetricsServiceTest {

    private final DocumentService documentService = mock(DocumentService.class);
    private final ExtractionResultRepository extractionResultRepository = mock(ExtractionResultRepository.class);
    private final ExtractionMetricsService service = new ExtractionMetricsService(
            documentService,
            extractionResultRepository,
            new ObjectMapper()
    );

    @Test
    void shouldBuildMetricsForDocumentResults() {
        UUID documentId = UUID.randomUUID();
        UUID executionId = UUID.randomUUID();
        Document document = Document.builder().id(documentId).build();
        ExtractionExecution execution = ExtractionExecution.builder()
                .id(executionId)
                .document(document)
                .status(ExtractionExecutionStatus.COMPLETED)
                .build();

        when(documentService.findById(documentId)).thenReturn(document);
        when(extractionResultRepository.findByDocumentId(documentId)).thenReturn(List.of(
                ExtractionResult.builder()
                        .id(UUID.randomUUID())
                        .document(document)
                        .execution(execution)
                        .model(LlmModel.GPT)
                        .approach(ExtractionApproach.OCR_TEXT)
                        .status(ExtractionResultStatus.SUCCESS)
                        .inputType(ExtractionInputType.TEXT)
                        .preparedInputSize(1000)
                        .resultJson("""
                                {
                                  "documentType": "invoice",
                                  "documentTypeConfidence": 0.8,
                                  "summary": "Documento de teste",
                                  "fields": [
                                    {
                                      "name": "code",
                                      "label": "Codigo",
                                      "value": "ABC-123",
                                      "type": "identifier",
                                      "confidence": 0.9,
                                      "evidence": "Codigo ABC-123",
                                      "page": 1
                                    },
                                    {
                                      "name": "missing",
                                      "label": "Ausente",
                                      "value": null,
                                      "type": "text",
                                      "confidence": 0.5,
                                      "evidence": null,
                                      "page": null
                                    }
                                  ],
                                  "tables": [],
                                  "relationships": [],
                                  "warnings": ["Campo incerto"]
                                }
                                """)
                        .responseTimeMs(2500)
                        .createdAt(LocalDateTime.now())
                        .build()
        ));

        ExtractionMetricsResponse response = service.getMetrics(documentId, null);

        assertThat(response.totalResults()).isEqualTo(1);
        assertThat(response.successfulResults()).isEqualTo(1);
        assertThat(response.averageResponseTimeMs()).isEqualTo(2500.0);
        assertThat(response.groups()).hasSize(1);
        assertThat(response.results()).hasSize(1);
        assertThat(response.results().getFirst().documentType()).isEqualTo("invoice");
        assertThat(response.results().getFirst().fieldCount()).isEqualTo(2);
        assertThat(response.results().getFirst().warningCount()).isEqualTo(1);
        assertThat(response.results().getFirst().fieldsWithoutEvidence()).isEqualTo(1);
        assertThat(response.results().getFirst().fieldsWithNullValue()).isEqualTo(1);
        assertThat(response.results().getFirst().averageFieldConfidence()).isEqualTo(0.7);
        verify(documentService).findById(documentId);
    }
}
