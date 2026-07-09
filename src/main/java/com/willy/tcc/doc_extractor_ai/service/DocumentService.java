package com.willy.tcc.doc_extractor_ai.service;

import com.willy.tcc.doc_extractor_ai.entity.Document;
import com.willy.tcc.doc_extractor_ai.exception.BadRequestException;
import com.willy.tcc.doc_extractor_ai.exception.ResourceNotFoundException;
import com.willy.tcc.doc_extractor_ai.repository.DocumentRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class DocumentService {

    private static final String PDF_CONTENT_TYPE = "application/pdf";

    private final DocumentRepository repository;

    @Value("${app.storage.upload-dir:uploads}")
    private String uploadDir;

    public Document save(MultipartFile file) {
        validatePdf(file);

        String originalFileName = sanitizeOriginalFileName(file.getOriginalFilename());
        String storedFileName = UUID.randomUUID() + ".pdf";
        Path uploadPath = Path.of(uploadDir).toAbsolutePath().normalize();
        Path targetPath = uploadPath.resolve(storedFileName).normalize();

        if (!targetPath.startsWith(uploadPath)) {
            throw new BadRequestException("Nome de arquivo invalido");
        }

        try {
            Files.createDirectories(uploadPath);
            Files.copy(file.getInputStream(), targetPath, StandardCopyOption.REPLACE_EXISTING);
        } catch (IOException exception) {
            throw new UncheckedIOException("Nao foi possivel salvar o arquivo", exception);
        }

        Document document = Document.builder()
                .id(UUID.randomUUID())
                .name(originalFileName)
                .storedFileName(storedFileName)
                .filePath(targetPath.toString())
                .contentType(file.getContentType())
                .sizeBytes(file.getSize())
                .createdAt(LocalDateTime.now())
                .build();

        return repository.save(document);
    }

    public Document findById(UUID id) {
        return repository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Documento nao encontrado"));
    }

    public List<Document> findAll() {
        return repository.findAll();
    }

    private void validatePdf(MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw new BadRequestException("Arquivo nao informado ou vazio");
        }

        String originalFileName = sanitizeOriginalFileName(file.getOriginalFilename());
        boolean hasPdfExtension = originalFileName.toLowerCase().endsWith(".pdf");
        boolean hasPdfContentType = PDF_CONTENT_TYPE.equals(file.getContentType());

        if (!hasPdfExtension || !hasPdfContentType) {
            throw new BadRequestException("Apenas arquivos PDF sao permitidos");
        }
    }

    private String sanitizeOriginalFileName(String originalFileName) {
        String cleanFileName = StringUtils.cleanPath(originalFileName == null ? "" : originalFileName);

        if (!StringUtils.hasText(cleanFileName) || cleanFileName.contains("..")) {
            throw new BadRequestException("Nome de arquivo invalido");
        }

        return cleanFileName;
    }
}
