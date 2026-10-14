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
import java.util.Map;
import java.util.List;
import java.util.UUID;

/**
 * Serviço responsável pelo ciclo de vida dos documentos enviados.
 *
 * Nesta etapa do MVP, o documento é validado como PDF, salvo no disco local
 * e registrado no banco para que as extrações posteriores consigam localizar o arquivo.
 */
@Service
@RequiredArgsConstructor
public class DocumentService {

    private static final Map<String, String> SUPPORTED_CONTENT_TYPES = Map.of(
            "application/pdf", ".pdf",
            "image/jpeg", ".jpg",
            "image/png", ".png",
            "image/tiff", ".tiff",
            "image/gif", ".gif",
            "image/bmp", ".bmp",
            "image/webp", ".webp"
    );

    private final DocumentRepository repository;

    @Value("${app.storage.upload-dir:uploads}")
    private String uploadDir;

    /**
     * Salva o arquivo físico e cria o registro lógico do documento.
     */
    public Document save(MultipartFile file) {
        validateSupportedFile(file);

        String originalFileName = sanitizeOriginalFileName(file.getOriginalFilename());
        String storedFileName = UUID.randomUUID() + resolveStoredExtension(file);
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

    /** Localiza pelo nome original enviado no upload e rejeita nomes ambiguos. */
    public Document findByOriginalFileName(String originalFileName) {
        List<Document> matches = repository.findByNameIgnoreCase(originalFileName.trim());

        if (matches.isEmpty()) {
            throw new ResourceNotFoundException("Documento nao encontrado: " + originalFileName);
        }
        if (matches.size() > 1) {
            throw new BadRequestException("Mais de um documento possui o nome: " + originalFileName);
        }

        return matches.getFirst();
    }

    public List<Document> findAll() {
        return repository.findAll();
    }

    private void validateSupportedFile(MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw new BadRequestException("Arquivo nao informado ou vazio");
        }

        String originalFileName = sanitizeOriginalFileName(file.getOriginalFilename());
        String contentType = file.getContentType();
        String expectedExtension = SUPPORTED_CONTENT_TYPES.get(contentType);

        // A dupla validação reduz o risco de aceitar um arquivo não PDF com extensão falsa.
        if (expectedExtension == null) {
            throw new BadRequestException("Apenas arquivos PDF ou imagens suportadas sao permitidos");
        }

        if (!hasCompatibleExtension(originalFileName, contentType)) {
            throw new BadRequestException("Extensao do arquivo nao combina com o Content-Type informado");
        }
    }

    private String resolveStoredExtension(MultipartFile file) {
        return SUPPORTED_CONTENT_TYPES.get(file.getContentType());
    }

    private boolean hasCompatibleExtension(String originalFileName, String contentType) {
        String lowerFileName = originalFileName.toLowerCase();

        return switch (contentType) {
            case "application/pdf" -> lowerFileName.endsWith(".pdf");
            case "image/jpeg" -> lowerFileName.endsWith(".jpg") || lowerFileName.endsWith(".jpeg");
            case "image/png" -> lowerFileName.endsWith(".png");
            case "image/tiff" -> lowerFileName.endsWith(".tif") || lowerFileName.endsWith(".tiff");
            case "image/gif" -> lowerFileName.endsWith(".gif");
            case "image/bmp" -> lowerFileName.endsWith(".bmp");
            case "image/webp" -> lowerFileName.endsWith(".webp");
            default -> false;
        };
    }

    private String sanitizeOriginalFileName(String originalFileName) {
        String cleanFileName = StringUtils.cleanPath(originalFileName == null ? "" : originalFileName);

        // Evita path traversal e nomes vazios antes de persistir metadados do upload.
        if (!StringUtils.hasText(cleanFileName) || cleanFileName.contains("..")) {
            throw new BadRequestException("Nome de arquivo invalido");
        }

        return cleanFileName;
    }
}
