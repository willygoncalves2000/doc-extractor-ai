package com.willy.tcc.doc_extractor_ai.profile;

import com.willy.tcc.doc_extractor_ai.enums.DocumentType;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class ExtractionProfileServiceTest {

    private final ExtractionProfileService service = new ExtractionProfileService();

    @Test
    void shouldIncludeRgForIdentityDocuments() {
        ExtractionProfile cnhProfile = service.resolve(DocumentType.CNH);
        ExtractionProfile rgProfile = service.resolve(DocumentType.RG);

        assertThat(fieldKeys(cnhProfile)).containsExactly("nome", "cpf", "rg", "dataNascimento");
        assertThat(fieldKeys(rgProfile)).containsExactly("nome", "cpf", "rg", "dataNascimento");
    }

    @Test
    void shouldKeepCpfDocumentWithoutRg() {
        ExtractionProfile cpfProfile = service.resolve(DocumentType.CPF);

        assertThat(fieldKeys(cpfProfile)).containsExactly("nome", "cpf", "dataNascimento");
    }

    @Test
    void shouldProvideFieldsForNewDocumentTypes() {
        assertThat(fieldKeys(service.resolve(DocumentType.CRLV)))
                .containsExactly("nome", "cpfCnpj", "renavam", "placa", "chassi", "especieTipo", "marcaModelo");
        assertThat(fieldKeys(service.resolve(DocumentType.COMPROVANTE_ENDERECO)))
                .containsExactly("nome", "dataEmissao", "endereco");
    }

    private String[] fieldKeys(ExtractionProfile profile) {
        return profile.fields()
                .stream()
                .map(ExtractionFieldSpec::key)
                .toArray(String[]::new);
    }
}
