package com.willy.tcc.doc_extractor_ai.llm;

import com.willy.tcc.doc_extractor_ai.enums.LlmModel;
import com.willy.tcc.doc_extractor_ai.input.ExtractionInput;
import com.willy.tcc.doc_extractor_ai.profile.ExtractionProfile;

/**
 * Contrato base para qualquer cliente de LLM usado pela aplicacao.
 *
 * A arquitetura permite plugar GPT, Gemini, DeepSeek ou clientes fake sem alterar
 * o fluxo de extracao. Cada implementacao decide como chamar o provedor real.
 */
public interface LlmClient {

    /**
     * Modelo atendido por esta implementacao.
     */
    LlmModel getModel();

    /**
     * Executa a extracao usando o prompt final e a entrada preparada.
     */
    String extract(String prompt, ExtractionInput input, ExtractionProfile profile);
}
