package com.willy.tcc.doc_extractor_ai.llm;

import com.willy.tcc.doc_extractor_ai.enums.LlmModel;
import com.willy.tcc.doc_extractor_ai.input.ExtractionInput;
import com.willy.tcc.doc_extractor_ai.profile.ExtractionProfile;

/**
 * Cliente DeepSeek simulado.
 *
 * Permite validar a arquitetura multi-modelo antes de configurar a API real.
 */
public class FakeDeepSeekClient implements LlmClient {

    @Override
    public LlmModel getModel() {
        return LlmModel.DEEPSEEK;
    }

    @Override
    public String extract(String prompt, ExtractionInput input, ExtractionProfile profile) {
        return FakeLlmResponseFactory.build("DEEPSEEK", input, profile);
    }
}
