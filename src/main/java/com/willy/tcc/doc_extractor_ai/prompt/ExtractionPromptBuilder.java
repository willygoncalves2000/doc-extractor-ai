package com.willy.tcc.doc_extractor_ai.prompt;

import com.willy.tcc.doc_extractor_ai.enums.ExtractionApproach;
import com.willy.tcc.doc_extractor_ai.enums.LlmModel;
import com.willy.tcc.doc_extractor_ai.input.ExtractionInput;
import com.willy.tcc.doc_extractor_ai.profile.ExtractionFieldSpec;
import com.willy.tcc.doc_extractor_ai.profile.ExtractionProfile;
import org.springframework.stereotype.Component;

import java.util.stream.Collectors;

/**
 * Monta o prompt enviado para a LLM.
 *
 * O prompt agora e direcionado por tipo de documento: a LLM deve preencher
 * apenas os campos definidos no ExtractionProfile.
 */
@Component
public class ExtractionPromptBuilder {

    /**
     * Gera o prompt final combinando regras fixas, perfil do documento e conteudo preparado.
     */
    public String buildPrompt(
            LlmModel model,
            ExtractionApproach approach,
            ExtractionInput input,
            ExtractionProfile profile
    ) {
        return """
                Voce extrai dados de documentos com precisao e sem inventar valores.

                Tipo esperado: %s

                Campos solicitados:
                %s

                Responda exatamente um objeto JSON valido. Nao escreva nada antes do { nem depois do }.
                Nao use Markdown, nao use ```json, nao explique a resposta.

                Regras essenciais:
                - Extraia somente os campos solicitados.
                - Se nao houver evidencia clara para um campo, retorne null.
                - Copie em evidence um trecho literal do documento; nao parafraseie.
                - Use confidence entre 0.0 e 1.0; use 1.0 apenas quando valor e evidencia forem claros.
                - documentType deve permanecer "%s"; ajuste apenas documentTypeConfidence.
                - warnings deve conter apenas frases curtas em portugues.
                - Nao inclua em warnings caracteres, palavras ou idiomas que nao aparecam no documento.
                - Se nao houver problema real de extracao, retorne warnings como array vazio.

                Normalizacao:
                %s

                Selecao por contexto:
                - Antes de extrair um valor, identifique qual rotulo esta visualmente mais perto dele.
                - Antes de preencher um campo, analise todos os candidatos possiveis para aquele dado e escolha o mais provavel.
                - Compare candidatos usando rotulo proximo, quantidade de caracteres, formato esperado, alinhamento e proximidade visual.
                - Para campos com rotulo, use somente valor cujo rotulo mais proximo seja o rotulo correto: abaixo, ao lado ou alinhado.
                - Se houver varios candidatos, escolha o que estiver associado ao rotulo mais especifico.
                - Se o candidato estiver mais perto de outro rotulo que nao e o campo solicitado, rejeite esse candidato.
                - Nao use numeros laterais, codigos, QR-code, formulario ou registros sem associacao clara.

                %s
                %s
                %s

                Formato obrigatorio. Preencha este JSON e nao escreva texto fora dele:
                {
                  "documentType": "%s",
                  "documentTypeConfidence": 0.0,
                  "data": {
                    %s
                  },
                  "evidence": {
                    %s
                  },
                  "confidence": {
                    %s
                  },
                  "warnings": ["string"]
                }

                Contexto:
                - Modelo: %s
                - Abordagem: %s
                - Entrada: %s

                Coordenadas, quando existirem:
                - Se existir uma secao "Candidatos por campo", use-a como guia principal de selecao.
                - Os candidatos por campo ja aproximam valores de seus rotulos; valide-os pelo layout complementar antes de responder.
                - Se um candidato conflitar com o layout complementar, prefira o valor com evidencia mais clara e explique em warnings se necessario.
                - Linhas [y=..., x=.....] representam texto agrupado visualmente.
                - Use y para proximidade vertical e x para ordem horizontal.
                - Coordenadas ajudam no layout, mas nao autorizam inferir conteudo ausente.

                Conteudo preparado:
                %s
                """.formatted(
                profile.documentType(),
                formatExpectedFields(profile),
                profile.documentType(),
                formatNormalizationRules(profile),
                formatIdentifierRules(profile),
                formatDocumentFieldRules(profile),
                formatRgRules(profile),
                profile.documentType(),
                formatSchemaObject(profile, "null"),
                formatSchemaObject(profile, "null"),
                formatSchemaObject(profile, "0.0"),
                model,
                approach,
                input.type(),
                formatInputForPrompt(model, input)
        );
    }

