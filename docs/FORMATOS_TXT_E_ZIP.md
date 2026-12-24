# Formatos de arquivo do Lib: TXT, texto formatado e ZIP

Todos os arquivos são texto UTF-8 (TXT) ou ZIP. Exemplos reais estão em `docs/exemplos/`.
O ZIP de teste (`Lib_teste_completo.zip`) usa exatamente estes formatos, e o gerador está em `ferramentas/gerador_zip_teste/`.

## 1. Regras comuns

- Uma linha = um campo: `[marcador] valor`. O valor é tudo depois do marcador e de um espaço.
- Linhas em branco são ignoradas. Uma linha com texto e sem marcador, num arquivo de exercícios, é um erro de linha (reportado na prévia como erro, com a linha).
- Escapes em campos de texto: `\\` (barra), `\n` (quebra de linha), `\r`, `\t`.
- Em campos de lista (separados por `;`), o ponto e vírgula dentro de um item é escrito `\;`.
- Todo erro ou aviso mostra o arquivo, a linha e o motivo na prévia da importação. Um item inválido não derruba o arquivo inteiro.

## 2. TXT de exercícios (pergunta e resposta)

Um arquivo por exercício. O nome do arquivo (sem `.txt`) é o nome do exercício.

| Marcador | Significado |
|---|---|
| `[Apoio]` | Material de apoio geral do exercício (texto; uma vez, no começo). |
| `[E<n>]` | Código de mídia (`E1`, `E2`...). Fica antes de `[Pergunta]`. Liga a questão aos arquivos `E<n>.*` da pasta `media/<exercício>/`. |
| `[Pergunta]` | Enunciado. Começa uma questão. |
| `[correta]` | A alternativa correta. **Só uma por questão** (um segundo `[correta]` é erro). |
| `[<n>errada]` | Alternativas incorretas (`[1errada]`, `[2errada]`...). Pelo menos uma. |
| `[<n>dica]` | Dicas progressivas, na ordem. |

Exemplo (`docs/exemplos/exercicio_exemplo.txt`):

```
[Apoio] Material de apoio: Saudações do dia a dia...

[E1]
[Pergunta] Qual é o nome do sinal mostrado na imagem?
[correta] Tudo bem
[1errada] Sempre
[2errada] Sinal-nome
[3errada] Suco
[1dica] Pense no contexto Saudações.
```

Mídias de uma questão ficam em `media/<nome do exercício>/` com o nome `E<n>.ext`; mais de uma mídia: `E<n>_2.ext`, `E<n>_3.ext`.
Na prática o app embaralha as alternativas a cada vez e confere a resposta pelos dados, não pela posição.
Questões sem a resposta correta ou sem alternativas incorretas ficam como rascunho e não entram na execução.

## 3. TXT de sinais (versão 2)

Cabeçalho:

```
[TIPO_ARQUIVO] SINAIS_LIBRAS
[VERSAO_FORMATO] 2
[NOME_PASTA] Sinais de teste
```

Depois, um bloco por sinal. O número depois de `[` é o índice do sinal no arquivo (1, 2, 3...):

| Marcador | Significado |
|---|---|
| `[nsinal]` | Nome do sinal. |
| `[nmedia]` | Nomes dos arquivos de mídia, separados por `;` (`casaftmed1.jpg;casavdmed1.mp4`). `ftmed` = foto, `vdmed` = vídeo. |
| `[nsimples]` | `1` simples, `0` composto. |
| `[ncomposto]` | Nomes dos componentes, em ordem (só composto). |
| `[nclassificação]` | Códigos das classes de todos os significados, separados por `;`. |
| `[nsignificados]` | Quantidade de significados. |
| `[nm.nome]` `[nm.def]` `[nm.ex]` `[nm.cl]` `[nm.obs]` | Por significado: nome curto, definição, exemplo (uma linha por exemplo), classes (`;`), observação. |
| `[nid]` | ID estável do sinal. |
| `[ncomposto_ids]` | IDs dos componentes, na ordem. Os componentes são ligados por ID, nunca só pelo nome. |
| `[ncontexto]` `[naprendido]` `[nobservacoes]` `[npasta]` | Contexto, `1`/`0`, observações gerais, pasta. |

