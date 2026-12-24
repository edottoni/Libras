package br.com.estudos.app.domain.signs

import br.com.estudos.app.data.SignEntity
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

class PracticeGroupsTest {
    private val now = 1_800_000_000_000L

    private fun sign(
        id: String,
        ctx: String = "",
        type: String = "SIMPLE",
        learned: Boolean = false,
        last: Long? = null
    ) = SignEntity(
        id = id, folderId = "f", name = id, contextText = ctx, type = type, componentIds = emptyList(),
        learned = learned, learnedAt = if (learned) 1L else null, lastPracticedAt = last, createdAt = 0L
    )

    private val signs = listOf(
        sign("a", "Escola", learned = true, last = now),
        sign("b", "Família"),
        sign("c", "escola"),
        sign("d", "", learned = true, last = now - 400 * SignRules.DAY_MS),
        sign("e", "Escola", type = "COMPOUND"),
        sign("f", "Família", type = "COMPOUND", learned = true, last = now)
    )

    @Test
    fun contextOptionsMergeAccentsAndCaseAndPutNoContextLast() {
        val options = PracticeContexts.options(signs)
        assertEquals(listOf("Escola", "Família", PracticeContexts.NONE_LABEL), options.map { it.label })
        assertEquals(3, options.first { it.label == "Escola" }.count)
    }

    @Test
    fun emptySelectionKeepsEverythingAndSelectionFilters() {
        assertEquals(signs.size, PracticeContexts.filter(signs, emptySet()).size)
        val onlySchool = PracticeContexts.filter(signs, setOf(PracticeContexts.keyOf("Escola")))
        assertEquals(setOf("a", "c", "e"), onlySchool.map { it.id }.toSet())
    }

    @Test
    fun threeFirstBarsUseSimpleSignsAndTheFourthUsesCompounds() {
        fun ids(g: PracticeGroup) = PracticeGroups.candidates(g, signs, now).map { it.id }.toSet()
        assertEquals(setOf("a"), ids(PracticeGroup.PRACTICE))
        assertEquals(setOf("b", "c"), ids(PracticeGroup.NEW))
        assertEquals(setOf("d"), ids(PracticeGroup.STALE))
        assertEquals(setOf("e", "f"), ids(PracticeGroup.COMPOUND))
    }

    @Test
    fun singleSignContextAllowsOnlyOneSign() {
        val oneContext = PracticeContexts.filter(PracticeGroups.candidates(PracticeGroup.PRACTICE, signs, now), setOf(PracticeContexts.keyOf("Escola")))
        assertEquals(1, oneContext.size)
    }

    @Test
    fun plansTheRequestedAmountWithoutRepeatingAndWithTheRightOrigin() {
        val groups = listOf(
            GroupRequest(PracticeGroups.candidates(PracticeGroup.NEW, signs, now), 2),
            GroupRequest(PracticeGroups.candidates(PracticeGroup.COMPOUND, signs, now), 1),
            GroupRequest(PracticeGroups.candidates(PracticeGroup.STALE, signs, now), 1)
        )
        val plan = PracticePlans.fromGroups(groups, signs, PracticeMode.MIXED, now, Random(7))
        assertEquals(4, plan.size)
        assertEquals(4, plan.map { it.sign.id }.toSet().size)
        assertEquals(SignOrigin.STALE, plan.first { it.sign.id == "d" }.origin)
        assertTrue(plan.all { it.options.size in 2..4 && it.sign in it.options })
    }

    @Test
    fun askingForMoreThanAvailableOrZeroIsSafe() {
        val groups = listOf(
            GroupRequest(PracticeGroups.candidates(PracticeGroup.STALE, signs, now), 50),
            GroupRequest(PracticeGroups.candidates(PracticeGroup.NEW, signs, now), 0)
        )
        assertEquals(1, PracticePlans.fromGroups(groups, signs, PracticeMode.SIGN_TO_NAME, now, Random(1)).size)
        assertTrue(PracticePlans.fromGroups(groups, listOf(sign("x")), PracticeMode.MIXED, now, Random(1)).isEmpty())
    }
}
