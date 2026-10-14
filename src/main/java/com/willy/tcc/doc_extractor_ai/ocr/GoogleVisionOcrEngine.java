package com.willy.tcc.doc_extractor_ai.ocr;

import com.google.cloud.vision.v1.AnnotateFileRequest;
import com.google.cloud.vision.v1.AnnotateImageRequest;
import com.google.cloud.vision.v1.AnnotateImageResponse;
import com.google.cloud.vision.v1.BatchAnnotateFilesRequest;
import com.google.cloud.vision.v1.BatchAnnotateFilesResponse;
import com.google.cloud.vision.v1.BatchAnnotateImagesResponse;
import com.google.cloud.vision.v1.BoundingPoly;
import com.google.cloud.vision.v1.Feature;
import com.google.cloud.vision.v1.Image;
import com.google.cloud.vision.v1.ImageAnnotatorClient;
import com.google.cloud.vision.v1.InputConfig;
import com.google.cloud.vision.v1.NormalizedVertex;
import com.google.cloud.vision.v1.Page;
import com.google.cloud.vision.v1.Paragraph;
import com.google.cloud.vision.v1.Symbol;
import com.google.cloud.vision.v1.Vertex;
import com.google.cloud.vision.v1.Word;
import com.google.cloud.vision.v1.Block;
import com.google.protobuf.ByteString;
import com.willy.tcc.doc_extractor_ai.exception.BadRequestException;
import org.apache.pdfbox.Loader;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

/**
 * Adapter do Google Cloud Vision para OCR real de imagens e PDFs pequenos.
 *
 * Esta classe concentra os detalhes da API do Google para o restante do sistema
 * continuar trabalhando com um modelo simples: texto corrido + tokens com
 * coordenadas.
 *
 * Imagens comuns usam batchAnnotateImages. PDFs, TIFFs e GIFs usam
 * batchAnnotateFiles, porque o Google trata esses formatos como arquivos
 * multipagina. Para documentos grandes, o caminho futuro e async via Cloud
 * Storage; no MVP usamos a chamada sincronona limitada a poucas paginas.
 */
@Component
public class GoogleVisionOcrEngine {

    private static final int MAX_SYNC_PDF_PAGES = 5;
    private static final String PDF_MIME_TYPE = "application/pdf";

    public OcrResult extract(String filePath, String mimeType) {
        if (!StringUtils.hasText(mimeType)) {
            throw new BadRequestException("Content-Type do documento nao informado");
        }

        try {
            if (isFileAnnotationMimeType(mimeType)) {
                return extractFile(filePath, mimeType);
            }

            if (mimeType.startsWith("image/")) {
                return extractImage(filePath);
            }

            throw new BadRequestException("Tipo de arquivo nao suportado pelo Google Vision OCR: " + mimeType);
        } catch (IOException exception) {
            throw new UncheckedIOException(buildVisionErrorMessage(exception), exception);
        } catch (RuntimeException exception) {
            if (exception instanceof BadRequestException) {
                throw exception;
            }

            throw new BadRequestException(buildVisionErrorMessage(exception));
        }
    }

    /**
     * Executa OCR para imagens como JPG, PNG, BMP e WEBP.
     *
     * O arquivo e enviado no corpo da requisicao como bytes. Isso evita depender
     * de Cloud Storage para o MVP local.
     */
    private OcrResult extractImage(String filePath) throws IOException {
        AnnotateImageRequest request = buildImageRequest(filePath);

        try (ImageAnnotatorClient client = ImageAnnotatorClient.create()) {
            BatchAnnotateImagesResponse response = client.batchAnnotateImages(List.of(request));
            AnnotateImageResponse imageResponse = response.getResponsesList().getFirst();
            validateImageResponse(imageResponse);
            return toOcrResult(List.of(imageResponse));
        }
    }

    /**
     * Executa OCR para PDF/TIFF/GIF usando a API de arquivos da Vision.
     *
     * Para PDF, limitamos as paginas no request para manter custo e tempo sob
     * controle na versao inicial do projeto.
     */
    private OcrResult extractFile(String filePath, String mimeType) throws IOException {
        AnnotateFileRequest fileRequest = buildFileRequest(filePath, mimeType);

        BatchAnnotateFilesRequest request = BatchAnnotateFilesRequest.newBuilder()
                .addRequests(fileRequest)
                .build();

        try (ImageAnnotatorClient client = ImageAnnotatorClient.create()) {
            BatchAnnotateFilesResponse response = client.batchAnnotateFiles(request);
            List<AnnotateImageResponse> imageResponses = response.getResponsesList()
                    .getFirst()
                    .getResponsesList();

            validateImageResponses(imageResponses);

            return toOcrResult(imageResponses);
        }
    }

