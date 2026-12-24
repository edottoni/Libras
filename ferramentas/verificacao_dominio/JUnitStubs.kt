package org.junit

@Target(AnnotationTarget.FUNCTION)
@Retention(AnnotationRetention.RUNTIME)
annotation class Test

object Assert {
    private fun fail(msg: String): Nothing = throw AssertionError(msg)
    @JvmStatic fun assertEquals(expected: Any?, actual: Any?) { if (expected != actual) fail("esperado <$expected> mas veio <$actual>") }
    @JvmStatic fun assertEquals(message: String, expected: Any?, actual: Any?) { if (expected != actual) fail("$message: esperado <$expected> mas veio <$actual>") }
    @JvmStatic fun assertEquals(expected: Double, actual: Double, delta: Double) { if (Math.abs(expected - actual) > delta) fail("esperado <$expected> mas veio <$actual>") }
    @JvmStatic fun assertEquals(expected: Float, actual: Float, delta: Float) { if (Math.abs(expected - actual) > delta) fail("esperado <$expected> mas veio <$actual>") }
    @JvmStatic fun assertTrue(c: Boolean) { if (!c) fail("esperava verdadeiro") }
    @JvmStatic fun assertTrue(message: String, c: Boolean) { if (!c) fail(message) }
    @JvmStatic fun assertFalse(c: Boolean) { if (c) fail("esperava falso") }
    @JvmStatic fun assertFalse(message: String, c: Boolean) { if (c) fail(message) }
    @JvmStatic fun assertNull(o: Any?) { if (o != null) fail("esperava nulo, veio <$o>") }
    @JvmStatic fun assertNull(message: String, o: Any?) { if (o != null) fail("$message: esperava nulo, veio <$o>") }
    @JvmStatic fun assertNotNull(o: Any?) { if (o == null) fail("esperava não nulo") }
}
