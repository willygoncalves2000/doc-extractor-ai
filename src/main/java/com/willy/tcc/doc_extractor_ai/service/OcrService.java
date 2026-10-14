package com.willy.tcc.doc_extractor_ai.service;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.willy.tcc.doc_extractor_ai.entity.Document;
import com.willy.tcc.doc_extractor_ai.entity.DocumentOcrCache;
import com.willy.tcc.doc_extractor_ai.enums.OcrCoordinatesFormat;
import com.willy.tcc.doc_extractor_ai.enums.OcrProvider;
import com.willy.tcc.doc_extractor_ai.exception.BadRequestException;
import com.willy.tcc.doc_extractor_ai.ocr.GoogleVisionOcrEngine;
import com.willy.tcc.doc_extractor_ai.ocr.OcrPreparedContent;
import com.willy.tcc.doc_extractor_ai.ocr.OcrResult;
import com.willy.tcc.doc_extractor_ai.repository.DocumentOcrCacheRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.UUID;

/**
 * Fachada de OCR usada pelas strategies da extracao.
 *
 * Ela permite alternar entre PDFBox e Google Vision sem mudar o fluxo da LLM.
 * Assim, OCR_TEXT e OCR_WITH_COORDINATES nao precisam saber qual biblioteca
 * extraiu o texto; elas apenas pedem o formato de entrada que precisam.
 *
 * Quando usamos GOOGLE_VISION, o resultado e salvo em cache. Isso evita pagar
 * duas chamadas de OCR para o mesmo documento quando a execução pede OCR_TEXT e
 * OCR_WITH_COORDINATES.
 */
@Service
@RequiredArgsConstructor
public class OcrService {

    private final PdfTextExtractionService pdfTextExtractionService;
    private final GoogleVisionOcrEngine googleVisionOcrEngine;
    private final DocumentOcrCacheRepository cacheRepository;
    private final ObjectMapper objectMapper;
    private final OcrLayoutTextBuilder ocrLayoutTextBuilder;
    private final OcrFieldCandidateBuilder ocrFieldCandidateBuilder;
    private final OcrCompactTokenTextBuilder ocrCompactTokenTextBuilder;

    @Value("${app.ocr.provider:PDFBOX}")
    private OcrProvider provider;

    @Value("${app.ocr.coordinates.format:LAYOUT_TEXT}")
    private OcrCoordinatesFormat coordinatesFormat;

    /**
     * Retorna texto corrido para a abordagem OCR_TEXT.
     *
     * Com GOOGLE_VISION, fazemos OCR visual real. Com PDFBOX, lemos apenas a
     * camada textual embutida do PDF.
     */
    public OcrPreparedContent extractText(Document document) {
        if (provider == OcrProvider.GOOGLE_VISION) {
            CachedOcr cachedOcr = getOrCreateGoogleVisionCache(document);
            return new OcrPreparedContent(cachedOcr.cache().getPlainText(), provider, cachedOcr.cacheHit());
        }

        ensurePdfBoxCompatible(document);
        return new OcrPreparedContent(
                pdfTextExtractionService.extractText(document.getFilePath()),
                provider,
                null
        );
    }

    /**
     * Retorna texto com informacao de coordenadas para OCR_WITH_COORDINATES.
     *
     * O cache continua guardando os tokens crus em JSON. Na hora de preparar o
     * input, podemos enviar o JSON bruto antigo ou um texto de layout agrupado,
     * controlado por app.ocr.coordinates.format.
     */
    public OcrPreparedContent extractTextWithCoordinates(Document document) {
        if (provider == OcrProvider.GOOGLE_VISION) {
            CachedOcr cachedOcr = getOrCreateGoogleVisionCache(document);
            return new OcrPreparedContent(
                    formatCoordinates(cachedOcr.cache().getTokensJson()),
                    provider,
                    cachedOcr.cacheHit()
            );
        }

        ensurePdfBoxCompatible(document);
        return new OcrPreparedContent(
                formatCoordinates(pdfTextExtractionService.extractTextWithCoordinates(document.getFilePath())),
                provider,
                null
        );
    }

    /**
     * Reaproveita o OCR salvo ou chama o Google Vision apenas quando ainda nao
     * existe cache para o documento.
     */
    private CachedOcr getOrCreateGoogleVisionCache(Document document) {
        return cacheRepository.findFirstByDocumentIdAndProviderOrderByCreatedAtDesc(
                        document.getId(),
                        OcrProvider.GOOGLE_VISION
                )
                .map(cache -> new CachedOcr(cache, true))
                .orElseGet(() -> new CachedOcr(createGoogleVisionCache(document), false));
    }

    private DocumentOcrCache createGoogleVisionCache(Document document) {
        OcrResult result = googleVisionOcrEngine.extract(document.getFilePath(), document.getContentType());

        DocumentOcrCache cache = DocumentOcrCache.builder()
                .id(UUID.randomUUID())
                .document(document)
                .provider(OcrProvider.GOOGLE_VISION)
                .contentType(document.getContentType())
                .plainText(result.plainText())
                .tokensJson(toJson(result))
                .createdAt(LocalDateTime.now())
                .build();

        return cacheRepository.save(cache);
    }

    /**
     * Evita usar PDFBox em imagem.
     *
     * PDFBox nao e OCR visual; ele so entende PDFs e apenas quando ha texto
     * embutido ou posicoes textuais extraiveis.
     */
    private void ensurePdfBoxCompatible(Document document) {
        if (!"application/pdf".equals(document.getContentType())) {
            throw new BadRequestException("O provider PDFBOX suporta apenas arquivos PDF");
        }
    }

    /**
     * Serializa tokens para o mesmo formato salvo em preparedInput.
     */
    private String toJson(OcrResult result) {
        try {
            return objectMapper.writeValueAsString(result.tokens());
        } catch (JsonProcessingException exception) {
            throw new BadRequestException("Nao foi possivel serializar tokens de OCR");
        }
    }

    /**
     * Ponto de rollback do formato de coordenadas.
     *
     * RAW_JSON retorna exatamente o formato antigo. LAYOUT_TEXT usa linhas
     * reconstruidas por coordenadas, mais legiveis para LLMs locais e mais barato
     * para provedores cloud.
     */
    private String formatCoordinates(String tokensJson) {
        if (coordinatesFormat == OcrCoordinatesFormat.RAW_JSON) {
            return tokensJson;
        }

        if (coordinatesFormat == OcrCoordinatesFormat.COMPACT_TOKENS) {
            return ocrCompactTokenTextBuilder.build(tokensJson);
        }

        String fieldCandidates = ocrFieldCandidateBuilder.build(tokensJson);
        String layoutText = ocrLayoutTextBuilder.build(tokensJson);

        if (fieldCandidates.isBlank()) {
            return layoutText;
        }

        return """
                %s

                Layout complementar:
                %s
                """.formatted(fieldCandidates, layoutText).trim();
    }

    private record CachedOcr(DocumentOcrCache cache, boolean cacheHit) {
    }
}
