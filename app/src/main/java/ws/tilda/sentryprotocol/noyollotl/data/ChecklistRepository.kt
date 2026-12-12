package ws.tilda.sentryprotocol.noyollotl.data

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.withContext
import java.io.File
import java.util.UUID

class ChecklistRepository(private val dir: File) {

    // Storage

    private val ticker = MutableStateFlow(0)

    private fun touch() {
        ticker.update { it + 1 }
    }

    private fun file(id: String): File = File(dir, "$id.json")

    private fun tmp(id: String): File = File(dir, "$id.tmp")

    // Reads

    fun lists(): Flow<List<Checklist>> = ticker.map { readAll() }.flowOn(Dispatchers.IO)

    fun items(id: String): Flow<List<Item>> = ticker.map { readItems(id) }.flowOn(Dispatchers.IO)

    private fun readAll(): List<Checklist> =
        dir.listFiles { f -> f.isFile && f.name.endsWith(".json") }
            ?.mapNotNull { decode(it)?.checklist }
            ?.sortedBy { it.createdAt }
            ?: emptyList()

    private fun readItems(id: String): List<Item> =
        decode(file(id))?.items?.sortedBy { it.order } ?: emptyList()

    // Writes

    suspend fun create(title: String): Checklist = withContext(Dispatchers.IO) {
        val checklist = Checklist(UUID.randomUUID().toString(), title, System.currentTimeMillis())
        write(checklist, emptyList())
        touch()
        checklist
    }

    suspend fun rename(id: String, title: String) = withContext(Dispatchers.IO) {
        val stored = decode(file(id)) ?: return@withContext
        write(stored.checklist.copy(title = title), stored.items)
        touch()
    }

    suspend fun delete(id: String) = withContext(Dispatchers.IO) {
        file(id).delete()
        touch()
    }

    suspend fun addItem(checklistId: String, text: String): Item = withContext(Dispatchers.IO) {
        val stored = checkNotNull(decode(file(checklistId)))
        val order = (stored.items.maxOfOrNull { it.order } ?: -1) + 1
        val item = Item(UUID.randomUUID().toString(), checklistId, text, false, order)
        write(stored.checklist, stored.items + item)
        touch()
        item
    }

    suspend fun toggleItem(checklistId: String, itemId: String) = withContext(Dispatchers.IO) {
        val stored = decode(file(checklistId)) ?: return@withContext
        write(stored.checklist, stored.items.map { if (it.id == itemId) it.copy(checked = !it.checked) else it })
        touch()
    }

    suspend fun reorder(checklistId: String, from: Int, to: Int) = withContext(Dispatchers.IO) {
        val stored = decode(file(checklistId)) ?: return@withContext
        val items = stored.items.sortedBy { it.order }.toMutableList()
        if (from !in items.indices || to !in items.indices) return@withContext
        val moved = items.removeAt(from)
        items.add(to, moved)
        write(stored.checklist, items.mapIndexed { index, item -> item.copy(order = index) })
        touch()
    }

    suspend fun deleteItem(checklistId: String, itemId: String) = withContext(Dispatchers.IO) {
        val stored = decode(file(checklistId)) ?: return@withContext
        write(stored.checklist, stored.items.filterNot { it.id == itemId })
        touch()
    }

    // Persistence

    private data class Stored(val checklist: Checklist, val items: List<Item>)

    private fun write(checklist: Checklist, items: List<Item>) {
        val target = file(checklist.id)
        val temp = tmp(checklist.id)
        temp.writeText(encode(Stored(checklist, items)))
        if (!temp.renameTo(target)) {
            target.writeText(temp.readText())
            temp.delete()
        }
    }

    private fun decode(file: File): Stored? {
        if (!file.exists()) return null
        return try {
            val root = JsonParser(file.readText()).parse() as? Map<*, *> ?: return null
            val id = root["id"] as? String ?: return null
            val title = root["title"] as? String ?: return null
            val createdAt = (root["createdAt"] as? Long) ?: (root["createdAt"] as? Double)?.toLong() ?: return null
            val items = (root["items"] as? List<*>)?.mapNotNull { toItem(it) } ?: emptyList()
            Stored(Checklist(id, title, createdAt), items)
        } catch (e: Exception) {
            null
        }
    }

