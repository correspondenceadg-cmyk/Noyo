package ws.tilda.sentryprotocol.noyollotl.data

import android.content.Context
import android.net.Uri
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import java.io.File

// Snapshot

data class SettingsSnapshot(
    val activeMode: String,
    val overlayEnabled: Boolean,
    val requireBiometricOnExit: Boolean,
    val backgroundUri: String?,
    val backgroundDim: Float,
    val backgroundBlur: Float,
    val lastChecklistId: String?,
)

object ExportImport {

    const val SCHEMA_VERSION = 1

    // I/O

    suspend fun export(context: Context, snapshot: SettingsSnapshot, dir: File, out: Uri): Boolean =
        withContext(Dispatchers.IO) {
            try {
                val json = buildExport(snapshot, dir)
                val stream = context.contentResolver.openOutputStream(out) ?: return@withContext false
                stream.use { it.write(json.toByteArray()) }
                true
            } catch (e: Exception) {
                false
            }
        }

    suspend fun import(context: Context, dir: File, src: Uri): SettingsSnapshot? =
        withContext(Dispatchers.IO) {
            try {
                val text = context.contentResolver.openInputStream(src)?.bufferedReader()?.use { it.readText() } ?: return@withContext null
                parseImport(text, dir)
            } catch (e: Exception) {
                null
            }
        }

    // Build

    suspend fun buildExport(snapshot: SettingsSnapshot, dir: File): String {
        val repo = ChecklistRepository(dir)
        val lists = repo.lists().first()
        val checklists = buildString {
            lists.forEachIndexed { index, checklist ->
                if (index > 0) append(',')
                append(buildChecklistJson(checklist, repo.items(checklist.id).first()))
            }
        }
        val settings = buildSettingsJson(snapshot)
        val background = "{\"uri\":${json(snapshot.backgroundUri)},\"dim\":${snapshot.backgroundDim},\"blur\":${snapshot.backgroundBlur}}"
        return "{\"schema\":$SCHEMA_VERSION,\"exportedAt\":${System.currentTimeMillis()},\"settings\":$settings,\"checklists\":[$checklists],\"background\":$background}"
    }

    // Parse

    fun parseImport(text: String, dir: File): SettingsSnapshot? {
        return try {
            val root = JsonParser(text).parse() as? Map<*, *> ?: return null
            val schema = (root["schema"] as? Long)?.toInt() ?: return null
            if (schema != SCHEMA_VERSION) return null
            val settingsMap = root["settings"] as? Map<*, *> ?: return null
            val snapshot = snapshotOf(settingsMap) ?: return null
            val raw = root["checklists"] as? List<*> ?: return null
            val checklists = mutableListOf<Pair<Checklist, List<Item>>>()
            for (entry in raw) {
                val parsed = checklistOf(entry) ?: return null
                checklists.add(parsed)
            }
            dir.mkdirs()
            dir.listFiles()?.filter { it.isFile && it.name.endsWith(".json") }?.forEach { it.delete() }
            checklists.forEach { (checklist, items) -> writeChecklistFile(dir, checklist, items) }
            snapshot
        } catch (e: Exception) {
            null
        }
    }

    // Encoding

    private fun buildSettingsJson(s: SettingsSnapshot): String =
        "{\"activeMode\":\"${escape(s.activeMode)}\",\"overlayEnabled\":${s.overlayEnabled},\"requireBiometricOnExit\":${s.requireBiometricOnExit},\"backgroundUri\":${json(s.backgroundUri)},\"backgroundDim\":${s.backgroundDim},\"backgroundBlur\":${s.backgroundBlur},\"lastChecklistId\":${json(s.lastChecklistId)}}"

    private fun buildChecklistJson(c: Checklist, items: List<Item>): String {
        val itemsJson = items.joinToString(",") { buildItemJson(it) }
        return "{\"id\":\"${escape(c.id)}\",\"title\":\"${escape(c.title)}\",\"createdAt\":${c.createdAt},\"items\":[$itemsJson]}"
    }

    private fun buildItemJson(item: Item): String =
        "{\"id\":\"${escape(item.id)}\",\"checklistId\":\"${escape(item.checklistId)}\",\"text\":\"${escape(item.text)}\",\"checked\":${item.checked},\"order\":${item.order}}"

    private fun json(value: String?): String = if (value == null) "null" else "\"${escape(value)}\""

    private fun escape(value: String): String = buildString {
        value.forEach { ch ->
            when (ch) {
                '"' -> append("\\\"")
                '\\' -> append("\\\\")
                '\n' -> append("\\n")
                '\r' -> append("\\r")
                '\t' -> append("\\t")
                '\b' -> append("\\b")
                '\u000C' -> append("\\f")
                else -> if (ch < ' ') append("\\u%04x".format(ch.code)) else append(ch)
            }
        }
    }

    // Decoding

    private fun snapshotOf(map: Map<*, *>): SettingsSnapshot? {
        val activeMode = map["activeMode"] as? String ?: return null
        val overlayEnabled = map["overlayEnabled"] as? Boolean ?: return null
        val requireBiometricOnExit = map["requireBiometricOnExit"] as? Boolean ?: return null
        val backgroundUri = map["backgroundUri"] as? String
        val backgroundDim = (map["backgroundDim"] as? Double)?.toFloat() ?: return null
        val backgroundBlur = (map["backgroundBlur"] as? Double)?.toFloat() ?: return null
        val lastChecklistId = map["lastChecklistId"] as? String
        return SettingsSnapshot(activeMode, overlayEnabled, requireBiometricOnExit, backgroundUri, backgroundDim, backgroundBlur, lastChecklistId)
    }

    private fun checklistOf(raw: Any?): Pair<Checklist, List<Item>>? {
        val map = raw as? Map<*, *> ?: return null
        val id = map["id"] as? String ?: return null
        val title = map["title"] as? String ?: return null
        val createdAt = (map["createdAt"] as? Long) ?: (map["createdAt"] as? Double)?.toLong() ?: return null
        val itemsRaw = map["items"] as? List<*> ?: return null
        val items = mutableListOf<Item>()
        for (entry in itemsRaw) {
            val item = itemOf(entry) ?: return null
            items.add(item)
        }
        return Checklist(id, title, createdAt) to items
    }

    private fun itemOf(raw: Any?): Item? {
        val map = raw as? Map<*, *> ?: return null
        val id = map["id"] as? String ?: return null
        val checklistId = map["checklistId"] as? String ?: return null
        val text = map["text"] as? String ?: return null
        val checked = map["checked"] as? Boolean ?: return null
        val order = (map["order"] as? Long)?.toInt() ?: return null
        return Item(id, checklistId, text, checked, order)
    }

    // Persistence

    private fun writeChecklistFile(dir: File, checklist: Checklist, items: List<Item>) {
        val target = File(dir, "${checklist.id}.json")
        val tmp = File(dir, "${checklist.id}.tmp")
        tmp.writeText(buildChecklistJson(checklist, items))
        if (!tmp.renameTo(target)) {
            target.writeText(tmp.readText())
            tmp.delete()
        }
    }
}