    private AnnotateImageRequest buildImageRequest(String filePath) throws IOException {
        ByteString content = ByteString.copyFrom(Files.readAllBytes(Path.of(filePath)));
        Image image = Image.newBuilder().setContent(content).build();

        return AnnotateImageRequest.newBuilder()
                .setImage(image)
                .addFeatures(documentTextDetectionFeature())
                .build();
    }

    private AnnotateFileRequest buildFileRequest(String filePath, String mimeType) throws IOException {
        ByteString content = ByteString.copyFrom(Files.readAllBytes(Path.of(filePath)));
        InputConfig inputConfig = InputConfig.newBuilder()
                .setMimeType(mimeType)
                .setContent(content)
                .build();

        AnnotateFileRequest.Builder fileRequestBuilder = AnnotateFileRequest.newBuilder()
                .setInputConfig(inputConfig)
                .addFeatures(documentTextDetectionFeature());

        if (PDF_MIME_TYPE.equals(mimeType)) {
            addPdfPages(fileRequestBuilder, filePath);
        }

        return fileRequestBuilder.build();
    }

    /**
     * DOCUMENT_TEXT_DETECTION e a feature recomendada para documentos.
     *
     * Ela retorna texto completo e estrutura hierarquica: paginas, blocos,
     * paragrafos, palavras, simbolos e caixas delimitadoras.
     */
    private Feature documentTextDetectionFeature() {
        return Feature.newBuilder()
                .setType(Feature.Type.DOCUMENT_TEXT_DETECTION)
                .build();
    }

    /**
     * Define quais paginas de um PDF serao processadas na chamada sincronona.
     *
     * A API sincronona e suficiente para CNH/RG/CPF, mas nao deve ser usada para
     * documentos grandes. Por isso limitamos explicitamente o numero de paginas.
     */
    private void addPdfPages(AnnotateFileRequest.Builder requestBuilder, String filePath) throws IOException {
        try (PDDocument document = Loader.loadPDF(Path.of(filePath).toFile())) {
            int pagesToProcess = Math.min(document.getNumberOfPages(), MAX_SYNC_PDF_PAGES);

            for (int page = 1; page <= pagesToProcess; page++) {
                requestBuilder.addPages(page);
            }
        }
    }

    /**
     * Converte a resposta rica do Google em nosso formato interno.
     *
     * plainText alimenta OCR_TEXT. tokens alimentam OCR_WITH_COORDINATES.
     */
    private OcrResult toOcrResult(List<AnnotateImageResponse> imageResponses) {
        StringBuilder plainText = new StringBuilder();
        List<OcrToken> tokens = new ArrayList<>();
        int fallbackPage = 1;

        for (AnnotateImageResponse imageResponse : imageResponses) {
            String text = imageResponse.getFullTextAnnotation().getText();

            if (StringUtils.hasText(text)) {
                if (!plainText.isEmpty()) {
                    plainText.append(System.lineSeparator());
                }
                plainText.append(text.trim());
            }

            List<Page> pages = imageResponse.getFullTextAnnotation().getPagesList();

            if (pages.isEmpty()) {
                fallbackPage++;
                continue;
            }

            for (Page page : pages) {
                int currentPage = fallbackPage++;
                addPageTokens(tokens, currentPage, page);
            }
        }

        return new OcrResult(plainText.toString(), tokens);
    }

    private void addPageTokens(List<OcrToken> tokens, int pageNumber, Page page) {
        for (Block block : page.getBlocksList()) {
            for (Paragraph paragraph : block.getParagraphsList()) {
                for (Word word : paragraph.getWordsList()) {
                    tokens.add(toToken(pageNumber, page, word));
                }
            }
        }
    }

    /**
     * Transforma uma palavra da Vision em um token simples.
     *
     * A Vision separa a palavra em simbolos; juntamos os simbolos para reconstruir
     * o texto e calculamos a caixa da palavra para uso no prompt com coordenadas.
     */
    private OcrToken toToken(int pageNumber, Page page, Word word) {
        Bounds bounds = toBounds(word.getBoundingBox(), page);

        return new OcrToken(
                pageNumber,
                readWordText(word),
                bounds.x(),
                bounds.y(),
                bounds.width(),
                bounds.height(),
                (double) word.getConfidence()
        );
    }

    private String readWordText(Word word) {
        StringBuilder text = new StringBuilder();

        for (Symbol symbol : word.getSymbolsList()) {
            text.append(symbol.getText());
        }

        return text.toString();
    }

