package com.willy.tcc.doc_extractor_ai.prompt;

import com.willy.tcc.doc_extractor_ai.enums.ExtractionApproach;
import com.willy.tcc.doc_extractor_ai.enums.ExtractionInputType;
import com.willy.tcc.doc_extractor_ai.enums.LlmModel;
import com.willy.tcc.doc_extractor_ai.input.ExtractionInput;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class ExtractionPromptBuilderTest {

    private final ExtractionPromptBuilder promptBuilder = new ExtractionPromptBuilder();

    @Test
    void shouldIncludeAntiHallucinationRules() {
        ExtractionInput input = new ExtractionInput(
                ExtractionInputType.TEXT_WITH_COORDINATES,
                null,
                null,
                null,
                "[{\"page\":1,\"text\":\"Documento Exemplo\",\"x\":10,\"y\":20,\"width\":50,\"height\":10}]"
        );

        String prompt = promptBuilder.buildPrompt(
                LlmModel.GPT,
                ExtractionApproach.OCR_WITH_COORDINATES,
                input
        );

        assertThat(prompt)
                .contains("Nunca preencha valores plausiveis")
                .contains("Todo valor extraido deve estar apoiado")
                .contains("Nao crie nomes, datas, numeros, identificadores")
                .contains("Preserve literalmente nomes proprios")
                .contains("Preserve hierarquias")
                .contains("Quando houver pares rotulo-valor")
                .contains("Use confidence menor que 1.0")
                .contains("Coordenadas ajudam a interpretar layout, mas nao autorizam inferir conteudo ausente");
    }
}
