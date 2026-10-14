# Teste GPT real com OCR_TEXT

Este teste chama a API da OpenAI e pode consumir tokens. Use apenas quando quiser validar a extracao real.

## 1. Configurar variaveis no IntelliJ

Na configuracao de Run da aplicacao, adicione:

```text
OPENAI_API_KEY=sua_chave_aqui
APP_LLM_OPENAI_ENABLED=true
OPENAI_MODEL=gpt-4o-mini
```

Mantenha o banco PostgreSQL rodando em `localhost:5433/tcc`.

## 2. Subir a API

Rode `DocExtractorAiApplication` pelo IntelliJ.

## 3. Fazer upload de um PDF

No Postman:

```http
POST http://localhost:8080/documents
```

Body:

- `form-data`
- chave `file`
- tipo `File`
- selecione um PDF com texto selecionavel

Copie o `documentId` retornado.

## 4. Executar somente OCR_TEXT

No Postman:

```http
POST http://localhost:8080/documents/{documentId}/extractions
```

Body JSON:

```json
{
  "models": ["GPT"],
  "approaches": ["OCR_TEXT"]
}
```

Importante: para um primeiro teste real barato, prefira `OCR_TEXT`.
`RAW_DOCUMENT` agora envia midia multimodal via Spring AI; imagens sao anexadas
diretamente e PDFs sao renderizados como imagens antes do envio. Isso tende a
consumir mais tokens/tempo do que `OCR_TEXT`, especialmente em PDFs com DPI alto
ou varias paginas.

## 5. Resultado esperado

Se a OpenAI retornar o JSON no contrato esperado, a resposta tera:

```json
{
  "status": "COMPLETED",
  "totalResults": 1,
  "successfulResults": 1,
  "failedResults": 0
}
```

O campo `resultJson` devera conter:

- `documentType`
- `documentTypeConfidence`
- `summary`
- `fields`
- `tables`
- `relationships`
- `warnings`

Se a resposta vier fora do contrato, a execucao sera salva como `FAILED` e o motivo aparecera em `errorMessage`.
