# Relatório final — Lib 1.0.0

## Resumo
O Lib é um app Android (Kotlin, Jetpack Compose, Material 3, Room/SQLite) para estudar Libras, 100% local. Esta versão reúne as seis etapas de evolução a partir do projeto "Estudos" 0.5.0.
O `applicationId` real continua `br.com.estudos.app` (trocar quebraria a atualização por cima de uma instalação existente). Nome visível: **Lib**. minSdk 26, targetSdk 35, banco Room versão 6.

## Estado da compilação e dos testes (leia primeiro)
| Item | Estado |
|---|---|
| Compilação Android (Gradle/Codemagic) | Os builds reais no Codemagic apontaram e já foram corrigidos: `AnimatedVisibility` dentro de `Box` dentro de `Column` (Fx.kt) e colisão entre `var x` e `fun setX()` (LibSettings, SearchViewModel). **O próximo build confirma se o app compila por inteiro.** Antes disso: **não executada nesta sessão** (não há Android SDK no ambiente em que o código foi escrito). O workflow `android-debug` do Codemagic continua configurado. Se o build falhar, envie o log completo (linhas `e: file:///...`). |
| Camada de domínio (regras, parsers, importação) | **Compilada** com o compilador Kotlin 2.0.21 e **testada**: 148 testes unitários passando (inclui chat, pontuação, grupos da prática, extras, TXT, ZIP, gramática, texto formatado, YouTube). |
| Planejador de importação real do app | Executado sobre o ZIP de teste médio (156 MB), o pequeno (44 MB) e um de 1,3 GB: lê tudo, **0 avisos e 0 erros**. |
| Interface (Compose), banco (Room/DAOs), ViewModels | Revisão estática: todos os imports internos resolvem, símbolos novos existem, delimitadores balanceados, APIs conferidas para Compose 1.7 / Material 3 1.3. **Não compilada nem executada**: o checklist de testes cobre isso. |

Durante a revisão, a compilação do domínio encontrou e corrigiu dois erros reais (uma ambiguidade de `sumOf` em `Extras.kt` e regex de classes gramaticais que não casavam o singular).

## O que foi implementado (por área)
**Identidade e estrutura**: nome Lib, ícone adaptativo (com versão monocromática) e logo a partir do modelo enviado; três áreas fixas (Sinais, Gramática, Teoria); exercícios dentro de Teoria; migração 4→5 dos dados antigos sem apagar nada.
**Sinais**: vários significados, classes (códigos 0–11), mídias, sinais compostos por ID (ciclos bloqueados), busca, filtros, ordenação, favoritos, nível de prática por média de tentativas.
**Chat nos sinais**: "Perguntar ao chat" (prompt em caixa de texto, com a lista de contextos) e "Adicionar resposta do chat" (parser tolerante, prévia, nada muda antes de confirmar).
**Prática de sinais**: 4 barras (aprendidos, não aprendidos, sem ver há tempo, compostos) com setas de ajuste fino e escolha de contextos; modos sinal→nome, nome→sinal e mesclado; combinações para sinais compostos; resumo e histórico.
**Teoria e exercícios**: pastas e subpastas, textos formatados, cartões de vídeo do YouTube; exercícios criados e editados no app (questões, alternativas, dicas, mídias, ordem, exclusão), material de apoio, importação por TXT.
**Gramática**: Gramática prática e Gramática teórica, cada uma com Materiais (texto formatado e vídeo), Exercícios (fáceis, médios e difíceis) e Praticar; modo espacial com referentes, zona-alvo e relações.
**Importar/Exportar**: TXT de sinais v2, gramática v1, teoria v1, exercícios; ZIP com manifesto e SHA-256; prévia com avisos; duplicados de sinais (novo, ignorar, mesclar, substituir); transação com reversão.
**Extras locais**: favoritos, Revisar agora, busca geral offline, histórico, sinal do dia.
**Visual (etapa 5)**: tema roxo escuro, barra inferior flutuante só com ícones, tela inicial nova, animações (acerto, erro, Continuar com blur, arraste com resistência, pular), configurações com opção de desligar as animações extras, tela de abertura, skeleton, cache de imagens com liberação de memória.

## Assinatura e versão
Build de release assinado com a keystore permanente (variáveis `CM_*` do Codemagic), versão em `version.properties` (começa em 1.0.0 / código 1), verificação do certificado no log. Detalhes e rotina: `docs/ASSINATURA_E_ATUALIZACOES.md`. A keystore **não** está no projeto: você a gera no seu computador. A primeira instalação do release exige exportar o ZIP, desinstalar a versão de debug e importar o ZIP depois.