Códigos de classe: 0 Outro, 1 Substantivo, 2 Verbo, 3 Adjetivo, 4 Advérbio, 5 Pronome, 6 Numeral,
7 Articulador de pergunta, 8 Conjunção, 9 Preposição, 10 Interjeição, 11 Classificador.

No ZIP, as mídias ficam em `<pasta>/midias/<Nome do sinal> [<8 primeiros caracteres do ID>]/<arquivo>`.
Na importação por TXT ou ZIP, para um sinal que já existe (mesmo ID, ou mesmo nome e contexto) o usuário escolhe:
**importar como novo, ignorar, mesclar ou substituir** (substituir pede confirmação).

## 4. TXT de gramática (versão 1)

```
[TIPO_ARQUIVO] GRAMATICA_LIBRAS
[VERSAO_FORMATO] 1
[ESCOPO] PASTA
[NOME_PASTA] Gramática de teste

[INICIO_MODO]
[CHAVE] BASICO            (BASICO = Gramática prática; ESPACO = Gramática teórica)
  [INICIO_MATERIAL] ... [FIM_MATERIAL]
  [INICIO_EXERCICIO] ... [INICIO_QUESTAO] ... [FIM_QUESTAO] ... [FIM_EXERCICIO]
[FIM_MODO]
```

- **Material** (`TIPO` = `TEXTO` ou `VIDEO`): `ID`, `TIPO`, `TITULO`, `CONTEUDO` (texto formatado, veja a seção 5), `URL`, `ID_VIDEO`, `TITULO_MANUAL`, `MINIATURA`, `FAVORITO`.
  Materiais antigos do tipo título ou link são convertidos em texto na importação (nada é perdido).
- **Exercício**: `ID`, `NOME`, `DIFICULDADE` (`FACIL`, `MEDIO`, `DIFICIL`), `EMBARALHAR`, `QUANTIDADE_ALVO`.
- **Questão**: `ID`, `FRASE_PORTUGUES`, `INSTRUCAO`, `EXPLICACAO`, `DICA` (várias), `OBSERVACAO_RESPONSAVEL`,
  peças (`INICIO_PECA`: `ID`, `TEXTO`, `CATEGORIA`, `DISTRATOR`), `ORDEM_CORRETA` e `ORDEM_ALTERNATIVA` (várias; listas de IDs de peças),
  `AVALIAR_SEQUENCIA`, `MODO_ESPACIAL` (`NENHUM`, `ZONAS`, `RELATIVO`, `LIVRE`), `AVALIAR_ESPACO`, `REGRA_ESPACIAL`,
  referentes (`INICIO_REFERENTE`: `ID`, `TEXTO`, `X`, `Y`, `ZONA` = `esquerda;topo;direita;base`) e relações (`INICIO_RELACAO`: `A`, `RELACAO`, `B`).
  Relações: `LEFT_OF`, `RIGHT_OF`, `ABOVE`, `BELOW`, `NEAR`, `FAR`.
- Uma questão com uma ou mais ordens aceitas: o app confere o conjunto de ordens aceitas, não a posição na tela.
- Questão sem todos os campos necessários é rascunho (não entra na prática).

## 5. Texto formatado (LIBTEXTO)

O editor salva o texto com estilos num código de texto. O usuário nunca vê o código. Não é HTML nem Markdown.
Um texto formatado começa com `[LIBTEXTO=1]`; texto simples sem esse cabeçalho (arquivos antigos) continua válido.

Gramática (resumo):

