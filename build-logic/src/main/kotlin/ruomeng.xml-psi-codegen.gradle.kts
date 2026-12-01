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

val xmlSourceRoot = rootProject.layout.projectDirectory.dir("source/xml")
val generatedLexerRoot = layout.buildDirectory.dir("generated/sources/xml-psi-lexer")

fun registerXmlLexer(
    taskName: String,
    sourcePath: String,
    packageNameValue: String,
    outputPath: String,
) = tasks.register<GenerateLexerTask>(taskName) {
    group = "code generation"
    description = "Generate the $outputPath lexer from the upstream Flex specification."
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

val xmlSyntaxLexerIntermediate = layout.buildDirectory.dir("generated/intermediates/xml-syntax-lexer")
val xmlSyntaxLexer = registerXmlLexer(
    taskName = "generateXmlSyntaxLexer",
    sourcePath = "xml-syntax/src/com/intellij/xml/syntax/lexer/_XmlLexer.flex",
    packageNameValue = "com.intellij.xml.syntax.lexer",
    outputPath = "com/intellij/xml/syntax/lexer/__XmlLexer.java",
).also {
    it.configure {
        targetRootOutputDir.set(xmlSyntaxLexerIntermediate)
        skeleton.set(
            rootProject.layout.projectDirectory.file(
                "build-logic/lexer/idea-flex-kotlin.skeleton"
            )
        )
    }
}

val xmlSyntaxKotlinSource = tasks.register<Copy>("materializeXmlSyntaxKotlinLexer") {
    group = "code generation"
    description = "Place the Kotlin-skeleton lexer output at its .kt source path."
    dependsOn(xmlSyntaxLexer)
    from(
        xmlSyntaxLexerIntermediate.map {
            it.file("com/intellij/xml/syntax/lexer/__XmlLexer.java")
        }
    )
    into(generatedLexerRoot.map {
        it.dir("com/intellij/xml/syntax/lexer")
    })
    rename { "__XmlLexer.kt" }
}

val xmlKotlinLexers = listOf(xmlSyntaxKotlinSource)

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
    description = "Generate all Java and Kotlin XML lexer sources from the read-only upstream source/xml specifications."
    dependsOn(xmlJavaLexers + xmlKotlinLexers)
}
