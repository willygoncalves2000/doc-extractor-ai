package com.willy.tcc.doc_extractor_ai.dto;

import java.util.List;
import java.util.UUID;

/**
 * Resposta de debug com as imagens geradas para entrada visual multimodal.
 */
public record VisualDocumentPreviewResponse(
        UUID documentId,
        String sourceFilePath,
        String contentType,
        Integer renderDpi,
        Integer maxPages,
        Boolean trimEnabled,
        Integer trimPadding,
        List<VisualPagePreview> pages
) {

    public record VisualPagePreview(
            Integer page,
            String imagePath,
            Integer width,
            Integer height,
            Long sizeBytes
    ) {
    }
}
