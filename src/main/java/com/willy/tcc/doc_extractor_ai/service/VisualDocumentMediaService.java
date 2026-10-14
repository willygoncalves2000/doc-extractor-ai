package com.willy.tcc.doc_extractor_ai.service;

import com.willy.tcc.doc_extractor_ai.dto.VisualDocumentPreviewResponse;
import com.willy.tcc.doc_extractor_ai.entity.Document;
import com.willy.tcc.doc_extractor_ai.exception.BadRequestException;
import com.willy.tcc.doc_extractor_ai.input.ExtractionInput;
import org.apache.pdfbox.Loader;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.rendering.ImageType;
import org.apache.pdfbox.rendering.PDFRenderer;
import org.springframework.ai.content.Media;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.core.io.FileSystemResource;
import org.springframework.stereotype.Service;
import org.springframework.util.MimeType;
import org.springframework.util.MimeTypeUtils;
import org.springframework.util.StringUtils;

import javax.imageio.ImageIO;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.UUID;

/**
 * Prepara arquivos para chamadas multimodais via Spring AI.
 *
 * Imagens sao enviadas diretamente como Media. PDFs sao convertidos em imagens
 * PNG, uma por pagina, para manter a abordagem RAW_DOCUMENT consistente entre
 * GPT, Gemini e modelos locais via Ollama sem depender de OCR.
 */
@Service
public class VisualDocumentMediaService {

    private static final String PDF_MIME_TYPE = "application/pdf";
    private static final int WHITE_THRESHOLD = 245;
    private static final int MIN_CONTENT_PIXELS = 20;

    @Value("${app.raw-document.visual.max-pages:3}")
    private int maxPdfPages;

    @Value("${app.raw-document.visual.render-dpi:180}")
    private int renderDpi;

    @Value("${app.raw-document.visual.trim-enabled:false}")
    private boolean trimEnabled;

    @Value("${app.raw-document.visual.trim-padding:40}")
    private int trimPadding;

    @Value("${app.storage.visual-preview-dir:uploads/visual-previews}")
    private String visualPreviewDir;

    /**
     * Converte o arquivo referenciado no input em uma lista de Media do Spring AI.
     */
    public List<Media> prepareMedia(ExtractionInput input) {
        validateRawFileInput(input);

        if (isPdf(input.mimeType(), input.filePath())) {
            return renderPdfAsImages(input.filePath());
        }

        return List.of(readImage(input.filePath(), input.mimeType()));
    }

    /**
     * Anexa o arquivo original, sem converter PDF em imagem.
     *
     * Esse caminho e usado por providers que entendem PDF nativo, como Gemini.
     * Para imagem, o comportamento continua igual ao preparo visual comum.
     */
    public List<Media> prepareOriginalFileMedia(ExtractionInput input) {
        validateRawFileInput(input);

        if (isPdf(input.mimeType(), input.filePath())) {
            return List.of(readPdf(input.filePath()));
        }

        return List.of(readImage(input.filePath(), input.mimeType()));
    }

    /**
     * Exporta para disco as mesmas imagens usadas como entrada multimodal.
     *
     * Esse metodo e apenas para debug: ajuda a verificar se o PDF renderizado
     * esta legivel antes de culpar ou ajustar o modelo local.
     */
    public VisualDocumentPreviewResponse exportPreviewImages(Document document) {
        if (isPdf(document.getContentType(), document.getFilePath())) {
            return exportPdfPreviewImages(document);
        }

        return exportImagePreview(document);
    }

    private void validateRawFileInput(ExtractionInput input) {
        if (input == null || !StringUtils.hasText(input.filePath())) {
            throw new BadRequestException("Arquivo bruto nao informado para envio multimodal");
        }
    }

    private boolean isPdf(String mimeType, String filePath) {
        return PDF_MIME_TYPE.equalsIgnoreCase(mimeType)
                || filePath.toLowerCase(Locale.ROOT).endsWith(".pdf");
    }

    private Media readImage(String filePath, String mimeType) {
        try {
            Path path = Path.of(filePath);
            MimeType imageMimeType = resolveImageMimeType(path, mimeType);

            return new Media(
                    imageMimeType,
                    new NamedByteArrayResource(Files.readAllBytes(path), path.getFileName().toString())
            );
        } catch (IOException exception) {
            throw new BadRequestException("Nao foi possivel ler imagem para envio multimodal: " + exception.getMessage());
        }
    }

