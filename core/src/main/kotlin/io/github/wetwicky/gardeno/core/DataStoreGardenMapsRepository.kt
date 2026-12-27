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
    fun toState() = GardenMapsState(
        maps = maps.map { GardenMap(it.id, it.name, it.displayUnits) },
        selectedMapId = selectedMapId,
    )

    companion object {
        const val SCHEMA_VERSION = 1

        fun of(state: GardenMapsState) = GardenMapsFile(
            maps = state.maps.map { StoredGardenMap(it.id, it.name, it.displayUnits) },
            selectedMapId = state.selectedMapId,
        )
    }
}

@Serializable
private data class StoredGardenMap(
    @Serializable(with = MapsUuidSerializer::class) val id: UUID,
    val name: String,
    val displayUnits: GardenMapUnits,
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
