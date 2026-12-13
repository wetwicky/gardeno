import com.android.build.api.artifact.SingleArtifact
import org.jetbrains.kotlin.gradle.dsl.JvmTarget

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.kotlin.serialization)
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
        versionCode = 2
        versionName = "0.2.0"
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

    // ADR 0002 option 1: frost-stations.json and places-qc.json are generated locally by tools/frost-data into this
    // git-ignored folder. CI and a fresh clone have no such folder, so their APK carries no ECCC-derived file.
    sourceSets.getByName("main").assets.directories.add("../tools/frost-data/local/assets")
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
