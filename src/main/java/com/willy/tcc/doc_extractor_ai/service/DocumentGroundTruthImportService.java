package com.willy.tcc.doc_extractor_ai.service;

import com.willy.tcc.doc_extractor_ai.dto.DocumentGroundTruthCreateRequest;
import com.willy.tcc.doc_extractor_ai.dto.DocumentGroundTruthImportResponse;
import com.willy.tcc.doc_extractor_ai.dto.DocumentGroundTruthImportRowResponse;
import com.willy.tcc.doc_extractor_ai.dto.DocumentGroundTruthResponse;
import com.willy.tcc.doc_extractor_ai.entity.Document;
import com.willy.tcc.doc_extractor_ai.enums.DocumentType;
import com.willy.tcc.doc_extractor_ai.exception.BadRequestException;
import com.willy.tcc.doc_extractor_ai.exception.ResourceNotFoundException;
import com.willy.tcc.doc_extractor_ai.profile.ExtractionProfile;
import com.willy.tcc.doc_extractor_ai.profile.ExtractionProfileService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/** Importa gabaritos CSV, localizando documentos pelo nome original do upload. */
@Service
@RequiredArgsConstructor
public class DocumentGroundTruthImportService {

    private static final String FILE_NAME_COLUMN = "sourceFileName";

    private final CsvRecordParser csvRecordParser;
    private final DocumentService documentService;
    private final DocumentGroundTruthService groundTruthService;
    private final ExtractionProfileService profileService;

    public DocumentGroundTruthImportResponse importCsv(DocumentType documentType, MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw new BadRequestException("Selecione um arquivo CSV valido");
        }

        List<List<String>> records;
        try {
            records = csvRecordParser.parse(new String(file.getBytes(), StandardCharsets.UTF_8));
        } catch (IOException exception) {
            throw new BadRequestException("Nao foi possivel ler o arquivo CSV");
        }
        if (records.size() < 2) {
            throw new BadRequestException("O CSV possui cabecalho, mas nao possui gabaritos para importar");
        }

        ExtractionProfile profile = profileService.resolve(documentType);
        Map<String, Integer> columns = validateHeader(records.getFirst(), profile);
        List<DocumentGroundTruthImportRowResponse> results = new ArrayList<>();
        Set<String> seenFileNames = new HashSet<>();
        int createdRows = 0;

        for (int index = 1; index < records.size(); index++) {
            int rowNumber = index + 1;
            List<String> values = records.get(index);
            String fileName = read(values, columns.get(FILE_NAME_COLUMN));

            try {
                if (values.size() != columns.size()) {
                    throw new BadRequestException("Quantidade de colunas diferente do cabecalho");
                }
                if (!StringUtils.hasText(fileName)) {
                    throw new BadRequestException("sourceFileName nao pode ficar vazio");
                }
                String uniqueName = fileName.toLowerCase(Locale.ROOT);
                if (!seenFileNames.add(uniqueName)) {
                    throw new BadRequestException("sourceFileName repetido neste CSV");
                }

                Document document = documentService.findByOriginalFileName(fileName);
                Map<String, Object> truthData = readGroundTruth(values, columns, profile);
                DocumentGroundTruthResponse created = groundTruthService.create(
                        document.getId(),
                        documentType,
                        new DocumentGroundTruthCreateRequest(
                                "Gabarito - " + fileName,
                                "Importado via CSV",
                                truthData
                        )
                );
                createdRows++;
                results.add(new DocumentGroundTruthImportRowResponse(
                        rowNumber, fileName, "CREATED", document.getId(), created.id(), "Gabarito cadastrado"
                ));
            } catch (BadRequestException | ResourceNotFoundException exception) {
                results.add(new DocumentGroundTruthImportRowResponse(
                        rowNumber, fileName, "FAILED", null, null, exception.getMessage()
                ));
            }
        }

        return new DocumentGroundTruthImportResponse(
                documentType,
                results.size(),
                createdRows,
                results.size() - createdRows,
                List.copyOf(results)
        );
    }

    private Map<String, Integer> validateHeader(List<String> header, ExtractionProfile profile) {
        Map<String, Integer> columns = new HashMap<>();
        for (int index = 0; index < header.size(); index++) {
            String name = header.get(index).trim();
            if (columns.putIfAbsent(name, index) != null) {
                throw new BadRequestException("Cabecalho CSV possui coluna duplicada: " + name);
            }
        }

        Set<String> expected = new HashSet<>();
        expected.add(FILE_NAME_COLUMN);
        profile.fields().forEach(field -> expected.add(field.key()));
        if (!columns.keySet().equals(expected)) {
            throw new BadRequestException(
                    "Cabecalho invalido para " + profile.documentType() + ". Colunas esperadas: " + String.join(", ", expected)
            );
        }
        return columns;
    }

    private Map<String, Object> readGroundTruth(
            List<String> values,
            Map<String, Integer> columns,
            ExtractionProfile profile
    ) {
        Map<String, Object> result = new HashMap<>();
        profile.fields().forEach(field -> {
            String value = read(values, columns.get(field.key()));
            result.put(field.key(), StringUtils.hasText(value) ? value.trim() : null);
        });
        return result;
    }

    private String read(List<String> values, Integer index) {
        return index == null || index >= values.size() ? "" : values.get(index).trim();
    }
}
