package com.willy.tcc.doc_extractor_ai.profile;

import com.willy.tcc.doc_extractor_ai.enums.DocumentType;
import com.willy.tcc.doc_extractor_ai.exception.BadRequestException;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Map;

/**
 * Catalogo dos campos esperados por tipo de documento.
 *
 * Esta classe centraliza a configuracao para facilitar novas adicoes: quando
 * entrar um novo tipo, basta adicionar o enum e registrar seu perfil aqui.
 */
@Service
public class ExtractionProfileService {

    private static final List<ExtractionFieldSpec> BASIC_PERSON_DOCUMENT_FIELDS = List.of(
            new ExtractionFieldSpec("nome", "Nome", "text", true),
            new ExtractionFieldSpec("cpf", "CPF", "identifier", true),
            new ExtractionFieldSpec("dataNascimento", "Data de nascimento", "date", true)
    );

    private static final List<ExtractionFieldSpec> IDENTITY_DOCUMENT_FIELDS = List.of(
            new ExtractionFieldSpec("nome", "Nome", "text", true),
            new ExtractionFieldSpec("cpf", "CPF", "identifier", true),
            new ExtractionFieldSpec("rg", "RG", "identifier", true),
            new ExtractionFieldSpec("dataNascimento", "Data de nascimento", "date", true)
    );

    private static final List<ExtractionFieldSpec> CRLV_FIELDS = List.of(
            new ExtractionFieldSpec("nome", "Nome do proprietario", "text", true),
            new ExtractionFieldSpec("cpfCnpj", "CPF/CNPJ do proprietario", "identifier", true),
            new ExtractionFieldSpec("renavam", "RENAVAM", "identifier", true),
            new ExtractionFieldSpec("placa", "Placa", "identifier", true),
            new ExtractionFieldSpec("chassi", "Chassi", "identifier", true),
            new ExtractionFieldSpec("especieTipo", "Especie/tipo", "text", true),
            new ExtractionFieldSpec("marcaModelo", "Marca/modelo", "text", true)
    );

    private static final List<ExtractionFieldSpec> ADDRESS_PROOF_FIELDS = List.of(
            new ExtractionFieldSpec("nome", "Nome", "text", true),
            new ExtractionFieldSpec("dataEmissao", "Data de emissao", "date", true),
            new ExtractionFieldSpec("endereco", "Endereco", "text", true)
    );

    private final Map<DocumentType, ExtractionProfile> profiles = Map.of(
            DocumentType.CNH, new ExtractionProfile(DocumentType.CNH, IDENTITY_DOCUMENT_FIELDS),
            DocumentType.RG, new ExtractionProfile(DocumentType.RG, IDENTITY_DOCUMENT_FIELDS),
            DocumentType.CPF, new ExtractionProfile(DocumentType.CPF, BASIC_PERSON_DOCUMENT_FIELDS),
            DocumentType.CRLV, new ExtractionProfile(DocumentType.CRLV, CRLV_FIELDS),
            DocumentType.COMPROVANTE_ENDERECO,
            new ExtractionProfile(DocumentType.COMPROVANTE_ENDERECO, ADDRESS_PROOF_FIELDS)
    );

    /**
     * Localiza o perfil de extracao que sera usado para montar o prompt.
     *
     * Novos tipos precisam ter um perfil registrado para a API aceitar a extracao.
     */
    public ExtractionProfile resolve(DocumentType documentType) {
        if (documentType == null) {
            throw new BadRequestException("Tipo de documento deve ser informado para extracao direcionada");
        }

        ExtractionProfile profile = profiles.get(documentType);

        if (profile == null) {
            throw new BadRequestException("Tipo de documento sem perfil de extracao: " + documentType);
        }

        return profile;
    }
}
