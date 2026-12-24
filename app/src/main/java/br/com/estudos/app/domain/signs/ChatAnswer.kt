package br.com.estudos.app.domain.signs

/**
 * Texto que o botão "Perguntar ao chat" copia.
 * Pede a resposta dentro de UMA caixa de texto (bloco de código), com rótulos claros,
 * e inclui os contextos já cadastrados no app para o chat escolher um deles.
 */
object ChatPrompt {
    fun build(signName: String, knownContexts: List<String> = emptyList()): String {
        val name = signName.trim().ifEmpty { "(nome do sinal)" }
        val contexts = knownContexts.map { it.trim() }.filter { it.isNotEmpty() }
            .distinctBy { TextNorm.normalize(it) }
            .sortedBy { TextNorm.normalize(it) }
        val contextRule = if (contexts.isEmpty()) {
            "Ainda não há contextos cadastrados no app. Em CONTEXTO, sugira um contexto curto (uma ou duas palavras, por exemplo Família, Escola ou Saudações)."
        } else {
            "Contextos já cadastrados no app: " + contexts.joinToString("; ") + ". " +
                "Em CONTEXTO, escreva EXATAMENTE o nome de um contexto da lista quando algum combinar com o sinal. " +
                "Se nenhum combinar, sugira um contexto novo, curto (uma ou duas palavras)."
        }
        return """
            Você é especialista em Libras (Língua Brasileira de Sinais). Responda em português do Brasil sobre o sinal "$name".

            REGRAS DE FORMATO (o app lê esta resposta automaticamente):
            1. Escreva TODA a resposta dentro de UMA ÚNICA caixa de texto (bloco de código, com três crases no começo e no fim), para eu copiar de uma vez.
            2. Dentro da caixa, use somente os rótulos do modelo abaixo. Um rótulo por linha, no começo da linha, seguido de dois-pontos.
            3. Não use negrito, tabelas, listas com marcadores nem explicações fora dos rótulos.
            4. Se o sinal tiver mais de um significado, repita o bloco com o número seguinte (SIGNIFICADO 2, DEFINICAO 2, EXEMPLO 2 e assim por diante).
            5. Cada EXEMPLO fica em sua própria linha, com o mesmo número do significado.
            6. Em CLASSIFICACAO, use somente nomes desta lista, separados por ponto e vírgula: Outro; Substantivo; Verbo; Adjetivo; Advérbio; Pronome; Numeral; Articulador de pergunta; Conjunção; Preposição; Interjeição; Classificador.
            7. $contextRule
            8. Se não tiver certeza de um campo, deixe o campo em branco. Não invente.

            MODELO (copie os rótulos exatamente):
            ```
            SIGNIFICADO 1: (nome curto do significado)
            DEFINICAO 1: (definição em uma ou duas frases)
            EXEMPLO 1: (uma frase de exemplo)
            EXEMPLO 1: (outra frase de exemplo, se houver)
            CLASSIFICACAO 1: Substantivo; Verbo
            OBSERVACAO 1: (observação sobre este significado, se houver)
            CONTEXTO: (um contexto)
            OBSERVACOES GERAIS: (observações sobre o sinal como um todo, se houver)
            ```
        """.trimIndent()
    }
}

data class ChatMeaning(
    val title: String,
    val definition: String,
    val examples: List<String>,
    val classCodes: List<Int>,
    val notes: String
)

data class ChatResult(
    val meanings: List<ChatMeaning>,
    val generalNotes: String,
    val warnings: List<String>,
    /** Contexto sugerido pelo chat (vazio quando a resposta não trouxe). */
    val context: String = ""
) {
    val isEmpty: Boolean get() = meanings.isEmpty() && generalNotes.isBlank() && context.isBlank()
}