    private String formatExpectedFields(ExtractionProfile profile) {
        return profile.fields()
                .stream()
                .map(field -> "- %s (%s, %s)".formatted(
                        field.key(),
                        field.label(),
                        field.required() ? "obrigatorio" : "opcional"
                ))
                .collect(Collectors.joining("\n"));
    }

    private String formatSchemaObject(ExtractionProfile profile, String placeholder) {
        return profile.fields()
                .stream()
                .map(ExtractionFieldSpec::key)
                .map(field -> "\"%s\": %s".formatted(field, placeholder))
                .collect(Collectors.joining(",\n    "));
    }

    private String formatNormalizationRules(ExtractionProfile profile) {
        String dateRules = profile.fields().stream()
                .filter(field -> "date".equals(field.type()))
                .map(field -> "- %s: retorne sempre em dd-MM-yyyy. Se a evidencia da data estiver em dd/MM/yyyy, converta o valor final e preserve a evidencia literal."
                        .formatted(field.key()))
                .collect(Collectors.joining("\n"));

        boolean hasCpf = profile.fields().stream().anyMatch(field -> "cpf".equals(field.key()));
        boolean hasCpfCnpj = profile.fields().stream().anyMatch(field -> "cpfCnpj".equals(field.key()));
        String identifierRule = hasCpf
                ? "- cpf: retorne somente 11 digitos; se o valor encontrado nao tiver exatamente 11 digitos, retorne null."
                : hasCpfCnpj
                ? "- cpfCnpj: retorne somente digitos e aceite 11 (CPF) ou 14 (CNPJ)."
                : "";

        return java.util.stream.Stream.of(identifierRule, dateRules)
                .filter(rule -> !rule.isBlank())
                .collect(Collectors.joining("\n"));
    }

    private String formatIdentifierRules(ExtractionProfile profile) {
        boolean hasCpf = profile.fields().stream().anyMatch(field -> "cpf".equals(field.key()));
        boolean hasCpfCnpj = profile.fields().stream().anyMatch(field -> "cpfCnpj".equals(field.key()));

        if (hasCpf) {
            return """
                    Regra critica para cpf:
                    - Use apenas valor associado ao rotulo CPF.
                    - Nao confunda CPF com RG ou Documento de Identidade. RG e Documento de Identidade costumam vir acompanhados de orgao emissor ou UF, como SSP/SP, SSP MG, PC/RS ou DETRAN.
                    - CPF nao possui sigla de orgao emissor junto ao valor.
                    - O campo cpf buscado deve ter exatamente 11 digitos. Nao use valores com menos ou mais de 11 digitos.
                    - CPF pode estar formatado como XXX.XXX.XXX-XX ou apenas como 11 numeros.
                    - Se o numero encontrado tiver menos ou mais de 11 digitos, ou se contiver letras como X no final, rejeite e procure outro numero disponivel.
                    - Os mesmos 11 digitos retornados em data.cpf devem aparecer na evidencia de cpf, com ou sem pontuacao.
                    - Nao escolha um numero apenas porque parece um identificador pessoal.
                    - Se houver um numero perto de DOC. IDENTIDADE, RG, registro ou orgao emissor e outro perto de CPF, escolha somente o que estiver perto de CPF.
                    - Procure o rotulo CPF no documento inteiro antes de escolher qualquer numero.
                    - Ao encontrar o rotulo CPF, leia valores na mesma linha, abaixo, acima e ao lado do rotulo.
                    - Antes de aceitar um cpf, confira se o numero esta mais perto do rotulo CPF do que de rotulos de identidade, registro, emissor, codigo, formulario ou QR-code.
                    - Se o documento possuir varios numeros de 11 digitos, descarte os que estiverem associados a identidade, registro, emissor, formulario, codigo ou QR-code.
                    - Se o numero estiver mais perto de outro rotulo que nao seja CPF, retorne null para cpf.
                    - Nunca use valores associados a DOC. IDENTIDADE, RG, ORG EMISSOR, UF, No REGISTRO, NUMERO REGISTRO, REGISTRO, FORMULARIO, RENACH, CODIGO, QR-CODE ou numeros laterais.
                    - Se CPF estiver proximo de dataNascimento, nao misture os campos: cpf tem 11 digitos; dataNascimento e uma data.
                    - A evidencia de cpf deve conter o CPF completo, com ou sem pontuacao, e preferencialmente o rotulo CPF no mesmo trecho.
                    - Se a evidencia nao comprovar o CPF final, retorne null em data.cpf e explique em warnings.
                    """;
        }

        if (hasCpfCnpj) {
            return """
                    Regra para cpfCnpj:
                    - Extraia o identificador associado ao rotulo CPF ou CNPJ e retorne somente os digitos, como texto.
                    - O valor deve conter 11 digitos para CPF ou 14 para CNPJ; preserve zeros a esquerda.
                    - Nao use RENAVAM, numero de registro, chassi ou outro identificador veicular como CPF/CNPJ.
                    - Compare candidatos pelo rotulo mais proximo e pelo contexto. Se nao houver associacao clara, retorne null.
                    - A evidencia deve conter o identificador completo, com ou sem pontuacao.
                    """;
        }

        return "";
    }

