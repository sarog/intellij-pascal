import org.jetbrains.intellij.platform.gradle.TestFrameworkType
import org.jetbrains.intellij.platform.gradle.tasks.VerifyPluginTask.FailureLevel

plugins {
    java
    id("org.jetbrains.intellij.platform")
    id("org.jetbrains.intellij.platform.grammarkit")
}

group = "com.siberika.idea"
version = "2.71-SNAPSHOT"

repositories {
    mavenCentral()
    intellijPlatform {
        defaultRepositories()
    }
}

java {
    toolchain {
        languageVersion = JavaLanguageVersion.of(25)
    }
}

// Grammar-Kit cannot resolve the psiImplUtilClass (PascalPsiImplUtil) from the handwritten sources
// in standalone mode, so it skips a few accessor methods on the generated PSI interfaces.
// The patch task copies the generated sources and appends delegating implementations for them.
val generatedParserDir = layout.buildDirectory.dir("generated/sources/grammarkit-parser/java/main")
val patchedParserDir = layout.buildDirectory.dir("generated/sources/grammarkit-parser-patched/java/main")

val patchGeneratedPsi by tasks.registering {
    description = "Appends missing PSI accessor implementations skipped by the standalone Grammar-Kit generator"
    dependsOn("generateParser")
    inputs.dir(generatedParserDir)
    outputs.dir(patchedParserDir)
    doLast {
        val from = generatedParserDir.get().asFile
        val to = patchedParserDir.get().asFile
        from.copyRecursively(to, overwrite = true)

        val implDir = "com/siberika/idea/pascal/lang/psi/impl"
        val patches = mapOf(
            "$implDir/PasInlineVarDeclarationImpl.java" to """
                  @Override
                  @NotNull
                  public List<? extends PascalNamedElement> getNamedIdentDeclList() {
                      return PascalPsiImplUtil.getNamedIdentDeclList(this);
                  }

            """.trimIndent(),
            "$implDir/PasForInlineDeclarationImpl.java" to """
                  @Override
                  @NotNull
                  public List<PasCustomAttributeDecl> getCustomAttributeDeclList() {
                      return PascalPsiImplUtil.getCustomAttributeDeclList(this);
                  }

                  @Override
                  @NotNull
                  public List<? extends PascalNamedElement> getNamedIdentDeclList() {
                      return PascalPsiImplUtil.getNamedIdentDeclList(this);
                  }

            """.trimIndent(),
        )
        for ((path, methods) in patches) {
            val file = to.resolve(path)
            val text = file.readText()
            val insertAt = text.lastIndexOf('}')
            require(insertAt >= 0) { "no closing brace in $path" }
            file.writeText(text.substring(0, insertAt) + methods + text.substring(insertAt))
        }

        // Grammar-Kit wraps accessors in PsiElementBase.notNullChild(...) (added to the platform in 263),
        // which logs errors whenever the child is absent, and many grammar rules have optional children.
        // TestLogger turns those logs into test failures. Strip the wrapper; plain null return is the
        // 2020-era behavior the @NotNull annotations always pretended about.
        // The IJP notnull instrumentation then turns each null return into an IllegalStateException, so the
        // (lying) @NotNull annotations are dropped from both impl and interface for those accessors too.
        val strippedNames = HashMap<String, MutableList<String>>()  // interface file name -> method names
        to.walkTopDown().filter { it.extension == "java" }.forEach { file ->
            val original = file.readText()
            if ("notNullChild(" !in original) return@forEach
            val lines = original.replace("notNullChild(", "(").lines()
            val ifaceName = file.nameWithoutExtension.removeSuffix("Impl")
            val names = strippedNames.getOrPut(ifaceName) { mutableListOf() }
            val returnPattern = Regex("""^\s*return \(PsiTreeUtil\.getChildOfType\(this, \w+\.class\)\);$""")
            val sigPattern = Regex("""^\s*public\s+[\w<>\[\], ?.]+\s+(\w+)\(\)\s*\{""")
            val notNullLines = mutableSetOf<Int>()
            for ((idx, line) in lines.withIndex()) {
                if (!returnPattern.matches(line)) continue
                var sig = idx - 1
                while (sig >= 0 && !sigPattern.matches(lines[sig])) sig--
                if (sig < 0) continue
                names.add(sigPattern.find(lines[sig])!!.groupValues[1])
                if (sig - 1 >= 0 && lines[sig - 1].trim() == "@NotNull") notNullLines.add(sig - 1)
            }
            file.writeText(lines.filterIndexed { i, _ -> i !in notNullLines }.joinToString("\n"))
        }
        for ((ifaceName, methodNames) in strippedNames) {
            if (methodNames.isEmpty()) continue
            val ifaceFile = to.walkTopDown().first { it.name == "$ifaceName.java" }
            val lines = ifaceFile.readText().lines()
            val declPattern = Regex("""^\s*[\w<>\[\], ?.]+\s+(?:${methodNames.joinToString("|") { Regex.escape(it) }})\(\);$""")
            val result = lines.filterIndexed { i, line ->
                !(line.trim() == "@NotNull" && i + 1 < lines.size && declPattern.matches(lines[i + 1]))
            }
            ifaceFile.writeText(result.joinToString("\n"))
        }
    }
}

