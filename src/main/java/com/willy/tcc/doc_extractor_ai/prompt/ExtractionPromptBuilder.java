package com.willy.tcc.doc_extractor_ai.prompt;

import com.willy.tcc.doc_extractor_ai.enums.ExtractionApproach;
import com.willy.tcc.doc_extractor_ai.enums.LlmModel;
import com.willy.tcc.doc_extractor_ai.input.ExtractionInput;
import org.springframework.stereotype.Component;

@Component
public class ExtractionPromptBuilder {

    public String buildPrompt(
            LlmModel model,
            ExtractionApproach approach,
            ExtractionInput input
    ) {
        return """
                Voce e um sistema especialista em analise e extracao de dados de documentos.

                Sua tarefa:
                - Identificar o tipo provavel do documento.
                - Extrair todos os dados relevantes encontrados.
                - Nao depender de campos pre-definidos.
                - Criar nomes de campos claros, normalizados e coerentes com o conteudo.
                - Preservar evidencias textuais sempre que possivel.

                Regras obrigatorias:
                - Retorne somente JSON puro.
                - Nao use Markdown.
                - Nao use blocos de codigo.
                - Nao inclua explicacoes antes ou depois do JSON.
                - Nao invente informacoes que nao estejam presentes no documento.
                - Nunca preencha valores plausiveis por conhecimento externo, padrao de mercado ou suposicao.
                - Todo valor extraido deve estar apoiado por uma evidencia textual literal do documento.
                - Se um valor nao aparece de forma explicita, use null ou omita o subcampo, e registre a duvida em warnings.
                - Nao crie nomes, datas, numeros, identificadores, instituicoes, locais, categorias, entidades ou qualquer tipo de dado que nao apareca no conteudo preparado.
                - Preserve literalmente nomes proprios, nomes institucionais, identificadores, valores monetarios, datas e numeros. Nao abrevie, simplifique, traduza ou normalize esses valores quando isso alterar o texto original.
                - Preserve hierarquias quando elas forem claras pelo texto, por marcadores, numeracao, indentacao, proximidade, alinhamento, titulos ou secoes.
                - Quando um item estiver visualmente ou textualmente subordinado a outro, represente essa relacao sem criar novas entidades ausentes.
                - Quando houver pares rotulo-valor, associe o valor ao rotulo mais proximo e registre evidencia com os dois quando possivel.
                - Em listas e objetos aninhados, mantenha apenas valores encontrados no documento. Se uma parte do objeto for incerta, use null nesse atributo e inclua um warning.
                - A evidencia deve conter um trecho curto e literal do documento que justifique o valor extraido.
                - Para campos compostos ou listas, cada item interno deve conter sua propria evidencia quando possivel.
                - Use confidence menor que 1.0 quando a associacao depender de layout, proximidade, inferencia estrutural ou leitura parcial.
                - Se houver duvida, registre em warnings.
                - O primeiro caractere da resposta deve ser { e o ultimo deve ser }.

                Formato obrigatorio da resposta:
                {
                  "documentType": "string|null",
                  "documentTypeConfidence": 0.0,
                  "summary": "string|null",
                  "fields": [
                    {
                      "name": "string",
                      "label": "string",
                      "value": "string|number|boolean|array|object|null",
                      "type": "text|number|date|money|identifier|email|phone|address|person|organization|list|other",
                      "confidence": 0.0,
                      "evidence": "string|null",
                      "page": null
                    }
                  ],
                  "tables": [
                    {
                      "name": "string|null",
                      "headers": ["string"],
                      "rows": [
                        {
                          "column": "value"
                        }
                      ]
                    }
                  ],
                  "relationships": [
                    {
                      "source": "string",
                      "relation": "string",
                      "target": "string"
                    }
                  ],
                  "warnings": ["string"]
                }

                Contexto da execucao:
                - Modelo selecionado: %s
                - Abordagem utilizada: %s
                - Tipo da entrada: %s

                Orientacoes para entrada com coordenadas:
                - Cada item representa um texto detectado com pagina, posicao x/y, largura e altura.
                - Use coordenadas proximas e alinhamento para reconstruir linhas, secoes, colunas e relacoes visuais.
                - Coordenadas ajudam a interpretar layout, mas nao autorizam inferir conteudo ausente.

                Conteudo preparado:
                %s
                """.formatted(
                model,
                approach,
                input.type(),
                formatInputForPrompt(input)
        );
    }

    private String formatInputForPrompt(ExtractionInput input) {
        return switch (input.type()) {
            case RAW_FILE -> """
                    Arquivo original:
                    - Caminho local: %s
                    - MIME type: %s

                    Observacao: se o cliente LLM atual nao suportar envio multimodal,
                    use apenas estes metadados e registre a limitacao em warnings.
                    """.formatted(input.filePath(), input.mimeType());

            case TEXT -> input.text();

            case TEXT_WITH_COORDINATES -> input.structuredContent();
        };
    }
}
