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
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withTimeoutOrNull
import kotlinx.serialization.KSerializer
import kotlinx.serialization.Serializable
import kotlinx.serialization.descriptors.PrimitiveKind
import kotlinx.serialization.descriptors.PrimitiveSerialDescriptor
import kotlinx.serialization.encoding.Decoder
import kotlinx.serialization.encoding.Encoder
import kotlinx.serialization.json.Json
import java.io.Closeable
import java.io.File
import java.io.IOException
import java.io.InputStream
import java.io.OutputStream
import java.time.DateTimeException
import java.time.MonthDay
import java.time.format.DateTimeFormatter
import java.util.UUID
import java.util.concurrent.atomic.AtomicReference

/**
 * ADR 0004: a typed DataStore on [file] (`garden.json`), schema v2, inputs only (plus the garden id): no coordinate, no distance, no
 * computed date. The first read blocks; writes are deferred to the repository's own scope, one after another, and only the latest
 * pending state is written. [flush] writes it now (MainActivity.onStop). An IOException keeps the garden in memory; the next change
 * writes it again. [close] writes what is pending, then stops, and stands for process death.
 */
class DataStoreGardenRepository(file: File) : GardenRepository, Closeable {
    private val scope = CoroutineScope(Dispatchers.IO + SupervisorJob())
    @Volatile private var reset = false
    override var gardenId: UUID = UUID.randomUUID()
        private set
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
        stored.gardenId?.let { gardenId = it }
        if (reset) StoredGarden.Reset else StoredGarden.Found(stored.toState())
    }

    private val latest = AtomicReference<GardenState?>(null)
    private val writing = Mutex()
    private val changed = Channel<Unit>(Channel.CONFLATED)
    private val writer = scope.launch {
        for (signal in changed) writePending()
    }

    /** Takes the latest unwritten state and writes it. One writer at a time, so the last state always wins. */
    private suspend fun writePending() = writing.withLock {
        val state = latest.getAndSet(null) ?: return@withLock
        try {
            store.updateData { saved -> GardenFile.of(state, saved.gardenId ?: gardenId) }
        } catch (_: IOException) {
        }
    }

    override fun save(state: GardenState) {
        latest.set(state)
        changed.trySend(Unit)
    }

    override fun flush() = runBlocking {
        withTimeoutOrNull(FLUSH_TIMEOUT_MS) { writePending() }
        Unit
    }

    override fun close() = runBlocking {
        changed.close()
        writer.join()
        scope.coroutineContext[Job]!!.cancelAndJoin()
    }

    private companion object {
        const val FLUSH_TIMEOUT_MS = 1_000L
    }
}

/**
 * The stored shape of garden.json. Field names are a persisted contract, like the crop ids (ADR 0004).
 * [gardenId] is made on the first save and kept by every later one. It is used only for ICS UIDs, never for telemetry
 * (architecture §8).
 * [marginDays] and [marginPolicyVersion] are null because no supported margin is computed.
 */
@Serializable
private data class GardenFile(
    val schemaVersion: Int = SCHEMA_VERSION,
    @Serializable(with = UuidSerializer::class) val gardenId: UUID? = null,
    val selectedCropIds: List<String> = emptyList(),
    val lastFrost: StoredFrostDate? = null,
    val firstFrost: StoredFrostDate? = null,
    val marginDays: Int? = null,
    val marginPolicyVersion: String? = null,
) {
    fun toState() = GardenState(
        selectedCropIds = selectedCropIds.map(::CropId).toSet(),
        lastFrost = lastFrost?.toFrostDate(),
        firstFrost = firstFrost?.toFrostDate(),
    )

    companion object {
        const val SCHEMA_VERSION = 2

        fun of(state: GardenState, gardenId: UUID) = GardenFile(
            gardenId = gardenId,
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
        return when (val source = provenance?.toProvenance()) {
            null -> FrostDate.Manual(day)
            is FrostProvenance.Station -> FrostDate.FromStation(day, source)
            is FrostProvenance.Grid -> FrostDate.FromGrid(day, source)
        }
    }

    companion object {
        val MONTH_DAY: DateTimeFormatter = DateTimeFormatter.ofPattern("MM-dd")

        fun of(frost: FrostDate) = StoredFrostDate(
            date = frost.date.format(MONTH_DAY),
            provenance = (frost as? FrostDate.Suggested)?.provenance?.let(StoredProvenance::of),
        )
    }
}

/** ADR 0004 (c): [lowRepresentativeness] and [reason] stay null, as no station data carries them yet. */
@Serializable
private data class StoredProvenance(
    val kind: StoredFrostProvenanceKind = StoredFrostProvenanceKind.STATION,
    val stationId: String? = null,
    val stationName: String? = null,
    val statistic: FrostStatistic,
    val period: StoredPeriod,
    val source: String,
    val datasetVersion: String,
    val qualityCode: String?,
    val gridResolutionKm: Double? = null,
    val lowRepresentativeness: Boolean? = null,
    val reason: String? = null,
) {
    fun toProvenance(): FrostProvenance = when (kind) {
        StoredFrostProvenanceKind.STATION -> FrostProvenance.Station(
            stationId = requireNotNull(stationId) { "station provenance has no station id" },
            stationName = requireNotNull(stationName) { "station provenance has no station name" },
            statistic = statistic,
            period = period.toPeriod(),
            source = source,
            datasetVersion = datasetVersion,
            qualityCode = qualityCode,
        )
        StoredFrostProvenanceKind.GRID -> FrostProvenance.Grid(
            statistic = statistic,
            period = period.toPeriod(),
            source = source,
            datasetVersion = datasetVersion,
            resolutionKm = requireNotNull(gridResolutionKm) { "grid provenance has no resolution" },
        )
    }

    companion object {
        fun of(provenance: FrostProvenance) = when (provenance) {
            is FrostProvenance.Station -> StoredProvenance(
                kind = StoredFrostProvenanceKind.STATION,
                stationId = provenance.stationId,
                stationName = provenance.stationName,
                statistic = provenance.statistic,
                period = StoredPeriod.of(provenance.period),
                source = provenance.source,
                datasetVersion = provenance.datasetVersion,
                qualityCode = provenance.qualityCode,
            )
            is FrostProvenance.Grid -> StoredProvenance(
                kind = StoredFrostProvenanceKind.GRID,
                statistic = provenance.statistic,
                period = StoredPeriod.of(provenance.period),
                source = provenance.source,
                datasetVersion = provenance.datasetVersion,
                qualityCode = null,
                gridResolutionKm = provenance.resolutionKm,
            )
        }
    }
}

@Serializable
private enum class StoredFrostProvenanceKind { STATION, GRID }

@Serializable
private data class StoredPeriod(val firstYear: Int, val lastYear: Int, val isNormal19912020: Boolean) {
    fun toPeriod() = Period(firstYear, lastYear, isNormal19912020)

    companion object {
        fun of(p: Period) = StoredPeriod(p.firstYear, p.lastYear, p.isNormal19912020)
    }
}

private object UuidSerializer : KSerializer<UUID> {
    override val descriptor = PrimitiveSerialDescriptor("UUID", PrimitiveKind.STRING)
    override fun serialize(encoder: Encoder, value: UUID) = encoder.encodeString(value.toString())
    override fun deserialize(decoder: Decoder): UUID = UUID.fromString(decoder.decodeString())
}

private object GardenFileSerializer : Serializer<GardenFile> {
    private val json = Json { encodeDefaults = true; ignoreUnknownKeys = true }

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
