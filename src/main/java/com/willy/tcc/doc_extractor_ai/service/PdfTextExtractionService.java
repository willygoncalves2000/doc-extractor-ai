package com.willy.tcc.doc_extractor_ai.service;

import com.willy.tcc.doc_extractor_ai.exception.BadRequestException;
import org.apache.pdfbox.Loader;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.text.PDFTextStripper;
import org.apache.pdfbox.text.TextPosition;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.io.File;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.util.List;
import java.util.Locale;

/**
 * Extrai conteúdo textual de PDFs usando Apache PDFBox.
 *
 * Este serviço sustenta as abordagens OCR_TEXT e OCR_WITH_COORDINATES.
 * Na prática, para PDFs com camada textual, usamos o texto embutido no arquivo;
 * para PDFs escaneados puros, uma etapa futura poderá integrar OCR real por imagem.
 */
@Service
@RequiredArgsConstructor
public class PdfTextExtractionService {

    private final TextNormalizationService textNormalizationService;

    /**
     * Extrai texto corrido do PDF, usado na abordagem OCR_TEXT.
     */
    public String extractText(String filePath) {
        try (PDDocument document = loadDocument(filePath)) {
            PDFTextStripper stripper = new PDFTextStripper();
            String text = textNormalizationService.normalize(stripper.getText(document).trim());

            if (text.isBlank()) {
                return "Nenhum texto extraivel foi encontrado na camada textual do PDF.";
            }

            return text;
        } catch (IOException exception) {
            throw new UncheckedIOException("Nao foi possivel extrair texto do PDF", exception);
        }
    }

    public String extractTextWithCoordinates(String filePath) {
        try (PDDocument document = loadDocument(filePath)) {
            CoordinateTextStripper stripper = new CoordinateTextStripper(textNormalizationService);
            stripper.getText(document);
            return stripper.toJson();
        } catch (IOException exception) {
            throw new UncheckedIOException("Nao foi possivel extrair texto com coordenadas do PDF", exception);
        }
    }

    private PDDocument loadDocument(String filePath) throws IOException {
        File file = new File(filePath);

        if (!file.exists() || !file.isFile()) {
            throw new BadRequestException("Arquivo do documento nao encontrado");
        }

        return Loader.loadPDF(file);
    }

    /**
     * PDFTextStripper customizado para capturar texto e caixa aproximada de cada trecho.
     * O resultado vira JSON para que a LLM consiga usar layout e proximidade visual.
     */
    private static class CoordinateTextStripper extends PDFTextStripper {

        private final StringBuilder json = new StringBuilder("[");
        private final TextNormalizationService textNormalizationService;
        private boolean first = true;

        private CoordinateTextStripper(TextNormalizationService textNormalizationService) throws IOException {
            this.textNormalizationService = textNormalizationService;
            setSortByPosition(true);
        }

        @Override
        protected void writeString(String text, List<TextPosition> textPositions) {
            String cleanText = textNormalizationService.normalize(text == null ? "" : text.trim());

            if (cleanText.isBlank() || textPositions.isEmpty()) {
                return;
            }

            float minX = Float.MAX_VALUE;
            float minY = Float.MAX_VALUE;
            float maxX = 0;
            float maxY = 0;

            // Calcula uma caixa envolvente simples a partir das posições dos caracteres.
            for (TextPosition position : textPositions) {
                minX = Math.min(minX, position.getXDirAdj());
                minY = Math.min(minY, position.getYDirAdj());
                maxX = Math.max(maxX, position.getXDirAdj() + position.getWidthDirAdj());
                maxY = Math.max(maxY, position.getYDirAdj() + position.getHeightDir());
            }

            if (!first) {
                json.append(',');
            }

            first = false;
            json.append('{')
                    .append("\"page\":").append(getCurrentPageNo()).append(',')
                    .append("\"text\":\"").append(escapeJson(cleanText)).append("\",")
                    .append("\"x\":").append(format(minX)).append(',')
                    .append("\"y\":").append(format(minY)).append(',')
                    .append("\"width\":").append(format(maxX - minX)).append(',')
                    .append("\"height\":").append(format(maxY - minY))
                    .append('}');
        }

        private String toJson() {
            if (first) {
                return "[]";
            }

            return json.append(']').toString();
        }

        private String format(float value) {
            return String.format(Locale.US, "%.2f", value);
        }

        private String escapeJson(String value) {
            return value
                    .replace("\\", "\\\\")
                    .replace("\"", "\\\"")
                    .replace("\r", "\\r")
                    .replace("\n", "\\n");
        }
    }
}
