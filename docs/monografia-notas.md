# Notas para a monografia

## OCR_WITH_COORDINATES: RAW_JSON vs LAYOUT_TEXT

Durante os testes com documentos de identidade, foram comparadas duas formas de
preparar a entrada da abordagem `OCR_WITH_COORDINATES`.

### RAW_JSON

O formato `RAW_JSON` envia para a LLM uma representação mais próxima do retorno
do OCR, contendo tokens individuais, coordenadas, dimensões e confiança.

Vantagens observadas:

- preserva mais informação espacial original;
- evita que o backend introduza agrupamentos incorretos antes do envio ao
  modelo;
- facilita a auditoria detalhada do que o OCR retornou.

Limitações observadas:

- gera prompts muito maiores;
- no teste com modelo local via Ollama, o input excedeu a janela de contexto:

```text
request (8610 tokens) exceeds the available context size (4096 tokens)
```

Conclusão:

- `RAW_JSON` pode ser interessante para modelos com janelas de contexto maiores,
  como provedores em nuvem, mas não se mostrou viável no cenário local testado.

### LAYOUT_TEXT

O formato `LAYOUT_TEXT` compacta os tokens OCR em linhas visuais, tentando
preservar a leitura humana do documento.

Vantagens observadas:

- reduz bastante o tamanho da entrada;
- torna o prompt mais legível para humanos e modelos locais;
- viabiliza o uso de LLMs locais com menor janela de contexto.

Limitações observadas:

- o agrupamento pode misturar elementos semanticamente diferentes quando o
  documento possui layout denso;
- rótulos e valores podem ser separados em linhas diferentes quando possuem
  tamanhos de fonte distintos;
- linhas com assinaturas, texto legal, códigos administrativos e campos do
  documento podem induzir a LLM a associar dados incorretamente.

Exemplo analisado:

- Em um RG, o rótulo `CPF` apareceu em uma linha OCR diferente de um número
  próximo, possivelmente por diferença de altura/fonte.
- A LLM tentou compor um CPF concatenando tokens próximos, mas o validador do
  backend anulou o valor por não possuir 11 dígitos.

### Trade-off identificado

Há um trade-off central entre completude e viabilidade:

- representações mais completas preservam mais dados, mas aumentam custo,
  latência e risco de exceder o contexto;
- representações compactas tornam modelos locais viáveis, mas dependem da
  qualidade do pré-processamento.

### Caminho técnico sugerido

Manter `LAYOUT_TEXT` como padrão para modelos locais e evoluir o agrupamento de
layout:

- usar sobreposição vertical e altura dos tokens, não apenas centro `y`;
- quebrar segmentos por distância horizontal;
- evitar linhas muito longas;
- futuramente avaliar um formato orientado a vizinhança de campos-alvo, como
  `nome`, `cpf`, `rg` e `dataNascimento`.

### Evolução implementada no pré-processamento

Após observar que rótulo e valor podiam ficar em linhas diferentes por causa de
tamanhos de fonte distintos, o `OcrLayoutTextBuilder` foi ajustado.

A nova estratégia:

- agrupa tokens considerando a caixa vertical, não apenas o centro `y`;
- usa uma tolerância dinâmica baseada na altura dos tokens;
- divide linhas por grandes lacunas horizontais.
- usa uma faixa vertical representativa da linha, baseada no centro e altura
  média, para evitar que uma linha cresça indefinidamente ao incorporar tokens
  altos;
- quebra segmentos muito largos ou com tokens demais, reduzindo linhas
  semanticamente confusas.

Objetivo:

- aproximar rótulos pequenos de valores maiores quando eles pertencem à mesma
  linha visual;
- reduzir a mistura de campos com assinaturas, códigos e texto legal em uma
  única linha.

Essa etapa representa uma solução intermediária entre `RAW_JSON` e texto OCR
linear: mantém a entrada compacta para modelos locais, mas tenta preservar mais
estrutura visual do documento.

## Impacto da orientação do documento no OCR com coordenadas

