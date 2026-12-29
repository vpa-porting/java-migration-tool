package porting.parity

import kotlin.test.*
import java.nio.file.Files
import java.net.URLClassLoader
import javax.tools.ToolProvider
import porting.lsl.LSLParser
import porting.gen.toJavaStr

class JavaEnumBindingTest {
    @Test fun `Java rendering uses declared enum values rather than runtime ordinals`() {
        val root = Files.createTempDirectory("enum-binding-")
        try {
            val spec = root.resolve("enum.lsl")
            Files.writeString(spec, """
                libsl "1.0.0";
                library `EnumBinding` version "1";
                typealias bool = bool;
                enum sample.Mode { FIRST = 3; SECOND = 7; }
                type Source { }
                automaton Source: Source {
                    fun choose(mode: sample.Mode): bool { result = mode == sample.Mode.SECOND; }
                    fun different(mode: sample.Mode): bool { result = mode != sample.Mode.SECOND; }
                    fun isNull(mode: sample.Mode): bool { result = mode == null; }
                    fun reversedNull(mode: sample.Mode): bool { result = null != mode; }
                    fun same(mode: sample.Mode, other: sample.Mode): bool { result = mode == other; }
                    fun distinct(mode: sample.Mode, other: sample.Mode): bool { result = mode != other; }
                }
            """.trimIndent())
            val functions = LSLParser.parse(root.toString(), spec.toString()).libFunctions
            val methods = functions.joinToString("\n") { function ->
                val expression = function.traces.single().result!!.value.toJavaStr(emptyMap())
                val parameters = function.function.args.joinToString { "Mode ${it.name}" }
                "public static boolean ${function.function.name}($parameters) { return $expression; }"
            }
            val java = root.resolve("EnumBindingSample.java")
            Files.writeString(java, """
                public class EnumBindingSample {
                    public enum Mode { FIRST, SECOND }
                    $methods
                }
            """.trimIndent())
            val compiler = assertNotNull(ToolProvider.getSystemJavaCompiler())
            assertEquals(0, compiler.run(null, null, null, "-d", root.toString(), java.toString()))
            URLClassLoader(arrayOf(root.toUri().toURL()), javaClass.classLoader).use { loader ->
                val api = loader.loadClass("EnumBindingSample")
                val enum = loader.loadClass("EnumBindingSample${'$'}Mode")
                val method = api.getMethod("choose", enum)
                assertEquals(false, method.invoke(null, enum.enumConstants[0]))
                assertEquals(true, method.invoke(null, enum.enumConstants[1]))
                assertEquals(false, method.invoke(null, null))
                val values = listOf(null) + enum.enumConstants.toList()
                for (value in values) {
                    assertEquals(value !== enum.enumConstants[1], api.getMethod("different", enum).invoke(null, value))
                    assertEquals(value == null, api.getMethod("isNull", enum).invoke(null, value))
                    assertEquals(value != null, api.getMethod("reversedNull", enum).invoke(null, value))
                    for (other in values) {
                        assertEquals(value === other, api.getMethod("same", enum, enum).invoke(null, value, other))
                        assertEquals(value !== other, api.getMethod("distinct", enum, enum).invoke(null, value, other))
                    }
                }
            }
        } finally {
            Files.walk(root).use { paths -> paths.sorted(Comparator.reverseOrder()).forEach { Files.delete(it) } }
        }
    }
}
