package com.willy.tcc.doc_extractor_ai.llm;

import com.willy.tcc.doc_extractor_ai.enums.LlmModel;
import com.willy.tcc.doc_extractor_ai.input.ExtractionInput;

public class FakeGptClient implements LlmClient {

    @Override
    public LlmModel getModel() {
        return LlmModel.GPT;
    }

    @Override
    public String extract(String prompt, ExtractionInput input) {
        return FakeLlmResponseFactory.build("GPT", input);
    }
}
