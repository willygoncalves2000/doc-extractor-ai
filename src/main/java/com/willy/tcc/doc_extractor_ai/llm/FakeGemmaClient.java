package com.willy.tcc.doc_extractor_ai.llm;

import com.willy.tcc.doc_extractor_ai.enums.LlmModel;
import com.willy.tcc.doc_extractor_ai.input.ExtractionInput;
import com.willy.tcc.doc_extractor_ai.profile.ExtractionProfile;

/**
 * Cliente fake da Gemma.
 *
 * Permite validar o fluxo local sem exigir Ollama rodando na maquina.
 */
public class FakeGemmaClient implements LlmClient {

    @Override
    public LlmModel getModel() {
        return LlmModel.GEMMA;
    }

    @Override
    public String extract(String prompt, ExtractionInput input, ExtractionProfile profile) {
        return FakeLlmResponseFactory.build("GEMMA", input, profile);
    }
}