    private String formatDocumentFieldRules(ExtractionProfile profile) {
        boolean isCrlv = profile.fields().stream().anyMatch(field -> "renavam".equals(field.key()));
        boolean hasAddress = profile.fields().stream().anyMatch(field -> "endereco".equals(field.key()));
        StringBuilder rules = new StringBuilder();

        if (isCrlv) {
            rules.append("""
                    Regras para identificadores e dados veiculares:
                    - Associe cada valor ao seu proprio rotulo: RENAVAM, PLACA, CHASSI, ESPECIE/TIPO e MARCA/MODELO.
                    - Nao confunda RENAVAM, placa e chassi entre si nem com CPF/CNPJ; use o rotulo e o formato como conjunto.
                    - Para especieTipo e marcaModelo, preserve o valor composto apresentado no documento.
                    """);
        }

        if (hasAddress) {
            if (!rules.isEmpty()) {
                rules.append('\n');
            }
            rules.append("""
                    Regras para comprovante de endereco:
                    - dataEmissao e a data em que o comprovante foi emitido; nao use vencimento ou periodo de referencia.
                    - endereco deve representar o endereco do titular/local do comprovante, sem incorporar dados de pagamento.
                    """);
        }

        return rules.toString().trim();
    }

    private String formatRgRules(ExtractionProfile profile) {
        boolean hasRgField = profile.fields()
                .stream()
                .anyMatch(field -> "rg".equals(field.key()));

        if (!hasRgField) {
            return "";
        }

        return """
                Regra critica para rg:
                - Use o valor associado a rotulos como RG, DOC. IDENTIDADE, IDENTIDADE ou documento de identidade.
                - RG pode vir acompanhado de orgao emissor ou UF, como SSP/SP, SSP MG, PC/RS ou DETRAN.
                - Em muitos documentos, o valor do RG começa com duas letras antes dos numeros; prefira esse candidato quando ele estiver associado ao rotulo de identidade.
                - Em CNH, No REGISTRO, NUMERO REGISTRO ou REGISTRO e o numero da habilitacao, nao e RG.
                - Nunca use valores proximos de No REGISTRO, NUMERO REGISTRO, REGISTRO, RENACH, FORMULARIO, No FORMULARIO, CODIGO ou QR-CODE como RG.
                - Antes de preencher rg, procure especificamente por rotulos de identidade: RG, DOC. IDENTIDADE, DOCUMENTO DE IDENTIDADE ou IDENTIDADE.
                - Se encontrar apenas No REGISTRO/REGISTRO e nao encontrar rotulo claro de identidade, retorne null para rg.
                - Se houver duvida entre um candidato perto de identidade e outro perto de registro da CNH, escolha o candidato de identidade; se nao houver candidato de identidade, retorne null.
                - Nao use CPF como RG e nao use RG como CPF; eles devem ser extraidos separadamente quando ambos existirem.
                - Preserve letras quando fizerem parte do RG, como X no final.
                - Copie em evidence um trecho literal que comprove o RG extraido.
                """;
    }

    private String formatInputForPrompt(LlmModel model, ExtractionInput input) {
        return switch (input.type()) {
            case RAW_FILE -> """
                    Arquivo original:
                    - Caminho local: %s
                    - MIME type: %s

                    Observacao:
                    - O arquivo visual sera anexado na mensagem multimodal do Spring AI quando o cliente real estiver habilitado.
                    - Imagens sao anexadas diretamente.
                    - Para Gemini, PDFs sao anexados no formato original quando suportado pelo provider.
                    - Para GPT e Gemma local, PDFs podem ser renderizados como imagens antes do envio.
                    - Nao ha OCR nesta abordagem; leia o conteudo diretamente pela midia anexada.
                    - Modelo atual: %s
                    """.formatted(input.filePath(), input.mimeType(), model);

            case TEXT -> input.text();

            case TEXT_WITH_COORDINATES -> input.structuredContent();
        };
    }
}
