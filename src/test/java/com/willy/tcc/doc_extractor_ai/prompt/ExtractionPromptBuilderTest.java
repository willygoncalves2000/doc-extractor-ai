package com.willy.tcc.doc_extractor_ai.prompt;

import com.willy.tcc.doc_extractor_ai.enums.ExtractionApproach;
import com.willy.tcc.doc_extractor_ai.enums.DocumentType;
import com.willy.tcc.doc_extractor_ai.enums.ExtractionInputType;
import com.willy.tcc.doc_extractor_ai.enums.LlmModel;
import com.willy.tcc.doc_extractor_ai.input.ExtractionInput;
import com.willy.tcc.doc_extractor_ai.profile.ExtractionFieldSpec;
import com.willy.tcc.doc_extractor_ai.profile.ExtractionProfile;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class ExtractionPromptBuilderTest {

    private final ExtractionPromptBuilder promptBuilder = new ExtractionPromptBuilder();
    private final ExtractionProfile profile = new ExtractionProfile(
            DocumentType.CNH,
            List.of(
                    new ExtractionFieldSpec("nome", "Nome", "text", true),
                    new ExtractionFieldSpec("cpf", "CPF", "identifier", true),
                    new ExtractionFieldSpec("rg", "RG", "identifier", true),
                    new ExtractionFieldSpec("dataNascimento", "Data de nascimento", "date", true)
            )
    );

    @Test
    void shouldIncludeAntiHallucinationRules() {
        ExtractionInput input = new ExtractionInput(
                ExtractionInputType.TEXT_WITH_COORDINATES,
                null,
                null,
                null,
                "[{\"page\":1,\"text\":\"Documento Exemplo\",\"x\":10,\"y\":20,\"width\":50,\"height\":10}]",
                null,
                null
        );

        String prompt = promptBuilder.buildPrompt(
                LlmModel.GPT,
                ExtractionApproach.OCR_WITH_COORDINATES,
                input,
                profile
        );

        assertThat(prompt)
                .contains("Tipo esperado: CNH")
                .contains("Campos solicitados")
                .contains("- nome (Nome, obrigatorio)")
                .contains("- cpf (CPF, obrigatorio)")
                .contains("- rg (RG, obrigatorio)")
                .contains("- dataNascimento (Data de nascimento, obrigatorio)")
                .contains("Responda exatamente um objeto JSON valido")
                .contains("Nao use Markdown")
                .contains("nao use ```json")
                .contains("Preencha este JSON e nao escreva texto fora dele")
                .contains("Extraia somente os campos solicitados")
                .contains("\"data\"")
                .contains("\"evidence\"")
                .contains("\"confidence\"")
                .contains("Copie em evidence um trecho literal")
                .contains("Use confidence entre 0.0 e 1.0")
                .contains("documentType deve permanecer \"CNH\"")
                .contains("warnings deve conter apenas frases curtas em portugues")
                .contains("Se nao houver problema real de extracao")
                .contains("cpf: retorne somente 11 digitos")
                .contains("se o valor encontrado nao tiver exatamente 11 digitos")
                .contains("dataNascimento: retorne sempre em dd-MM-yyyy")
                .contains("Se a evidencia da data estiver em dd/MM/yyyy")
                .contains("identifique qual rotulo esta visualmente mais perto")
                .contains("analise todos os candidatos possiveis")
                .contains("Compare candidatos usando rotulo proximo")
                .contains("use somente valor cujo rotulo mais proximo seja o rotulo correto")
                .contains("Se o candidato estiver mais perto de outro rotulo")
                .contains("Nao use numeros laterais")
                .contains("Use apenas valor associado ao rotulo CPF")
                .contains("O campo cpf buscado deve ter exatamente 11 digitos")
                .contains("Os mesmos 11 digitos retornados em data.cpf devem aparecer na evidencia")
                .contains("Nao escolha um numero apenas porque parece um identificador pessoal")
                .contains("Se houver um numero perto de DOC. IDENTIDADE, RG, registro ou orgao emissor")
                .contains("Procure o rotulo CPF no documento inteiro")
                .contains("leia valores na mesma linha, abaixo, acima e ao lado")
                .contains("confira se o numero esta mais perto do rotulo CPF")
                .contains("Se o documento possuir varios numeros de 11 digitos")
                .contains("Se o numero estiver mais perto de outro rotulo que nao seja CPF")
                .contains("DOC. IDENTIDADE")
                .contains("ORG EMISSOR")
                .contains("No REGISTRO")
                .contains("RENACH")
                .contains("QR-CODE")
                .contains("nao misture os campos")
                .contains("A evidencia de cpf deve conter o CPF completo")
                .contains("preferencialmente o rotulo CPF no mesmo trecho")
                .contains("Se a evidencia nao comprovar o CPF final")
                .contains("Nao confunda CPF com RG")
                .contains("RG pode vir acompanhado de orgao emissor ou UF")
                .contains("CPF nao possui sigla de orgao emissor")
                .contains("CPF pode estar formatado como XXX.XXX.XXX-XX")
                .contains("se contiver letras como X no final")
                .contains("\"rg\": null")
                .contains("Regra critica para rg")
                .contains("Use o valor associado a rotulos como RG")
                .contains("Nao use CPF como RG e nao use RG como CPF")
                .contains("RG começa com duas letras antes dos numeros")
                .contains("numero da habilitacao, nao e RG")
                .contains("Nunca use valores proximos de No REGISTRO")
                .contains("procure especificamente por rotulos de identidade")
                .contains("retorne null para rg")
                .contains("Se existir uma secao \"Candidatos por campo\"")
                .contains("use-a como guia principal")
                .contains("valide-os pelo layout complementar")
                .contains("Coordenadas ajudam no layout, mas nao autorizam inferir conteudo ausente");
    }

    @Test
    void shouldGenerateSpecificRulesForCrlvAndAddressProof() {
        ExtractionInput input = new ExtractionInput(
                ExtractionInputType.TEXT, null, null, "texto OCR", null, null, null
        );
        String crlvPrompt = promptBuilder.buildPrompt(
                LlmModel.GEMINI, ExtractionApproach.OCR_TEXT, input,
                new com.willy.tcc.doc_extractor_ai.profile.ExtractionProfile(
                        DocumentType.CRLV,
                        List.of(
                                new ExtractionFieldSpec("nome", "Nome", "text", true),
                                new ExtractionFieldSpec("cpfCnpj", "CPF/CNPJ", "identifier", true),
                                new ExtractionFieldSpec("renavam", "RENAVAM", "identifier", true),
                                new ExtractionFieldSpec("placa", "Placa", "identifier", true),
                                new ExtractionFieldSpec("chassi", "Chassi", "identifier", true),
                                new ExtractionFieldSpec("especieTipo", "Especie/tipo", "text", true),
                                new ExtractionFieldSpec("marcaModelo", "Marca/modelo", "text", true)
                        )
                )
        );
        String addressPrompt = promptBuilder.buildPrompt(
                LlmModel.GEMINI, ExtractionApproach.OCR_TEXT, input,
                new com.willy.tcc.doc_extractor_ai.profile.ExtractionProfile(
                        DocumentType.COMPROVANTE_ENDERECO,
                        List.of(
                                new ExtractionFieldSpec("nome", "Nome", "text", true),
                                new ExtractionFieldSpec("dataEmissao", "Data de emissao", "date", true),
                                new ExtractionFieldSpec("endereco", "Endereco", "text", true)
                        )
                )
        );

        assertThat(crlvPrompt)
                .contains("Tipo esperado: CRLV")
                .contains("\"cpfCnpj\": null")
                .contains("11 digitos para CPF ou 14 para CNPJ")
                .contains("RENAVAM, PLACA, CHASSI, ESPECIE/TIPO e MARCA/MODELO")
                .doesNotContain("Regra critica para cpf:");
        assertThat(addressPrompt)
                .contains("Tipo esperado: COMPROVANTE_ENDERECO")
                .contains("dataEmissao: retorne sempre em dd-MM-yyyy")
                .contains("dataEmissao e a data em que o comprovante foi emitido")
                .contains("\"endereco\": null");
    }
}