/**
 * Lê só os campos que o app reconhece no texto colado; o resto (introdução, conclusão, comentários) é ignorado.
 *
 * Aceita vários jeitos de copiar do chat:
 *  - `RÓTULO 1: valor` na mesma linha, com ou sem negrito (**), marcadores (-, •, 1.), # ou caixa de código;
 *  - rótulo sozinho numa linha e o valor nas linhas seguintes;
 *  - tabelas (`| Classe | Substantivo |`) e JSON simples (`"definicao": "texto",`);
 *  - rótulos com variações (Definição, Descrição, Exemplo de uso, Classe gramatical, Observações...), sem acentos ou com;
 *  - classes separadas por `;`, `,`, `/`, `|`, "e" ou "ou", com explicações entre parênteses.
 * Rótulos: SIGNIFICADO, DEFINICAO, EXEMPLO, CLASSIFICACAO, OBSERVACAO (do significado),
 * OBSERVACOES GERAIS (do sinal) e CONTEXTO.
 */
object ChatAnswerParser {
    private enum class Field { TITLE, DEFINITION, EXAMPLE, CLASSES, NOTES, GENERAL, CONTEXT }

    private class Cleaned(val text: String, val bullet: Boolean)

    private class LabelLine(val field: Field, val number: Int?, val value: String)

    private class Builder {
        var title = ""
        var definition = ""
        val examples = mutableListOf<String>()
        val classRaw = mutableListOf<String>()
        var notes = ""

        fun touched(): Boolean =
            title.isNotEmpty() || definition.isNotEmpty() || examples.isNotEmpty() || classRaw.isNotEmpty() || notes.isNotEmpty()

        fun isFull(field: Field): Boolean = when (field) {
            Field.TITLE -> title.isNotEmpty()
            Field.DEFINITION -> definition.isNotEmpty()
            Field.NOTES -> notes.isNotEmpty()
            else -> false
        }
    }

    private val LABEL_VALUE = Regex("^([A-Za-zÀ-ÿ][A-Za-zÀ-ÿ ]{1,44}?)\\s*(\\d{1,2})?\\s*(?::|=|\\s[–—-]\\s)\\s*(.*)$")
    private val LABEL_ONLY = Regex("^([A-Za-zÀ-ÿ][A-Za-zÀ-ÿ ]{1,44}?)\\s*(\\d{1,2})?\\s*:?$")
    private val PREFIX = Regex("^(?:[>#*\\-•·–—+]+\\s*|\\d{1,2}[.)]\\s+)+")
    private val JSON_LINE = Regex("^\"([^\"]{2,40})\"\\s*:\\s*(.*?),?$")
    private val SPACES = Regex("\\s+")
    private val CLASS_SPLIT = Regex("[;,|/\\n]|\\s+e\\s+|\\s+ou\\s+|\\s+\\+\\s+")
    private val PARENS = Regex("\\([^)]*\\)")

    private val CLASS_PATTERNS: List<Pair<Int, Regex>> = listOf(
        1 to Regex("\\bsubstantivos?\\b|\\bsubst\\b"),
        2 to Regex("\\bverbos?\\b"),
        3 to Regex("\\badjetivos?\\b|\\badj\\b"),
        4 to Regex("\\badverbios?\\b|\\badv\\b"),
        5 to Regex("\\bpronomes?\\b|\\bpron\\b"),
        6 to Regex("\\bnumera(?:l|is)\\b"),
        7 to Regex("\\barticulador(?:es)? de perguntas?\\b|\\binterrogativos?\\b"),
        8 to Regex("\\bconjunc(?:ao|oes)\\b|\\bconj\\b"),
        9 to Regex("\\bpreposic(?:ao|oes)\\b|\\bprep\\b"),
        10 to Regex("\\binterjeic(?:ao|oes)\\b|\\binterj\\b"),
        11 to Regex("\\bclassificador(?:es)?\\b|\\bconstruc(?:ao|oes) classificadoras?\\b")
    )

    /** Palavras que só valem como classe quando o item inteiro é essa palavra (evita falsos positivos em explicações). */
    private val EXACT_ONLY: Map<String, Int> = mapOf(
        "outro" to 0, "outros" to 0, "outra" to 0, "outras" to 0,
        "nome" to 1, "numero" to 6, "pergunta" to 7
    )

