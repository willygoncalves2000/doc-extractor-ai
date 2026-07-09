package com.willy.tcc.doc_extractor_ai.llm;

import com.willy.tcc.doc_extractor_ai.enums.LlmModel;
import com.willy.tcc.doc_extractor_ai.input.ExtractionInput;
import org.springframework.stereotype.Component;

@Component
public class FakeDeepSeekClient implements LlmClient {

    @Override
    public LlmModel getModel() {
        return LlmModel.DEEPSEEK;
    }

    @Override
    public String extract(String prompt, ExtractionInput input) {
        return FakeLlmResponseFactory.build("DEEPSEEK", input);
    }
}
