package br.com.estudos.app.ui.signs

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import br.com.estudos.app.data.ExtrasRepository
import br.com.estudos.app.data.SignEntity
import br.com.estudos.app.data.SignMediaEntity
import br.com.estudos.app.data.SignRepository
import br.com.estudos.app.data.StudyRepository
import br.com.estudos.app.domain.extras.ReviewQueue
import br.com.estudos.app.domain.signs.ClassCodes
import br.com.estudos.app.domain.signs.CompositeOptions
import br.com.estudos.app.domain.signs.GroupRequest
import br.com.estudos.app.domain.signs.PracticeContexts
import br.com.estudos.app.domain.signs.PracticeGroup
import br.com.estudos.app.domain.signs.PracticeGroups
import br.com.estudos.app.domain.signs.PracticeMode
import br.com.estudos.app.domain.signs.PracticePlans
import br.com.estudos.app.domain.signs.PracticePlanner
import br.com.estudos.app.domain.signs.PracticeQuestion
import br.com.estudos.app.domain.signs.SignCategories
import br.com.estudos.app.domain.signs.SignOrigin
import br.com.estudos.app.domain.signs.SignType
import br.com.estudos.app.domain.signs.TextNorm
import br.com.estudos.app.ui.BaseViewModel
import kotlin.random.Random

enum class PracticePhase { SETUP, SESSION, DONE }