    fun parse(raw: String): ChatResult {
        val warnings = mutableListOf<String>()
        val byNumber = linkedMapOf<Int, Builder>()
        var current: Builder? = null
        var curField: Field? = null
        var curHasContent = false
        var blankSeen = false
        var general = ""
        var context = ""

        fun nextKey(): Int = (byNumber.keys.maxOrNull() ?: 0) + 1

        fun pick(field: Field, number: Int?): Builder {
            if (number != null) {
                val b = byNumber.getOrPut(number) { Builder() }
                current = b
                return b
            }
            val cur = current
            val reuse = cur != null && (if (field == Field.TITLE) !cur.touched() else !cur.isFull(field))
            if (reuse && cur != null) return cur
            val b = Builder()
            byNumber[nextKey()] = b
            current = b
            return b
        }

        fun add(field: Field, b: Builder?, text: String, continuation: Boolean, bullet: Boolean) {
            val value = text.trim()
            if (value.isEmpty()) return
            when (field) {
                Field.TITLE -> if (b != null && b.title.isEmpty()) {
                    b.title = unquote(value)
                    curHasContent = true
                }
                Field.DEFINITION -> if (b != null) {
                    b.definition = if (b.definition.isEmpty()) value else b.definition + " " + value
                    curHasContent = true
                }
                Field.EXAMPLE -> if (b != null) {
                    addExample(b, value, continuation, bullet)
                    curHasContent = true
                }
                Field.CLASSES -> if (b != null) {
                    b.classRaw.add(value)
                    curHasContent = true
                }
                Field.NOTES -> if (b != null) {
                    b.notes = if (b.notes.isEmpty()) value else b.notes + (if (continuation && !bullet) " " else "\n") + value
                    curHasContent = true
                }
                Field.GENERAL -> {
                    general = if (general.isEmpty()) value else general + (if (continuation && !bullet) " " else "\n") + value
                    curHasContent = true
                }
                Field.CONTEXT -> if (context.isEmpty()) {
                    context = unquote(value)
                    curHasContent = true
                }
            }
        }

        var curBuilder: Builder? = null
        for (rawLine in raw.replace("\r", "").split('\n')) {
            val cleaned = clean(rawLine)
            if (cleaned.text.isEmpty()) {
                blankSeen = true
                continue
            }
            val label = parseLabelLine(cleaned.text)
            if (label != null) {
                curField = label.field
                curHasContent = false
                blankSeen = false
                curBuilder = when (label.field) {
                    Field.GENERAL, Field.CONTEXT -> null
                    else -> pick(label.field, label.number)
                }
                add(label.field, curBuilder, label.value, continuation = false, bullet = false)
                continue
            }
            // Linha sem rótulo: continua o campo atual, mas só se não houver uma linha em branco depois de um valor.
            val field = curField
            if (field != null && (!curHasContent || !blankSeen)) {
                add(field, curBuilder, cleaned.text, continuation = true, bullet = cleaned.bullet)
            }
            blankSeen = false
        }

        val meanings = byNumber.entries.sortedBy { it.key }.map { it.value }.filter { it.touched() }.map { b ->
            val codes = parseClasses(b.classRaw.joinToString(";"), warnings)
            ChatMeaning(b.title, b.definition, b.examples.toList(), codes.sorted(), b.notes)
        }
        return ChatResult(meanings, general, warnings, context)
    }

    // ------------------------------------------------------------------ limpeza e rótulos
    private fun clean(raw: String): Cleaned {
        var t = raw.replace('：', ':')
            .replace("**", "").replace("__", "").replace("`", "")
            .replace(Regex("<br\\s*/?>", RegexOption.IGNORE_CASE), " ")
            .trim()
        if (t.isEmpty()) return Cleaned("", false)
        val json = JSON_LINE.matchEntire(t)
        if (json != null) t = json.groupValues[1] + ": " + json.groupValues[2].trim().removeSurrounding("\"")
        if (t.startsWith("|")) {
            val cells = t.trim('|').split('|').map { it.trim() }.filter { it.isNotEmpty() }
            if (cells.isEmpty() || cells.all { cell -> cell.all { c -> c == '-' || c == ':' || c == ' ' } }) return Cleaned("", false)
            t = if (cells.size >= 2) cells[0] + ": " + cells.drop(1).joinToString(" ") else cells[0]
        }
        var bullet = false
        val prefix = PREFIX.find(t)
        if (prefix != null) {
            bullet = true
            t = t.substring(prefix.range.last + 1).trim()
        }
        return Cleaned(t, bullet)
    }

