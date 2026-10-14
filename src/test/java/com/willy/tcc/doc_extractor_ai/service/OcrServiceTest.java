package com.willy.tcc.doc_extractor_ai.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.willy.tcc.doc_extractor_ai.entity.Document;
import com.willy.tcc.doc_extractor_ai.entity.DocumentOcrCache;
import com.willy.tcc.doc_extractor_ai.enums.OcrProvider;
import com.willy.tcc.doc_extractor_ai.ocr.GoogleVisionOcrEngine;
import com.willy.tcc.doc_extractor_ai.ocr.OcrResult;
import com.willy.tcc.doc_extractor_ai.ocr.OcrToken;
import com.willy.tcc.doc_extractor_ai.repository.DocumentOcrCacheRepository;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicReference;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class OcrServiceTest {

    private final PdfTextExtractionService pdfTextExtractionService = mock(PdfTextExtractionService.class);
    private final GoogleVisionOcrEngine googleVisionOcrEngine = mock(GoogleVisionOcrEngine.class);
    private final DocumentOcrCacheRepository cacheRepository = mock(DocumentOcrCacheRepository.class);
    private final OcrService service = new OcrService(
            pdfTextExtractionService,
            googleVisionOcrEngine,
            cacheRepository,
            new ObjectMapper(),
            new OcrLayoutTextBuilder(new ObjectMapper()),
            new OcrFieldCandidateBuilder(new ObjectMapper()),
            new OcrCompactTokenTextBuilder(new ObjectMapper())
    );

    @Test
    void shouldReuseGoogleVisionCacheForTextAndCoordinates() {
        ReflectionTestUtils.setField(service, "provider", OcrProvider.GOOGLE_VISION);

        UUID documentId = UUID.randomUUID();
        Document document = Document.builder()
                .id(documentId)
                .filePath("uploads/document.pdf")
                .contentType("application/pdf")
                .build();

        OcrResult result = new OcrResult(
                "NOME\nRENATO BRUNO TAVARES",
                List.of(
                        new OcrToken(1, "NOME", 80, 126, 40, 10, 0.99),
                        new OcrToken(1, "RENATO", 129, 126, 77, 23, 0.99)
                )
        );
        AtomicReference<DocumentOcrCache> savedCache = new AtomicReference<>();

        when(cacheRepository.findFirstByDocumentIdAndProviderOrderByCreatedAtDesc(
                documentId,
                OcrProvider.GOOGLE_VISION
        )).thenAnswer(invocation -> Optional.ofNullable(savedCache.get()));
        when(googleVisionOcrEngine.extract(document.getFilePath(), document.getContentType())).thenReturn(result);
        when(cacheRepository.save(any(DocumentOcrCache.class))).thenAnswer(invocation -> {
            DocumentOcrCache cache = invocation.getArgument(0);
            savedCache.set(cache);
            return cache;
        });

        var plainText = service.extractText(document);
        var layoutText = service.extractTextWithCoordinates(document);

        assertThat(plainText.content()).isEqualTo("NOME\nRENATO BRUNO TAVARES");
        assertThat(plainText.cacheHit()).isFalse();
        assertThat(layoutText.content())
                .contains("Candidatos por campo")
                .contains("Layout complementar")
                .contains("Pagina 1")
                .contains("RENATO");
        assertThat(layoutText.cacheHit()).isTrue();
        verify(googleVisionOcrEngine, times(1)).extract(document.getFilePath(), document.getContentType());
        verify(cacheRepository, times(1)).save(any(DocumentOcrCache.class));
    }
}
