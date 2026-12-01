package com.zerostudio.gradle.ats

import org.gradle.api.DefaultTask
import org.gradle.api.Plugin
import org.gradle.api.Project
import org.gradle.api.file.ConfigurableFileCollection
import org.gradle.api.file.DirectoryProperty
import org.gradle.api.tasks.Classpath
import org.gradle.api.tasks.InputFiles
import org.gradle.api.tasks.OutputDirectory
import org.gradle.api.tasks.PathSensitive
import org.gradle.api.tasks.PathSensitivity
import org.gradle.api.tasks.SourceSetContainer
import org.gradle.api.tasks.TaskAction
import org.gradle.process.ExecOperations
import javax.inject.Inject

/** Gradle source-generation SDK for JFlex (.flex) grammars. */
abstract class GenerateAtsLexerSources @Inject constructor(
    private val execOperations: ExecOperations
) : DefaultTask() {
    @get:InputFiles
    @get:PathSensitive(PathSensitivity.RELATIVE)
    abstract val flexSources: ConfigurableFileCollection

    @get:Classpath
    abstract val generatorClasspath: ConfigurableFileCollection

    @get:OutputDirectory
    abstract val outputDirectory: DirectoryProperty

    @TaskAction
    fun generate() {
        val inputs = flexSources.files.sortedBy { it.name }
        if (inputs.isEmpty()) {
            logger.lifecycle("No JFlex grammars configured for ${project.path}")
            return
        }
        val output = outputDirectory.get().asFile
        output.mkdirs()
        execOperations.javaexec {
            classpath(generatorClasspath)
            mainClass.set("jflex.Main")
            args(listOf("-d", output.absolutePath) + inputs.map { it.absolutePath })
        }
    }
}

class AtsLexerPlugin : Plugin<Project> {
    override fun apply(project: Project) {
        val jflex = project.configurations.create("atsJflex")
        project.dependencies.add(jflex.name, "de.jflex:jflex:1.9.1")
        val generatedDir = project.layout.buildDirectory.dir("generated/sources/ats-lexer/main")
        val generation = project.tasks.register(
            "generateAtsLexerSources",
            GenerateAtsLexerSources::class.java
        ) {
            flexSources.from(project.files(
                "src/com/intellij/lexer/_DtdLexer.flex",
                "src/com/intellij/lexer/_HtmlLexer.flex",
                "src/com/intellij/lexer/_HtmlRawTextLexer.flex",
                "src/com/intellij/lexer/_XmlLexer.flex"
            ))
            generatorClasspath.from(jflex)
            outputDirectory.set(generatedDir)
        }
        project.plugins.withId("java") {
            project.extensions.getByType(SourceSetContainer::class.java)
                .named("main") { java.srcDir(generatedDir) }
            project.tasks.matching {
                it.name == "compileJava" || it.name == "compileKotlin"
            }.configureEach { dependsOn(generation) }
        }
    }
}
