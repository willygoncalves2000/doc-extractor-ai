package com.willy.tcc.doc_extractor_ai.controller;

import com.willy.tcc.doc_extractor_ai.dto.DocumentResponse;
import com.willy.tcc.doc_extractor_ai.dto.DocumentUploadResponse;
import com.willy.tcc.doc_extractor_ai.mapper.DocumentMapper;
import com.willy.tcc.doc_extractor_ai.service.DocumentService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/documents")
@RequiredArgsConstructor
public class DocumentController {

    private final DocumentService service;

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
}
