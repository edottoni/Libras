# Banco de dados do Lib (Room/SQLite)

Arquivo `estudos.db` (o nome interno continua o mesmo para não perder os dados de quem já usava o app). **Versão do esquema: 6.** `exportSchema = true`.
Nenhuma migração apaga dados e `fallbackToDestructiveMigration` **não** é usado.

## Áreas fixas

A raiz tem exatamente três áreas fixas, criadas no primeiro uso e a cada migração (idempotente): **Sinais**, **Gramática** e **Teoria**.
Elas não podem ser renomeadas, movidas ou excluídas. Só dentro de Teoria o usuário cria pastas e subpastas. Os exercícios ficam dentro de Teoria (não há pasta fixa Exercícios).
Na Gramática há dois módulos fixos: `BASIC` (**Gramática prática**) e `SPACE` (**Gramática teórica**). Os nomes na tela vêm de `GrammarModeKey.label`.

## Tabelas

Todas as relações são por ID (texto). Chaves estrangeiras com exclusão em cascata (`ON DELETE CASCADE`): 17 no total.

### `courses` (`CourseEntity`)
`id` String, chave, `name` String, `cover` String?, `position` Int, `createdAt` Long

### `folders` (`FolderEntity`)
`id` String, chave, `courseId` String, `parentId` String?, `name` String, `cover` String?, `position` Int, `createdAt` Long, `kind` String, `signOrganization` String

Chaves estrangeiras: `courseId` → CourseEntity.`id`; `parentId` → FolderEntity.`id`.

Índices: (courseId); (parentId).

### `exercises` (`ExerciseEntity`)
`id` String, chave, `courseId` String, `folderId` String?, `name` String, `cover` String?, `position` Int, `sourceFileName` String, `createdAt` Long, `shuffleQuestions` Boolean, `shuffleOptions` Boolean, `feedbackMode` String, `supportText` String

Chaves estrangeiras: `courseId` → CourseEntity.`id`; `folderId` → FolderEntity.`id`.

Índices: (courseId); (folderId).

### `questions` (`QuestionEntity`)
`id` String, chave, `exerciseId` String, `position` Int, `text` String, `correct` String, `wrongAnswers` List‹String›, `hints` List‹String›, `sourceLine` Int, `mediaCode` Int?

Chaves estrangeiras: `exerciseId` → ExerciseEntity.`id`.

Índices: (exerciseId).

### `media` (`MediaEntity`)
`id` String, chave, `exerciseId` String, `questionId` String, `type` String, `fileName` String, `originalName` String, `position` Int, `createdAt` Long

Chaves estrangeiras: `exerciseId` → ExerciseEntity.`id`; `questionId` → QuestionEntity.`id`.

Índices: (exerciseId); (questionId).

### `signs` (`SignEntity`)
`id` String, chave, `folderId` String, `name` String, `contextText` String, `type` String, `componentIds` List‹String›, `learned` Boolean, `learnedAt` Long?, `lastPracticedAt` Long?, `createdAt` Long, `notes` String, `favorite` Boolean

Chaves estrangeiras: `folderId` → FolderEntity.`id`.

Índices: (folderId).

### `sign_media` (`SignMediaEntity`)
`id` String, chave, `signId` String, `type` String, `fileName` String, `originalName` String, `position` Int, `createdAt` Long

Chaves estrangeiras: `signId` → SignEntity.`id`.

Índices: (signId).

### `sign_practice` (`SignPracticeEntity`)
`id` String, chave, `signId` String, `practicedAt` Long, `correct` Boolean, `credit` Double

Chaves estrangeiras: `signId` → SignEntity.`id`.

Índices: (signId).

### `sign_meanings` (`SignMeaningEntity`)
`id` String, chave, `signId` String, `position` Int, `title` String, `definition` String, `examples` List‹String›, `classCodes` String, `notes` String

Chaves estrangeiras: `signId` → SignEntity.`id`.

Índices: (signId).

### `grammar_modes` (`GrammarModeEntity`)
`id` String, chave, `folderId` String, `modeKey` String, `createdAt` Long

Chaves estrangeiras: `folderId` → FolderEntity.`id`.