// JFlex generation: the custom idea-flex.skeleton requires the --charat flag, which is a feature of
// JetBrains' modified JFlex (included, v1.4.1)
val generatedLexerDir = layout.buildDirectory.dir("generated/sources/pascal-lexer/java/main")

val generatePascalLexer by tasks.registering(JavaExec::class) {
    description = "Generates _PascalLexer from pascal.flex (JetBrains JFlex + IDEA skeleton, charat mode)"
    classpath(files("src/lang/lexer/JFlex.jar"))
    mainClass.set("JFlex.Main")
    inputs.file("src/lang/lexer/pascal.flex")
    inputs.file("src/lang/lexer/idea-flex.skeleton")
    outputs.dir(generatedLexerDir)
    doFirst {
        args(
            "--charat",
            "-skel", file("src/lang/lexer/idea-flex.skeleton").path,
            "-d", generatedLexerDir.get().asFile.path,
            file("src/lang/lexer/pascal.flex").path,
        )
    }
}

sourceSets {
    main {
        java.setSrcDirs(listOf("src"))
        // Grammar-Kit generated parser/PSI (packages from pascal.bnf), patched
        java.srcDir(patchGeneratedPsi)
        // JFlex generated _PascalLexer (package from pascal.flex)
        java.srcDir(generatePascalLexer)
        resources.setSrcDirs(listOf("resources"))
    }
    test {
        java.setSrcDirs(listOf("test"))
        resources.setSrcDirs(listOf("test/resources"))
    }
}

// plugin.xml and optional dependency config files live in META-INF/ next to src/ and resources/
// 2026-12-20: todo: change this when reorganizing to src/main/java folders
// (default path: src/main/resources/META-INF/plugin.xml)
// processResources() reads `build/patchedPluginXmlFiles`; exclude plugin.xml to avoid a conflict
tasks.patchPluginXml {
    inputFile.set(layout.projectDirectory.file("META-INF/plugin.xml"))
}

tasks.processResources {
    from("META-INF") {
        into("META-INF")
        exclude("plugin.xml") // todo: eventually remove this
    }
}

intellijPlatform {
    pluginConfiguration {
        id = "com.siberika.idea.pascal"
        name = "I-Pascal"
        version = project.version.toString()
        ideaVersion {
            sinceBuild = "243"
        }
    }
    pluginVerification {
        ides {
            recommended()
        }
        failureLevel.set(
            listOf(
                FailureLevel.COMPATIBILITY_WARNINGS,
                FailureLevel.COMPATIBILITY_PROBLEMS,
                FailureLevel.OVERRIDE_ONLY_API_USAGES,
                FailureLevel.NON_EXTENDABLE_API_USAGES,
                FailureLevel.PLUGIN_STRUCTURE_WARNINGS,
                FailureLevel.MISSING_DEPENDENCIES,
                FailureLevel.INVALID_PLUGIN,
            )
        )
    }
}

dependencies {
    implementation(project(":jps-plugin"))

    // legacy tests using JUnit4 and Mockito
    // todo: move to JUnit5 (via TestFrameworkType.Platform)
    testImplementation("junit:junit:4.13.2")
    testImplementation("org.mockito:mockito-core:5.25.0")

    intellijPlatform {
        intellijIdeaUltimate("2026.3")
        bundledPlugin("com.intellij.java")
        testFramework(TestFrameworkType.Platform)
        testFramework(TestFrameworkType.Plugin.Java)
        pluginVerifier()
        zipSigner()
    }
}

tasks {
    generateParser {
        sourceFile = file("src/lang/parser/pascal.bnf")
    }
    prepareSandbox {
        // the external build process loads jps-plugin.jar from the plugin root (compileServer.plugin)
        from(project(":jps-plugin").tasks.named("jar"))
    }
    withType<JavaCompile> {
        options.encoding = "UTF-8"
        options.compilerArgs.addAll(listOf("-Xmaxerrs", "10000"))
    }
    test {
        // test data is referenced as "testData/..." relative to repository root
        workingDir = rootDir
    }
    buildSearchableOptions {
        enabled = false
    }
}