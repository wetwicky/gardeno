package io.github.wetwicky.gardeno.core

import androidx.datastore.core.CorruptionException
import androidx.datastore.core.DataStoreFactory
import androidx.datastore.core.Serializer
import androidx.datastore.core.handlers.ReplaceFileCorruptionHandler
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import java.io.Closeable
import java.io.File
import java.io.InputStream
import java.io.OutputStream
import java.time.DateTimeException
import java.time.MonthDay
import java.time.format.DateTimeFormatter

/**
 * ADR 0004: a typed DataStore on [file] (`garden.json`), schema v2, inputs only: no coordinate, no distance, no
 * computed date. Reads and writes block the caller; the file is a few hundred bytes. [close] stands for process death.
 */
class DataStoreGardenRepository(file: File) : GardenRepository, Closeable {
    private val scope = CoroutineScope(Dispatchers.IO + SupervisorJob())
    @Volatile private var reset = false
    private val store = DataStoreFactory.create(
        serializer = GardenFileSerializer,
        corruptionHandler = ReplaceFileCorruptionHandler {
            reset = true
            GardenFile()
        },
        scope = scope,
        produceFile = { file },
    )

    override fun load(): StoredGarden = runBlocking {
        val stored = store.data.first()
        if (reset) StoredGarden.Reset else StoredGarden.Found(stored.toState())
    }

    override fun save(state: GardenState) {
        runBlocking { store.updateData { GardenFile.of(state) } }
    }

    override fun close() = runBlocking { scope.coroutineContext[Job]!!.cancelAndJoin() }
}

/** The stored shape of garden.json. Field names are a persisted contract, like the crop ids (ADR 0004). */
@Serializable
private data class GardenFile(
    val schemaVersion: Int = SCHEMA_VERSION,
    val selectedCropIds: List<String> = emptyList(),
    val lastFrost: StoredFrostDate? = null,
    val firstFrost: StoredFrostDate? = null,
) {
    fun toState() = GardenState(
        selectedCropIds = selectedCropIds.map(::CropId).toSet(),
        lastFrost = lastFrost?.toFrostDate(),
        firstFrost = firstFrost?.toFrostDate(),
    )

    companion object {
        const val SCHEMA_VERSION = 2

        fun of(state: GardenState) = GardenFile(
            selectedCropIds = state.selectedCropIds.map { it.value },
            lastFrost = state.lastFrost?.let(StoredFrostDate::of),
            firstFrost = state.firstFrost?.let(StoredFrostDate::of),
        )
    }
}

/** A typed date has no [provenance]; a station date has its full provenance (US-APP-03 honesty after a restart). */
@Serializable
private data class StoredFrostDate(val date: String, val provenance: StoredProvenance? = null) {
    fun toFrostDate(): FrostDate {
        val day = MonthDay.parse(date, MONTH_DAY)
        return provenance?.let { FrostDate.FromStation(day, it.toProvenance()) } ?: FrostDate.Manual(day)
    }

    companion object {
        val MONTH_DAY: DateTimeFormatter = DateTimeFormatter.ofPattern("MM-dd")

        fun of(frost: FrostDate) = StoredFrostDate(
            date = frost.date.format(MONTH_DAY),
            provenance = (frost as? FrostDate.FromStation)?.provenance?.let(StoredProvenance::of),
        )
    }
}

@Serializable
private data class StoredProvenance(
    val stationId: String,
    val stationName: String,
    val statistic: FrostStatistic,
    val period: StoredPeriod,
    val source: String,
    val datasetVersion: String,
    val qualityCode: String?,
) {
    fun toProvenance() = FrostProvenance(stationId, stationName, statistic, period.toPeriod(), source, datasetVersion, qualityCode)

    companion object {
        fun of(p: FrostProvenance) = StoredProvenance(
            p.stationId, p.stationName, p.statistic, StoredPeriod.of(p.period), p.source, p.datasetVersion, p.qualityCode,
        )
    }
}

@Serializable
private data class StoredPeriod(val firstYear: Int, val lastYear: Int, val isNormal19912020: Boolean) {
    fun toPeriod() = Period(firstYear, lastYear, isNormal19912020)

    companion object {
        fun of(p: Period) = StoredPeriod(p.firstYear, p.lastYear, p.isNormal19912020)
    }
}

private object GardenFileSerializer : Serializer<GardenFile> {
    private val json = Json { encodeDefaults = true }

    override val defaultValue = GardenFile()

    override suspend fun readFrom(input: InputStream): GardenFile =
        try {
            json.decodeFromString(GardenFile.serializer(), input.readBytes().decodeToString()).also { it.toState() }
        } catch (e: IllegalArgumentException) {
            throw CorruptionException("garden.json cannot be read", e)
        } catch (e: DateTimeException) {
            throw CorruptionException("garden.json has an invalid date", e)
        }

    override suspend fun writeTo(t: GardenFile, output: OutputStream) =
        output.write(json.encodeToString(GardenFile.serializer(), t).encodeToByteArray())
}