```
documento  = "[LIBTEXTO=1]" NL { linha NL }
linha      = { diretiva } { trecho }
diretiva   = "[#" nome [ "=" valor ] "]"      ex.: [#T1] [#LISTA] [#NUM] [#CENTRO] [#JUSTIFICADO] [#RECUO=1]
trecho     = [ "[" estilo { "+" estilo } "]" ] texto
estilo     = NEGRITO | ITALICO | SUBLINHADO | TACHADO | TAMANHO=<n> | COR=#RRGGBB | DESTAQUE=#RRGGBB
texto      = '"' { caractere | '\\"' | '\\\\' } '"'
```

- Dentro das aspas, `"` vira `\"` e a barra vira `\\`.
- Estilos combinados: `[NEGRITO+ITALICO]"texto"`.
- Título: `[#T1]`, `[#T2]`, `[#T3]`. Listas: `[#LISTA]` (marcadores) e `[#NUM]` (numerada). Alinhamento: `[#CENTRO]`, `[#DIREITA]`, `[#JUSTIFICADO]`. Recuo: `[#RECUO=n]`.
- Código inválido ou incompleto: o texto recuperável é mantido e a prévia mostra um aviso; os demais trechos são importados.
- Quando o texto formatado vai para um campo TXT (`CONTEUDO`), as quebras de linha viram `\n` (seção 1).

## 6. TXT de teoria (versão 1)

```
[TIPO_ARQUIVO] TEORIA_LIBRAS
[VERSAO_FORMATO] 1
[NOME_PASTA] Teoria 01 - Fundamentos

[INICIO_BLOCO]
[ID] ...  [TIPO] TEXTO | VIDEO   [TITULO] ...   [CONTEUDO] ...
[URL] ... [ID_VIDEO] ... [TITULO_MANUAL] 0|1 [MINIATURA] arquivo.jpg [FAVORITO] 0|1
[FIM_BLOCO]
```

Vídeo do YouTube: o cartão guarda ID, URL, título e miniatura local (`miniaturas/<arquivo>`). O vídeo nunca é reproduzido dentro do app: tocar abre o YouTube fora dele.
O título digitado pelo usuário (`TITULO_MANUAL` = 1) vale mais que o título do YouTube.

## 7. ZIP de backup/transferência

```
manifesto.json
<Curso>/                                   (pasta de Teoria)
  <Exercício>.txt
  media/<Exercício>/E1.jpg ...
  <Subpasta>/ ...                          (pastas e subpastas de Teoria, cada uma com teoria.txt e miniaturas/ se houver)
  <PastaDeSinais>/sinais.txt
  <PastaDeSinais>/midias/<sinal [id8]>/<arquivos>
  <PastaDeGramática>/__gramatica__/gramatica.txt
  <PastaDeGramática>/__gramatica__/miniaturas/<arquivos>
```

`manifesto.json`:

```
{
"formato":"ESTUDOS_BACKUP",
"versaoEsquema":4,
"versaoApp":"1.0.0",
"criadoEm":"2026-01-01T00:00:00Z",
... contadores ...,
"arquivos":[
{"caminho":"Curso/media/Ex/E1.jpg","tamanho":12345,"sha256":"<64 hex>"},
...
]
}
```

Importação:

1. O app lê o ZIP e monta uma **prévia** (cursos, pastas, exercícios, questões, sinais, mídias, gramática, teoria) com **avisos e erros** e o motivo. Nada é gravado antes de confirmar.
2. Valida o manifesto: arquivo ausente, tamanho diferente ou SHA-256 diferente é avisado. Relações que não podem ser resolvidas também.
3. O usuário confirma. Exercícios, teoria e gramática entram como itens **novos** (importar duas vezes cria cópias).
   Para **sinais** que já existem, escolhe: importar como novo, ignorar, mesclar ou substituir (com confirmação).
4. A gravação é feita em uma transação. Se algo falhar, os dados anteriores ficam como estavam e os arquivos copiados são removidos.
5. No fim aparece o relatório com o que foi realmente importado.

Exportação: gera o ZIP acima com todas as mídias locais (nunca como links) e as miniaturas dos vídeos.
