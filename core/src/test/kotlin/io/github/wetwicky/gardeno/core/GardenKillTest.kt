package io.github.wetwicky.gardeno.core

import io.kotest.matchers.shouldBe
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir
import java.io.File

/** One launch that changes the garden, flushes as MainActivity.onStop does, then dies like SIGKILL: no close(), no shutdown hook. */
fun main(args: Array<String>) {
    val service = GardenService(repository = DataStoreGardenRepository(File(args[0])))
    service.select(CropId("garlic"))
    service.flush()
    Runtime.getRuntime().halt(0)
}

/** US-APP-30 AC1, review A-2 on #36: a change followed at once by a hard kill is still there at the next launch. */
class GardenKillTest {
    @TempDir
    lateinit var dir: File

    @Test
    fun `a change flushed in onStop survives a kill right after it, 5 times out of 5`() {
        val java = ProcessHandle.current().info().command().get()
        val classpath = System.getProperty("java.class.path")
        var kept = 0
        repeat(TRIALS) { trial ->
            val file = File(dir, "trial-$trial/datastore/garden.json")
            DataStoreGardenRepository(file).use { GardenService(repository = it).select(CropId("tomatoes")) }
            val child = ProcessBuilder(java, "-cp", classpath, "io.github.wetwicky.gardeno.core.GardenKillTestKt", file.path)
                .redirectErrorStream(true).start()
            val output = child.inputStream.bufferedReader().readText()
            check(child.waitFor() == 0) { "child failed: $output" }
            val selected = DataStoreGardenRepository(file).use { GardenService(repository = it).state.selectedCropIds }
            if (CropId("garlic") in selected) kept++
        }
        println("KILL-TEST kept $kept/$TRIALS")
        kept shouldBe TRIALS
    }

    private companion object {
        const val TRIALS = 5
    }
}
