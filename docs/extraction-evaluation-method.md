# Metodo de avaliacao das extracoes

## Uso da API

O relatorio compara extracoes persistidas com os gabaritos associados ao mesmo
documento e tipo. A avaliacao nao chama LLMs nem OCR.

```http
GET /evaluations?documentType=RG
GET /evaluations?documentType=RG&documentId={documentId}
GET /evaluations?documentType=RG&documentId={documentId}&executionId={executionId}
```

O tipo e obrigatorio. `documentId` restringe o relatorio a um documento e
`executionId` restringe aos resultados daquela execucao. Sem filtros opcionais,
o endpoint inclui todos os resultados persistidos para documentos que possuem
gabarito daquele tipo.

## Regras por campo

| Campo | Normalizacao antes da comparacao |
|---|---|
| `nome` | Remove acentos, ignora caixa e reduz espacos consecutivos; preserva pontuacao. |
| `cpf` | Mantem apenas digitos. Nao valida digitos verificadores. |
| `rg` | Mantem letras e digitos, ignora pontuacao/espacos e converte letras para maiusculas. Prefixos `M` e `MG` continuam diferentes. |
| `dataNascimento` | Converte `dd-MM-yyyy`, `dd/MM/yyyy` e `yyyy-MM-dd` para a mesma data ISO antes de comparar. |
| Outros campos | Remove espacos excedentes e ignora caixa; preserva acentos e pontuacao. |

Se uma data nao puder ser interpretada nos formatos aceitos, o campo recebe
`INVALID`. Essas regras eliminam diferencas de apresentacao, mas mantem
divergencias no dado em si.

## Status por campo

- `MATCH`: os valores sao iguais apos a normalizacao definida para o campo.
- `MISMATCH`: ha valores nos dois lados, mas eles diferem.
- `MISSING`: o gabarito tem valor, mas a extracao retornou vazio ou `null`.
- `INVALID`: o valor nao pode ser normalizado, como uma data fora dos formatos
  aceitos.
- `EXTRACTION_FAILED`: a chamada de extracao falhou; conta como campo nao
  extraido quando o gabarito tem valor.
- `NOT_EVALUATED`: o campo esta vazio no gabarito e nao entra no denominador.
- Se todos os campos do gabarito estiverem vazios, a correspondencia completa
  do resultado fica sem valor e esse resultado nao entra no percentual.

## Indicadores

- **Acuracia por campo (%)** = campos `MATCH` / campos avaliaveis * 100.
- **Correspondencia completa (%)** = resultados com todos os campos avaliaveis
  em `MATCH` / resultados avaliados * 100.
- **Falhas de extracao** sao contadas separadamente e permanecem no relatorio;
  seus campos esperados nao sao removidos da avaliacao.

Os resultados sao agrupados por modelo e abordagem. Se o endpoint for chamado
sem `documentId` e `executionId`, ele agrega todos os resultados salvos para o
tipo solicitado. Para resultados de monografia, mantenha a configuracao do
experimento consistente e registre modelo, abordagem, prompt e periodo da
coleta. O relatorio nao deduplica repeticoes nem seleciona automaticamente a
ultima execucao.
