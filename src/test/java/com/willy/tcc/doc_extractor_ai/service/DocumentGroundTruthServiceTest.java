package com.willy.tcc.doc_extractor_ai.service;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.willy.tcc.doc_extractor_ai.dto.DocumentGroundTruthCreateRequest;
import com.willy.tcc.doc_extractor_ai.dto.DocumentGroundTruthResponse;
import com.willy.tcc.doc_extractor_ai.entity.Document;
import com.willy.tcc.doc_extractor_ai.entity.DocumentGroundTruth;
import com.willy.tcc.doc_extractor_ai.exception.BadRequestException;
import com.willy.tcc.doc_extractor_ai.repository.DocumentGroundTruthRepository;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class DocumentGroundTruthServiceTest {

    private final DocumentService documentService = mock(DocumentService.class);
    private final DocumentGroundTruthRepository repository = mock(DocumentGroundTruthRepository.class);
    private final ObjectMapper objectMapper = new ObjectMapper();
    private final DocumentGroundTruthService service = new DocumentGroundTruthService(
            documentService,
            repository,
            objectMapper
    );

    @Test
    void shouldCreateGroundTruthForDocument() throws Exception {
        UUID documentId = UUID.randomUUID();
        Document document = Document.builder().id(documentId).build();
        DocumentGroundTruthCreateRequest request = new DocumentGroundTruthCreateRequest(
                "Gabarito principal",
                "Criado manualmente",
                objectMapper.readValue("""
                        {
                          "documentType": "curriculo",
                          "fields": [
                            {
                              "name": "email",
                              "expectedValue": "willy@example.com"
                            }
                          ]
                        }
                        """, new TypeReference<>() {
                })
        );

        when(documentService.findById(documentId)).thenReturn(document);
        when(repository.save(any(DocumentGroundTruth.class))).thenAnswer(invocation -> invocation.getArgument(0));

        DocumentGroundTruthResponse response = service.create(documentId, request);

        assertThat(response.documentId()).isEqualTo(documentId);
        assertThat(response.name()).isEqualTo("Gabarito principal");
        assertThat(response.groundTruthJson().get("documentType")).isEqualTo("curriculo");
        assertThat(response.createdAt()).isNotNull();
        assertThat(response.updatedAt()).isNotNull();
        verify(repository).save(any(DocumentGroundTruth.class));
    }

    @Test
    void shouldRejectEmptyGroundTruthJson() {
        UUID documentId = UUID.randomUUID();
        Document document = Document.builder().id(documentId).build();
        DocumentGroundTruthCreateRequest request = new DocumentGroundTruthCreateRequest(
                "Gabarito invalido",
                null,
                Map.of()
        );

        when(documentService.findById(documentId)).thenReturn(document);

        assertThatThrownBy(() -> service.create(documentId, request))
                .isInstanceOf(BadRequestException.class)
                .hasMessageContaining("JSON valido");
    }

    @Test
    void shouldListGroundTruthsByDocument() throws Exception {
        UUID documentId = UUID.randomUUID();
        Document document = Document.builder().id(documentId).build();
        DocumentGroundTruth groundTruth = DocumentGroundTruth.builder()
                .id(UUID.randomUUID())
                .document(document)
                .name("Gabarito")
                .groundTruthJson("{\"fields\":[]}")
                .build();

        when(documentService.findById(documentId)).thenReturn(document);
        when(repository.findByDocumentIdOrderByCreatedAtDesc(documentId)).thenReturn(List.of(groundTruth));

        List<DocumentGroundTruthResponse> response = service.listByDocument(documentId);

        assertThat(response).hasSize(1);
        assertThat(response.getFirst().groundTruthJson().get("fields")).isInstanceOf(List.class);
    }
}
