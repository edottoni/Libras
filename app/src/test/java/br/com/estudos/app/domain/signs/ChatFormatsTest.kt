package br.com.estudos.app.domain.signs

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** Formatos que podem vir da área de transferência quando o texto é copiado do chat. */
class ChatFormatsTest {
    @Test
    fun valueOnTheLineBelowTheLabelAndBulletLists() {
        val text = """
            Significado 1
            Moradia

            Definição:
            Lugar onde alguém mora.

            Exemplos:
            - Eu moro em uma casa.
            - A casa é azul.

            Classificação gramatical:
            - Substantivo
            - Verbo (ação)

            Contexto: Família
        """.trimIndent()
        val r = ChatAnswerParser.parse(text)
        assertEquals(1, r.meanings.size)
        val m = r.meanings[0]
        assertEquals("Moradia", m.title)
        assertEquals("Lugar onde alguém mora.", m.definition)
        assertEquals(listOf("Eu moro em uma casa.", "A casa é azul."), m.examples)
        assertEquals(listOf(1, 2), m.classCodes)
        assertEquals("Família", r.context)
        assertTrue(r.warnings.isEmpty())
    }

    @Test
    fun markdownTable() {
        val text = """
            | Campo | Valor |
            |---|---|
            | Significado | Casa |
            | Definição | Lugar onde se mora |
            | Classe | Substantivo e verbo |
        """.trimIndent()
        val m = ChatAnswerParser.parse(text).meanings.single()
        assertEquals("Casa", m.title)
        assertEquals("Lugar onde se mora", m.definition)
        assertEquals(listOf(1, 2), m.classCodes)
    }

    @Test
    fun simpleJson() {
        val text = """
            {
              "significado": "Casa",
              "definicao": "Lugar onde se mora.",
              "exemplos": ["Eu moro aqui.", "A casa é grande."],
              "classificacao": "Substantivo",
              "contexto": "Lugares"
            }
        """.trimIndent()
        val r = ChatAnswerParser.parse(text)
        val m = r.meanings.single()
        assertEquals("Casa", m.title)
        assertEquals(listOf("Eu moro aqui.", "A casa é grande."), m.examples)
        assertEquals(listOf(1), m.classCodes)
        assertEquals("Lugares", r.context)
    }

    @Test
    fun markdownHeadingsAndBoldLabelsWithTwoMeanings() {
        val text = """
            Aqui está! 😊

            ### 1. Significado: Casa
            - **Definição:** Lugar onde se mora.
            - **Exemplo:** Eu moro numa casa.
            - **Classe:** Substantivo

            ### 2. Significado: Lar
            - **Definição:** Ambiente familiar.
            - **Classe:** Substantivo / Classificador
        """.trimIndent()
        val r = ChatAnswerParser.parse(text)
        assertEquals(2, r.meanings.size)
        assertEquals("Casa", r.meanings[0].title)
        assertEquals(listOf(1), r.meanings[0].classCodes)
        assertEquals("Lar", r.meanings[1].title)
        assertEquals(listOf(1, 11), r.meanings[1].classCodes)
    }

    @Test
    fun repeatedDefinitionWithoutNumberStartsANewMeaning() {
        val r = ChatAnswerParser.parse("Significado: Casa\nDefinição: Lugar onde se mora.\nDefinição: Ambiente familiar.")
        assertEquals(2, r.meanings.size)
        assertEquals("Ambiente familiar.", r.meanings[1].definition)
    }

    @Test
    fun wrappedLineContinuesButClosingTextAfterBlankLineIsIgnored() {
        val r = ChatAnswerParser.parse("DEFINICAO 1: Lugar onde\nse mora.\nOBSERVACAO 1: Usa as duas mãos.\n\nEspero ter ajudado.")
        val m = r.meanings.single()
        assertEquals("Lugar onde se mora.", m.definition)
        assertEquals("Usa as duas mãos.", m.notes)
    }

    @Test
    fun classWordsInsideExplanationsAreNotMisread() {
        val r = ChatAnswerParser.parse("CLASSIFICACAO 1: Verbo, usado em outro contexto")
        assertEquals(listOf(2), r.meanings.single().classCodes)
        assertEquals(1, r.warnings.size)
        assertEquals(listOf(0), ChatAnswerParser.parse("Classificação: Outro").meanings.single().classCodes)
        assertEquals(listOf(7), ChatAnswerParser.parse("Classificação: Articulador de pergunta").meanings.single().classCodes)
        assertEquals(
            listOf(8, 9, 10),
            ChatAnswerParser.parse("Classificação: Interjeição; Conjunção; Preposição").meanings.single().classCodes
        )
    }

    @Test
    fun contextAloneIsEnoughToShowAPreview() {
        val r = ChatAnswerParser.parse("CONTEXTO: Escola")
        assertEquals("Escola", r.context)
        assertFalse(r.isEmpty)
    }

    @Test
    fun promptAsksForOneCodeBlockAndListsRegisteredContexts() {
        val prompt = ChatPrompt.build("Casa", listOf("Família", "Escola", "família", " "))
        assertTrue(prompt.contains("bloco de código"))
        assertTrue(prompt.contains("CONTEXTO:"))
        assertTrue(prompt.contains("Escola; Família"))
        assertFalse(prompt.contains("Família; família"))
        assertTrue(ChatPrompt.build("Casa").contains("Ainda não há contextos"))
    }
}