Durante os testes com documentos de identidade, foi observado que a orientação
visual do arquivo influencia diretamente a qualidade da abordagem
`OCR_WITH_COORDINATES`.

Em um dos casos analisados, o documento original estava com o conteúdo principal
na vertical. O OCR conseguiu detectar tokens textuais, mas a organização espacial
ficou semanticamente prejudicada. Rótulos e valores que pertenciam ao mesmo campo
apareceram distantes ou misturados com outros elementos do documento.

Efeitos observados:

- o campo `nome` foi misturado com rótulos como `REGISTRO GERAL`, filiação,
  naturalidade e origem;
- o rótulo `CPF` apareceu em uma região, enquanto o número completo apareceu em
  outro contexto;
- `DATA EXPEDIÇÃO` e `DATA DE NASCIMENTO` ficaram próximas no texto preparado,
  aumentando o risco de associação incorreta;
- a LLM local passou a gerar uma resposta instável, incluindo `warnings`
  excessivos e caracteres fora do idioma esperado.

Quando o mesmo documento foi rotacionado manualmente para a orientação correta,
o resultado melhorou significativamente. A extração passou a recuperar
corretamente `cpf`, `rg` e `dataNascimento`, restando principalmente ajustes no
campo `nome`.

Conclusão:

- a falha não foi apenas de prompt ou da LLM;
- a etapa de preparação espacial do OCR depende da orientação adequada do
  documento;
- documentos rotacionados ou digitalizados em orientação inadequada podem
  degradar fortemente a abordagem `OCR_WITH_COORDINATES`.
- esse problema provavelmente foi agravado pela necessidade de transformar o
  retorno bruto do OCR em uma representação textual agrupada (`LAYOUT_TEXT`).
  Como a LLM local não conseguiu processar o `RAW_JSON` completo por limite de
  contexto, foi necessário compactar os tokens em linhas e segmentos antes do
  envio. Essa compactação reduz o tamanho da entrada, mas também introduz uma
  etapa intermediária de interpretação do layout. Quando o documento está
  rotacionado ou possui orientação inadequada, esse agrupamento pode associar
  rótulos e valores de forma incorreta.

Decisão do projeto:

- essa limitação foi registrada como uma ameaça à validade e como ponto de
  melhoria futura;
- a correção automática de orientação não será implementada neste momento.

Trabalho futuro sugerido:

- implementar normalização automática de orientação antes do OCR;
- testar rotações candidatas (`0`, `90`, `180`, `270`) e selecionar a versão com
  melhor qualidade de layout;
- usar métricas heurísticas, como quantidade de rótulos esperados encontrados,
  alinhamento entre rótulos e valores e densidade de candidatos por campo, para
  escolher a melhor orientação antes de enviar o conteúdo à LLM.

## COMPACT_TOKENS como alternativa intermediária

Após observar que `LAYOUT_TEXT` podia introduzir erros por agrupamento, foi
implementado um terceiro formato para `OCR_WITH_COORDINATES`: `COMPACT_TOKENS`.

Esse formato mantém os tokens individuais detectados pelo OCR, mas remove a
verbosidade do JSON bruto. Cada token é representado em uma linha compacta:

```text
x|y|largura|altura|texto
```

Exemplo:

```text
162|542|31|8|NOME
210|543|40|10|SILVA
190|631|90|30|719268606-91
168|659|18|6|CPF
```

Objetivo:

- preservar mais informação espacial original do OCR;
- evitar que o backend reconstrua linhas semanticamente incorretas;
- reduzir o tamanho da entrada em relação ao `RAW_JSON`.

Resultado experimental observado:

- Para o modelo local testado via Ollama, `COMPACT_TOKENS` reduziu o tamanho da
  entrada e melhorou a estabilidade da resposta, mas ainda apresentou erros em
  campos dependentes de interpretação espacial, como `nome` e algumas datas.
- Para modelos em nuvem, especificamente GPT e Gemini, `COMPACT_TOKENS` se saiu
  melhor que `LAYOUT_TEXT`.