Índices: (value = [folderId, modeKey], unique = true).

### `grammar_materials` (`GrammarMaterialEntity`)
`id` String, chave, `modeId` String, `type` String, `title` String, `content` String, `url` String, `position` Int, `createdAt` Long, `updatedAt` Long, `videoId` String, `thumbFile` String, `titleManual` Boolean, `favorite` Boolean

Chaves estrangeiras: `modeId` → GrammarModeEntity.`id`.

Índices: (modeId).

### `grammar_sets` (`GrammarSetEntity`)
`id` String, chave, `modeId` String, `name` String, `difficulty` String, `position` Int, `shuffleQuestions` Boolean, `targetCount` Int?, `createdAt` Long, `updatedAt` Long

Chaves estrangeiras: `modeId` → GrammarModeEntity.`id`.

Índices: (modeId).

### `grammar_questions` (`GrammarQuestionEntity`)
`id` String, chave, `setId` String, `position` Int, `sentence` String, `instruction` String, `explanation` String, `hints` List‹String›, `ownerNote` String, `piecesData` String, `answersData` String, `evalSequence` Boolean, `spaceMode` String, `evalSpace` Boolean, `referentsData` String, `relationsData` String, `spaceRule` String, `createdAt` Long, `updatedAt` Long

Chaves estrangeiras: `setId` → GrammarSetEntity.`id`.

Índices: (setId).

### `theory_blocks` (`TheoryBlockEntity`)
`id` String, chave, `courseId` String, `folderId` String?, `type` String, `title` String, `content` String, `url` String, `videoId` String, `thumbFile` String, `titleManual` Boolean, `favorite` Boolean, `position` Int, `createdAt` Long, `updatedAt` Long

Chaves estrangeiras: `courseId` → CourseEntity.`id`; `folderId` → FolderEntity.`id`.

Índices: (courseId); (folderId).

### `practice_sessions` (`PracticeSessionEntity`)
`id` String, chave, `area` String, `title` String, `finishedAt` Long, `total` Int, `correct` Int, `wrong` Int

## Migrações

| De → Para | O que faz |
|---|---|
| 1 → 2 | Código de mídia nas questões e tabela de mídias. |
| 2 → 3 | Pastas de sinais, sinais, mídias dos sinais e histórico de prática. |
| 3 → 4 | Significados, classificações e observações dos sinais; Gramática (modos, materiais, exercícios e questões). |
| 4 → 5 | Reorganização em três áreas fixas. Novas colunas: `signs.favorite`, `exercises.supportText`, e `videoId`, `thumbFile`, `titleManual`, `favorite` em `grammar_materials`. Novas tabelas: `theory_blocks` e `practice_sessions`. Move as pastas de sinais para a biblioteca única de Sinais (a pasta antiga vira o contexto do sinal quando ele não tinha), mescla materiais e exercícios de gramática nos dois módulos fixos (SPACE → teórica, o resto → prática) e transforma cada curso antigo em uma pasta de Teoria. Materiais antigos de tipo título ou link viram texto (o conteúdo é preservado). |
| 5 → 6 | Coluna `sign_practice.credit` (REAL, padrão 0). Linhas antigas recebem 1,0 se foram acerto de primeira, senão 0, então o **nível de cada sinal não muda** na atualização. |

### Nível de prática dos sinais
Cada pergunta respondida grava um `credit`: 1/(erros antes do acerto + 1). O nível = soma dos créditos dos últimos 30 dias ÷ 10 (máximo 100%).
Exemplos: acerto de primeira = 10%; 1 erro = 5%; 3 erros com 4 opções = 2,5%. Um sinal aprendido sem prática há mais de 180 dias é marcado como sem revisão recente.

### Histórico de práticas
`practice_sessions` recebe uma linha por prática concluída (sinais, exercícios, gramática): data, total respondido, acertos e erros. Práticas canceladas não gravam. Perguntas puladas não contam até serem respondidas.

### Arquivos
Mídias, capas e miniaturas ficam no armazenamento privado do app (`filesDir`). O banco guarda só nomes e IDs. Um arquivo só é apagado quando nenhum registro válido o usa.
