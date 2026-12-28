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
import java.util.UUID
import java.util.concurrent.atomic.AtomicReference

/** Garden Maps use their own schema and file so map changes never rewrite the calendar's garden.json. */
class DataStoreGardenMapsRepository(file: File) : GardenMapsRepository, Closeable {
    private val scope = CoroutineScope(Dispatchers.IO + SupervisorJob())
    private val store = DataStoreFactory.create(
        serializer = GardenMapsFileSerializer,
        corruptionHandler = ReplaceFileCorruptionHandler { GardenMapsFile() },
        scope = scope,
        produceFile = { file },
    )

    override fun load(): GardenMapsState = runBlocking { store.data.first().toState() }

    private val latest = AtomicReference<GardenMapsState?>(null)
    private val writing = Mutex()
    private val changed = Channel<Unit>(Channel.CONFLATED)
    private val writer = scope.launch {
        for (signal in changed) writePending()
    }

    private suspend fun writePending() = writing.withLock {
        val state = latest.getAndSet(null) ?: return@withLock
        try {
            store.updateData { GardenMapsFile.of(state) }
        } catch (_: IOException) {
        }
    }

    override fun save(state: GardenMapsState) {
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

@Serializable
private data class GardenMapsFile(
    val schemaVersion: Int = SCHEMA_VERSION,
    val maps: List<StoredGardenMap> = emptyList(),
    @Serializable(with = MapsUuidSerializer::class) val selectedMapId: UUID? = null,
) {
    fun toState(): GardenMapsState {
        val state = GardenMapsState(
            maps = maps.map { map ->
                GardenMap(
                    map.id,
                    map.name,
                    map.displayUnits,
                    map.growingArea,
                    map.beds.map { GardenBed(it.id, it.name, it.polygon) },
                    map.plantings.map {
                        Planting(it.id, it.bedId, CropId(it.cropId), it.center, it.widthMeters, it.heightMeters,
                            it.guidance, it.orientationDegrees,
                            it.guidanceOffsetDegrees ?: (map.plantingGroups.firstOrNull { group -> it.id.toString() in group.memberIds }?.orientationDegrees ?: 0.0))
                    },
                    map.plantingGroups.map {
                        PlantingGroup(it.id, it.bedId, CropId(it.cropId), it.origin, it.count, it.columns,
                            it.inRowMeters, it.betweenRowsMeters, it.orientationDegrees, it.widthMeters,
                            it.heightMeters, it.memberIds.map(UUID::fromString), it.guidance,
                            it.memberPositions ?: it.memberIds.indices.toList())
                    },
                )
            },
            selectedMapId = selectedMapId,
        )
        require(state.maps.all { map ->
            map.beds.isEmpty() || map.growingArea?.let { area -> map.beds.all { area.contains(it.polygon) } } == true
        })
        require(state.maps.all { map ->
            val ids = map.plantingGroups.flatMap { it.memberIds }
            ids.distinct().size == ids.size && map.plantingGroups.all { group ->
                group.memberPositions.all { it in 0 until group.count } && group.memberIds.all { id ->
                    map.plantings.count { it.id == id && it.bedId == group.bedId && it.cropId == group.cropId } == 1
                }
            }
        })
        require(state.maps.all { map ->
            map.plantings.all { planting ->
                map.beds.any { it.id == planting.bedId } && CropCatalog.crops.any { it.id == planting.cropId }
            }
        })
        return state
    }

    companion object {
        const val SCHEMA_VERSION = 7

        fun of(state: GardenMapsState) = GardenMapsFile(
            maps = state.maps.map { map ->
                StoredGardenMap(
                    map.id,
                    map.name,
                    map.displayUnits,
                    map.growingArea,
                    map.beds.map { StoredGardenBed(it.id, it.name, it.polygon) },
                    map.plantings.map {
                        StoredPlanting(it.id, it.bedId, it.cropId.value, it.center, it.widthMeters, it.heightMeters, it.guidance, it.orientationDegrees, it.guidanceOffsetDegrees)
                    },
                    map.plantingGroups.map {
                        StoredPlantingGroup(it.id, it.bedId, it.cropId.value, it.origin, it.count, it.columns,
                            it.inRowMeters, it.betweenRowsMeters, it.orientationDegrees, it.widthMeters,
                            it.heightMeters, it.memberIds.map(UUID::toString), it.guidance, it.memberPositions)
                    },
                )
            },
            selectedMapId = state.selectedMapId,
        )
    }
}

@Serializable
private data class StoredGardenMap(
    @Serializable(with = MapsUuidSerializer::class) val id: UUID,
    val name: String,
    val displayUnits: GardenMapUnits,
    val growingArea: GardenPolygon? = null,
    val beds: List<StoredGardenBed> = emptyList(),
    val plantings: List<StoredPlanting> = emptyList(),
    val plantingGroups: List<StoredPlantingGroup> = emptyList(),
)

@Serializable
private data class StoredPlantingGroup(
    @Serializable(with = MapsUuidSerializer::class) val id: UUID,
    @Serializable(with = MapsUuidSerializer::class) val bedId: UUID,
    val cropId: String,
    val origin: GardenPoint,
    val count: Int,
    val columns: Int,
    val inRowMeters: Double,
    val betweenRowsMeters: Double?,
    val orientationDegrees: Double,
    val widthMeters: Double,
    val heightMeters: Double,
    val memberIds: List<String>,
    val guidance: PlantingGuidance? = null,
    val memberPositions: List<Int>? = null,
)

@Serializable
private data class StoredPlanting(
    @Serializable(with = MapsUuidSerializer::class) val id: UUID,
    @Serializable(with = MapsUuidSerializer::class) val bedId: UUID,
    val cropId: String,
    val center: GardenPoint,
    val widthMeters: Double,
    val heightMeters: Double,
    val guidance: PlantingGuidance? = null,
    val orientationDegrees: Double = 0.0,
    val guidanceOffsetDegrees: Double? = null,
)

@Serializable
private data class StoredGardenBed(
    @Serializable(with = MapsUuidSerializer::class) val id: UUID,
    val name: String,
    val polygon: GardenPolygon,
)

private object MapsUuidSerializer : KSerializer<UUID> {
    override val descriptor = PrimitiveSerialDescriptor("UUID", PrimitiveKind.STRING)
    override fun serialize(encoder: Encoder, value: UUID) = encoder.encodeString(value.toString())
    override fun deserialize(decoder: Decoder): UUID = UUID.fromString(decoder.decodeString())
}

private object GardenMapsFileSerializer : Serializer<GardenMapsFile> {
    private val json = Json { encodeDefaults = true; ignoreUnknownKeys = true }
    override val defaultValue = GardenMapsFile()

    override suspend fun readFrom(input: InputStream): GardenMapsFile =
        try {
            json.decodeFromString(GardenMapsFile.serializer(), input.readBytes().decodeToString())
                .also { it.toState() }
        } catch (e: IllegalArgumentException) {
            throw CorruptionException("garden-maps.json cannot be read", e)
        }

    override suspend fun writeTo(t: GardenMapsFile, output: OutputStream) =
        output.write(json.encodeToString(GardenMapsFile.serializer(), t).encodeToByteArray())
}
