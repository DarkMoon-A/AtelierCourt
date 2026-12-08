package com.atelier.court.data

import com.atelier.court.domain.BACKUP_VERSION
import com.atelier.court.domain.BackupFormat
import com.atelier.court.domain.BackupSnapshot
import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.descriptors.PrimitiveKind
import kotlinx.serialization.descriptors.SerialKind
import kotlinx.serialization.json.*

@OptIn(ExperimentalSerializationApi::class)
internal object BackupCodec {
    private val json = Json { encodeDefaults = true }
    private val serializer = BackupSnapshot.serializer()
    private val tableFields = serializer.descriptor.let { descriptor ->
        (1 until descriptor.elementsCount).associate { index ->
            val row = descriptor.getElementDescriptor(index).getElementDescriptor(0)
            descriptor.getElementName(index) to (0 until row.elementsCount).associate { field ->
                row.getElementName(field) to row.getElementDescriptor(field).kind
            }
        }
    }
    private val fields = tableFields.values.flatMap { it.keys }.distinct()
    private val header = listOf("schema_version", "table") + fields
    private val prePhase5Fields = fields - setOf("scoopPowderGrams", "scoopProteinGrams", "pendingPresentation")
    private val preAtlasFields = prePhase5Fields - setOf("primaryMuscles", "secondaryMuscles", "unilateral", "corrections")

    fun encode(backup: BackupSnapshot, format: BackupFormat): String = when (format) {
        BackupFormat.JSON -> json.encodeToString(serializer, backup)
        BackupFormat.CSV -> encodeCsv(backup)
    }

    fun decode(content: String, format: BackupFormat): BackupSnapshot {
        val text = content.removePrefix("\uFEFF")
        val backup = when (format) {
            BackupFormat.JSON -> json.decodeFromString(serializer, text)
            BackupFormat.CSV -> decodeCsv(text)
        }
        require(backup.formatVersion == BACKUP_VERSION) { "备份版本不受支持。" }
        return backup
    }

    private fun encodeCsv(backup: BackupSnapshot): String = buildString {
        val root = json.encodeToJsonElement(serializer, backup).jsonObject
        appendLine(header.joinToString(","))
        appendLine((listOf(backup.formatVersion.toString(), "") + List(fields.size) { "" }).joinToString(","))
        for (table in tableFields.keys) {
            for (row in root.getValue(table).jsonArray) {
                appendLine((listOf("", table) + fields.map { writeCell(row.jsonObject[it]) }).joinToString(","))
            }
        }
    }

    private fun writeCell(value: JsonElement?): String = when {
        value == null || value == JsonNull -> ""
        value is JsonPrimitive && value.isString -> quote(value.content)
        value is JsonPrimitive -> value.toString()
        else -> quote(value.toString())
    }

    private fun quote(value: String) = "\"" + value.replace("\"", "\"\"") + "\""

    private fun decodeCsv(text: String): BackupSnapshot {
        val rows = readCsv(text)
        require(rows.size >= 2) { "CSV 备份表头无效。" }
        val incomingHeader = rows.first().map { it.text }
        val incomingFields = when (incomingHeader) {
            header -> fields
            listOf("schema_version", "table") + prePhase5Fields -> prePhase5Fields
            listOf("schema_version", "table") + preAtlasFields -> preAtlasFields
            else -> throw IllegalArgumentException("CSV 备份表头无效。")
        }
        val version = rows[1]
        require(version.size == incomingHeader.size && version.drop(1).all { it.isAbsent })
        val versionNumber = version.first().text.toInt()
        require(versionNumber == BACKUP_VERSION) { "备份版本不受支持。" }
        val tables = tableFields.mapValues { mutableListOf<JsonObject>() }
        for (cells in rows.drop(2)) {
            require(cells.size == incomingHeader.size && cells[0].isAbsent)
            val table = cells[1].text
            val properties = requireNotNull(tableFields[table]) { "未知备份表 $table" }
            val row = buildJsonObject {
                for ((index, name) in incomingFields.withIndex()) {
                    val kind = properties[name]
                    val value = cells[index + 2]
                    if (kind == null) {
                        require(value.isAbsent) { "CSV 列 $name 不属于 $table。" }
                    } else {
                        put(name, when {
                            value.isAbsent -> JsonNull
                            kind == PrimitiveKind.STRING || kind == SerialKind.ENUM -> JsonPrimitive(value.text)
                            else -> json.parseToJsonElement(value.text)
                        })
                    }
                }
            }
            tables.getValue(table).add(row)
        }
        return json.decodeFromJsonElement(serializer, buildJsonObject {
            put("formatVersion", versionNumber)
            tables.forEach { (name, table) -> put(name, JsonArray(table)) }
        })
    }

    private data class Cell(val text: String, val quoted: Boolean) {
        val isAbsent get() = text.isEmpty() && !quoted
    }

    private fun readCsv(text: String): List<List<Cell>> {
        val rows = mutableListOf<List<Cell>>()
        var row = mutableListOf<Cell>()
        var position = 0
        while (position < text.length) {
            val field = StringBuilder()
            val quoted = text[position] == '"'
            if (quoted) {
                position++
                while (true) {
                    require(position < text.length) { "CSV 引号未闭合。" }
                    val char = text[position++]
                    if (char != '"') {
                        field.append(char)
                    } else if (text.getOrNull(position) == '"') {
                        field.append('"')
                        position++
                    } else {
                        break
                    }
                }
            } else {
                while (position < text.length && text[position] !in ",\r\n") {
                    require(text[position] != '"') { "CSV 引号位置无效。" }
                    field.append(text[position++])
                }
            }
            row.add(Cell(field.toString(), quoted))
            when (text.getOrNull(position++)) {
                ',' -> if (position == text.length) row.add(Cell("", false))
                '\r', '\n' -> {
                    if (text[position - 1] == '\r' && text.getOrNull(position) == '\n') position++
                    rows.add(row)
                    row = mutableListOf()
                }
                null -> Unit
                else -> error("CSV 字段后缺少分隔符。")
            }
        }
        if (row.isNotEmpty()) rows.add(row)
        return rows
    }
}
