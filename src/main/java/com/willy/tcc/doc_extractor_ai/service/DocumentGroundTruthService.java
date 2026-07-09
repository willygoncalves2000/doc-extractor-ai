package com.willy.tcc.doc_extractor_ai.service;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.willy.tcc.doc_extractor_ai.dto.DocumentGroundTruthCreateRequest;
import com.willy.tcc.doc_extractor_ai.dto.DocumentGroundTruthResponse;
import com.willy.tcc.doc_extractor_ai.entity.Document;
import com.willy.tcc.doc_extractor_ai.entity.DocumentGroundTruth;
import com.willy.tcc.doc_extractor_ai.exception.BadRequestException;
import com.willy.tcc.doc_extractor_ai.mapper.DocumentGroundTruthMapper;
import com.willy.tcc.doc_extractor_ai.repository.DocumentGroundTruthRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class DocumentGroundTruthService {

    private final DocumentService documentService;
    private final DocumentGroundTruthRepository repository;
    private final ObjectMapper objectMapper;

    public DocumentGroundTruthResponse create(UUID documentId, DocumentGroundTruthCreateRequest request) {
        Document document = documentService.findById(documentId);
        String normalizedJson = normalizeJson(request);
        LocalDateTime now = LocalDateTime.now();

        DocumentGroundTruth groundTruth = DocumentGroundTruth.builder()
                .id(UUID.randomUUID())
                .document(document)
                .name(request.name().trim())
                .description(request.description())
                .groundTruthJson(normalizedJson)
                .createdAt(now)
                .updatedAt(now)
                .build();

        return DocumentGroundTruthMapper.toResponse(repository.save(groundTruth), objectMapper);
    }

    public List<DocumentGroundTruthResponse> listByDocument(UUID documentId) {
        documentService.findById(documentId);

        return repository.findByDocumentIdOrderByCreatedAtDesc(documentId)
                .stream()
                .map(groundTruth -> DocumentGroundTruthMapper.toResponse(groundTruth, objectMapper))
                .toList();
    }

    private String normalizeJson(DocumentGroundTruthCreateRequest request) {
        if (request.groundTruthJson() == null || request.groundTruthJson().isNull()) {
            throw new BadRequestException("Gabarito deve informar um JSON valido");
        }

        if (!request.groundTruthJson().isObject()) {
            throw new BadRequestException("Gabarito deve ser um objeto JSON");
        }

        try {
            return objectMapper.writeValueAsString(request.groundTruthJson());
        } catch (JsonProcessingException exception) {
            throw new BadRequestException("Nao foi possivel processar o JSON do gabarito");
        }
    }
}
