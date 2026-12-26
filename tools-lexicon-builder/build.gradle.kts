import org.jetbrains.kotlin.gradle.dsl.JvmTarget

plugins {
    id("java-library")
    alias(libs.plugins.kotlin.jvm)
}

java {
    sourceCompatibility = JavaVersion.VERSION_17
    targetCompatibility = JavaVersion.VERSION_17
}

kotlin {
    compilerOptions {
        jvmTarget.set(JvmTarget.JVM_17)
    }
}

dependencies {
    implementation(project(":engine-phonetic"))
    implementation(project(":engine-suggestions"))
    testImplementation(libs.junit)
}

tasks.register<JavaExec>("generateSeedLexicon") {
    group = "kothakey"
    description = "Compiles the clean-room curated KKLX binary lexicon into ime-service/src/main/assets/"
    classpath = sourceSets["main"].runtimeClasspath
    mainClass.set("io.github.saidur1004.kothakey.tools.lexicon.CleanRoomLexiconGenerator")
    args(rootProject.file("ime-service/src/main/assets/kothakey_lexicon.kklx").absolutePath)
}
