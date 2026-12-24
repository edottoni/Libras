# Lib — app Android para estudar Libras

O **Lib** é um app Android (Kotlin, Jetpack Compose, Material 3, Room/SQLite) para estudar Libras. Tudo fica salvo no aparelho; a única rede
usada é a busca de título e miniatura de vídeos do YouTube. Não há login, anúncios, telemetria nem sincronização.

- **Nome visível:** Lib. **applicationId:** `br.com.estudos.app` (mantido de propósito: trocar quebraria a atualização por cima de uma instalação existente).
- **minSdk 26 · targetSdk 35 · banco Room versão 6 · versão 1.0.0.**

## Estrutura de pastas do app
Três áreas fixas na raiz: **Sinais**, **Gramática** (Gramática prática e Gramática teórica, cada uma com Materiais, Exercícios fáceis/médios/difíceis e Praticar) e **Teoria** (pastas e subpastas criadas pelo usuário, com textos, vídeos e exercícios).

## Documentação
| Arquivo | Conteúdo |
|---|---|
| `docs/RELATORIO_FINAL.md` | O que foi feito, o que não foi, testes, compilação, limitações. **Leia primeiro.** |
| `docs/FORMATOS_TXT_E_ZIP.md` | Todos os formatos de arquivo (TXT, texto formatado, ZIP, manifesto). |
| `docs/BANCO_DE_DADOS.md` | Tabelas, relações, migrações 1→6. |
| `docs/exemplos/` | Exemplos reais de TXT de sinais, exercício, gramática e teoria. |
| `docs/ASSINATURA_E_ATUALIZACOES.md` | Chave única, versão, build assinado e atualização por cima. |
| `ferramentas/gerador_zip_teste/` | Gerador do ZIP de teste (de 45 MB a mais de 1 GB) e validador. |
| `ferramentas/assinatura/` | Scripts para gerar a keystore no seu computador. |
| `ferramentas/verificacao_dominio/` | Verificação sem Android (compila e testa o domínio). |
| `CHECKLIST_COMPLETO_LIB.txt` (entregue junto) | Tudo que deve ser testado no app, das etapas 1 a 6. |

## Compilar, assinar e atualizar
- **Codemagic:** o `codemagic.yaml` tem um workflow, `android-release`, que gera o APK de **release assinado** com a sua keystore permanente (Reference name `estudos_keystore`). Isso permite instalar versões novas **por cima** da anterior, sem perder dados.
  Passo a passo, rotina de versão e solução de problemas: `docs/ASSINATURA_E_ATUALIZACOES.md`.
- **Versão:** só em `version.properties` (`VERSION_NAME` e `VERSION_CODE`). O `VERSION_CODE` só pode aumentar.
- **Chave (keystore):** gere no seu computador com `ferramentas/assinatura/gerar_keystore.sh` (ou `.bat`) e guarde o `.jks` e as senhas fora do repositório.
- **Local:** `./gradlew assembleRelease` (sem assinatura, fora do Codemagic) e `./gradlew testDebugUnitTest`.
- **Sem Android:** `ferramentas/verificacao_dominio/rodar_verificacao.sh [arquivo.zip]` compila e testa a camada de domínio (148 testes) e roda o planejador de importação real.
- Se o build falhar, procure no log as linhas que começam com `e: file:///`: elas dizem arquivo e linha.

## Histórico de versões
## Versão 1.0.0 (etapa 6: fechamento)
- **Assinatura com chave única:** build de release assinado no Codemagic (`CM_*`), versão em `version.properties`, verificação do SHA-256 no log e documentação para retomar o projeto meses depois.
- **Importar ZIP:** para sinais que já existem, escolha entre importar como novo, ignorar, mesclar ou substituir (substituir pede confirmação segurando o botão).
- Documentação completa em `docs/` (formatos TXT/ZIP, banco, relatório final, exemplos) e checklist único de testes das etapas 1 a 6.
- Revisão final contra o prompt mestre; limitações conhecidas listadas em `docs/RELATORIO_FINAL.md`.

## Versão 0.10.0 (etapa 5: a cara nova)
- **Visual:** tema roxo escuro (claro e automático também), logo e ícone novos a partir do `modelo_de_ícone.png`
  (ícone adaptativo com versão monocromática para Android 13), tela inicial redesenhada.
