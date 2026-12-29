package porting.corpus

import org.apache.commons.lang3.ArrayUtils
import org.junit.jupiter.api.Test
import porting.corpus.CorpusHarness.Value
import java.nio.file.Files
import java.nio.file.Path
import java.util.Random
import javax.tools.ToolProvider
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotSame
import kotlin.test.assertSame
import kotlin.test.assertTrue

class CommonsLangCorpusTest {
    private var comparisons = 0
    private val subject by lazy {
        CorpusHarness.migrateAndCompile(Path.of("SpecCorpus/commons-lang-to-jdk"),
            "commons-lang.lsl", "jdk.lsl", "commons-lang3")
    }

    companion object {
        private val int = Int::class.javaPrimitiveType!!
    }

    private fun compare(name: String, types: Array<Class<*>>, vararg args: Any?) {
        fun fresh() = args.map { if (it is ByteArray) it.clone() else it }.toTypedArray()
        val sourceArgs = fresh()
        val targetArgs = fresh()
        val source = CorpusHarness.invoke(subject.source, name, types, *sourceArgs)
        val target = CorpusHarness.invoke(subject.target, name, types, *targetArgs)
        comparisons++
        assertTrue(CorpusHarness.outcomesMatchExactly(source, target),
            "$name(${args.joinToString { CorpusHarness.describeArg(it) }}): source=$source target=$target")
        for (i in args.indices) if (args[i] is ByteArray) {
            assertTrue((args[i] as ByteArray).contentEquals(sourceArgs[i] as ByteArray), "source mutated input")
            assertTrue((args[i] as ByteArray).contentEquals(targetArgs[i] as ByteArray), "target mutated input")
        }
        if (source is Value && target is Value && source.value is String && source.value === sourceArgs[0])
            assertSame(targetArgs[0], target.value, "string input identity differs")
    }

    @Test fun `string values nulls UTF-16 bounds and int overflow agree`() {
        val strings = listOf(null, "", String(charArrayOf()), "a", "abcdef", "A\u0000\ud800\udfff\uffff")
        val bounds = intArrayOf(Int.MIN_VALUE, -2, -1, 0, 1, 2, 5, 6, 7, Int.MAX_VALUE - 1, Int.MAX_VALUE)
        for (str in strings) {
            for (len in bounds) compare("left", arrayOf(String::class.java, int), str, len)
            for (pos in bounds) for (len in bounds)
                compare("mid", arrayOf(String::class.java, int, int), str, pos, len)
        }
        println("Commons Lang strings: $comparisons value/exception comparisons matched.")
    }

    @Test fun `byte array contents bounds and mutations agree`() {
        val random = Random(1927)
        val arrays = listOf(null, byteArrayOf(), ByteArray(256) { it.toByte() }) +
            (1..32).map { n -> ByteArray(n).also { random.nextBytes(it) } }
        for (array in arrays) {
            compare("cloneBytes", arrayOf(ByteArray::class.java), array)
            val size = array?.size ?: 0
            val bounds = intArrayOf(-2, -1, 0, 1, size / 2, size, size + 1, Int.MAX_VALUE)
            for (start in bounds) for (end in bounds) {
                // Match int overflow without asking the source to allocate gigabyte-sized arrays.
                if (array != null && minOf(end, size) - maxOf(start, 0) > 4096) continue
                compare("subarray", arrayOf(ByteArray::class.java, int, int), array, start, end)
            }
            // This overflow allocates only one byte; arbitrary MIN_VALUE combinations can exhaust the heap.
            compare("subarray", arrayOf(ByteArray::class.java, int, int), array, Int.MAX_VALUE, Int.MIN_VALUE)
        }
        println("Commons Lang arrays: $comparisons value/exception comparisons matched; inputs unchanged.")
    }

    @Test fun `clone returns independent fresh arrays including empty inputs`() {
        for (array in listOf(byteArrayOf(), byteArrayOf(1, 2, 3))) {
            for (clazz in listOf(subject.source, subject.target)) {
                val first = (CorpusHarness.invoke(clazz, "cloneBytes", arrayOf(ByteArray::class.java), array) as Value).value as ByteArray
                val second = (CorpusHarness.invoke(clazz, "cloneBytes", arrayOf(ByteArray::class.java), array) as Value).value as ByteArray
                assertNotSame(array, first)
                assertNotSame(first, second)
                if (first.isNotEmpty()) {
                    first[0] = 99
                    assertEquals(1, array[0].toInt())
                    assertEquals(1, second[0].toInt())
                }
            }
        }
    }

    @Test fun `shared empty subarray identity exposes a documented model limitation`() {
        val array = ArrayUtils.EMPTY_BYTE_ARRAY
        val types: Array<Class<*>> = arrayOf(ByteArray::class.java, int, int)
        val source = (CorpusHarness.invoke(subject.source, "subarray", types, array, 0, 0) as Value).value
        val target = (CorpusHarness.invoke(subject.target, "subarray", types, array, 0, 0) as Value).value
        assertTrue(CorpusHarness.valuesEqual(source, target))
        assertSame(array, source)
        assertNotSame(array, target)
        println("Known observation gap: subarray(EMPTY_BYTE_ARRAY, 0, 0): contents match; " +
            "result aliases input in source=true, generated=false.")
    }

    @Test fun `generated corpus compiles with the JDK alone`() {
        subject
        val source = Path.of("SpecCorpus/commons-lang-to-jdk/generated/src/main/java/Api.java")
        assertFalse(Files.readString(source).contains("org.apache.commons"))
        assertEquals(0, ToolProvider.getSystemJavaCompiler().run(null, null, null,
            "-classpath", "", "-d", Files.createTempDirectory("commons-lang-jdk").toString(), source.toString()))
    }
}