    /**
     * Calcula a caixa delimitadora da palavra.
     *
     * Em imagens comuns, a Vision costuma retornar vertices absolutos em pixels.
     * Em PDFs, pode retornar normalizedVertices com valores entre 0 e 1. Quando
     * isso acontece, multiplicamos pelo tamanho da pagina para obter coordenadas
     * comparaveis no JSON final.
     */
    private Bounds toBounds(BoundingPoly boundingPoly, Page page) {
        List<Vertex> vertices = boundingPoly.getVerticesList();

        if (hasUsefulVertices(vertices)) {
            return toBoundsFromVertices(vertices);
        }

        List<NormalizedVertex> normalizedVertices = boundingPoly.getNormalizedVerticesList();

        if (hasUsefulNormalizedVertices(normalizedVertices)) {
            return toBoundsFromNormalizedVertices(normalizedVertices, page.getWidth(), page.getHeight());
        }

        return new Bounds(0, 0, 0, 0);
    }

    /**
     * Alguns retornos trazem quatro vertices com x/y zerados. Isso tecnicamente
     * nao e uma caixa util, entao tratamos como ausente e tentamos normalizedVertices.
     */
    private boolean hasUsefulVertices(List<Vertex> vertices) {
        return vertices.stream()
                .anyMatch(vertex -> vertex.getX() != 0 || vertex.getY() != 0);
    }

    private boolean hasUsefulNormalizedVertices(List<NormalizedVertex> vertices) {
        return vertices.stream()
                .anyMatch(vertex -> vertex.getX() != 0 || vertex.getY() != 0);
    }

    private Bounds toBoundsFromVertices(List<Vertex> vertices) {
        double minX = Double.MAX_VALUE;
        double minY = Double.MAX_VALUE;
        double maxX = -Double.MAX_VALUE;
        double maxY = -Double.MAX_VALUE;

        for (Vertex vertex : vertices) {
            minX = Math.min(minX, vertex.getX());
            minY = Math.min(minY, vertex.getY());
            maxX = Math.max(maxX, vertex.getX());
            maxY = Math.max(maxY, vertex.getY());
        }

        return new Bounds(minX, minY, maxX - minX, maxY - minY);
    }

    private Bounds toBoundsFromNormalizedVertices(
            List<NormalizedVertex> vertices,
            int pageWidth,
            int pageHeight
    ) {
        double minX = Double.MAX_VALUE;
        double minY = Double.MAX_VALUE;
        double maxX = -Double.MAX_VALUE;
        double maxY = -Double.MAX_VALUE;

        for (NormalizedVertex vertex : vertices) {
            double x = vertex.getX() * pageWidth;
            double y = vertex.getY() * pageHeight;

            minX = Math.min(minX, x);
            minY = Math.min(minY, y);
            maxX = Math.max(maxX, x);
            maxY = Math.max(maxY, y);
        }

        return new Bounds(minX, minY, maxX - minX, maxY - minY);
    }

    /**
     * A Vision pode devolver erro dentro da resposta HTTP 200.
     *
     * Por isso precisamos inspecionar cada AnnotateImageResponse antes de converter
     * o resultado. Exemplos: billing desativado, API sem permissao ou arquivo invalido.
     */
    private void validateImageResponse(AnnotateImageResponse response) {
        if (response.hasError()) {
            throw new BadRequestException("Erro retornado pelo Google Vision: " + response.getError().getMessage());
        }
    }

    private void validateImageResponses(List<AnnotateImageResponse> responses) {
        for (AnnotateImageResponse response : responses) {
            validateImageResponse(response);
        }
    }

    /**
     * Formatos multipagina precisam da API de arquivos.
     *
     * JPG/PNG/BMP/WEBP seguem pelo fluxo de imagem comum.
     */
    private boolean isFileAnnotationMimeType(String mimeType) {
        return PDF_MIME_TYPE.equals(mimeType)
                || "image/tiff".equals(mimeType)
                || "image/gif".equals(mimeType);
    }

    /**
     * Monta uma mensagem util para depuracao no Postman.
     *
     * Sem isso, erros de credencial, billing ou API desativada ficavam mascarados
     * como uma falha generica de OCR.
     */
    private String buildVisionErrorMessage(Exception exception) {
        String detail = exception.getMessage();

        if (!StringUtils.hasText(detail) && exception.getCause() != null) {
            detail = exception.getCause().getMessage();
        }

        if (!StringUtils.hasText(detail)) {
            detail = exception.getClass().getSimpleName();
        }

        return "Nao foi possivel executar OCR com Google Vision: " + detail;
    }

    private record Bounds(double x, double y, double width, double height) {
    }
}
