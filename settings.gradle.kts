pluginManagement {
    plugins {
        id("org.gradle.toolchains.foojay-resolver-convention") version "1.0.0"
    }
    repositories {
        gradlePluginPortal()
        maven("https://cache-redirector.jetbrains.com/plugins.gradle.org")
    }
}

plugins {
    id("org.gradle.toolchains.foojay-resolver-convention")
}

rootProject.name = "intellij-pascal"

include(":plugin")
include(":jps-plugin")