    private Media readPdf(String filePath) {
        Path path = Path.of(filePath);

        if (!Files.exists(path)) {
            throw new BadRequestException("Arquivo PDF nao encontrado para envio multimodal: " + filePath);
        }

        return new Media(
                new MimeType("application", "pdf"),
                new FileSystemResource(path)
        );
    }

    /**
     * Renderiza as paginas do PDF para PNG.
     *
     * O limite de paginas evita chamadas multimodais grandes demais. Para
     * documentos maiores, ajustamos a propriedade conforme o experimento.
     */
    private List<Media> renderPdfAsImages(String filePath) {
        try (PDDocument document = Loader.loadPDF(new File(filePath))) {
            PDFRenderer renderer = new PDFRenderer(document);
            int pageCount = Math.min(document.getNumberOfPages(), Math.max(1, maxPdfPages));
            List<Media> pages = new ArrayList<>();

            for (int pageIndex = 0; pageIndex < pageCount; pageIndex++) {
                BufferedImage image = renderPage(renderer, pageIndex);
                pages.add(new Media(
                        MimeTypeUtils.IMAGE_PNG,
                        new NamedByteArrayResource(toPngBytes(image), "page-" + (pageIndex + 1) + ".png")
                ));
            }

            return pages;
        } catch (IOException exception) {
            throw new BadRequestException("Nao foi possivel renderizar PDF para envio multimodal: " + exception.getMessage());
        }
    }

    private VisualDocumentPreviewResponse exportPdfPreviewImages(Document document) {
        try (PDDocument pdf = Loader.loadPDF(new File(document.getFilePath()))) {
            PDFRenderer renderer = new PDFRenderer(pdf);
            int pageCount = Math.min(pdf.getNumberOfPages(), Math.max(1, maxPdfPages));
            List<VisualDocumentPreviewResponse.VisualPagePreview> pages = new ArrayList<>();

            for (int pageIndex = 0; pageIndex < pageCount; pageIndex++) {
                BufferedImage image = renderPage(renderer, pageIndex);
                Path imagePath = previewImagePath(document.getId(), pageIndex + 1);
                writePng(image, imagePath);
                pages.add(toPreviewPage(pageIndex + 1, imagePath, image));
            }

            return new VisualDocumentPreviewResponse(
                    document.getId(),
                    document.getFilePath(),
                    document.getContentType(),
                    renderDpi,
                    maxPdfPages,
                    trimEnabled,
                    trimEnabled ? Math.max(0, trimPadding) : null,
                    pages
            );
        } catch (IOException exception) {
            throw new BadRequestException("Nao foi possivel exportar preview visual do PDF: " + exception.getMessage());
        }
    }

    private VisualDocumentPreviewResponse exportImagePreview(Document document) {
        try {
            Path sourcePath = Path.of(document.getFilePath());
            Path targetPath = previewImagePath(document.getId(), 1);
            Files.createDirectories(targetPath.getParent());
            Files.copy(sourcePath, targetPath, StandardCopyOption.REPLACE_EXISTING);

            BufferedImage image = ImageIO.read(targetPath.toFile());

            if (image == null) {
                throw new BadRequestException("Nao foi possivel ler imagem para preview visual");
            }

            return new VisualDocumentPreviewResponse(
                    document.getId(),
                    document.getFilePath(),
                    document.getContentType(),
                    null,
                    1,
                    false,
                    null,
                    List.of(toPreviewPage(1, targetPath, image))
            );
        } catch (IOException exception) {
            throw new BadRequestException("Nao foi possivel exportar preview visual da imagem: " + exception.getMessage());
        }
    }

    /**
     * Renderiza uma pagina e aplica trim opcional de margem branca.
     *
     * O trim nao divide o documento em varios recortes. Ele apenas remove area
     * vazia ao redor da pagina e adiciona padding de seguranca, mantendo uma
     * unica imagem por pagina.
     */
    private BufferedImage renderPage(PDFRenderer renderer, int pageIndex) throws IOException {
        BufferedImage image = renderer.renderImageWithDPI(pageIndex, renderDpi, ImageType.RGB);
        return trimEnabled ? trimWhiteMargins(image) : image;
    }

