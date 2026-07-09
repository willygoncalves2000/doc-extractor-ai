package com.willy.tcc.doc_extractor_ai.llm;


import com.willy.tcc.doc_extractor_ai.enums.LlmModel;
import com.willy.tcc.doc_extractor_ai.input.ExtractionInput;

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
     * Executa a extração de dados usando o prompt final e a entrada preparada.
     *
     * O prompt contém as instruções textuais.
     * A entrada preparada pode conter texto, arquivo bruto ou conteúdo estruturado.
     */
    String extract(String prompt, ExtractionInput input);
}
