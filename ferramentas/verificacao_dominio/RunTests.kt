import org.junit.Test

fun main(args: Array<String>) {
    var ok = 0
    val bad = mutableListOf<String>()
    for (name in args) {
        val cls = Class.forName(name)
        val inst = cls.getDeclaredConstructor().newInstance()
        for (m in cls.declaredMethods.filter { it.isAnnotationPresent(Test::class.java) }.sortedBy { it.name }) {
            try {
                m.invoke(inst); ok++
            } catch (e: java.lang.reflect.InvocationTargetException) {
                bad.add("${cls.simpleName}.${m.name}: ${e.targetException}")
            }
        }
    }
    println("passaram: $ok  falharam: ${bad.size}")
    bad.forEach { println("  FALHOU $it") }
    if (bad.isNotEmpty()) System.exit(1)
}
