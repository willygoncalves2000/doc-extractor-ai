package com.willy.tcc.doc_extractor_ai.enums;

/**
 * Motor usado para preparar texto nas abordagens OCR.
 *
 * PDFBOX e rapido e gratuito para PDFs pesquisaveis, mas nao le documentos
 * escaneados. GOOGLE_VISION faz OCR real em imagem/PDF, com custo externo.
 */
public enum OcrProvider {
    /**
     * Usa Apache PDFBox para ler a camada textual existente no PDF.
     */
    PDFBOX,

    /**
     * Usa Google Cloud Vision para reconhecer texto visualmente.
     */
    GOOGLE_VISION
}