Interpretação:

- `LAYOUT_TEXT` facilita a leitura humana e reduz a responsabilidade espacial da
  LLM, mas pode induzir erro quando o agrupamento feito pelo backend mistura
  campos diferentes.
- `COMPACT_TOKENS` preserva mais fielmente o retorno do OCR e evita parte dessa
  distorção intermediária.
- Modelos mais fortes, como GPT e Gemini, parecem lidar melhor com o formato
  compacto de coordenadas, conseguindo interpretar a proximidade visual sem
  depender tanto de linhas reconstruídas pelo backend.

Conclusão parcial:

- `COMPACT_TOKENS` deve ser mantido como alternativa relevante para
  `OCR_WITH_COORDINATES`.
- Para experimentos com GPT e Gemini, ele pode ser um formato preferencial em
  relação ao `LAYOUT_TEXT`.
- Para modelos locais, seu benefício depende da capacidade do modelo de
  interpretar coordenadas compactas e deve ser avaliado caso a caso.

## RAW_DOCUMENT: diferença entre PDF nativo e imagem renderizada

Durante os testes da abordagem `RAW_DOCUMENT`, foi observado que Gemini teve
resultado superior ao GPT em alguns documentos.

Ao analisar a implementação, foi identificada uma diferença importante no tipo
de entrada enviado a cada provedor:

- Gemini recebia o PDF original como `application/pdf`;
- GPT recebia páginas do PDF renderizadas como imagens PNG.

Essa diferença ocorre porque o Gemini, no fluxo implementado com Spring AI,
suporta melhor o envio de PDF nativo. Já o GPT, no caminho inicialmente usado,
seguia uma estratégia visual baseada em imagem renderizada.

Foi realizado um experimento para enviar o PDF original também ao GPT usando o
mesmo mecanismo de `Media` do Spring AI. O teste falhou por excesso de contexto:

```text
This model's maximum context length is 128000 tokens.
However, your messages resulted in 490639 tokens.
```

Interpretação:

- O envio de PDF nativo para GPT via Spring AI `ChatClient` não se mostrou
  viável no fluxo atual;
- a representação enviada ficou grande demais para a janela de contexto do
  modelo;
- portanto, a abordagem `RAW_DOCUMENT` não é perfeitamente idêntica entre
  provedores, pois depende das capacidades e limitações de cada integração.

Decisão do projeto:

- Para Gemini, manter o envio do PDF original, pois apresentou melhor resultado
  e aproveita uma capacidade nativa do provedor;
- Para GPT, manter a renderização de PDF como imagem no `RAW_DOCUMENT`, pois o
  envio de PDF nativo via Spring AI excedeu o limite de contexto;
- Registrar essa diferença como limitação experimental e como característica da
  integração multimodal entre provedores.

Implicação metodológica:

- Há duas formas de analisar os resultados:
  - comparação controlada, usando a mesma representação para todos os modelos;
  - comparação prática, usando a melhor capacidade disponível em cada provedor.
- Para o objetivo aplicado do projeto, a comparação prática é relevante, pois
  mostra qual combinação de modelo e estratégia funciona melhor em um sistema
  real.
- Para discussão acadêmica, é importante deixar claro que o `RAW_DOCUMENT` varia
  entre provedores quando um deles suporta PDF nativo e outro exige conversão.

## Avaliacao dos resultados contra gabaritos manuais

A API passou a comparar os valores extraidos pelas LLMs com os gabaritos
manuais cadastrados para cada documento e tipo. A avaliacao e deterministica e
usa resultados persistidos; nao faz novas chamadas a LLM ou OCR.

Decisoes metodologicas para a comparacao:

- **Nome:** remover acentos, ignorar diferencas entre maiusculas/minusculas e
  reduzir sequencias de espacos a um unico espaco antes de comparar. Pontuacao
  permanece significativa.
