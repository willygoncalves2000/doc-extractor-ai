package com.willy.tcc.doc_extractor_ai.config;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Configuracao central do ObjectMapper.
 *
 * Usamos o mesmo mapper para validar respostas da LLM, serializar gabaritos
 * e transformar JSON salvo em objetos de resposta.
 */
@Configuration
public class JacksonConfig {

    @Bean
    public ObjectMapper objectMapper() {
        return new ObjectMapper();
    }
}
