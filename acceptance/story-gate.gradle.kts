// ADR 0006 traceability gate, applied by acceptance/build.gradle.kts (and by its own test).
// `pendingStories` lists the target stories whose scenarios are not written yet. Reads tags only from Gherkin tag lines.
// US-APP-06 is in the US-APP-07 coverage scope; US-APP-12 (Could) joins only if promoted; US-APP-11 never.
val targetStories = listOf("US-APP-01", "US-APP-02", "US-APP-03", "US-APP-04", "US-APP-05", "US-APP-06", "US-APP-08", "US-APP-09", "US-APP-10", "US-APP-13")
val pendingStoryIds = (extra["pendingStories"] as List<*>).map { it.toString() }

tasks.register("checkStoryTraceability") {
    group = "verification"
    description = "Fails if a story is pending with a scenario, not pending without one, or if any scenario is @wip."
    val target = targetStories
    val pending = pendingStoryIds
    val features = fileTree("src/test/resources/features") { include("**/*.feature") }
    inputs.files(features)
    inputs.property("pendingStories", pending)
    doLast {
        val tagsByFile = features.files.associate { file ->
            val tagLines = file.readLines().filter { it.trimStart().startsWith("@") }
            file.name to tagLines.flatMap { line -> Regex("@[\\w-]+").findAll(line).map { it.value } }.toSet()
        }
        val problems = buildList {
            tagsByFile.filterValues { "@wip" in it }.keys.forEach { add("@wip scenario in $it") }
            val tagged = tagsByFile.values.flatten().toSet()
            target.forEach { story ->
                val hasScenario = "@$story" in tagged
                if (story in pending && hasScenario) add("$story has a tagged scenario: remove $story from pendingStories")
                if (story !in pending && !hasScenario) add("no scenario tagged @$story (or add $story to pendingStories)")
            }
        }
        if (problems.isNotEmpty()) throw GradleException(problems.joinToString("\n"))
    }
}
