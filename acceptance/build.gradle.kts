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
    testImplementation(libs.junit.jupiter)
    testImplementation(gradleTestKit())
    testRuntimeOnly(libs.junit.platform.launcher)
}

tasks.test {
    useJUnitPlatform()
}

// ADR 0006 traceability gate. Each story PR adds its id here once its scenarios exist
// (target set: US-APP-01..05, 08, 09, 10; 06 and 12 only if promoted; 11 never).
extra["requiredStories"] = listOf("US-APP-01")
apply(from = "story-gate.gradle.kts")

tasks.check {
    dependsOn("checkStoryTraceability")
}
