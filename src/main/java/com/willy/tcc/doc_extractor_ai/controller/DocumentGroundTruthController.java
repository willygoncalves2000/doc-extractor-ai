package com.willy.tcc.doc_extractor_ai.controller;

import com.willy.tcc.doc_extractor_ai.dto.DocumentGroundTruthCreateRequest;
import com.willy.tcc.doc_extractor_ai.dto.DocumentGroundTruthResponse;
import com.willy.tcc.doc_extractor_ai.service.DocumentGroundTruthService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/documents/{documentId}/ground-truths")
@RequiredArgsConstructor
public class DocumentGroundTruthController {

    private final DocumentGroundTruthService service;

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public DocumentGroundTruthResponse create(
            @PathVariable UUID documentId,
            @Valid @RequestBody DocumentGroundTruthCreateRequest request
    ) {
        return service.create(documentId, request);
    }

    @GetMapping
    public List<DocumentGroundTruthResponse> listByDocument(@PathVariable UUID documentId) {
        return service.listByDocument(documentId);
    }
}