- **Barra inferior flutuante** só com ícones desenhados em vetor (sem emojis): Início, Sinais, Gramática e Teoria, com a "pílula" deslizando.
- **Prática (sinais e exercícios):** acertou → explosão verde leve; errou → leve zoom, X vermelho que "cai" no centro e contorno vermelho.
  Depois de acertar as respostas ficam cinzas e com blur (blur só no Android 12+) e o botão **Continuar** aparece por cima.
  A tela também pode ser arrastada para o lado, com resistência progressiva e leve inclinação. **Pular** a questão; no fim, **Fazer questões puladas**.
- **Configurações** (engrenagem da tela inicial): tema, **Animações extras** (liga/desliga tudo isso; também respeita a escala de animação do sistema),
  Importar/Exportar, Ajuda e *Liberar memória agora*.
- **Transições:** toggle squash (interruptor), hold to confirm (limpar histórico e excluir questão), tap pill glide (barra inferior),
  skeleton handoff (início e listas), button to progress (exportar), origin aware menu (escolher contexto), search expand (busca).
- **Abertura:** tela de carregamento com logo e progresso enquanto o banco abre (curta; sem animação, ~0,25 s).
- **Memória:** cache de imagens com limite (1/8 da memória do app) que é reduzido/esvaziado quando o sistema pede memória (`onTrimMemory`).
  As listas já carregam sob demanda e as imagens são decodificadas em tamanho reduzido.

## Versão 0.9.0 (etapa 4: regras e funções)
- **Chat nos sinais:** o parser agora entende qualquer jeito de copiar do chat: valor na linha de baixo, listas, negrito,
  tabelas, JSON simples, rótulos com variações e classes separadas por `;`, `,`, `/`, "e" ou "ou". O novo prompt pede a resposta
  numa única caixa de texto, com rótulos fixos, e inclui o CONTEXTO com a lista de contextos já cadastrados. O contexto sugerido
  só é aplicado quando o campo Contexto está vazio. (`domain/signs/ChatAnswer.kt`, testes em `ChatFormatsTest`.)
- **Pontuação por tentativas:** acerto de primeira soma 10% no nível do sinal; com erros antes do acerto soma 10% ÷ (erros + 1)
  (3 erros = 2,5%). Banco versão 6 (migração 5→6: coluna `credit` em `sign_practice`; o nível de cada sinal não muda na atualização).
- **Prática de sinais:** 4 barras (aprendidos, não aprendidos, sem ver há tempo e **sinais compostos**), cada uma com setas ◂ ▸ para
  ajuste de um em um e botão *Escolher contexto* (vários contextos; sem escolher, sorteia entre todos). O máximo de cada barra
  é a quantidade de sinais do grupo nos contextos escolhidos. As três primeiras barras usam só sinais simples.
- **Gramática:** os módulos agora se chamam **Gramática prática** (antiga básica) e **Gramática teórica** (antiga espacial). Cada módulo mostra
  *Materiais*, *Exercícios* (subpastas Fáceis, Médios e Difíceis sempre visíveis) e *Praticar*. Nenhum dado foi movido ou apagado.
- **ZIP de teste:** `ferramentas/gerador_zip_teste/` (veja o LEIA-ME.txt). Valida com o planejador de importação real do app.

## Versão 0.8.0 (etapa 3: extras locais)
Tudo roda no aparelho, sem rede, sem permissões novas e **sem migração de banco** (só consultas novas).
- **Favoritos:** tela com sinais, textos e vídeos favoritos (Teoria e Gramática). *Remover* tira só a marca; o conteúdo fica.
- **Revisar agora:** lista os sinais que precisam de revisão, cada um com o motivo (errou nos últimos 14 dias; aprendido sem prática há mais de 6 meses).
  *Praticar estes sinais* abre a prática só com eles; as alternativas erradas vêm de todos os sinais com mídia.
- **Sinal do dia:** cartão na tela inicial. Prefere um sinal da fila de revisão e muda uma vez por dia. Botões *Ver sinal* e *Praticar*.
- **Busca geral offline:** sinais (nome, contexto, significados, definições, exemplos), textos de Teoria e Gramática, vídeos,
  exercícios e questões. Todas as palavras precisam aparecer; ignora acentos e maiúsculas. Filtro por tipo.