    /**
     * Remove margens claras detectando a menor caixa que contem conteudo.
     *
     * A heuristica considera conteudo qualquer pixel que nao seja quase branco.
     * Se a pagina for majoritariamente branca ou a deteccao parecer insegura,
     * devolvemos a imagem original para evitar cortes destrutivos.
     */
    private BufferedImage trimWhiteMargins(BufferedImage image) {
        int minX = image.getWidth();
        int minY = image.getHeight();
        int maxX = -1;
        int maxY = -1;
        int contentPixels = 0;

        for (int y = 0; y < image.getHeight(); y++) {
            for (int x = 0; x < image.getWidth(); x++) {
                if (isContentPixel(image.getRGB(x, y))) {
                    minX = Math.min(minX, x);
                    minY = Math.min(minY, y);
                    maxX = Math.max(maxX, x);
                    maxY = Math.max(maxY, y);
                    contentPixels++;
                }
            }
        }

        if (contentPixels < MIN_CONTENT_PIXELS || maxX < minX || maxY < minY) {
            return image;
        }

        int safePadding = Math.max(0, trimPadding);
        int cropX = Math.max(0, minX - safePadding);
        int cropY = Math.max(0, minY - safePadding);
        int cropMaxX = Math.min(image.getWidth() - 1, maxX + safePadding);
        int cropMaxY = Math.min(image.getHeight() - 1, maxY + safePadding);
        int cropWidth = cropMaxX - cropX + 1;
        int cropHeight = cropMaxY - cropY + 1;

        if (cropWidth >= image.getWidth() && cropHeight >= image.getHeight()) {
            return image;
        }

        BufferedImage cropped = new BufferedImage(cropWidth, cropHeight, BufferedImage.TYPE_INT_RGB);
        Graphics2D graphics = cropped.createGraphics();
        try {
            graphics.drawImage(
                    image,
                    0,
                    0,
                    cropWidth,
                    cropHeight,
                    cropX,
                    cropY,
                    cropX + cropWidth,
                    cropY + cropHeight,
                    null
            );
        } finally {
            graphics.dispose();
        }

        return cropped;
    }

    private boolean isContentPixel(int rgb) {
        int red = (rgb >> 16) & 0xFF;
        int green = (rgb >> 8) & 0xFF;
        int blue = rgb & 0xFF;

        return red < WHITE_THRESHOLD || green < WHITE_THRESHOLD || blue < WHITE_THRESHOLD;
    }

    private byte[] toPngBytes(BufferedImage image) throws IOException {
        try (ByteArrayOutputStream outputStream = new ByteArrayOutputStream()) {
            ImageIO.write(image, "png", outputStream);
            return outputStream.toByteArray();
        }
    }

    private void writePng(BufferedImage image, Path imagePath) throws IOException {
        Files.createDirectories(imagePath.getParent());
        ImageIO.write(image, "png", imagePath.toFile());
    }

    private Path previewImagePath(UUID documentId, int page) {
        return Path.of(visualPreviewDir)
                .toAbsolutePath()
                .normalize()
                .resolve(documentId + "-page-" + page + ".png")
                .normalize();
    }

    private VisualDocumentPreviewResponse.VisualPagePreview toPreviewPage(
            int page,
            Path imagePath,
            BufferedImage image
    ) throws IOException {
        return new VisualDocumentPreviewResponse.VisualPagePreview(
                page,
                imagePath.toString(),
                image.getWidth(),
                image.getHeight(),
                Files.size(imagePath)
        );
    }

    private MimeType resolveImageMimeType(Path path, String mimeType) {
        String normalizedMimeType = StringUtils.hasText(mimeType)
                ? mimeType.toLowerCase(Locale.ROOT)
                : guessMimeTypeByExtension(path);

        return switch (normalizedMimeType) {
            case "image/png" -> MimeTypeUtils.IMAGE_PNG;
            case "image/jpeg", "image/jpg" -> MimeTypeUtils.IMAGE_JPEG;
            default -> throw new BadRequestException(
                    "Formato visual nao suportado no RAW_DOCUMENT multimodal: " + normalizedMimeType
            );
        };
    }

    private String guessMimeTypeByExtension(Path path) {
        String fileName = path.getFileName().toString().toLowerCase(Locale.ROOT);

        if (fileName.endsWith(".png")) {
            return "image/png";
        }

        if (fileName.endsWith(".jpg") || fileName.endsWith(".jpeg")) {
            return "image/jpeg";
        }

        return "";
    }

    /**
     * ByteArrayResource com nome, util para os providers receberem uma midia com
     * identificacao mais clara durante a montagem da requisicao.
     */
    private static class NamedByteArrayResource extends ByteArrayResource {

        private final String filename;

        NamedByteArrayResource(byte[] byteArray, String filename) {
            super(byteArray);
            this.filename = filename;
        }

        @Override
        public String getFilename() {
            return filename;
        }
    }
}