- **CPF:** remover caracteres que nao sejam digitos e comparar os digitos
  restantes. Nao validar digitos verificadores nesta etapa; CPF incorreto deve
  continuar visivel e ser contado como divergencia em relacao ao gabarito.
- **RG:** remover pontuacao e espacos, converter letras para maiusculas e
  comparar o restante. Letras sao preservadas, portanto prefixos `M` e `MG`
  nao sao equivalentes.
- **Data de nascimento:** interpretar datas nos formatos `dd-MM-yyyy`,
  `dd/MM/yyyy` e ISO `yyyy-MM-dd`; formatos validos que representam o mesmo dia
  sao considerados iguais. Datas nao reconhecidas recebem status `INVALID`.
- **Outros campos:** remover espacos excedentes e ignorar caixa, sem remover
  acentos.
- Campos vazios no gabarito recebem `NOT_EVALUATED` e nao entram no
  denominador. Valor extraido vazio recebe `MISSING`; falha da execucao recebe
  `EXTRACTION_FAILED`; valores diferentes recebem `MISMATCH`.
- `INVALID`, `MISSING`, `MISMATCH` e `EXTRACTION_FAILED` contam como nao acerto.
  Falhas tambem sao apresentadas separadamente na taxa de falha.
- Quando todos os campos estao vazios no gabarito, o resultado nao e usado no
  percentual de correspondencia completa.

Indicadores apresentados:

- **Acuracia por campo:** total de campos `MATCH` dividido pelo total de campos
  avaliaveis, em percentual.
- **Correspondencia completa:** percentual de resultados nos quais todos os
  campos preenchidos no gabarito foram `MATCH`.
- Resultados sao agrupados por modelo e abordagem; o relatorio aceita filtros
  por documento e por `executionId`.

## Perfis adicionais de documentos

Foram adicionados perfis direcionados para `CRLV` e `COMPROVANTE_ENDERECO`.
Cada perfil define previamente os campos solicitados:

- `CRLV`: `nome`, `cpfCnpj`, `renavam`, `placa`, `chassi`, `especieTipo` e
  `marcaModelo`;
- `COMPROVANTE_ENDERECO`: `nome`, `dataEmissao` e `endereco`.

`cpfCnpj` representa CPF ou CNPJ em um campo textual, aceitando 11 ou 14
digitos. Identificadores permanecem como strings para preservar zeros iniciais.
A data do comprovante foi definida como **data de emissao**, nao vencimento ou
periodo de referencia.

O cadastro em lote continua usando o perfil para determinar o cabecalho do CSV;
nao foi criada tabela especifica por tipo. A comparacao normaliza CPF/CNPJ e
RENAVAM removendo formatacao, placa/chassi/RG removendo separadores e ignorando
caixa, datas por valor de calendario, e endereco ignorando acentos, caixa,
pontuacao e espacos excedentes. Essas regras afetam a comparacao; evidencias
continuam preservando a forma literal observada pela LLM.

### Limite de contexto em modelos locais

Comprovantes de endereco podem conter mais texto que documentos de identidade,
e a janela de contexto do Ollama depende do modelo e da configuracao local. A
implementacao dos novos perfis **nao altera** o tratamento do tamanho da
entrada. Para uma etapa futura, podem ser avaliadas: selecao das paginas
relevantes, divisao do texto em blocos com sobreposicao e agregacao dos campos,
ou selecao por rotulos/candidatos antes do prompt. Cada alternativa pode omitir
contexto ou alterar a comparabilidade entre modelos; deve ser medida contra os
gabaritos antes de ser adotada. Aumentar a janela do Ollama tambem depende da
memoria disponivel e nao e uma solucao universal.

O endpoint e `GET /evaluations?documentType=RG`. A avaliacao inclui todos os
resultados persistidos do tipo solicitado quando nao ha filtros adicionais.
Para relatar um experimento, os resultados agrupados devem pertencer a mesma
configuracao experimental; repeticoes com prompts ou configuracoes diferentes
nao devem ser misturadas sem identificacao no protocolo da monografia.
