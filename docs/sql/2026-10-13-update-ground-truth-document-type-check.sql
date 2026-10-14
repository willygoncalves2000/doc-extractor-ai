-- Atualiza os tipos permitidos pela constraint do PostgreSQL.
-- Executar uma vez no banco tcc, pelo DBeaver, depois de adicionar novos
-- valores ao enum DocumentType da aplicacao.

BEGIN;

ALTER TABLE document_ground_truth
    DROP CONSTRAINT IF EXISTS document_ground_truth_document_type_check;

ALTER TABLE document_ground_truth
    ADD CONSTRAINT document_ground_truth_document_type_check
    CHECK (
        document_type IS NULL
        OR document_type IN (
            'CPF',
            'RG',
            'CNH',
            'CRLV',
            'COMPROVANTE_ENDERECO'
        )
    );

COMMIT;
