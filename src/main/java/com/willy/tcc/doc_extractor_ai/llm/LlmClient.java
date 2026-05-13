package com.willy.tcc.doc_extractor_ai.llm;


import com.willy.tcc.doc_extractor_ai.enums.LlmModel;

/**
 * Contrato base para qualquer cliente de LLM utilizado pela aplicação.
 *
 * A ideia é que cada modelo de IA tenha uma implementação própria desse contrato. No futuro, essas implementações
 * poderão usar Spring AI para chamar APIs reais como OpenAI, Gemini e DeepSeek
 */
public interface LlmClient {

    /**
     * Retorna qual modelo de LLM essa implementação representa.
     *
     * Exemplo:
     * - GPT
     * - GEMINI
     * - DEEPSEEK
     */
    LlmModel getModel();

    /**
     * Executa a extração de dados a partir de uma entrada já preparada.
     *
     * @param input conteúdo preparado pela strategy da abordagem
     * @return resposta da LLM em formato textual/JSON
     */

    String extract(String input);
}
