# Melhorias de 2026-08-26: Gemini com Spring AI

## Objetivo

Adicionar uma segunda LLM real ao projeto para permitir comparacao entre modelos
no TCC. A primeira nova LLM escolhida foi Gemini.

## Decisao arquitetural

Inicialmente o Gemini foi implementado com HTTP manual contra a Gemini API. Em
seguida, refinamos a implementacao para usar Spring AI, que e a proposta central
do projeto.

O fluxo atual fica assim:

```text
ExtractionService
  -> LlmClientResolver
  -> GeminiLlmClient
  -> Spring AI ChatClient
  -> GoogleGenAiChatModel
  -> Gemini API
```

Isso deixa GPT e Gemini usando a mesma abstracao principal do Spring AI:
`ChatClient`.

## O que foi alterado

- `pom.xml`: adicionado o modulo `spring-ai-google-genai`.
- `GeminiLlmClient`: deixou de montar requisicoes HTTP manualmente e passou a
  usar `ChatClient`.
- `LlmClientConfig`: passou a criar programaticamente o `GoogleGenAiChatModel`
  e o `ChatClient` especifico do Gemini.
- `application.properties`: o modelo padrao foi atualizado para
  `gemini-3.6-flash`.

## Configuracao

Por padrao, Gemini continua fake:

```text
APP_LLM_GEMINI_ENABLED=false
```

Para chamar a Gemini API real:

```text
APP_LLM_GEMINI_ENABLED=true
GEMINI_API_KEY=sua-chave
GEMINI_MODEL=gemini-3.6-flash
```

## Como testar sem custo de Gemini

Use:

```json
{
  "documentType": "CNH",
  "models": ["GEMINI"],
  "approaches": ["OCR_TEXT"]
}
```

Com `APP_LLM_GEMINI_ENABLED=false`, a resposta vem do fake e nao consome Gemini.

## Como testar com Gemini real

Ative:

```text
APP_LLM_GEMINI_ENABLED=true
GEMINI_API_KEY=sua-chave
GEMINI_MODEL=gemini-3.6-flash
```

Depois rode:

```json
{
  "documentType": "CNH",
  "models": ["GEMINI"],
  "approaches": ["OCR_TEXT"]
}
```

Esse teste consome Gemini API. Se `APP_OCR_PROVIDER=GOOGLE_VISION` e o documento
ainda nao tiver cache de OCR, tambem podera consumir Google Vision.

## Contrato

Gemini usa o mesmo prompt e o mesmo validador dos demais modelos. A resposta
continua precisando obedecer ao formato:

```json
{
  "documentType": "CNH",
  "documentTypeConfidence": 0.0,
  "data": {},
  "evidence": {},
  "confidence": {},
  "tables": [],
  "relationships": [],
  "warnings": []
}
```

## Validacao local

Executado:

```text
.\mvnw.cmd test
```

Resultado:

```text
Tests run: 15, Failures: 0, Errors: 0, Skipped: 0
BUILD SUCCESS
```
