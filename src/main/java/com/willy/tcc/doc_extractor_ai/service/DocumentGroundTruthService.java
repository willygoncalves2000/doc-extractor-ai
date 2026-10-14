package com.willy.tcc.doc_extractor_ai.service;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.willy.tcc.doc_extractor_ai.dto.DocumentGroundTruthCreateRequest;
import com.willy.tcc.doc_extractor_ai.dto.DocumentGroundTruthResponse;
import com.willy.tcc.doc_extractor_ai.entity.Document;
import com.willy.tcc.doc_extractor_ai.entity.DocumentGroundTruth;
import com.willy.tcc.doc_extractor_ai.enums.DocumentType;
import com.willy.tcc.doc_extractor_ai.exception.BadRequestException;
import com.willy.tcc.doc_extractor_ai.mapper.DocumentGroundTruthMapper;
import com.willy.tcc.doc_extractor_ai.repository.DocumentGroundTruthRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

/**
 * Serviço de gabaritos manuais dos documentos.
 *
 * O DocumentGroundTruth representa a referência criada manualmente para avaliar
 * se uma extração encontrou os dados corretos. O JSON fica flexível para suportar
 * vários tipos de documento sem modelar tabelas específicas para cada domínio.
 */
@Service
@RequiredArgsConstructor
public class DocumentGroundTruthService {

    private final DocumentService documentService;
    private final DocumentGroundTruthRepository repository;
    private final ObjectMapper objectMapper;

    /**
     * Cadastra um gabarito para um documento existente.
     */
    public DocumentGroundTruthResponse create(UUID documentId, DocumentGroundTruthCreateRequest request) {
        return create(documentId, null, request);
    }

    /** Cadastra um gabarito associado ao tipo quando ele e conhecido. */
    public DocumentGroundTruthResponse create(
            UUID documentId,
            DocumentType documentType,
            DocumentGroundTruthCreateRequest request
    ) {
        Document document = documentService.findById(documentId);
        String normalizedJson = normalizeJson(request);
        LocalDateTime now = LocalDateTime.now();

        DocumentGroundTruth groundTruth = DocumentGroundTruth.builder()
                .id(UUID.randomUUID())
                .document(document)
                .documentType(documentType)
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
        if (request.groundTruthJson() == null || request.groundTruthJson().isEmpty()) {
            throw new BadRequestException("Gabarito deve informar um JSON valido");
        }

        try {
            // Salva o JSON em uma forma compacta; a resposta volta como Map.
            return objectMapper.writeValueAsString(request.groundTruthJson());
        } catch (JsonProcessingException exception) {
            throw new BadRequestException("Nao foi possivel processar o JSON do gabarito");
        }
    }
}