    private fun parseLabelLine(text: String): LabelLine? {
        val mv = LABEL_VALUE.find(text)
        val labelRaw: String
        val numStr: String
        val value: String
        if (mv != null) {
            labelRaw = mv.groupValues[1]
            numStr = mv.groupValues[2]
            value = mv.groupValues[3]
        } else {
            val mo = LABEL_ONLY.find(text) ?: return null
            labelRaw = mo.groupValues[1]
            numStr = mo.groupValues[2]
            value = ""
        }
        val field = resolve(TextNorm.normalize(labelRaw).replace(SPACES, " ").trim()) ?: return null
        return LabelLine(field, numStr.toIntOrNull(), value.trim())
    }

    private fun resolve(label: String): Field? {
        fun starts(vararg words: String): Boolean = words.any { label == it || label.startsWith("$it ") }
        return when {
            label.split(' ').size > 6 -> null
            starts("observacoes gerais", "observacao geral", "observacoes sobre o sinal", "observacoes do sinal", "notas gerais") -> Field.GENERAL
            label == "observacoes" -> Field.GENERAL
            starts("observacao", "observacoes", "obs", "nota", "notas", "comentario", "comentarios") -> Field.NOTES
            starts("significado", "significados", "sentido", "acepcao", "nome curto", "titulo") -> Field.TITLE
            starts("definicao", "definicoes", "descricao", "explicacao", "conceito") -> Field.DEFINITION
            starts("exemplo", "exemplos", "frase", "frases") -> Field.EXAMPLE
            starts("classificacao", "classificacoes", "classe", "classes", "categoria gramatical", "tipo gramatical") -> Field.CLASSES
            starts("contexto", "contextos") -> Field.CONTEXT
            else -> null
        }
    }

    // ------------------------------------------------------------------ valores
    private fun unquote(s: String): String = s.trim().trim('"', '“', '”', '«', '»').trim()

    private fun addExample(b: Builder, value: String, continuation: Boolean, bullet: Boolean) {
        if (value.startsWith("[") && value.endsWith("]")) {
            value.substring(1, value.length - 1).split(Regex("\"\\s*,\\s*\"")).map { unquote(it) }
                .filter { it.isNotEmpty() }.forEach { b.examples.add(it) }
            return
        }
        val last = b.examples.lastOrNull()
        if (continuation && !bullet && last != null && last.last() !in ".!?…\"”") {
            b.examples[b.examples.size - 1] = last + " " + unquote(value)
        } else {
            b.examples.add(unquote(value))
        }
    }

    private fun parseClasses(value: String, warnings: MutableList<String>): List<Int> {
        val out = mutableListOf<Int>()
        for (rawPart in value.split(CLASS_SPLIT)) {
            val part = rawPart.replace(PARENS, " ").trim().trim('.', ':', ' ', '[', ']', '"', '\'')
            if (part.isEmpty()) continue
            val key = TextNorm.normalize(part).replace(SPACES, " ").trim()
            val found = mutableListOf<Int>()
            val number = key.toIntOrNull()
            if (number != null) {
                if (SignClass.fromCode(number) != null) found.add(number)
            } else {
                EXACT_ONLY[key]?.let { found.add(it) }
                if (found.isEmpty()) {
                    for ((code, pattern) in CLASS_PATTERNS) if (pattern.containsMatchIn(key)) found.add(code)
                }
            }
            if (found.isEmpty()) warnings.add("Classificação não reconhecida: \"$part\".") else found.forEach { if (it !in out) out.add(it) }
        }
        return out
    }
}
