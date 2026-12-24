package br.com.estudos.app.domain.signs

import br.com.estudos.app.data.SignEntity
import kotlin.random.Random

/** As quatro barras da configuração da prática de sinais. */
enum class PracticeGroup(val title: String) {
    PRACTICE("Já aprendi (só praticar)"),
    NEW("Ainda não aprendi (aprender)"),
    STALE("Não vejo há um tempo (6 meses sem praticar)"),
    COMPOUND("Sinais compostos")
}

/** Contextos de um conjunto de sinais, para o botão "Escolher contexto". */
object PracticeContexts {
    const val NONE_LABEL = "Sem contexto"

    data class Option(val key: String, val label: String, val count: Int)

    /** Chave de comparação: sem acentos e sem diferenciar maiúsculas. Contexto em branco = "". */
    fun keyOf(context: String): String = TextNorm.normalize(context)

    fun options(signs: List<SignEntity>): List<Option> =
        signs.groupBy { keyOf(it.contextText) }
            .map { (key, list) -> Option(key, list.first().contextText.trim().ifEmpty { NONE_LABEL }, list.size) }
            .sortedWith(compareBy({ it.key.isEmpty() }, { it.label.lowercase() }))

    /** Seleção vazia = todos os contextos (a escolha dos sinais é aleatória entre eles). */
    fun filter(signs: List<SignEntity>, selectedKeys: Set<String>): List<SignEntity> =
        if (selectedKeys.isEmpty()) signs else signs.filter { keyOf(it.contextText) in selectedKeys }
}

class GroupRequest(val candidates: List<SignEntity>, val want: Int)

object PracticeGroups {
    fun isCompound(sign: SignEntity): Boolean = SignType.from(sign.type) == SignType.COMPOUND

    /**
     * Sinais que cada barra pode sortear. As três primeiras barras usam só sinais simples,
     * separados por situação (já aprendidos, ainda não aprendidos, sem ver há tempo).
     * A barra de compostos usa todos os sinais compostos, em qualquer situação.
     */
    fun candidates(group: PracticeGroup, signs: List<SignEntity>, now: Long): List<SignEntity> {
        val categories = SignCategories.categorize(signs.filter { !isCompound(it) }, now)
        return when (group) {
            PracticeGroup.NEW -> categories.newSigns
            PracticeGroup.PRACTICE -> categories.practice
            PracticeGroup.STALE -> categories.stale
            PracticeGroup.COMPOUND -> signs.filter { isCompound(it) }
        }
    }

    fun originOf(sign: SignEntity, now: Long): SignOrigin = when {
        !sign.learned -> SignOrigin.NEW
        SignCategories.isStale(sign, now) -> SignOrigin.STALE
        else -> SignOrigin.PRACTICE
    }
}

object PracticePlans {
    /**
     * Sorteia [GroupRequest.want] sinais de cada grupo (sem repetir um sinal entre grupos) e monta as perguntas.
     * As alternativas erradas vêm de [pool].
     */
    fun fromGroups(
        groups: List<GroupRequest>,
        pool: List<SignEntity>,
        mode: PracticeMode,
        now: Long,
        random: Random
    ): List<PracticeQuestion> {
        if (pool.size < 2) return emptyList()
        val picked = LinkedHashMap<String, SignEntity>()
        for (group in groups) {
            group.candidates.filter { it.id !in picked }.shuffled(random).take(group.want.coerceAtLeast(0))
                .forEach { picked[it.id] = it }
        }
        return picked.values.toList().shuffled(random).mapNotNull { sign ->
            val direction = when (mode) {
                PracticeMode.SIGN_TO_NAME -> PracticeMode.SIGN_TO_NAME
                PracticeMode.NAME_TO_SIGN -> PracticeMode.NAME_TO_SIGN
                PracticeMode.MIXED -> if (random.nextBoolean()) PracticeMode.SIGN_TO_NAME else PracticeMode.NAME_TO_SIGN
            }
            val options = PracticePlanner.buildOptions(sign, pool, random)
            if (options.size < 2) null else PracticeQuestion(sign, PracticeGroups.originOf(sign, now), direction, options)
        }
    }
}
