package com.willy.tcc.doc_extractor_ai.controller;

import com.willy.tcc.doc_extractor_ai.dto.DocumentGroundTruthImportResponse;
import com.willy.tcc.doc_extractor_ai.enums.DocumentType;
import com.willy.tcc.doc_extractor_ai.service.DocumentGroundTruthImportService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

/** Endpoint para importar em lote os gabaritos de um tipo de documento. */
@RestController
@RequestMapping("/ground-truths")
@RequiredArgsConstructor
public class DocumentGroundTruthImportController {

    private final DocumentGroundTruthImportService importService;

    @PostMapping("/import/{documentType}")
    public DocumentGroundTruthImportResponse importCsv(
            @PathVariable DocumentType documentType,
            @RequestParam("file") MultipartFile file
    ) {
        return importService.importCsv(documentType, file);
    }
}
