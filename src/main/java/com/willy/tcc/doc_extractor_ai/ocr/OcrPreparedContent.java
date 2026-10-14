package com.willy.tcc.doc_extractor_ai.ocr;

import com.willy.tcc.doc_extractor_ai.enums.OcrProvider;

/**
 * Conteudo OCR pronto para uma strategy de extracao.
 *
 * Alem do texto/tokens, carrega metadados de auditoria para sabermos se houve
 * chamada nova ao provedor externo ou reaproveitamento de cache.
 */
public record OcrPreparedContent(
        String content,
        OcrProvider provider,
        Boolean cacheHit
) {
}