## Migrações do Room
Veja `docs/BANCO_DE_DADOS.md`. Nesta evolução: **4→5** (reorganização em áreas fixas, novas colunas e tabelas) e **5→6** (`sign_practice.credit`). Nenhuma usa migração destrutiva.

## Dependências
**Nenhuma dependência nova foi adicionada.** Só bibliotecas que o projeto já usava (AndroidX, Compose BOM 2024.10.01, Room, Navigation).
Rede: apenas a busca de título e miniatura de vídeos do YouTube (endpoint público oEmbed e `i.ytimg.com`, **sem chave de API**). Única permissão: `INTERNET`.

## Limitações conhecidas (honestas)
1. **Prática de Gramática** não tem os efeitos novos, o botão Continuar com blur, o arraste nem o Pular (usa Verificar e explicação). Só a prática de sinais e a execução de exercícios receberam isso.
2. **Playlists do YouTube**: o link é reconhecido e vira um cartão que abre a lista no YouTube. Listar e escolher os vídeos da playlist exige a YouTube Data API com chave, o que o prompt proíbe embutir no código. O cadastro manual de vídeos funciona.
3. **Duplicados na importação**: a escolha (novo, ignorar, mesclar, substituir) vale para **sinais** (TXT e ZIP). Exercícios, teoria e gramática do ZIP sempre entram como itens novos; a importação de TXT de gramática oferece novo, mesclar e substituir.
4. **Exercícios** têm uma única resposta correta por questão (formato preservado: um segundo `[correta]` é erro). Várias respostas corretas existem só na Gramática (ordens aceitas).
5. **Mídias de uma questão nova** só podem ser adicionadas depois de salvar a questão (não há pré-visualização antes de salvar).
6. **Blur** das respostas só existe no Android 12 ou mais novo (antes disso elas só ficam cinzas). A inclinação ao arrastar acompanha a posição, não a velocidade.
7. **Ícone**: a imagem enviada tem 145 px; foi ampliada e as bordas ficam um pouco suaves. Um arquivo de maior resolução melhora o ícone.
8. **Memória**: o Android decide quando matar o app. O Lib carrega imagens sob demanda, em tamanho reduzido, com cache limitado, e libera o cache quando o sistema pede.
9. **Importar mais de 1 GB**: o ZIP é lido em fluxo (sem carregar tudo na memória), mas o aparelho precisa de espaço livre para o ZIP e para a cópia das mídias. Teste com o ZIP grande (ferramentas/gerador_zip_teste).
10. O nome interno do projeto (`rootProject.name`, banco `estudos.db`, referências do keystore no Codemagic) continua "estudos" de propósito, para não quebrar builds e dados existentes.

## Suposições registradas
- Pontuação: ganho = 10% ÷ (erros antes do acerto + 1), como no exemplo (4 opções, 3 erros, 1 acerto = 2,5%).
- Gramática: Básica virou "Gramática prática" e Espacial virou "Gramática teórica" (decisão do usuário).
- Prática por contexto: as três primeiras barras usam só sinais simples; a barra de compostos usa os compostos em qualquer situação.
- "Sinal do dia": usa só dados locais e a data do aparelho; prefere um sinal da fila de revisão.

## Arquivos relevantes por etapa
- Etapa 1: `ui/signs/SignEditViewModel.kt`, `SignEditScreen.kt`, `PracticeViewModel.kt`, `SignDetail*`, histórico em `StudyRepository`/`GrammarRepository`/`SignRepository`.
- Etapa 2: `ui/exercise/ExerciseScreen.kt`, `ExerciseViewModel.kt`, `StudyRepository.moveMedia`.
- Etapa 3: `domain/extras/Extras.kt`, `data/ExtrasRepository.kt`, `ui/extras/*`, `LibHome*`.
- Etapa 4: `domain/signs/ChatAnswer.kt`, `PracticeGroups.kt`, pontuação (`SignRules.credit`, migração 5→6), `ui/signs/PracticeScreen.kt`, nomes da gramática, `ferramentas/gerador_zip_teste/`.
- Etapa 5: `ui/fx/Fx.kt`, `ui/components/LibNavBar.kt`, `BitmapCache.kt`, `ui/settings/*`, `ui/LibSplash.kt`, `MainActivity.kt`, `ui/theme/Theme.kt`, `LibHomeScreen.kt`, recursos de ícone.
- Etapa 6: documentação em `docs/`, duplicados de sinais no ZIP (`StudyRepository.importPlan`, `HomeScreen`/`HomeViewModel`).
