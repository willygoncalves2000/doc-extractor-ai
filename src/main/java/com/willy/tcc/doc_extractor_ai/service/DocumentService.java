package com.willy.tcc.doc_extractor_ai.service;

import com.willy.tcc.doc_extractor_ai.entity.Document;
import com.willy.tcc.doc_extractor_ai.repository.DocumentRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class DocumentService {

    private final DocumentRepository repository;

    public Document save(String fileName, String filePath) {

        Document document = Document.builder()
                .id(UUID.randomUUID())
                .name(fileName)
                .filePath(filePath)
                .createdAt(LocalDateTime.now())
                .build();

        return repository.save(document);
    }
}