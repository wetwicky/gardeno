package io.github.wetwicky.gardeno.acceptance

import io.kotest.matchers.string.shouldContain
import io.kotest.matchers.string.shouldNotContain
import org.gradle.testkit.runner.GradleRunner
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir
import java.io.File

/** Runs the real `story-gate.gradle.kts` in a throw-away Gradle project (ADR 0006 traceability gate). */
class StoryGateTest {
    @TempDir
    lateinit var project: File

    private val targetStories = listOf("US-APP-01", "US-APP-02", "US-APP-03", "US-APP-04", "US-APP-05", "US-APP-06", "US-APP-08", "US-APP-09", "US-APP-10", "US-APP-13")

    private fun feature(name: String, text: String) {
        File(project, "src/test/resources/features").apply { mkdirs() }.resolve("$name.feature").writeText(text)
    }

    private fun runGate(pending: List<String>) = GradleRunner.create()
        .withProjectDir(project.also {
            it.resolve("settings.gradle.kts").writeText("rootProject.name = \"gate\"\n")
            it.resolve("build.gradle.kts").writeText(
                "extra[\"pendingStories\"] = listOf(${pending.joinToString { "\"$it\"" }})\n" +
                    "apply(from = \"story-gate.gradle.kts\")\n",
            )
            File("story-gate.gradle.kts").copyTo(it.resolve("story-gate.gradle.kts"), overwrite = true)
        })
        .withArguments("checkStoryTraceability", "--console=plain", "--no-configuration-cache")

    @Test
    fun `passes when a delivered story left the ledger and has a tagged scenario`() {
        feature("done", "@US-APP-01\nFeature: delivered\n")
        runGate(targetStories - "US-APP-01").build().output shouldContain "BUILD SUCCESSFUL"
    }

    @Test
    fun `fails when a story left the ledger without a tagged scenario`() {
        runGate(targetStories - "US-APP-01").buildAndFail().output shouldContain "no scenario tagged @US-APP-01"
    }

    @Test
    fun `fails when the delivered export story has no tagged scenario`() {
        runGate(targetStories - "US-APP-06").buildAndFail().output shouldContain "no scenario tagged @US-APP-06"
    }

    @Test
    fun `fails when a story still pending has a tagged scenario`() {
        feature("early", "@US-APP-02\nFeature: delivered but still pending\n")
        runGate(targetStories).buildAndFail().output shouldContain "remove US-APP-02 from pendingStories"
    }

    @Test
    fun `fails on a wip scenario even when the ledger is right`() {
        feature("wip", "@US-APP-01 @wip\nFeature: not finished\n")
        runGate(targetStories - "US-APP-01").buildAndFail().output shouldContain "@wip scenario in wip.feature"
    }

    @Test
    fun `passes when every target story is pending, ignoring the scaffold tag and ids that are not on a tag line`() {
        feature("scaffold", "@scaffold\nFeature: scaffold\n  # @US-APP-02 in a comment\n  Scenario: x\n    Given @US-APP-03 in a step\n")
        val result = runGate(targetStories).build()
        result.output shouldContain "BUILD SUCCESSFUL"
        result.output shouldNotContain "remove"
    }
}
