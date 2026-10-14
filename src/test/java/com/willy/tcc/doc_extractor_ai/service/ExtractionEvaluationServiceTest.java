package com.willy.tcc.doc_extractor_ai.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.willy.tcc.doc_extractor_ai.dto.ExtractionEvaluationResponse;
import com.willy.tcc.doc_extractor_ai.entity.Document;
import com.willy.tcc.doc_extractor_ai.entity.DocumentGroundTruth;
import com.willy.tcc.doc_extractor_ai.entity.ExtractionResult;
import com.willy.tcc.doc_extractor_ai.enums.DocumentType;
import com.willy.tcc.doc_extractor_ai.enums.ExtractionApproach;
import com.willy.tcc.doc_extractor_ai.enums.ExtractionResultStatus;
import com.willy.tcc.doc_extractor_ai.enums.LlmModel;
import com.willy.tcc.doc_extractor_ai.enums.FieldComparisonStatus;
import com.willy.tcc.doc_extractor_ai.profile.ExtractionProfileService;
import com.willy.tcc.doc_extractor_ai.repository.DocumentGroundTruthRepository;
import com.willy.tcc.doc_extractor_ai.repository.ExtractionResultRepository;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class ExtractionEvaluationServiceTest {

    private final DocumentGroundTruthRepository groundTruthRepository = mock(DocumentGroundTruthRepository.class);
    private final ExtractionResultRepository extractionResultRepository = mock(ExtractionResultRepository.class);
    private final DocumentService documentService = mock(DocumentService.class);
    private final ObjectMapper objectMapper = new ObjectMapper();
    private final ExtractionEvaluationService service = new ExtractionEvaluationService(
            groundTruthRepository,
            extractionResultRepository,
            new ExtractionProfileService(),
            documentService,
            objectMapper
    );

    @Test
    void shouldCompareCrlvIdentifiersAndAddressProofDateUsingFieldRules() {
        UUID documentId = UUID.randomUUID();
        Document document = Document.builder().id(documentId).build();
        DocumentGroundTruth groundTruth = DocumentGroundTruth.builder()
                .document(document)
                .documentType(DocumentType.CRLV)
                .groundTruthJson("""
                        {"nome":"Empresa","cpfCnpj":"00000000000191","renavam":"00123456789",
                         "placa":"ABC1D23","chassi":"9BWZZZ377VT004251","especieTipo":"Automovel",
                         "marcaModelo":"VW Gol"}
                        """)
                .build();
        ExtractionResult result = ExtractionResult.builder()
                .id(UUID.randomUUID())
                .document(document)
                .model(LlmModel.GPT)
                .approach(ExtractionApproach.OCR_TEXT)
                .status(ExtractionResultStatus.SUCCESS)
                .resultJson("""
                        {"data":{"nome":"Empresa","cpfCnpj":"00.000.000/0001-91","renavam":"00123456789",
                         "placa":"abc-1d23","chassi":"9bwzzz377vt004251","especieTipo":"Automovel",
                         "marcaModelo":"VW Gol"}}
                        """)
                .build();

        when(groundTruthRepository.findByDocumentType(DocumentType.CRLV)).thenReturn(List.of(groundTruth));
        when(extractionResultRepository.findByDocumentIdIn(List.of(documentId))).thenReturn(List.of(result));

        ExtractionEvaluationResponse evaluation = service.evaluate(DocumentType.CRLV, null, null);

        assertThat(evaluation.resultCount()).isEqualTo(1);
        assertThat(evaluation.results().getFirst().exactMatch()).isTrue();
        assertThat(evaluation.results().getFirst().fields().values())
                .allMatch(field -> field.status() == FieldComparisonStatus.MATCH);
    }

    @Test
    void shouldCompareAddressIssueDateAndIgnoreAddressFormatting() {
        UUID documentId = UUID.randomUUID();
        Document document = Document.builder().id(documentId).build();
        DocumentGroundTruth groundTruth = DocumentGroundTruth.builder()
                .document(document)
                .documentType(DocumentType.COMPROVANTE_ENDERECO)
                .groundTruthJson("""
                        {"nome":"Maria da Silva","dataEmissao":"03-10-2026",
                         "endereco":"Rua das Flores, 123 - Centro, Formiga/MG"}
                        """)
                .build();
        ExtractionResult result = ExtractionResult.builder()
                .id(UUID.randomUUID())
                .document(document)
                .model(LlmModel.GEMINI)
                .approach(ExtractionApproach.OCR_TEXT)
                .status(ExtractionResultStatus.SUCCESS)
                .resultJson("""
                        {"data":{"nome":"Maria da Silva","dataEmissao":"2026-10-03",
                         "endereco":"RUA DAS FLORES 123 CENTRO FORMIGA MG"}}
                        """)
                .build();

        when(groundTruthRepository.findByDocumentType(DocumentType.COMPROVANTE_ENDERECO))
                .thenReturn(List.of(groundTruth));
        when(extractionResultRepository.findByDocumentIdIn(List.of(documentId))).thenReturn(List.of(result));

        ExtractionEvaluationResponse evaluation = service.evaluate(DocumentType.COMPROVANTE_ENDERECO, null, null);

        assertThat(evaluation.results().getFirst().exactMatch()).isTrue();
        assertThat(evaluation.results().getFirst().fields().values())
                .allMatch(field -> field.status() == FieldComparisonStatus.MATCH);
    }
}
