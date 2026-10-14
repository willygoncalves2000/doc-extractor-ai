# Importacao em lote de gabaritos CSV

## Endpoint

```http
POST /ground-truths/import/{documentType}
Content-Type: multipart/form-data
```

Tipos aceitos: `RG`, `CNH`, `CPF`, `CRLV` e `COMPROVANTE_ENDERECO`. No Postman,
selecione `Body > form-data`, crie um campo chamado `file`, mude seu tipo para
`File` e selecione o CSV. O delimitador pode ser virgula ou ponto e virgula; o
arquivo deve estar em UTF-8 e pode conter campos entre aspas.

## Cabecalhos e exemplos

Para RG e CNH:

```csv
sourceFileName,nome,cpf,rg,dataNascimento
RG Maria Marcia.pdf,Maria Marcia da Silva,71926860691,MG-7.345.360,16-09-1973
```

Para CPF:

```csv
sourceFileName,nome,cpf,dataNascimento
CPF Luciano.pdf,Luciano Garcia Milani,07341396679,13-05-1985
```

Para CRLV:

```csv
sourceFileName,nome,cpfCnpj,renavam,placa,chassi,especieTipo,marcaModelo
CRLV 01.pdf,Empresa Exemplo,00123456789012,00123456789,ABC1D23,9BWZZZ377VT004251,Automovel,VW Gol
```

Para comprovante de endereco:

```csv
sourceFileName,nome,dataEmissao,endereco
Comprovante 01.pdf,Maria da Silva,03-10-2026,"Rua das Flores, 123 - Centro, Formiga/MG"
```

`sourceFileName` deve corresponder ao nome original usado no upload. A busca
ignora diferencas entre maiusculas e minusculas; se mais de um documento tiver
o mesmo nome, a linha sera rejeitada como ambigua. A ordem das colunas pode
mudar, mas os nomes precisam corresponder exatamente ao tipo informado.

Identificadores devem ser tratados como texto no Excel para preservar zeros
iniciais. `cpfCnpj` recebe CPF com 11 ou CNPJ com 14 digitos, com ou sem
pontuacao. Uma celula vazia e importada como `null`. Linhas com erro nao
impedem o cadastro das demais; a resposta informa o resultado de cada linha.
Reenviar o CSV cadastra novos gabaritos, portanto a importacao nao e idempotente.

## Resposta

A resposta informa o total de linhas, quantas foram cadastradas e quantas
falharam. Cada item inclui o numero da linha, o nome do arquivo, o status e uma
mensagem. Os gabaritos criados tambem armazenam o tipo informado no endpoint.
