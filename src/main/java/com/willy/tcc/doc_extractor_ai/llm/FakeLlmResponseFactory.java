package com.willy.tcc.doc_extractor_ai.llm;

import com.willy.tcc.doc_extractor_ai.input.ExtractionInput;

public class FakeLlmResponseFactory {

    private FakeLlmResponseFactory() {
    }

    public static String build(String provider, ExtractionInput input) {
        return """
                {
                  "documentType": "simulated_document",
                  "documentTypeConfidence": 0.5,
                  "summary": "Resposta simulada para validar o pipeline sem consumir tokens de API externa.",
                  "fields": [
                    {
                      "name": "provider",
                      "label": "Provider",
                      "value": "%s",
                      "type": "text",
                      "confidence": 1.0,
                      "evidence": null,
                      "page": null
                    },
                    {
                      "name": "input_type",
                      "label": "Tipo da entrada",
                      "value": "%s",
                      "type": "text",
                      "confidence": 1.0,
                      "evidence": null,
                      "page": null
                    }
                  ],
                  "tables": [],
                  "relationships": [],
                  "warnings": [
                    "Esta resposta foi gerada por um cliente fake. Nenhuma API externa foi chamada."
                  ]
                }
                """.formatted(provider, input.type());
    }
}