- **Histórico:** resumo geral, por área e dos últimos 7 dias (só aparece com 3 práticas em 2 dias diferentes) e lista das práticas recentes.
  *Limpar histórico* pede confirmação e não mexe nos sinais nem no nível de cada sinal.
- Código novo: `domain/extras/Extras.kt` (regras puras, com `ExtrasTest`), `data/ExtrasRepository.kt`, `ui/extras/*`.

## Versão 0.7.0 (etapa 2)
- **Exercícios:** agora dá para criar e editar questões dentro do app (pergunta, alternativa correta, incorretas, dicas),
  reordenar e excluir questões (com confirmação) e reordenar as mídias de cada questão (↑ ↓).
  Fotos e vídeos são adicionados no cartão da questão depois de salvar.
- **Quadro espacial da Gramática:** já existia (referentes arrastáveis, zona-alvo desenhada com o dedo, 6 relações,
  validação de questão completa). Nada mudou aqui.
- **Reordenação:** botões ↑ ↓ existem em sinais, mídias, componentes, significados, pastas, exercícios, questões e materiais;
  o arraste (segurar e arrastar) existe na resposta da prática de Gramática.

## Versão 0.6.0 (etapa 1 da evolução para o Lib)
- **Editor de sinais:** botões *Perguntar ao chat* (copia o pedido com o nome do sinal) e *Adicionar resposta do chat*
  (lê a área de transferência e mostra uma prévia). Nada muda antes de você tocar em *Aplicar*.
- **Prática de sinais compostos:** o sinal composto mostra 4 combinações de componentes (uma certa).
  Sem material para 3 combinações erradas, a pergunta usa as alternativas comuns e o app avisa.
- **Histórico de práticas:** cada prática concluída (sinais, exercícios, gramática) grava data, total e acertos
  na tabela `practice_sessions` (já existia no banco; nenhuma migração nova).
- **Favoritos de sinais:** botão *Favoritar* no detalhe do sinal. A tela inicial lista os favoritos.
- **Correções de build:** `LibHomeScreen`/`LibHomeViewModel` criados, `TransferScreen` ligado ao `HomeViewModel`
  e `ExerciseScreen` com material de apoio.



Kotlin + Jetpack Compose + Room. Funciona 100% offline. Interface em português do Brasil.

## Como compilar e rodar
1. Instale o **Android Studio** (versão atual) — ele já traz o JDK 17+ necessário.
2. `File > Open` e escolha a pasta `Estudos`. Aguarde o *Gradle Sync* (precisa de internet na primeira vez).
   - O arquivo `gradle-wrapper.jar` (binário) não vem no zip; o Android Studio baixa o Gradle 8.10.2 sozinho
     a partir de `gradle/wrapper/gradle-wrapper.properties`. Para usar `./gradlew` no terminal, rode uma vez `gradle wrapper`.
   - Se o Studio sugerir atualizar o Android Gradle Plugin, pode aceitar.
3. Escolha um emulador ou celular (Android 8.0+, API 26) e clique em **Run**.
4. Testes unitários do parser: `./gradlew :app:testDebugUnitTest` (ou botão direito em `TxtParserTest > Run`).

Requisitos: minSdk 26, compileSdk/targetSdk 35, Kotlin 2.0.21, AGP 8.7.3, Room 2.6.1, Compose BOM 2024.10.01
(todas as versões ficam em `gradle/libs.versions.toml`).

## Gerar o app no Codemagic
1. Suba **o conteúdo da pasta `Estudos`** (não a pasta em si) para a raiz de um repositório Git (GitHub/GitLab/Bitbucket).
   O `codemagic.yaml` precisa ficar na raiz, ao lado de `settings.gradle.kts`.
   O build usa a máquina `mac_mini_m2` (disponível no plano gratuito; já traz o Android SDK).
2. No Codemagic: *Add application* > escolha o repositório > tipo de projeto **Android** > selecione a configuração
   **`codemagic.yaml`**.
3. **APK instalável, sem configurar nada:** inicie o workflow **`android-debug`** (*Start new build*). Ao final, baixe
   o `.apk` em *Artifacts* e instale no celular (permita "instalar apps desconhecidos").
   Esse workflow também roda sozinho a cada push em `main`/`master`.
