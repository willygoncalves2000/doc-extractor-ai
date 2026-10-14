package com.willy.tcc.doc_extractor_ai.llm;

import com.willy.tcc.doc_extractor_ai.enums.LlmModel;
import com.willy.tcc.doc_extractor_ai.input.ExtractionInput;
import com.willy.tcc.doc_extractor_ai.profile.ExtractionProfile;

/**
 * Cliente GPT simulado.
 *
 * Permite testar upload, preparacao de input, persistencia e metricas sem chamar
 * a API da OpenAI e sem consumir credito.
 */
public class FakeGptClient implements LlmClient {

    @Override
    public LlmModel getModel() {
        return LlmModel.GPT;
    }

    @Override
    public String extract(String prompt, ExtractionInput input, ExtractionProfile profile) {
        return FakeLlmResponseFactory.build("GPT", input, profile);
    }
}
