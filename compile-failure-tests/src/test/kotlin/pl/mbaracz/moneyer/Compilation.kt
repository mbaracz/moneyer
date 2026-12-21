package pl.mbaracz.moneyer

import java.io.ByteArrayOutputStream
import java.io.PrintStream
import java.net.URLClassLoader
import java.nio.file.Path
import kotlin.io.path.createTempDirectory
import kotlin.io.path.writeText
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import org.jetbrains.kotlin.cli.common.ExitCode
import org.jetbrains.kotlin.cli.jvm.K2JVMCompiler

private class Compilation(val exitCode: ExitCode, val output: String)

/** Asserts that [statement] compiles inside a function body. */
fun assertCompiles(statement: String) {
    val compilation = compile(statement)

    assertEquals(ExitCode.OK, compilation.exitCode, compilation.output)
}

/** Asserts that [statement] does not compile, and that one line of output has all [fragments]. */
fun assertDoesNotCompile(statement: String, vararg fragments: String) {
    val compilation = compile(statement)

    assertEquals(ExitCode.COMPILATION_ERROR, compilation.exitCode, compilation.output)
    assertTrue(
        compilation.output.lines().any { line -> fragments.all { it in line } },
        compilation.output,
    )
}

/** Compiles and runs [statement], and returns the lines that it printed. */
fun linesPrintedBy(statement: String): List<String> {
    val printed = ByteArrayOutputStream()

    val compilation =
        compile(statement) { classes ->
            val console = System.out

            System.setOut(PrintStream(printed, true, Charsets.UTF_8))

            try {
                URLClassLoader(arrayOf(classes.toUri().toURL())).use {
                    it.loadClass("SnippetKt").getMethod("snippet").invoke(null)
                }
            } finally {
                System.setOut(console)
            }
        }

    assertEquals(ExitCode.OK, compilation.exitCode, compilation.output)

    return printed.toString(Charsets.UTF_8).trimEnd().lines()
}

/** Compiles [statement] against the library on the test classpath. */
private fun compile(statement: String, onSuccess: (Path) -> Unit = {}): Compilation {
    val directory = createTempDirectory("snippet")

    try {
        val source = directory.resolve("Snippet.kt")
        source.writeText(
            """
            import pl.mbaracz.moneyer.*

            fun snippet() {
                $statement
            }
            """
                .trimIndent(),
        )

        val classes = directory.resolve("classes")
        val output = ByteArrayOutputStream()
        val exitCode =
            K2JVMCompiler()
                .exec(
                    PrintStream(output, true, Charsets.UTF_8),
                    "-no-stdlib",
                    "-no-reflect",
                    "-classpath",
                    System.getProperty("java.class.path"),
                    "-d",
                    classes.toString(),
                    source.toString(),
                )

        if (exitCode == ExitCode.OK) onSuccess(classes)

        return Compilation(exitCode, output.toString(Charsets.UTF_8))
    } finally {
        directory.toFile().deleteRecursively()
    }
}