4. **APK + AAB assinados (`android-release`):** primeiro cadastre um keystore em *Teams > Code signing identities >
   Android keystores* com o nome de referência `estudos_keystore` (como criar o keystore está comentado no `codemagic.yaml`).
   Dispare manualmente ou criando uma tag `v*` (ex.: `v0.2.0`).
5. O `gradle-wrapper.jar` é gerado automaticamente durante o build (passo "Preparar o Gradle Wrapper"), e o
   `versionCode` usa o `BUILD_NUMBER` do Codemagic.

## Novidades da versão 0.3.0
- **Fotos e vídeos nos exercícios**: botão "Adicionar foto/vídeo" em cada questão (várias de uma vez). Os arquivos ficam no armazenamento
  privado do app (`files/media/<exercício>/`), copiados em fluxo, **sem limite de quantidade ou tamanho além do espaço livre do aparelho**;
  o banco (Room/SQLite) guarda só os metadados e o vínculo com a questão (migração 1→2 automática, sem perder dados).
- **Código [EX] no TXT**, logo antes de `[Pergunta]`, liga a questão às mídias `E1.jpg`, `E2.mp4`, `E2_2.png`...
- **Exportar/Importar ZIP** (menu ⋮ da tela inicial). Estrutura:
  ```
  Curso/
    Exercício A.txt
    Pasta 1/
      Exercício B.txt
      media/Exercício B/E1.jpg, E2.mp4
    media/Exercício A/E1.jpg
  ```
  Toda pasta (inclusive a do curso) tem a subpasta `media`, com uma pasta por exercício. Cada pasta de primeiro nível do ZIP é um curso.
- **Praticar**: uma questão por vez, barra de progresso dividida por questão (verde = acertou, vermelha = errou), resultado final com
  "Refazer todos" e "Refazer só os que errei". Embaralhar questões/alternativas é configurável por exercício.

## O que estava implementado antes
**Etapa 1** — navegação; banco local Room (IDs UUID estáveis, esquema exportado em `app/schemas`);
cursos, pastas e subpastas em vários níveis; criar/editar/excluir (com confirmação que lista o que será removido);
subir/descer na lista; mover pastas e exercícios entre pastas **do mesmo curso**; capa opcional
(copiada para o armazenamento privado do app, reduzida a 1024 px; sem imagem não aparece quadro vazio).

**Etapa 2** — importação de exercício a partir de **um** TXT (todas as questões = um exercício);
nome inicial = nome do arquivo sem `.txt`; leitura UTF-8 (com/sem BOM), UTF-16 com BOM ou Windows-1252; CRLF/LF/CR;
validação com linha e causa de cada problema; prévia com opção de cancelar; importação transacional (tudo ou nada);
tela do exercício (renomear, capa, excluir, lista das questões importadas); tela de **Ajuda** com o formato e exemplo copiável.

## Formato do TXT
```
[Pergunta] Enunciado
[correta] Alternativa correta
[1errada] Alternativa incorreta
[2errada] Outra incorreta
[1dica] Primeira dica
[2dica] Segunda dica
```
Marcador e texto na mesma linha; maiúsculas/minúsculas não importam; linhas em branco são ignoradas; numeração não precisa ser contínua.
Cada questão exige 1 `[correta]` e ao menos 1 `[Nerrada]`. Linha sem marcador, marcador desconhecido, `[correta]` repetido
ou questão incompleta = **erro** (a questão não é importada, mas as demais sim, com aviso na prévia).
Numeração repetida = **aviso** (as duas entradas são mantidas). Limite do arquivo: 2 MB.

## Ainda NÃO implementado
Vídeos do YouTube, backup completo/Google Drive e o histórico de tentativas (o andamento de uma prática fica só na memória:
se o app for fechado, recomeça). Capas de curso/pasta/exercício não vão no ZIP.

## Limitações conhecidas desta versão
- Mover itens só funciona dentro do mesmo curso.
- Subpastas aparecem antes dos exercícios; a ordem é ajustada dentro de cada grupo.
- Editar o texto das questões de um exercício já importado ainda não existe (reimporte o TXT corrigido); as mídias podem ser adicionadas/removidas no app.
- A ordem de cursos/pastas/exercícios dentro do ZIP importado é alfabética (a ordem manual não é guardada no ZIP).
- Diálogos de edição fecham ao girar a tela (os dados salvos não são afetados).
- `allowBackup=false`: o backup automático do Android fica desligado de propósito; o backup próprio vem na Etapa 5.


