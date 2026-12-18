package com.otokutuk.app.data

import android.content.Context
import android.util.AtomicFile
import com.otokutuk.app.domain.TrashEntry
import com.otokutuk.app.domain.unexpired
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.decodeFromJsonElement
import kotlinx.serialization.json.encodeToJsonElement
import kotlinx.serialization.json.jsonObject
import java.io.File
import java.time.Instant

object Backup {
    val json = Json {
        ignoreUnknownKeys = true
        isLenient = true
        coerceInputValues = true
        encodeDefaults = true
        explicitNulls = false
        prettyPrint = true
    }

    fun encode(state: AppState): String = json.encodeToString(
        JsonObject.serializer(),
        buildJsonObject {
            put("app", JsonPrimitive("OtoKütük"))
            put("version", JsonPrimitive(2))
            put("exportedAt", JsonPrimitive(Instant.now().toString()))
            put("data", json.encodeToJsonElement(state))
        },
    )

    /** Accepts both a wrapped backup and a bare state object. Throws if it is not a valid backup. */
    fun decode(text: String, allowEmpty: Boolean = false): AppState {
        val root = json.parseToJsonElement(text.removePrefix("\uFEFF")).jsonObject
        val data = root["data"]?.jsonObject ?: root
        require("vehicles" in data && "records" in data) { "Geçersiz yedek" }
        val state = json.decodeFromJsonElement<AppState>(data)
        require(allowEmpty || state.vehicles.isNotEmpty()) { "Yedekte araç yok" }
        return state
    }

    fun csv(records: List<Record>, categoryLabel: (String) -> String): String {
        fun q(s: String) = "\"" + s.replace("\"", "\"\"") + "\""
        // Cells beginning with these characters would be run as formulas by spreadsheet apps.
        fun safe(s: String) = if (s.firstOrNull() in setOf('=', '+', '-', '@')) "'$s" else s
        fun num(d: Double) = if (d % 1.0 == 0.0) d.toLong().toString() else d.toString().replace('.', ',')
        val rows = listOf("Tarih;Kategori;Başlık;Kilometre;Tutar;Yer/Servis;Not") + records.map {
            listOf(it.date, categoryLabel(it.category), q(safe(it.title)), it.odometer.toString(), num(it.amount), q(safe(it.place)), q(safe(it.notes)))
                .joinToString(";")
        }
        return "\uFEFF" + rows.joinToString("\n")
    }
}

class Store(context: Context) {
    private val trashFile = AtomicFile(File(context.filesDir, "otokutuk_trash.json"))
    private val file = AtomicFile(File(context.filesDir, "otokutuk_app_state_v1.json"))

    fun load(): AppState {
        if (!file.baseFile.exists()) return AppState()
        return try {
            Backup.decode(file.readFully().decodeToString(), allowEmpty = true)
        } catch (e: Exception) {
            // Keep the unreadable file for recovery instead of overwriting it on the next save.
            file.baseFile.copyTo(File(file.baseFile.path + ".corrupt"), overwrite = true)
            AppState()
        }
    }

    /** Deleted data that is still within its keeping period; anything older is dropped from disk. */
    fun loadTrash(now: Long): List<TrashEntry> {
        if (!trashFile.baseFile.exists()) return emptyList()
        val all = runCatching { Backup.json.decodeFromString<List<TrashEntry>>(trashFile.readFully().decodeToString()) }
            .getOrElse { return emptyList() }
        val kept = all.unexpired(now)
        if (kept.size != all.size) saveTrash(kept)
        return kept
    }

    fun saveTrash(entries: List<TrashEntry>) {
        if (entries.isEmpty()) return trashFile.delete()
        val out = trashFile.startWrite()
        try {
            out.write(Backup.json.encodeToString(entries).encodeToByteArray())
            trashFile.finishWrite(out)
        } catch (e: Exception) {
            trashFile.failWrite(out)
        }
    }

    fun save(state: AppState) {
        val out = file.startWrite()
        try {
            out.write(Backup.encode(state).encodeToByteArray())
            file.finishWrite(out)
        } catch (e: Exception) {
            file.failWrite(out)
        }
    }
}
