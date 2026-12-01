import org.jetbrains.intellij.platform.gradle.tasks.GenerateLexerTask

plugins {
    id("org.jetbrains.intellij.platform.grammarkit")
}

dependencies {
    intellijPlatform {
        // The upstream xml-syntax lexer is generated with the Kotlin-capable
        // IntelliJ-patched JFlex 1.10.18 generator.
        jflex("1.10.18")
    }
}

val xmlSourceRoot = rootProject.layout.projectDirectory.dir("xml")
val generatedLexerRoot = layout.buildDirectory.dir("generated/sources/xml-psi-lexer")
val generatedKotlinLexerRoot = layout.buildDirectory.dir("generated/sources/xml-psi-kotlin")

fun registerXmlLexer(
    taskName: String,
    sourcePath: String,
    packageNameValue: String,
    outputPath: String,
) = tasks.register<GenerateLexerTask>(taskName) {
    group = "code generation"
    description = "Generate the $outputPath lexer from the migrated XML Flex specification."
    sourceFile.set(xmlSourceRoot.file(sourcePath))
    targetRootOutputDir.set(generatedLexerRoot)
    packageName.set(packageNameValue)
    pathToClass.set(outputPath)
}

val xmlJavaLexers = listOf(
    registerXmlLexer(
        taskName = "generateXmlLexer",
        sourcePath = "xml-parser/src/com/intellij/lexer/_XmlLexer.flex",
        packageNameValue = "com.intellij.lexer",
        outputPath = "com/intellij/lexer/__XmlLexer.java",
    ),
    registerXmlLexer(
        taskName = "generateDtdLexer",
        sourcePath = "xml-parser/src/com/intellij/lexer/_DtdLexer.flex",
        packageNameValue = "com.intellij.lexer",
        outputPath = "com/intellij/lexer/_DtdLexer.java",
    ),
    registerXmlLexer(
        taskName = "generateHtmlLexer",
        sourcePath = "xml-parser/src/com/intellij/lexer/_HtmlLexer.flex",
        packageNameValue = "com.intellij.lexer",
        outputPath = "com/intellij/lexer/_HtmlLexer.java",
    ),
    registerXmlLexer(
        taskName = "generateHtmlRawTextLexer",
        sourcePath = "xml-parser/src/com/intellij/lexer/_HtmlRawTextLexer.flex",
        packageNameValue = "com.intellij.lexer",
        outputPath = "com/intellij/lexer/_HtmlRawTextLexer.java",
    ),
)

val kotlinFlexGenerator by configurations.creating {
    isCanBeConsumed = false
    isCanBeResolved = true
}

dependencies {
    add(kotlinFlexGenerator.name, "org.jetbrains.intellij.deps.jflex:jflex:1.10.18") {
        isTransitive = false
    }
}

val xmlSyntaxFlex = xmlSourceRoot.file(
    "xml-syntax/src/com/intellij/xml/syntax/lexer/_XmlLexer.flex"
)
val kotlinFlexSkeleton = rootProject.layout.projectDirectory.file(
    "build-logic/lexer/idea-flex-kotlin.skeleton"
)
val xmlSyntaxLexer = tasks.register<JavaExec>("generateXmlSyntaxLexer") {
    group = "code generation"
    description = "Generate the Kotlin XML syntax lexer using JFlex Kotlin output mode."
    classpath = kotlinFlexGenerator
    mainClass.set("jflex.Main")
    args(
        "--quiet",
        xmlSyntaxFlex.asFile.absolutePath,
        "-skel",
        kotlinFlexSkeleton.asFile.absolutePath,
        "-d",
        generatedKotlinLexerRoot.get().asFile.absolutePath,
        "--output-mode",
        "kotlin",
        "--nobak",
    )
    inputs.files(xmlSyntaxFlex, kotlinFlexSkeleton)
    outputs.dir(generatedKotlinLexerRoot)
}

val xmlKotlinLexers = listOf(xmlSyntaxLexer)

tasks.register("generateXmlJavaLexers") {
    group = "code generation"
    description = "Generate the Java XML, DTD, HTML, and HTML raw-text lexers."
    dependsOn(xmlJavaLexers)
}

tasks.register("generateXmlKotlinLexers") {
    group = "code generation"
    description = "Generate the Kotlin XML syntax lexer."
    dependsOn(xmlKotlinLexers)
}

tasks.register("generateXmlLexerSources") {
    group = "code generation"
    description = "Generate all Java and Kotlin XML lexer sources from the migrated root xml specifications copied from source/xml."
    dependsOn(xmlJavaLexers + xmlKotlinLexers)
}

tasks.register("verifyXmlLexerSources") {
    group = "verification"
    description = "Verify the generated Java lexers and the Kotlin XML syntax lexer output."
    dependsOn("generateXmlLexerSources")
    doLast {
        val requiredJavaSources = listOf(
            "com/intellij/lexer/__XmlLexer.java",
            "com/intellij/lexer/_DtdLexer.java",
            "com/intellij/lexer/_HtmlLexer.java",
            "com/intellij/lexer/_HtmlRawTextLexer.java",
        )
        requiredJavaSources.forEach { relativePath ->
            val generated = generatedLexerRoot.get().file(relativePath).asFile
            check(generated.isFile && generated.length() > 0L) {
                "Missing generated Java lexer source: $generated"
            }
        }

        val kotlinLexer = generatedKotlinLexerRoot.get().asFile
            .walkTopDown()
            .firstOrNull { it.isFile && it.name == "__XmlLexer.kt" }
        check(kotlinLexer != null && kotlinLexer.length() > 0L) {
            "Missing generated Kotlin XML syntax lexer under: ${generatedKotlinLexerRoot.get().asFile}"
        }
        val kotlinSource = kotlinLexer!!.readText()
        check("class __XmlLexer : FlexLexer" in kotlinSource) {
            "The XML syntax lexer was not emitted in Kotlin output mode: $kotlinLexer"
        }
        check("implements FlexLexer" !in kotlinSource) {
            "The Kotlin XML syntax lexer contains Java class syntax: $kotlinLexer"
        }
    }
}
