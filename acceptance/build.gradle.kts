import org.jetbrains.kotlin.gradle.dsl.JvmTarget

plugins {
    alias(libs.plugins.kotlin.jvm)
}

kotlin {
    jvmToolchain(21)
    // ADR 0006: build on JDK 21, ship bytecode 17.
    compilerOptions {
        jvmTarget = JvmTarget.JVM_17
        freeCompilerArgs.add("-Xjdk-release=17")
    }
}

tasks.withType<JavaCompile>().configureEach { options.release = 17 }

dependencies {
    testImplementation(project(":core"))
    testImplementation(platform(libs.junit.bom))
    testImplementation(platform(libs.cucumber.bom))
    testImplementation(libs.junit.platform.suite)
    testImplementation(libs.cucumber.java)
    testImplementation(libs.cucumber.junit.platform.engine)
    testImplementation(libs.kotest.assertions)
    testRuntimeOnly(libs.junit.platform.launcher)
}

tasks.test {
    useJUnitPlatform()
}

val checkStoryTraceability = tasks.register("checkStoryTraceability") {
    group = "verification"
    description = "Fails if a required story has no tagged scenario, or if any scenario is @wip."
    // ADR 0006 traceability gate. Each story PR adds its id here once its scenarios exist
    // (target set: US-APP-01..05, 08, 09, 10; 06 and 12 only if promoted; 11 never).
    val requiredStories = listOf("US-APP-01")
    val features = fileTree("src/test/resources/features") { include("**/*.feature") }
    inputs.files(features)
    doLast {
        val tagsByFile = features.files.associate { file ->
            val tagLines = file.readLines().filter { it.trimStart().startsWith("@") }
            file.name to tagLines.flatMap { line -> Regex("@[\\w-]+").findAll(line).map { it.value } }.toSet()
        }
        val problems = buildList {
            tagsByFile.filterValues { "@wip" in it }.keys.forEach { add("@wip scenario in $it") }
            val allTags = tagsByFile.values.flatten().toSet()
            requiredStories.filter { "@$it" !in allTags }.forEach { add("no scenario tagged @$it") }
        }
        if (problems.isNotEmpty()) throw GradleException(problems.joinToString("\n"))
    }
}

tasks.check {
    dependsOn(checkStoryTraceability)
}
