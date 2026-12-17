import com.android.build.api.artifact.SingleArtifact
import org.jetbrains.kotlin.gradle.dsl.JvmTarget

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.kotlin.serialization)
}

// ADR 0012 decision 3: version.txt (written only by release-please) is the single source of the app version.
val appVersion = providers.fileContents(rootProject.layout.projectDirectory.file("version.txt")).asText.get().trim()
val appVersionCode = run {
    val parts = Regex("""(\d+)\.(\d+)\.(\d+)""").matchEntire(appVersion)?.destructured?.toList()?.map(String::toInt)
        ?: throw GradleException("version.txt must hold MAJOR.MINOR.PATCH, found '$appVersion'")
    val (major, minor, patch) = parts
    if (minor > 99 || patch > 99) {
        throw GradleException("version.txt: minor and patch must stay below 100 (versionCode = major*10000 + minor*100 + patch), found '$appVersion'")
    }
    major * 10_000 + minor * 100 + patch
}

android {
    namespace = "io.github.wetwicky.gardeno"
    compileSdk {
        version = release(37) { minorApiLevel = 2 }
    }

    defaultConfig {
        applicationId = "io.github.wetwicky.gardeno"
        minSdk = 26
        targetSdk = 37
        versionCode = appVersionCode
        versionName = appVersion
        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    buildFeatures {
        compose = true
    }

    testOptions {
        unitTests.isIncludeAndroidResources = true
        // ADR 0006: each instrumented test runs in its own app process, so a test can find what an earlier one saved
        // (process death, US-APP-05). Run with ./gradlew pixel6Api36DebugAndroidTest (README, Build and test).
        execution = "ANDROIDX_TEST_ORCHESTRATOR"
        // No clearPackageData: it would wipe garden.json between tests, and test3 must find what test2 saved (Archie, Q4).
        managedDevices {
            allDevices {
                create<com.android.build.api.dsl.ManagedVirtualDevice>("pixel6Api36") {
                    device = "Pixel 6"
                    apiLevel = 36
                    systemImageSource = "aosp-atd"
                }
            }
        }
    }
}

kotlin {
    // ADR 0006: build on JDK 21, ship bytecode 17 (compileOptions above).
    jvmToolchain(21)
    compilerOptions {
        jvmTarget = JvmTarget.JVM_17
        freeCompilerArgs.add("-Xjdk-release=17")
    }
}

dependencies {
    implementation(project(":core"))
    implementation(platform(libs.compose.bom))
    implementation(libs.compose.material3)
    implementation(libs.activity.compose)
    implementation(libs.navigation3.runtime)
    implementation(libs.navigation3.ui)

    testImplementation(platform(libs.compose.bom))
    testImplementation(libs.junit4)
    testImplementation(libs.robolectric)
    testImplementation(libs.androidx.test.ext.junit)
    testImplementation(libs.compose.ui.test.junit4)
    testImplementation(testFixtures(project(":core")))
    testImplementation(platform(libs.cucumber.bom))
    testImplementation(libs.cucumber.core)
    testImplementation(libs.cucumber.java)
    debugImplementation(libs.compose.ui.test.manifest)

    androidTestImplementation(platform(libs.compose.bom))
    androidTestImplementation(libs.compose.ui.test.junit4)
    androidTestImplementation(libs.androidx.test.ext.junit)
    androidTestImplementation(libs.androidx.test.runner)
    androidTestUtil(libs.androidx.test.orchestrator)
    androidTestUtil(libs.androidx.test.services)
}

/** ADR 0001: the app declares no INTERNET permission. Checked on the merged manifest. */
abstract class CheckNoInternetPermission : DefaultTask() {
    @get:InputFile
    @get:PathSensitive(PathSensitivity.NONE)
    abstract val mergedManifest: RegularFileProperty

    @TaskAction
    fun verify() {
        val manifest = mergedManifest.get().asFile
        if (Regex("\"android\\.permission\\.INTERNET\"").containsMatchIn(manifest.readText())) {
            throw GradleException("$manifest declares android.permission.INTERNET (forbidden by ADR 0001)")
        }
    }
}

/** ADR 0001 and architecture §10: the only exported component of the release app is MainActivity. */
abstract class CheckExportedComponents : DefaultTask() {
    @get:InputFile
    @get:PathSensitive(PathSensitivity.NONE)
    abstract val mergedManifest: RegularFileProperty

    @TaskAction
    fun verify() {
        val manifest = mergedManifest.get().asFile
        val android = "http://schemas.android.com/apk/res/android"
        val factory = javax.xml.parsers.DocumentBuilderFactory.newInstance().apply { isNamespaceAware = true }
        val root = factory.newDocumentBuilder().parse(manifest).documentElement
        val exported = listOf("activity", "activity-alias", "service", "receiver", "provider")
            .flatMap { tag -> (0 until root.getElementsByTagName(tag).length).map { root.getElementsByTagName(tag).item(it) as org.w3c.dom.Element } }
            .filter { it.getAttributeNS(android, "exported") == "true" }
            .map { it.getAttributeNS(android, "name") }
            .toSet()
        val expected = setOf("io.github.wetwicky.gardeno.MainActivity")
        if (exported != expected) {
            throw GradleException("$manifest exports $exported, expected exactly $expected")
        }
    }
}

/** ADR 0004: Auto Backup is on, with the rules that include only garden.json. Checked on the merged manifest. */
abstract class CheckBackupRules : DefaultTask() {
    @get:InputFile
    @get:PathSensitive(PathSensitivity.NONE)
    abstract val mergedManifest: RegularFileProperty

    @TaskAction
    fun verify() {
        val manifest = mergedManifest.get().asFile
        val factory = javax.xml.parsers.DocumentBuilderFactory.newInstance().apply { isNamespaceAware = true }
        val application = factory.newDocumentBuilder().parse(manifest).documentElement
            .getElementsByTagName("application").item(0) as org.w3c.dom.Element
        val expected = mapOf(
            "allowBackup" to "true",
            "dataExtractionRules" to "@xml/data_extraction_rules",
            "fullBackupContent" to "@xml/backup_rules",
        )
        val actual = expected.keys.associateWith { application.getAttributeNS("http://schemas.android.com/apk/res/android", it) }
        if (actual != expected) throw GradleException("$manifest has backup attributes $actual, expected $expected")
    }
}

androidComponents {
    onVariants { variant ->
        val name = variant.name.replaceFirstChar { it.uppercase() }
        val task = tasks.register<CheckNoInternetPermission>("check${name}NoInternetPermission") {
            mergedManifest.set(variant.artifacts.get(SingleArtifact.MERGED_MANIFEST))
        }
        tasks.named("check") { dependsOn(task) }
        val backupTask = tasks.register<CheckBackupRules>("check${name}BackupRules") {
            mergedManifest.set(variant.artifacts.get(SingleArtifact.MERGED_MANIFEST))
        }
        tasks.named("check") { dependsOn(backupTask) }
        if (variant.buildType == "release") {
            val exportedTask = tasks.register<CheckExportedComponents>("check${name}ExportedComponents") {
                mergedManifest.set(variant.artifacts.get(SingleArtifact.MERGED_MANIFEST))
            }
            tasks.named("check") { dependsOn(exportedTask) }
        }
    }
}
