package com.willy.tcc.doc_extractor_ai.llm;

import com.willy.tcc.doc_extractor_ai.enums.LlmModel;
import com.willy.tcc.doc_extractor_ai.input.ExtractionInput;
import com.willy.tcc.doc_extractor_ai.profile.ExtractionProfile;

/**
 * Cliente Gemini simulado.
 *
 * Mantem o modelo no fluxo comparativo enquanto a integracao real ainda nao foi plugada.
 */
public class FakeGeminiClient implements LlmClient {

    @Override
    public LlmModel getModel() {
        return LlmModel.GEMINI;
    }

    @Override
    public String extract(String prompt, ExtractionInput input, ExtractionProfile profile) {
        return FakeLlmResponseFactory.build("GEMINI", input, profile);
    }
}
