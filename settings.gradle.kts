pluginManagement {
    providers.gradleProperty("verificationDir").orNull?.let { includeBuild(it) }
    repositories {
        maven {
            url = uri(providers.gradleProperty("verificationRepository").getOrElse(
                "https://raw.githubusercontent.com/vpa-porting/semantic-porting-verification/maven"))
            content {
                includeGroup("ru.vpa.porting.verification")
                includeModule("ru.vpa.porting", "verification-gradle-plugin")
                includeModule("ru.vpa.porting", "verification-core")
                includeModule("ru.vpa.porting", "verification-jvm")
            }
        }
        gradlePluginPortal()
        mavenCentral()
        maven("https://jitpack.io")
    }
}

plugins {
    id("org.gradle.toolchains.foojay-resolver-convention") version "0.8.0"
}
rootProject.name = "LibraryMigrationTool"


// Explicit opt-in for joint source development; normal builds resolve the Maven artifact.
providers.gradleProperty("semanticCoreDir").orNull?.let { path ->
    includeBuild(file(path)) {
        dependencySubstitution {
            substitute(module("ru.vpa.porting:semantic-porting-core")).using(project(":"))
        }
    }
}
