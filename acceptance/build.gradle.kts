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
    testImplementation(testFixtures(project(":core")))
    testImplementation(platform(libs.junit.bom))
    testImplementation(platform(libs.cucumber.bom))
    testImplementation(libs.junit.platform.suite)
    testImplementation(libs.cucumber.java)
    testImplementation(libs.cucumber.junit.platform.engine)
    testImplementation(libs.jackson.databind)
    testImplementation(libs.ical4j)
    testImplementation(libs.kotest.assertions)
    testImplementation(libs.junit.jupiter)
    testImplementation(gradleTestKit())
    testRuntimeOnly(libs.junit.platform.launcher)
}

tasks.test {
    useJUnitPlatform()
}

// ADR 0006 traceability gate. A story PR removes its id from this ledger and adds its tagged scenarios in the
// same change; the build fails if only one of the two happens. US-APP-01 is delivered.
extra["pendingStories"] = emptyList<String>()
apply(from = "story-gate.gradle.kts")

tasks.check {
    dependsOn("checkStoryTraceability")
}
