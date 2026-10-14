package com.willy.tcc.doc_extractor_ai.controller;

import com.willy.tcc.doc_extractor_ai.dto.DocumentResponse;
import com.willy.tcc.doc_extractor_ai.dto.DocumentUploadResponse;
import com.willy.tcc.doc_extractor_ai.dto.VisualDocumentPreviewResponse;
import com.willy.tcc.doc_extractor_ai.entity.Document;
import com.willy.tcc.doc_extractor_ai.mapper.DocumentMapper;
import com.willy.tcc.doc_extractor_ai.service.DocumentService;
import com.willy.tcc.doc_extractor_ai.service.VisualDocumentMediaService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;
import java.util.UUID;

/**
 * API de documentos.
 *
 * Responsavel por receber PDFs, listar documentos cadastrados e consultar
 * metadados de um documento especifico.
 */
@RestController
@RequestMapping("/documents")
@RequiredArgsConstructor
public class DocumentController {

    private final DocumentService service;
    private final VisualDocumentMediaService visualDocumentMediaService;

    /**
     * Faz upload de um PDF e cria o registro do documento.
     */
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public DocumentUploadResponse upload(@RequestParam("file") MultipartFile file) {
        return DocumentMapper.toUploadResponse(service.save(file));
    }

    @GetMapping
    public List<DocumentResponse> list() {
        return service.findAll()
                .stream()
                .map(DocumentMapper::toResponse)
                .toList();
    }

    @GetMapping("/{documentId}")
    public DocumentResponse findById(@PathVariable UUID documentId) {
        return DocumentMapper.toResponse(service.findById(documentId));
    }

    /**
     * Gera imagens de debug iguais as usadas no RAW_DOCUMENT visual local.
     */
    @GetMapping("/{documentId}/visual-preview")
    public VisualDocumentPreviewResponse exportVisualPreview(@PathVariable UUID documentId) {
        Document document = service.findById(documentId);
        return visualDocumentMediaService.exportPreviewImages(document);
    }
}
