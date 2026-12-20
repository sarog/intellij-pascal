plugins {
    java
    id("org.jetbrains.intellij.platform")
}

group = "com.siberika.idea"

java {
    toolchain {
        languageVersion = JavaLanguageVersion.of(25)
    }
}

sourceSets {
    main {
        java.setSrcDirs(listOf("src"))
        resources.setSrcDirs(listOf("resources"))
    }
}

repositories {
    mavenCentral()
    intellijPlatform {
        defaultRepositories()
    }
}

dependencies {
    intellijPlatform {
        intellijIdeaUltimate("2026.3")
        bundledPlugin("com.intellij.java")
    }
}

tasks {
    withType<JavaCompile> {
        options.encoding = "UTF-8"
        options.compilerArgs.addAll(listOf("-Xmaxerrs", "10000"))
    }
    jar {
        // the compile-server picks the jar up via compileServer.plugin classpath="jps-plugin.jar"
        archiveVersion = ""
    }
}