## Versão 0.4.0 — Sinais de Libras
- **Pasta de sinais**: em um curso/pasta, *Adicionar > Nova pasta de sinais (Libras)*. Abaixo do cartão da pasta aparece **Praticar sinais**.
- **Cadastro de sinal** (tela cheia): várias fotos e/ou vídeos; sinal simples ou composto (lista independente com rolagem própria e
  barra de pesquisa fixa no topo); nome; contexto (com sugestões dos contextos já usados).
- **Lista**: em cascata, compacta (miniatura, nome, contexto, tipo, barra de nível e situação). Organização por contexto, ordem alfabética,
  ordem de aprendizado ou simples/compostos (menu *Organizar*, guardada por pasta).
- **Pesquisa**: mostra os sinais que mais combinam, com mídia grande, nome embaixo à esquerda, classificações ao lado e setas ‹ › para trocar a mídia.
- **Aprendido × não aprendido**: sinal novo conta como *não aprendido*. Passa a aprendido ao ser acertado de primeira numa prática (sinal novo) ou manualmente.
  Aprendido e sem prática por 180 dias = "não vejo há um tempo".
- **Barra de nível**: acertos de primeira nos últimos 30 dias ÷ 10 (máx. 100%). Sem praticar, diminui sozinha.
- **Prática**: 3 barras (já aprendi / novos / há tempo sem ver), máx. 50 cada e limitadas ao que existe (sem sinais = barra cinza e sem arrastar).
  Modos *sinal → nome*, *nome → sinal* e *mesclado*; 4 opções com preferência por sinais aprendidos; opção errada fica cinza e as demais continuam clicáveis.
- Banco de dados: versão 3, com migração automática a partir da 2 (nenhum dado é apagado). Fotos/vídeos dos sinais ficam em `filesDir/media/<id do sinal>/`.
- **Limitação**: pastas de sinais ainda não entram no ZIP de exportação (o app avisa na exportação). Excluí-las apaga também os arquivos de mídia.
- Testes: `SignLogicTest` cobre busca, organização, categorias, nível e sorteio da prática.

## Versão 0.4.1 — correção do Codemagic
- O passo "Preparar o Gradle Wrapper" falhava com *"Directory ... does not contain a Gradle build"* (o Gradle 8.14 da máquina não roda
  `gradle wrapper` numa pasta sem `settings.gradle`). Agora o wrapper é gerado numa pasta temporária com um `settings.gradle` vazio e,
  se ainda assim falhar, o `gradlew` passa a chamar o Gradle instalado na máquina, em vez de interromper o build.

## Versão 0.5.0 — Sinais v2 e Gramática da Libras
**Banco de dados: versão 4** (migração automática 3→4; as migrações 1→2 e 2→3 continuam). Nada é apagado na atualização.

### Sinais (atualização)
- **Significados**: cada sinal tem vários significados (nome curto, definição, exemplos, observações) e **classificações gramaticais por significado**
  com os códigos 0–11 do formato (Outro, Substantivo, Verbo, Adjetivo, Advérbio, Pronome, Numeral, Articulador de pergunta, Conjunção,
  Preposição, Interjeição, Classificador). Também há observações gerais do sinal.
- **Composição**: componentes ordenáveis, de **qualquer pasta** (sinais homônimos aparecem com pasta e significado), referenciados por **ID interno**.
  O app impede ciclos (inclusive indiretos) ao salvar e ao escolher componentes; exige ≥ 1 componente; ao excluir um sinal usado em composições
  mostra quais são antes de confirmar e o retira delas.
- **Tela do sinal** (detalhe): mídia, composição (toque no componente para ver a mídia dele; só um toca por vez), significados, classes, observações e "usado em".
- **Lista**: filtros por classe, simples/composto, com fotos/vídeos/significados; busca também em significados, definições e exemplos.
- **Nomes de mídia** no padrão `nomedosinal` + `ft`/`vd` + `med` + número (ex.: `paidamaeftmed1.jpg`, `paidamaevdmed1.mp4`), numerações independentes e
  sem lacunas, recalculadas ao reordenar/remover/renomear. Decisão de segurança: no aparelho cada arquivo mantém um **nome interno fixo** e a ligação
  com o sinal é por ID; os nomes do padrão são os da tela do sinal e da **exportação**.
