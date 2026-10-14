package com.willy.tcc.doc_extractor_ai.llm;

import com.willy.tcc.doc_extractor_ai.input.ExtractionInput;
import com.willy.tcc.doc_extractor_ai.profile.ExtractionFieldSpec;
import com.willy.tcc.doc_extractor_ai.profile.ExtractionProfile;

import java.util.stream.Collectors;

/**
 * Gera respostas JSON validas para os clientes fake.
 *
 * O objetivo nao e simular inteligencia, mas manter o contrato de resposta
 * usado pelo validador e pelo pipeline de persistencia.
 */
public class FakeLlmResponseFactory {

    private FakeLlmResponseFactory() {
    }

    public static String build(String provider, ExtractionInput input, ExtractionProfile profile) {
        return """
                {
                  "documentType": "%s",
                  "documentTypeConfidence": 0.5,
                  "data": {
                    %s
                  },
                  "evidence": {
                    %s
                  },
                  "confidence": {
                    %s
                  },
                  "warnings": [
                    "Resposta fake gerada por %s para validar o pipeline sem consumir tokens.",
                    "Tipo de entrada preparado: %s"
                  ]
                }
                """.formatted(
                profile.documentType(),
                buildData(profile),
                buildEvidence(profile),
                buildConfidence(profile),
                provider,
                input.type()
        );
    }

    private static String buildData(ExtractionProfile profile) {
        return profile.fields()
                .stream()
                .map(field -> "\"%s\": null".formatted(field.key()))
                .collect(Collectors.joining(",\n    "));
    }

    private static String buildEvidence(ExtractionProfile profile) {
        return profile.fields()
                .stream()
                .map(field -> "\"%s\": null".formatted(field.key()))
                .collect(Collectors.joining(",\n    "));
    }

    private static String buildConfidence(ExtractionProfile profile) {
        return profile.fields()
                .stream()
                .map(ExtractionFieldSpec::key)
                .map(field -> "\"%s\": 0.0".formatted(field))
                .collect(Collectors.joining(",\n    "));
    }
}
