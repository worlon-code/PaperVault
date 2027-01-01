package com.worloncode.papervault.core.backup

import com.worloncode.papervault.core.model.*
import kotlinx.serialization.json.*
import java.time.Instant
import java.time.LocalDateTime
import java.time.ZoneId
import java.time.format.DateTimeParseException

class SavedPassword(val entry: PasswordEntry, val secret: String)
class DocumentBackup(
    val items: List<LibraryItem>,
    val recents: List<RecentItem>,
    val settings: Map<String, Any?>,
    val incomplete: Boolean,
)

object Payloads {
    private val timestamp = java.time.format.DateTimeFormatterBuilder().appendInstant(3).toFormatter()
    private fun date(value: Long) = timestamp.format(Instant.ofEpochMilli(value))
    private fun JsonObject.time(key: String): Long? {
        val value = this[key]?.jsonPrimitive?.contentOrNull ?: return null
        return value.toLongOrNull() ?: try {
            Instant.parse(value).toEpochMilli()
        } catch (_: DateTimeParseException) {
            LocalDateTime.parse(value).atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()
        }
    }

    fun encodePasswords(rows: List<SavedPassword>) = buildJsonObject {
        putJsonArray("entries") {
            for (row in rows) {
                val entry = row.entry
                addJsonObject {
                    put("keyName", entry.name)
                    put("secret", row.secret)
                    put("favorite", entry.favorite.toString())
                    put("createdAt", date(entry.createdAt))
                    if (entry.tags.isNotEmpty()) put("tags", entry.tags.joinToString(","))
                }
            }
        }
    }.toString()

    fun passwords(json: String): List<SavedPassword> =
        Json.parseToJsonElement(json).jsonObject.getValue("entries").jsonArray.map { row ->
            val item = row.jsonObject
            val entry = PasswordEntry(
                id = 0,
                name = item.string("keyName").also { require(it.isNotBlank()) },
                favorite = item["favorite"]?.jsonPrimitive?.boolean ?: false,
                tags = item["tags"]?.jsonPrimitive?.contentOrNull.orEmpty().split(',').filter { it.isNotEmpty() },
                createdAt = item.time("createdAt") ?: System.currentTimeMillis(),
            )
            SavedPassword(entry, item.string("secret"))
        }

    fun encodeDocuments(items: List<LibraryItem>, recents: List<RecentItem>, settings: AppSettings): String {
        val children = items.groupBy { it.parentId }
        return buildJsonObject {
            putJsonObject("settings") {
                for ((key, value) in settings.toBackupMap()) {
                    when (value) {
                        is Number -> put(key, value)
                        is Boolean -> put(key, value)
                        else -> put(key, value.toString())
                    }
                }
            }
            putJsonArray("documents") {
                for (item in items) addJsonObject {
                    put("id", item.id)
                    put("name", item.name)
                    put("type", if (item.isFolder) "DocumentItemType.folder" else "DocumentItemType.file")
                    put("sourcePath", item.sourcePath)
                    put("filePath", item.sourcePath)
                    put("parentId", item.parentId)
                    putJsonArray("fileIds") { children[item.id].orEmpty().forEach { add(it.id) } }
                    put("size", item.size)
                    put("createdAt", date(item.createdAt))
                    put("modifiedAt", date(item.modifiedAt))
                    put("addedAt", item.addedAt?.let(::date))
                    put("lastSynced", item.lastSynced?.let(::date))
                    put("isFavorite", item.favorite)
                    put("isImported", item.synced)
                    put("isImportedFile", item.isImportedFile)
                    put("isNew", item.isNew)
                    put("missingOnDevice", item.missing)
                    putJsonArray("tags") { item.tags.forEach { add(it) } }
                    put("encryptedTags", item.encryptedTags)
                }
            }
            putJsonArray("recents") {
                for (recent in recents) addJsonObject {
                    put("file_path", recent.path)
                    put("file_name", recent.name)
                    put("file_size", recent.size)
                    put("last_accessed", date(recent.openedAt))
                }
            }
        }.toString()
    }

    private fun document(item: JsonObject): LibraryItem {
        fun text(key: String) = if (item[key] == null || item[key] == JsonNull) null else item.string(key)
        fun flag(key: String) = item[key]?.jsonPrimitive?.boolean ?: false
        return LibraryItem(
            id = item.string("id").also { require(it.isNotEmpty()) },
            name = item.string("name"),
            isFolder = when (item.string("type")) {
                "DocumentItemType.folder" -> true
                "DocumentItemType.file" -> false
                else -> error("Unknown document type")
            },
            sourcePath = text("sourcePath") ?: text("filePath"),
            parentId = text("parentId"),
            size = item["size"]?.jsonPrimitive?.long ?: 0,
            createdAt = requireNotNull(item.time("createdAt")),
            modifiedAt = requireNotNull(item.time("modifiedAt")),
            addedAt = item.time("addedAt"),
            lastSynced = item.time("lastSynced"),
            favorite = flag("isFavorite"),
            tags = item["tags"]?.jsonArray?.map { it.jsonPrimitive.content }.orEmpty(),
            encryptedTags = text("encryptedTags"),
            synced = flag("isImported"),
            isImportedFile = flag("isImportedFile"),
            isNew = flag("isNew"),
            missing = flag("missingOnDevice"),
        )
    }

    fun documents(json: String): DocumentBackup {
        val root = Json.parseToJsonElement(json).jsonObject
        val rows = root.getValue("documents").jsonArray
        val items = rows.mapNotNull { runCatching { document(it.jsonObject) }.getOrNull() }
        val byId = items.associateBy { it.id }
        val valid = items.filter { item ->
            val seen = mutableSetOf(item.id)
            var parentId = item.parentId
            while (parentId != null) {
                val folder = byId[parentId]
                if (folder == null || !folder.isFolder || !seen.add(parentId)) return@filter false
                parentId = folder.parentId
            }
            true
        }.distinctBy { it.id }
        val recents = root.getValue("recents").jsonArray.mapNotNull {
            runCatching {
                val row = it.jsonObject
                RecentItem(row.string("file_path"), row.string("file_name"), row.getValue("file_size").jsonPrimitive.long,
                    requireNotNull(row.time("last_accessed")))
            }.getOrNull()
        }
        val settings = root.getValue("settings").jsonObject.mapValues { (_, value) ->
            val primitive = value as? JsonPrimitive
            when {
                primitive == null -> null
                primitive.isString -> primitive.content
                else -> primitive.longOrNull ?: primitive.booleanOrNull
            }
        }
        return DocumentBackup(valid, recents, settings, valid.size != rows.size)
    }

    fun encodeDrawn(rows: List<Signature>) = buildJsonArray {
        for (row in rows) addJsonObject {
            put("id", row.id)
            put("name", row.name)
            put("png", row.png.base64())
            put("created", row.createdAt)
        }
    }.toString().encodeToByteArray()

    fun drawn(bytes: ByteArray) = Json.parseToJsonElement(bytes.decodeToString()).jsonArray.map {
        val row = it.jsonObject
        Signature(row.string("id"), row.string("name"), row.data("png"), row.getValue("created").jsonPrimitive.long)
    }
}
