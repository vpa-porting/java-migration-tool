package porting.verification

import java.nio.file.Path
import porting.gen.toJavaType
import porting.lsl.LSLParser
import porting.lsl.LibModel
import porting.tool.migrate as migrateProject
import ru.vpa.porting.expr.ActionEffect
import ru.vpa.porting.verification.jvm.JvmFunction
import ru.vpa.porting.verification.jvm.JvmMigrationBackend
import ru.vpa.porting.verification.jvm.JvmMigrationRequest
import ru.vpa.porting.verification.jvm.JvmMigrationResult

/** Project integration only: the verification library compiles and executes both programs. */
class JavaMigrationBackend : JvmMigrationBackend {
    private val specifications = mutableMapOf<Path, LibModel>()

    private fun parse(path: Path): LibModel =
        specifications.getOrPut(path) {
            LSLParser.parse(lslDirPath = path.parent.toString(), libPath = path.toString())
        }

    override fun loadSpecifications(
        sourceSpecification: Path,
        targetSpecification: Path,
    ): List<JvmFunction> {
        parse(path = targetSpecification)
        return describe(sourceSpecification = sourceSpecification)
    }

    override fun describe(sourceSpecification: Path): List<JvmFunction> =
        parse(path = sourceSpecification).libFunctions.map { function ->
            JvmFunction(
                owner = function.automata.name,
                name = function.function.name,
                parameters =
                    function.function.args
                        .filter { it.name != "receiver" }
                        .associate { it.name to it.typeReference.toJavaType() },
                hasReceiver = function.function.args.any { it.name == "receiver" },
            )
        }

    override fun exceptionActions(
        sourceSpecification: Path,
        targetSpecification: Path,
    ): Map<String, List<String>> {
        val available =
            parse(path = sourceSpecification)
                .declaredActions
                .filter { action ->
                    action.argumentDescriptors.isEmpty() &&
                        action.annotations.any {
                            it.annotationReference.name == "Terminal" && it.arguments.isEmpty()
                        }
                }
                .map { it.name }
                .toSet()
        return parse(path = targetSpecification)
            .libFunctions
            .mapNotNull { function ->
                val exception = function.exceptionBinding?.exceptionType ?: return@mapNotNull null
                if (function.args.isNotEmpty()) return@mapNotNull null
                val trace = function.traces.singleOrNull() ?: return@mapNotNull null
                val action = trace.actions.singleOrNull()?.value ?: return@mapNotNull null
                // An unconditional wrapper must throw directly, without prior effects or arguments.
                if (
                    trace.body.size != 1 ||
                        action.effect != ActionEffect.TERMINATE ||
                        action.args.isNotEmpty() ||
                        action.actionName !in available
                )
                    return@mapNotNull null
                exception to action.actionName
            }
            .distinct()
            .groupBy { it.second }
            .values
            .filter { aliases -> aliases.map { it.first }.distinct().size == 1 }
            .flatten()
            .groupBy(keySelector = { it.first }, valueTransform = { it.second })
    }

    override fun migrate(request: JvmMigrationRequest): JvmMigrationResult {
        val result =
            migrateProject(
                projectPath = request.sourceDirectory,
                outputPath = request.generatedDirectory,
                fromLib = parse(path = request.sourceSpecification),
                toLib = parse(path = request.targetSpecification),
                classpath = request.libraries,
            )
        return JvmMigrationResult(
            migratedCalls = result.migrated,
            skippedCalls = result.skipped,
            evidence = mapOf("planner" to "semantic-core SMT"),
        )
    }
}