- **TXT de sinais versão 2** (`[TIPO_ARQUIVO] SINAIS_LIBRAS`, `[VERSAO_FORMATO] 2`): blocos `[1sinal] [1media] [1simples] [1composto] [1classificação] [1significados]`
  + `[1m.nome] [1m.def] [1m.ex] [1m.cl] [1m.obs] [1id] [1composto_ids] [1contexto] [1aprendido] [1observacoes] [1pasta]`. Texto livre usa escape de uma linha
  (`\n`, `\\`, `\;` em listas). Arquivos antigos (só os 6 primeiros marcadores, sem cabeçalho) continuam sendo lidos.
- **Importar TXT** (menu *Arquivos* da pasta): prévia com rejeitados, componentes não encontrados e duplicados (por ID e por nome), e escolha por duplicado:
  importar como novo, ignorar, mesclar ou substituir (substituir exige confirmação). A importação é uma transação única. TXT não traz mídia (use o ZIP).

### Gramática da Libras
- Nova **pasta de gramática** (*Adicionar > Nova pasta de gramática*), com dois modos independentes: **básico** e **espacial**.
- Cada modo: **material de estudo** (título, texto, link, vídeo — abertos fora do app, com validação de URL), **exercícios-base** por dificuldade
  (Fácil/Médio/Difícil, embaralhar, quantidade-alvo que cria rascunhos) e **prática**.
- **Questões**: frase em português, peças (com categoria e distratoras), respostas aceitas (principal + alternativas), dicas, explicação e observação do responsável.
  Peças comparadas **por ID** (peças com o mesmo texto não se confundem). No modo espacial: referentes arrastáveis, zonas-alvo desenhadas, relações
  (esquerda/direita/acima/abaixo/perto/longe) ou disposição livre. Questões incompletas ficam como **rascunho** e nunca entram na prática.
- **Prática**: um exercício-base ou **treino misto** (sliders por dificuldade limitados ao que existe), uma questão por vez, barra segmentada
  verde/vermelha, tentar de novo opcional (o erro continua registrado), resultado com **refazer tudo** ou **só os erros**. Montagem da resposta por toque,
  reordenação segurando e arrastando (com botões ↑ ↓ como alternativa).
- **TXT de gramática** (`[TIPO_ARQUIVO] GRAMATICA_LIBRAS`) com blocos `[INICIO_MODO]`, `[INICIO_MATERIAL]`, `[INICIO_EXERCICIO]`, `[INICIO_QUESTAO]`, `[INICIO_PECA]`,
  `[INICIO_REFERENTE]`, `[INICIO_RELACAO]`; escopo PASTA (os dois modos) ou MODO. Importação com política: adicionar como novo, mesclar (pula IDs existentes) ou substituir (com confirmação).

### ZIP completo
- Agora leva **sinais** (`<pasta>/sinais.txt` + `<pasta>/midias/<sinal [id]>/<nome no padrão>`) e **gramática** (`<pasta>/__gramatica__/gramatica.txt`) junto de exercícios e mídias.
- `manifesto.json` na raiz: versão do esquema, contagens e **tamanho + SHA-256** de cada mídia. Na importação, backup de versão mais nova que o app é bloqueado;
  mídia com tamanho diferente é ignorada com aviso; mídia de sinal também tem o SHA-256 conferido na cópia.
- Importar um ZIP cria cursos novos com identificadores novos (nunca altera o que existe). Opção explícita **"Substituir cursos existentes com o mesmo nome"**:
  só depois da importação nova dar certo, os cursos antigos de mesmo nome são apagados (com aviso e confirmação).

### Limitações conhecidas
- Não compilado/testado em dispositivo por quem escreveu esta versão: rode `:app:testDebugUnitTest` e teste a migração 3→4 num aparelho com dados da 0.4.x.
- Não há teste instrumentado de migração (precisa de aparelho/emulador e dos esquemas exportados em `app/schemas`).
- Reordenar peças arrastando exige **segurar** a peça; os botões ↑ ↓ funcionam sempre.
- TXT de sinais não carrega mídia; fotos/vídeos de sinais só viajam no ZIP.
- O andamento de uma prática (sinais ou gramática) fica só na memória.