    private fun toItem(raw: Any?): Item? {
        val map = raw as? Map<*, *> ?: return null
        val id = map["id"] as? String ?: return null
        val checklistId = map["checklistId"] as? String ?: return null
        val text = map["text"] as? String ?: return null
        val checked = map["checked"] as? Boolean ?: return null
        val order = (map["order"] as? Long)?.toInt() ?: return null
        return Item(id, checklistId, text, checked, order)
    }

    // Encoding

    private fun encode(stored: Stored): String {
        val c = stored.checklist
        val items = stored.items.joinToString(",") { encodeItem(it) }
        return "{\"id\":\"${escape(c.id)}\",\"title\":\"${escape(c.title)}\",\"createdAt\":${c.createdAt},\"items\":[$items]}"
    }

    private fun encodeItem(item: Item): String =
        "{\"id\":\"${escape(item.id)}\",\"checklistId\":\"${escape(item.checklistId)}\",\"text\":\"${escape(item.text)}\",\"checked\":${item.checked},\"order\":${item.order}}"

    internal fun escape(value: String): String = buildString {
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
}

// JsonParser

internal class JsonParser(private val text: String) {

    private var pos = 0

    fun parse(): Any? {
        skipWhitespace()
        return parseValue()
    }

    private fun parseValue(): Any? = when (peek()) {
        '{' -> parseObject()
        '[' -> parseArray()
        '"' -> parseString()
        't' -> { expect("true"); true }
        'f' -> { expect("false"); false }
        'n' -> { expect("null"); null }
        else -> parseNumber()
    }

    private fun parseObject(): Map<String, Any?> {
        expect('{')
        val map = linkedMapOf<String, Any?>()
        skipWhitespace()
        if (peek() == '}') { pos++; return map }
        while (true) {
            skipWhitespace()
            val key = parseString()
            skipWhitespace()
            expect(':')
            skipWhitespace()
            map[key] = parseValue()
            skipWhitespace()
            when (peek()) {
                ',' -> pos++
                '}' -> { pos++; return map }
                else -> throw IllegalArgumentException("expected , or }")
            }
        }
    }

    private fun parseArray(): List<Any?> {
        expect('[')
        val list = mutableListOf<Any?>()
        skipWhitespace()
        if (peek() == ']') { pos++; return list }
        while (true) {
            skipWhitespace()
            list.add(parseValue())
            skipWhitespace()
            when (peek()) {
                ',' -> pos++
                ']' -> { pos++; return list }
                else -> throw IllegalArgumentException("expected , or ]")
            }
        }
    }

    private fun parseString(): String {
        expect('"')
        val sb = StringBuilder()
        while (true) {
            if (pos >= text.length) throw IllegalArgumentException("unterminated string")
            when (val ch = text[pos++]) {
                '"' -> return sb.toString()
                '\\' -> {
                    when (val esc = text[pos++]) {
                        '"' -> sb.append('"')
                        '\\' -> sb.append('\\')
                        '/' -> sb.append('/')
                        'b' -> sb.append('\b')
                        'f' -> sb.append('\u000C')
                        'n' -> sb.append('\n')
                        'r' -> sb.append('\r')
                        't' -> sb.append('\t')
                        'u' -> {
                            val hex = text.substring(pos, pos + 4)
                            pos += 4
                            sb.append(hex.toInt(16).toChar())
                        }
                        else -> throw IllegalArgumentException("bad escape")
                    }
                }
                else -> sb.append(ch)
            }
        }
    }

    private fun parseNumber(): Any {
        val start = pos
        if (pos < text.length && text[pos] == '-') pos++
        while (pos < text.length && (text[pos].isDigit() || text[pos] == '.' || text[pos] == 'e' || text[pos] == 'E' || text[pos] == '+' || text[pos] == '-')) {
            pos++
        }
        val raw = text.substring(start, pos)
        return if (raw.contains('.') || raw.contains('e') || raw.contains('E')) raw.toDouble() else raw.toLong()
    }

    private fun expect(expected: Char) {
        if (pos >= text.length || text[pos] != expected) throw IllegalArgumentException("expected $expected")
        pos++
    }

    private fun expect(expected: String) {
        if (!text.startsWith(expected, pos)) throw IllegalArgumentException("expected $expected")
        pos += expected.length
    }

    private fun peek(): Char {
        if (pos >= text.length) throw IllegalArgumentException("unexpected end")
        return text[pos]
    }

    private fun skipWhitespace() {
        while (pos < text.length && text[pos].isWhitespace()) pos++
    }
}
