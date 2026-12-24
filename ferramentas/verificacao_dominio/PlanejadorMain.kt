import br.com.estudos.app.domain.transfer.ImportPlan
import br.com.estudos.app.domain.transfer.ZipImportPlanner
import java.util.zip.ZipFile

fun main(args: Array<String>) {
    val t0 = System.currentTimeMillis()
    val plan: ImportPlan = ZipImportPlanner.plan(ZipFile(args[0]))
    val s = plan.stats
    println("canImport=${plan.canImport} blocked=${plan.blocked} (${System.currentTimeMillis() - t0} ms)")
    println("cursos=${s.courses} pastas=${s.folders} exercicios=${s.exercises} questoes=${s.questions} midiasExercicio=${s.media}")
    println("pastasSinais=${s.signFolders} sinais=${s.signs} midiasSinais=${s.signMedia}")
    println("gramaticaPastas=${s.grammarFolders} conjuntos=${s.grammarSets} questoesGramatica=${s.grammarQuestions} teoria=${s.theoryBlocks}")
    val byLevel = plan.issues.groupBy { it.severity }
    println("avisos/erros: " + byLevel.map { "${it.key}=${it.value.size}" })
    plan.issues.take(25).forEach { println("  [${it.severity}] ${it.where}:${it.line} ${it.message}") }
}
