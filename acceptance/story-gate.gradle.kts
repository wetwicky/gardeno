// ADR 0006 traceability gate, applied by acceptance/build.gradle.kts (and by its own test).
val requiredStoryIds = (extra["requiredStories"] as List<*>).map { it.toString() }

tasks.register("checkStoryTraceability") {
    group = "verification"
    description = "Fails if a required story has no tagged scenario, or if any scenario is @wip."
    val required = requiredStoryIds
    val features = fileTree("src/test/resources/features") { include("**/*.feature") }
    inputs.files(features)
    inputs.property("requiredStories", required)
    doLast {
        val tagsByFile = features.files.associate { file ->
            val tagLines = file.readLines().filter { it.trimStart().startsWith("@") }
            file.name to tagLines.flatMap { line -> Regex("@[\\w-]+").findAll(line).map { it.value } }.toSet()
        }
        val problems = buildList {
            tagsByFile.filterValues { "@wip" in it }.keys.forEach { add("@wip scenario in $it") }
            val allTags = tagsByFile.values.flatten().toSet()
            required.filter { "@$it" !in allTags }.forEach { add("no scenario tagged @$it") }
        }
        if (problems.isNotEmpty()) throw GradleException(problems.joinToString("\n"))
    }
}