class PracticeViewModel(
    private val repo: StudyRepository,
    private val signs: SignRepository,
    private val folderId: String,
    private val extras: ExtrasRepository
) : BaseViewModel() {

    var phase by mutableStateOf(PracticePhase.SETUP)
        private set
    var loading by mutableStateOf(true)
        private set
    var folderName by mutableStateOf("")
        private set

    // ---- configuração
    var totalSigns by mutableStateOf(0)
        private set
    var newAvailable by mutableStateOf(0)
        private set
    var practiceAvailable by mutableStateOf(0)
        private set
    var staleAvailable by mutableStateOf(0)
        private set
    var compoundAvailable by mutableStateOf(0)
        private set
    var wantNew by mutableStateOf(0)
    var wantPractice by mutableStateOf(0)
    var wantStale by mutableStateOf(0)
    var wantCompound by mutableStateOf(0)

    /** Contextos escolhidos em cada barra. Vazio = todos (a escolha dos sinais é aleatória). */
    var contextSelection by mutableStateOf<Map<PracticeGroup, Set<String>>>(emptyMap())
        private set
    var mode by mutableStateOf(PracticeMode.MIXED)

    // ---- sessão
    var questions by mutableStateOf<List<PracticeQuestion>>(emptyList())
        private set
    var index by mutableStateOf(0)
        private set
    var showIntro by mutableStateOf(false)
        private set
    var firstTryCorrect by mutableStateOf(0)
        private set
    var learnedNow by mutableStateOf(0)
        private set
    val wrongIds = mutableStateListOf<String>()
    var mediaBySign by mutableStateOf<Map<String, List<SignMediaEntity>>>(emptyMap())
        private set

    private var allSigns: List<SignEntity> = emptyList()
    private var universe: List<SignEntity> = emptyList()
    private var classesById: Map<String, Set<Int>> = emptyMap()
    private var labels: Map<String, String> = emptyMap()

    /** Nome de um sinal para mostrar nas combinações; homônimos ganham o contexto para se distinguirem. */
    fun labelOf(id: String): String = labels[id] ?: "(sinal removido)"

    val current: PracticeQuestion? get() = questions.getOrNull(index)

    init {
        launchSafely("Não foi possível carregar os sinais.") { refresh() }
    }

    private suspend fun refresh() {
        loading = true
        if (isFocused) {
            refreshFocused()
            return
        }
        folderName = repo.getFolder(folderId)?.name.orEmpty()
        mediaBySign = signs.getMedia(folderId).groupBy { it.signId }
        // Sinais sem foto/vídeo (ex.: importados de um TXT) não entram na prática.
        allSigns = signs.getSigns(folderId).filter { !mediaBySign[it.id].isNullOrEmpty() }
        universe = signs.getAllSigns()
        classesById = signs.getMeaningsOfFolder(folderId).groupBy { it.signId }
            .mapValues { (_, list) -> list.flatMap { ClassCodes.parse(it.classCodes).valid }.toSet() }
        labels = labelsFor(universe)
        applyCategories()
        phase = PracticePhase.SETUP
        loading = false
    }

    private fun labelsFor(list: List<SignEntity>): Map<String, String> {
        val nameCount = list.groupingBy { TextNorm.normalize(it.name) }.eachCount()
        return list.associate { s ->
            val dup = (nameCount[TextNorm.normalize(s.name)] ?: 0) > 1
            s.id to if (dup) s.name + " (" + s.contextText.trim().ifEmpty { "outro sinal" } + ")" else s.name
        }
    }

    private fun applyCategories() {
        totalSigns = allSigns.size
        contextSelection = emptyMap()
        recomputeAvailability(initial = true)
    }

    // ---------------------------------------------------------------- barras e contextos
    fun selectedContexts(group: PracticeGroup): Set<String> = contextSelection[group].orEmpty()

    /** Sinais que a barra pode sortear, sem considerar os contextos escolhidos. */
    private fun allCandidates(group: PracticeGroup): List<SignEntity> =
        PracticeGroups.candidates(group, allSigns, System.currentTimeMillis())

    private fun candidates(group: PracticeGroup): List<SignEntity> =
        PracticeContexts.filter(allCandidates(group), selectedContexts(group))

    /** Contextos disponíveis para a barra, com a quantidade de sinais de cada um. */
    fun contextOptions(group: PracticeGroup): List<PracticeContexts.Option> = PracticeContexts.options(allCandidates(group))

    fun availableFor(group: PracticeGroup): Int = when (group) {
        PracticeGroup.PRACTICE -> practiceAvailable
        PracticeGroup.NEW -> newAvailable
        PracticeGroup.STALE -> staleAvailable
        PracticeGroup.COMPOUND -> compoundAvailable
    }

    fun wantFor(group: PracticeGroup): Int = when (group) {
        PracticeGroup.PRACTICE -> wantPractice
        PracticeGroup.NEW -> wantNew
        PracticeGroup.STALE -> wantStale
        PracticeGroup.COMPOUND -> wantCompound
    }

    fun setWant(group: PracticeGroup, value: Int) {
        val v = value.coerceIn(0, PracticePlanner.maxFor(availableFor(group)))
        when (group) {
            PracticeGroup.PRACTICE -> wantPractice = v
            PracticeGroup.NEW -> wantNew = v
            PracticeGroup.STALE -> wantStale = v
            PracticeGroup.COMPOUND -> wantCompound = v
        }
    }

    /** Setas ◂ ▸ ao lado da barra: ajuste de um em um. */
    fun adjustWant(group: PracticeGroup, delta: Int) = setWant(group, wantFor(group) + delta)

    fun setContexts(group: PracticeGroup, keys: Set<String>) {
        contextSelection = contextSelection + (group to keys)
        recomputeAvailability(initial = false)
    }

    /** O máximo de cada barra é a quantidade de sinais do grupo nos contextos escolhidos (limite de 50). */
    private fun recomputeAvailability(initial: Boolean) {
        for (group in PracticeGroup.values()) {
            val available = candidates(group).size
            val max = PracticePlanner.maxFor(available)
            when (group) {
                PracticeGroup.PRACTICE -> {
                    practiceAvailable = available
                    wantPractice = if (initial) minOf(10, max) else wantPractice.coerceAtMost(max)
                }
                PracticeGroup.NEW -> {
                    newAvailable = available
                    wantNew = if (initial) minOf(5, max) else wantNew.coerceAtMost(max)
                }
                PracticeGroup.STALE -> {
                    staleAvailable = available
                    wantStale = if (initial) minOf(5, max) else wantStale.coerceAtMost(max)
                }
                PracticeGroup.COMPOUND -> {
                    compoundAvailable = available
                    wantCompound = if (initial) minOf(3, max) else wantCompound.coerceAtMost(max)
                }
            }
        }
    }

    private val isFocused: Boolean
        get() = folderId == ReviewQueue.PRACTICE_REVIEW || folderId.startsWith(ReviewQueue.PRACTICE_ONE_PREFIX)

    /**
     * "Revisar agora" e "Sinal do dia": pratica só os sinais escolhidos. As alternativas erradas
     * vêm de todos os sinais com foto ou vídeo, de qualquer pasta. Começa direto, sem a tela de ajustes.
     */
    private suspend fun refreshFocused() {
        val now = System.currentTimeMillis()
        val pool = signs.getAllSigns()
        mediaBySign = signs.getAllMedia().groupBy { it.signId }
        allSigns = pool.filter { !mediaBySign[it.id].isNullOrEmpty() }
        universe = pool
        classesById = signs.getAllMeanings().groupBy { it.signId }
            .mapValues { (_, list) -> list.flatMap { ClassCodes.parse(it.classCodes).valid }.toSet() }
        labels = labelsFor(pool)
        val focusIds: Set<String>
        if (folderId == ReviewQueue.PRACTICE_REVIEW) {
            folderName = "Revisar agora"
            focusIds = extras.reviewItems(now).map { it.sign.id }.toSet()
        } else {
            val id = folderId.removePrefix(ReviewQueue.PRACTICE_ONE_PREFIX)
            folderName = pool.firstOrNull { it.id == id }?.name.orEmpty().ifBlank { "Sinal do dia" }
            focusIds = setOf(id)
        }
        applyCategories()
        val noOptions = mutableListOf<String>()
        val plan = allSigns.filter { it.id in focusIds }.shuffled().mapNotNull { s ->
            val options = PracticePlanner.buildOptions(s, allSigns, Random.Default)
            if (options.size < 2) {
                null
            } else {
                val origin = when {
                    !s.learned -> SignOrigin.NEW
                    SignCategories.isStale(s, now) -> SignOrigin.STALE
                    else -> SignOrigin.PRACTICE
                }
                val direction = if (Random.Default.nextBoolean()) PracticeMode.SIGN_TO_NAME else PracticeMode.NAME_TO_SIGN
                withComposite(PracticeQuestion(s, origin, direction, options), noOptions)
            }
        }
        phase = PracticePhase.SETUP
        loading = false
        if (plan.isEmpty()) {
            toast("Nada para praticar agora. O sinal precisa ter foto ou vídeo, e é preciso ter outros sinais com mídia para as alternativas.")
            return
        }
        if (noOptions.isNotEmpty()) {
            toast("Sem combinações suficientes para " + noOptions.distinct().joinToString(", ") { "\"$it\"" } + ". Essas perguntas usam as alternativas comuns.")
        }
        begin(plan)
    }

    private fun begin(plan: List<PracticeQuestion>) {
        skipped.clear()
        skippedCount = 0
        awaitingContinue = false
        correctKey = null
        questions = plan
        index = 0
        firstTryCorrect = 0
        learnedNow = 0
        wrongIds.clear()
        showIntro = plan[0].origin == SignOrigin.NEW
        phase = PracticePhase.SESSION
    }

    val canStart: Boolean
        get() = totalSigns >= 2 && (wantNew + wantPractice + wantStale + wantCompound) > 0

    fun start() {
        if (totalSigns < 2) {
            toast("Cadastre pelo menos 2 sinais para praticar.")
            return
        }
        val noOptions = mutableListOf<String>()
        val groups = PracticeGroup.values().map { GroupRequest(candidates(it), wantFor(it)) }
        val plan = PracticePlans.fromGroups(groups, allSigns, mode, System.currentTimeMillis(), Random.Default)
            .filter { q -> !mediaBySign[q.sign.id].isNullOrEmpty() }
            .map { q -> withComposite(q, noOptions) }
        if (noOptions.isNotEmpty()) {
            toast(
                "Sem combinações suficientes para " + noOptions.distinct().joinToString(", ") { "\"$it\"" } +
                    ". Essas perguntas usam as alternativas comuns."
            )
        }
        if (plan.isEmpty()) {
            toast("Escolha pelo menos 1 sinal para praticar.")
            return
        }
        begin(plan)
    }

    /** Sinal composto: troca as alternativas por 4 combinações de componentes, quando houver material para isso. */
    private fun withComposite(q: PracticeQuestion, noOptions: MutableList<String>): PracticeQuestion {
        if (SignType.from(q.sign.type) != SignType.COMPOUND || q.sign.componentIds.isEmpty()) return q
        val built = CompositeOptions.build(q.sign, q.sign.componentIds, universe, classesById, Random.Default)
        if (built == null) {
            noOptions.add(q.sign.name)
            return q
        }
        return q.copy(composite = built)
    }

    fun continueFromIntro() {
        showIntro = false
    }

    /** true depois de acertar: o botão "Continuar" aparece e a próxima pergunta só vem quando o usuário continuar. */
    var awaitingContinue by mutableStateOf(false)
        private set

    /** Chave da alternativa certa (ID do sinal ou "c<n>" nas combinações), usada para o efeito de acerto. */
    var correctKey by mutableStateOf<String?>(null)
        private set

    private val skipped = mutableListOf<PracticeQuestion>()

    /** Quantidade de perguntas puladas que ainda não foram respondidas. */
    var skippedCount by mutableStateOf(0)
        private set

    fun choose(option: SignEntity) {
        val question = current ?: return
        if (awaitingContinue || option.id in wrongIds) return
        if (option.id != question.sign.id) {
            wrongIds.add(option.id)
            return
        }
        finishCorrect(question, option.id)
    }

    /** Escolha de uma combinação (sinal composto). Errada fica cinza; certa avança. */
    fun chooseComposite(optionIndex: Int) {
        val question = current ?: return
        val composite = question.composite ?: return
        val key = "c$optionIndex"
        if (awaitingContinue || key in wrongIds) return
        if (optionIndex != composite.correctIndex) {
            wrongIds.add(key)
            return
        }
        finishCorrect(question, key)
    }

    private fun finishCorrect(question: PracticeQuestion, key: String) {
        val firstTry = wrongIds.isEmpty()
        val becomesLearned = firstTry && question.origin == SignOrigin.NEW
        if (firstTry) firstTryCorrect++
        if (becomesLearned) learnedNow++
        val signId = question.sign.id
        val mistakes = wrongIds.size
        launchSafely("Não foi possível registrar a prática.") {
            signs.recordPractice(signId, firstTry, markLearned = question.origin == SignOrigin.NEW, mistakes = mistakes)
        }
        correctKey = key
        awaitingContinue = true
    }

    /** Botão "Continuar" (ou arrastar a tela): vai para a próxima pergunta. */
    fun continueNext() {
        if (!awaitingContinue) return
        awaitingContinue = false
        correctKey = null
        advance()
    }

    /** Pula a pergunta atual. Ela volta no fim, em "Fazer questões puladas". */
    fun skip() {
        val q = current ?: return
        if (awaitingContinue || showIntro) return
        skipped.add(q)
        skippedCount = skipped.size
        advance()
    }

    /** Refaz só as perguntas puladas, em uma nova rodada. */
    fun redoSkipped() {
        if (skipped.isEmpty()) return
        val list = skipped.toList()
        begin(list)
        showIntro = false
    }

    private fun advance() {
        wrongIds.clear()
        val next = index + 1
        if (next >= questions.size) {
            index = questions.size
            phase = PracticePhase.DONE
            val total = questions.size - skipped.size
            val correct = firstTryCorrect
            val title = folderName.ifBlank { "Sinais" }
            if (total > 0) {
                launchSafely("Não foi possível guardar o histórico.") {
                    signs.recordSession("SIGNS", title, total, correct)
                }
            }
        } else {
            index = next
            showIntro = questions[next].origin == SignOrigin.NEW
        }
    }

    fun backToSetup() {
        launchSafely("Não foi possível carregar os sinais.") { refresh() }
    }
}
