package com.example.util

import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import android.util.Xml
import com.example.data.model.QuantityUnit
import org.json.JSONArray
import org.json.JSONObject
import org.xmlpull.v1.XmlPullParser
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.InputStream
import java.nio.charset.Charset
import java.util.UUID
import java.util.zip.ZipInputStream

data class ParsedShoppingImportItem(
    val id: String = UUID.randomUUID().toString(),
    val name: String,
    val quantity: Double,
    val unit: QuantityUnit
)

data class ExternalParseResult(
    val items: List<ParsedShoppingImportItem>,
    val fileName: String? = null,
    val errorCode: ParseErrorCode? = null
)

enum class ParseErrorCode {
    EMPTY_CONTENT,
    UNSUPPORTED_BINARY_XLS,
    READ_FAILED
}

object ExternalShoppingListParser {

    fun parseFromUri(context: Context, uri: Uri): ExternalParseResult {
        val displayName = resolveDisplayName(context, uri)
        val extension = displayName?.substringAfterLast('.', "")?.lowercase()?.trim() ?: ""

        return try {
            val bytes = context.contentResolver.openInputStream(uri)?.use { it.readBytes() }
                ?: return ExternalParseResult(emptyList(), displayName, ParseErrorCode.READ_FAILED)

            if (bytes.isEmpty()) {
                return ExternalParseResult(emptyList(), displayName, ParseErrorCode.EMPTY_CONTENT)
            }

            // Rilevamento firma ZIP (file .xlsx reale)
            val isZip = bytes.size >= 4 &&
                bytes[0] == 0x50.toByte() && bytes[1] == 0x4B.toByte()

            // Rilevamento firma OLE2 binary (.xls legacy)
            val isOle2 = bytes.size >= 4 &&
                bytes[0] == 0xD0.toByte() && bytes[1] == 0xCF.toByte() &&
                bytes[2] == 0x11.toByte() && bytes[3] == 0xE0.toByte()

            when {
                isZip || extension == "xlsx" -> {
                    val items = parseXlsx(ByteArrayInputStream(bytes))
                    ExternalParseResult(
                        items = items,
                        fileName = displayName,
                        errorCode = if (items.isEmpty()) ParseErrorCode.EMPTY_CONTENT else null
                    )
                }
                isOle2 -> {
                    ExternalParseResult(emptyList(), displayName, ParseErrorCode.UNSUPPORTED_BINARY_XLS)
                }
                else -> {
                    val text = decodeTextSmart(bytes)
                    val items = parseRawText(text, extensionHint = extension)
                    ExternalParseResult(
                        items = items,
                        fileName = displayName,
                        errorCode = if (items.isEmpty()) ParseErrorCode.EMPTY_CONTENT else null
                    )
                }
            }
        } catch (_: Exception) {
            ExternalParseResult(emptyList(), displayName, ParseErrorCode.READ_FAILED)
        }
    }

    fun parseRawText(rawText: String, extensionHint: String = ""): List<ParsedShoppingImportItem> {
        val trimmed = rawText.trim().removePrefix("\uFEFF")
        if (trimmed.isBlank()) return emptyList()

        // 1. JSON array / object
        if (extensionHint == "json" || trimmed.startsWith("[") || trimmed.startsWith("{")) {
            val jsonItems = tryParseJson(trimmed)
            if (jsonItems != null) return jsonItems
        }

        // 2. HTML table (es. fogli esportati o Keep web) o XML Spreadsheet 2003 (.xls XML)
        if (trimmed.contains("<Row", ignoreCase = true) && trimmed.contains("<Cell", ignoreCase = true)) {
            val xmlRows = parseSpreadsheetMlRows(trimmed)
            if (xmlRows.isNotEmpty()) return parseTabularRows(xmlRows)
        }

        // 3. CSV / TSV / Tabella separata da tabulazioni o punto e virgola
        val lines = trimmed.lines().map { it.trimEnd() }.filter { it.isNotBlank() }
        if (lines.isEmpty()) return emptyList()

        val delimiter = detectDelimiter(lines, extensionHint)
        if (delimiter != null) {
            val rows = lines.map { splitDelimitedLine(it, delimiter) }
            val parsed = parseTabularRows(rows)
            if (parsed.isNotEmpty()) return parsed
        }

        // 4. Testo libero (Google Keep, Apple Note, Samsung Note, elenchi puntati o righe singole)
        return parsePlainTextLines(lines)
    }

    private fun tryParseJson(text: String): List<ParsedShoppingImportItem>? {
        return try {
            val array = if (text.startsWith("[")) {
                JSONArray(text)
            } else {
                val obj = JSONObject(text)
                obj.optJSONArray("items") ?: obj.optJSONArray("shoppingList") ?: return null
            }
            val result = mutableListOf<ParsedShoppingImportItem>()
            for (i in 0 until array.length()) {
                val itemObj = array.optJSONObject(i) ?: continue
                val name = itemObj.optString("name", "").trim()
                if (name.isBlank()) continue
                val qty = itemObj.optDouble("quantity", 1.0).let { if (it.isNaN() || it <= 0.0) 1.0 else it }
                val unitStr = itemObj.optString("unit", QuantityUnit.GRAMS.name)
                val unit = parseUnitToken(unitStr) ?: try {
                    QuantityUnit.valueOf(unitStr)
                } catch (_: Exception) {
                    inferUnitFromQuantity(qty)
                }
                result.add(ParsedShoppingImportItem(name = name, quantity = qty, unit = unit))
            }
            result
        } catch (_: Exception) {
            null
        }
    }

    private fun parseXlsx(inputStream: InputStream): List<ParsedShoppingImportItem> {
        var sharedStringsXml: ByteArray? = null
        val sheetEntries = mutableListOf<Pair<String, ByteArray>>()

        ZipInputStream(inputStream).use { zis ->
            var entry = zis.nextEntry
            while (entry != null) {
                val name = entry.name
                if (!entry.isDirectory) {
                    when {
                        name.equals("xl/sharedStrings.xml", ignoreCase = true) -> {
                            sharedStringsXml = readEntryBytes(zis)
                        }
                        name.startsWith("xl/worksheets/sheet", ignoreCase = true) &&
                            name.endsWith(".xml", ignoreCase = true) -> {
                            sheetEntries.add(name to readEntryBytes(zis))
                        }
                    }
                }
                zis.closeEntry()
                entry = zis.nextEntry
            }
        }

        if (sheetEntries.isEmpty()) return emptyList()

        val sharedStrings = sharedStringsXml?.let { parseSharedStrings(ByteArrayInputStream(it)) } ?: emptyList()

        // Ordina in modo che sheet1.xml venga processato per primo, o unisce i fogli con contenuti validi
        val sortedSheets = sheetEntries.sortedBy { (name, _) ->
            val digits = name.substringAfterLast("sheet", "").substringBefore('.').toIntOrNull() ?: Int.MAX_VALUE
            digits
        }

        for ((_, sheetBytes) in sortedSheets) {
            val rows = parseWorksheetRows(ByteArrayInputStream(sheetBytes), sharedStrings)
            val parsed = parseTabularRows(rows)
            if (parsed.isNotEmpty()) return parsed
        }
        return emptyList()
    }

    private fun readEntryBytes(zis: ZipInputStream): ByteArray {
        val buffer = ByteArrayOutputStream()
        val chunk = ByteArray(4096)
        var read: Int
        while (zis.read(chunk).also { read = it } != -1) {
            buffer.write(chunk, 0, read)
        }
        return buffer.toByteArray()
    }

    private fun parseSharedStrings(stream: InputStream): List<String> {
        val strings = mutableListOf<String>()
        val parser = Xml.newPullParser()
        parser.setFeature(XmlPullParser.FEATURE_PROCESS_NAMESPACES, false)
        parser.setInput(stream, "UTF-8")

        var inSi = false
        var inT = false
        val currentSi = StringBuilder()

        var eventType = parser.eventType
        while (eventType != XmlPullParser.END_DOCUMENT) {
            when (eventType) {
                XmlPullParser.START_TAG -> {
                    val tag = localTagName(parser.name)
                    if (tag == "si") {
                        inSi = true
                        currentSi.setLength(0)
                    } else if (inSi && tag == "t") {
                        inT = true
                    }
                }
                XmlPullParser.TEXT -> {
                    if (inSi && inT) {
                        currentSi.append(parser.text ?: "")
                    }
                }
                XmlPullParser.END_TAG -> {
                    val tag = localTagName(parser.name)
                    if (tag == "t") {
                        inT = false
                    } else if (tag == "si") {
                        strings.add(currentSi.toString())
                        inSi = false
                    }
                }
            }
            eventType = parser.next()
        }
        return strings
    }

    private fun parseWorksheetRows(stream: InputStream, sharedStrings: List<String>): List<List<String>> {
        val rows = mutableListOf<List<String>>()
        val parser = Xml.newPullParser()
        parser.setFeature(XmlPullParser.FEATURE_PROCESS_NAMESPACES, false)
        parser.setInput(stream, "UTF-8")

        var currentRowMap: MutableMap<Int, String>? = null
        var currentColIndex = 0
        var nextSequentialCol = 0
        var currentCellType = ""
        var inCell = false
        var inValue = false
        var inInlineText = false
        val textBuffer = StringBuilder()

        var eventType = parser.eventType
        while (eventType != XmlPullParser.END_DOCUMENT) {
            when (eventType) {
                XmlPullParser.START_TAG -> {
                    val tag = localTagName(parser.name)
                    when (tag) {
                        "row" -> {
                            currentRowMap = mutableMapOf()
                            nextSequentialCol = 0
                        }
                        "c" -> if (currentRowMap != null) {
                            inCell = true
                            val ref = parser.getAttributeValue(null, "r")
                            currentColIndex = if (!ref.isNullOrBlank()) {
                                columnRefToIndex(ref).also { nextSequentialCol = it + 1 }
                            } else {
                                nextSequentialCol++
                            }
                            currentCellType = parser.getAttributeValue(null, "t") ?: ""
                            textBuffer.setLength(0)
                        }
                        "v" -> if (inCell) {
                            inValue = true
                            textBuffer.setLength(0)
                        }
                        "t" -> if (inCell && currentCellType == "inlineStr") {
                            inInlineText = true
                            textBuffer.setLength(0)
                        }
                    }
                }
                XmlPullParser.TEXT -> {
                    if (inCell && (inValue || inInlineText)) {
                        textBuffer.append(parser.text ?: "")
                    }
                }
                XmlPullParser.END_TAG -> {
                    val tag = localTagName(parser.name)
                    when (tag) {
                        "v" -> {
                            if (inCell && inValue) {
                                val raw = textBuffer.toString().trim()
                                val resolved = if (currentCellType == "s") {
                                    val idx = raw.toIntOrNull()
                                    if (idx != null && idx in sharedStrings.indices) sharedStrings[idx] else raw
                                } else {
                                    cleanExcelNumericString(raw)
                                }
                                currentRowMap?.put(currentColIndex, resolved.trim())
                            }
                            inValue = false
                        }
                        "t" -> {
                            if (inCell && inInlineText) {
                                val existing = currentRowMap?.get(currentColIndex) ?: ""
                                currentRowMap?.put(currentColIndex, (existing + textBuffer.toString()).trim())
                            }
                            inInlineText = false
                        }
                        "c" -> {
                            inCell = false
                            inValue = false
                            inInlineText = false
                        }
                        "row" -> {
                            val map = currentRowMap
                            if (map != null && map.isNotEmpty()) {
                                val maxCol = map.keys.maxOrNull() ?: 0
                                val rowList = (0..maxCol).map { col -> map[col] ?: "" }
                                if (rowList.any { it.isNotBlank() }) {
                                    rows.add(rowList)
                                }
                            }
                            currentRowMap = null
                        }
                    }
                }
            }
            eventType = parser.next()
        }
        return rows
    }

    private fun parseSpreadsheetMlRows(xml: String): List<List<String>> {
        return try {
            val rows = mutableListOf<List<String>>()
            val parser = Xml.newPullParser()
            parser.setFeature(XmlPullParser.FEATURE_PROCESS_NAMESPACES, false)
            parser.setInput(xml.reader())

            var currentRow: MutableList<String>? = null
            var inData = false
            val dataBuf = StringBuilder()

            var eventType = parser.eventType
            while (eventType != XmlPullParser.END_DOCUMENT) {
                when (eventType) {
                    XmlPullParser.START_TAG -> {
                        when (localTagName(parser.name).lowercase()) {
                            "row" -> currentRow = mutableListOf()
                            "data" -> if (currentRow != null) {
                                inData = true
                                dataBuf.setLength(0)
                            }
                        }
                    }
                    XmlPullParser.TEXT -> if (inData) dataBuf.append(parser.text ?: "")
                    XmlPullParser.END_TAG -> {
                        when (localTagName(parser.name).lowercase()) {
                            "data" -> {
                                currentRow?.add(dataBuf.toString().trim())
                                inData = false
                            }
                            "row" -> {
                                currentRow?.let { if (it.any { c -> c.isNotBlank() }) rows.add(it) }
                                currentRow = null
                            }
                        }
                    }
                }
                eventType = parser.next()
            }
            rows
        } catch (_: Exception) {
            emptyList()
        }
    }

    private fun parseTabularRows(rawRows: List<List<String>>): List<ParsedShoppingImportItem> {
        val nonEmptyRows = rawRows.map { row -> row.map { it.trim() } }
            .filter { row -> row.any { it.isNotBlank() } }
        if (nonEmptyRows.isEmpty()) return emptyList()

        // Controlla se la prima riga è un'intestazione tabellare
        val firstRow = nonEmptyRows.first()
        var nameCol = -1
        var qtyCol = -1
        var unitCol = -1
        var headerUnitHint: QuantityUnit? = null

        firstRow.forEachIndexed { idx, cell ->
            val lower = cell.lowercase()
            when {
                isNameHeader(lower) && nameCol == -1 -> nameCol = idx
                isQtyHeader(lower) && qtyCol == -1 -> {
                    qtyCol = idx
                    headerUnitHint = extractUnitHintFromHeader(lower)
                }
                isUnitHeader(lower) && unitCol == -1 -> unitCol = idx
            }
        }

        val hasHeader = nameCol != -1 || qtyCol != -1 || unitCol != -1
        val dataRows = if (hasHeader) nonEmptyRows.drop(1) else nonEmptyRows

        val result = mutableListOf<ParsedShoppingImportItem>()
        for (row in dataRows) {
            val nonBlankCells = row.filter { it.isNotBlank() }
            if (nonBlankCells.isEmpty()) continue

            if (hasHeader && nameCol != -1) {
                val rawName = row.getOrNull(nameCol)?.trim().orEmpty()
                if (rawName.isBlank()) continue

                val rawQtyStr = if (qtyCol != -1) row.getOrNull(qtyCol)?.trim().orEmpty() else ""
                val rawUnitStr = if (unitCol != -1) row.getOrNull(unitCol)?.trim().orEmpty() else ""

                val item = buildItemFromColumns(rawName, rawQtyStr, rawUnitStr, headerUnitHint)
                if (item != null) result.add(item)
                continue
            }

            // Senza intestazione esplicita
            when (nonBlankCells.size) {
                1 -> {
                    parseSingleLineItem(nonBlankCells[0])?.let { result.add(it) }
                }
                2 -> {
                    val c0 = nonBlankCells[0]
                    val c1 = nonBlankCells[1]
                    val c0Qty = parseLeadingOrFullQtyUnit(c0)
                    val c1Qty = parseLeadingOrFullQtyUnit(c1)
                    when {
                        c1Qty != null && c0Qty == null -> {
                            val (q, u) = c1Qty
                            result.add(
                                ParsedShoppingImportItem(
                                    name = cleanFoodName(c0),
                                    quantity = q,
                                    unit = u ?: headerUnitHint ?: inferUnitFromQuantity(q)
                                )
                            )
                        }
                        c0Qty != null && c1Qty == null -> {
                            val (q, u) = c0Qty
                            result.add(
                                ParsedShoppingImportItem(
                                    name = cleanFoodName(c1),
                                    quantity = q,
                                    unit = u ?: headerUnitHint ?: inferUnitFromQuantity(q)
                                )
                            )
                        }
                        else -> {
                            parseSingleLineItem(nonBlankCells.joinToString(" "))?.let { result.add(it) }
                        }
                    }
                }
                else -> {
                    // 3+ colonne senza intestazione esplicita: trova la colonna testuale del nome e le colonne numeriche/unità
                    var guessedNameIdx = row.indexOfFirst { cell ->
                        cell.isNotBlank() && parseNumberFlexible(cell) == null && parseUnitToken(cell) == null
                    }
                    if (guessedNameIdx == -1) guessedNameIdx = 0
                    val rawName = row[guessedNameIdx]
                    val remaining = row.mapIndexedNotNull { idx, v -> if (idx != guessedNameIdx && v.isNotBlank()) v else null }
                    val qtyCandidate = remaining.firstOrNull { parseLeadingOrFullQtyUnit(it) != null } ?: ""
                    val unitCandidate = remaining.firstOrNull { parseUnitToken(it) != null } ?: ""
                    buildItemFromColumns(rawName, qtyCandidate, unitCandidate, headerUnitHint)?.let { result.add(it) }
                }
            }
        }

        return result
    }

    private fun buildItemFromColumns(
        rawName: String,
        rawQtyStr: String,
        rawUnitStr: String,
        headerUnitHint: QuantityUnit?
    ): ParsedShoppingImportItem? {
        val cleanedName = cleanFoodName(rawName)
        if (cleanedName.isBlank()) return null

        // Estrai eventuale kg/g/pz anche se allegato nella cella della quantità (es. "500 g")
        val parsedQtyPair = parseLeadingOrFullQtyUnit(rawQtyStr)
        val parsedUnitCol = parseUnitWithMultiplier(rawUnitStr)

        var qty = parsedQtyPair?.first ?: 1.0
        var unit = parsedQtyPair?.second

        if (parsedUnitCol != null) {
            if (parsedUnitCol.second != 1.0 && parsedQtyPair?.second == null) {
                qty *= parsedUnitCol.second
            }
            unit = parsedUnitCol.first
        }

        if (parsedQtyPair == null) {
            // Prova a cercare la quantità direttamente nel nome se la cella quantità era vuota
            val inline = parseSingleLineItem(cleanedName)
            if (inline != null && (inline.quantity != 1.0 || inline.unit != QuantityUnit.PIECES)) {
                return inline
            }
        }

        val resolvedUnit = unit ?: headerUnitHint ?: inferUnitFromQuantity(qty)
        return ParsedShoppingImportItem(
            name = cleanedName,
            quantity = qty.coerceAtLeast(0.1),
            unit = resolvedUnit
        )
    }

    private fun parsePlainTextLines(lines: List<String>): List<ParsedShoppingImportItem> {
        val result = mutableListOf<ParsedShoppingImportItem>()
        for (line in lines) {
            parseSingleLineItem(line)?.let { result.add(it) }
        }
        return result
    }

    fun parseSingleLineItem(rawLine: String): ParsedShoppingImportItem? {
        var line = rawLine.trim()
        if (line.isBlank()) return null

        // Ignora righe divisorie o pure intestazioni di sezione che terminano con ":"
        if (line.matches(Regex("^[-=_*~]{2,}$"))) return null
        if (line.endsWith(":")) return null

        // Rimuovi checkbox Keep/Note/Markdown, elenchi puntati o numerati (es. "- [ ] ", "□ ", "• ", "1) ", "1. ")
        line = line
            .replace(Regex("""^(?:\s*(?:[-*•□☐☑✓✔]|\[\s*[xX✓✔]?\s*\]|\d+\)|\d+\.(?=\s+\p{L})))+\s*"""), "")
            .trim()

        if (line.isBlank()) return null

        // Caso con separatore esplicito ":" o " - " o " — "
        val sepMatch = Regex("""^(.+?)\s*(?::|\s[-—]\s)\s*(.+)$""").find(line)
        if (sepMatch != null) {
            val left = sepMatch.groupValues[1].trim()
            val right = sepMatch.groupValues[2].trim()
            val rightQty = parseLeadingOrFullQtyUnit(right)
            if (rightQty != null && left.isNotBlank()) {
                return ParsedShoppingImportItem(
                    name = cleanFoodName(left),
                    quantity = rightQty.first,
                    unit = rightQty.second ?: inferUnitFromQuantity(rightQty.first)
                )
            }
        }

        // Pattern quantità tra parentesi in fondo: "Petto di pollo (400 g)" o "Uova (6 pz)"
        val parenEndRegex = Regex("""^(.+?)\s*\(\s*(\d+(?:[.,]\d+)?)\s*([a-zA-Zàèéìòù.]{0,16})\s*\)\s*$""")
        parenEndRegex.find(line)?.let { m ->
            val name = cleanFoodName(m.groupValues[1])
            val rawNum = parseNumberFlexible(m.groupValues[2])
            val unitRaw = m.groupValues[3].trim()
            if (name.isNotBlank() && rawNum != null && rawNum > 0.0) {
                val (unit, mult) = parseUnitWithMultiplier(unitRaw) ?: Pair(null, 1.0)
                val finalQty = rawNum * mult
                return ParsedShoppingImportItem(
                    name = name,
                    quantity = finalQty,
                    unit = unit ?: inferUnitFromQuantity(finalQty)
                )
            }
        }

        // Pattern finale: "Petto di pollo 400g", "Riso basmati 1,5 kg", "Uova x6", "Uova 6 pz", "Latte 2"
        val endQtyRegex = Regex(
            """^(.+?)\s+(?:x\s*)?(\d+(?:[.,]\d+)?)\s*(kg|kilo|chili|kilogramm[io]|g|gr|gramm[io]|grams?|pz|pzs|pezz[io]|pcs?|pieces?|porzion[ei]|servings?|conf\.?|confezion[ei]|scatol[ae]|vasett[io]|bottigli[ae]|pacch[io]|x)?\s*$""",
            RegexOption.IGNORE_CASE
        )
        endQtyRegex.find(line)?.let { m ->
            val name = cleanFoodName(m.groupValues[1])
            val rawNum = parseNumberFlexible(m.groupValues[2])
            val unitToken = m.groupValues[3].trim()
            if (name.isNotBlank() && rawNum != null && rawNum > 0.0 && name.any { it.isLetter() }) {
                val hasExplicitXPrefix = Regex("""\sx\s*\d""", RegexOption.IGNORE_CASE).containsMatchIn(line)
                val (unit, mult) = parseUnitWithMultiplier(unitToken) ?: Pair(
                    if (hasExplicitXPrefix) QuantityUnit.PIECES else null,
                    1.0
                )
                val finalQty = rawNum * mult
                return ParsedShoppingImportItem(
                    name = name,
                    quantity = finalQty,
                    unit = unit ?: inferUnitFromQuantity(finalQty)
                )
            }
        }

        // Pattern iniziale: "400g Petto di pollo", "400 g di petto di pollo", "2x Yogurt", "6 pz Uova", "2 Banane"
        val startQtyRegex = Regex(
            """^(\d+(?:[.,]\d+)?)\s*(kg|kilo|chili|kilogramm[io]|g|gr|gramm[io]|grams?|pz|pzs|pezz[io]|pcs?|pieces?|porzion[ei]|servings?|conf\.?|confezion[ei]|x)?(?:\s+di\s+|\s+)(.+)$""",
            RegexOption.IGNORE_CASE
        )
        startQtyRegex.find(line)?.let { m ->
            val rawNum = parseNumberFlexible(m.groupValues[1])
            val unitToken = m.groupValues[2].trim()
            val name = cleanFoodName(m.groupValues[3])
            if (name.isNotBlank() && rawNum != null && rawNum > 0.0 && name.any { it.isLetter() }) {
                val (unit, mult) = parseUnitWithMultiplier(unitToken) ?: Pair(QuantityUnit.PIECES, 1.0)
                val finalQty = rawNum * mult
                return ParsedShoppingImportItem(
                    name = name,
                    quantity = finalQty,
                    unit = unit
                )
            }
        }

        // Fallback: riga testuale con solo nome alimento -> default 1 pz
        val cleaned = cleanFoodName(line)
        if (cleaned.isBlank() || cleaned.none { it.isLetter() }) return null
        return ParsedShoppingImportItem(
            name = cleaned,
            quantity = 1.0,
            unit = QuantityUnit.PIECES
        )
    }

    private fun parseLeadingOrFullQtyUnit(raw: String): Pair<Double, QuantityUnit?>? {
        val cleaned = raw.trim()
        if (cleaned.isBlank()) return null

        val match = Regex("""^(?:x\s*)?(\d+(?:[.,]\d+)?)\s*([a-zA-Zàèéìòù.]{0,16})$""").find(cleaned)
            ?: return null
        val num = parseNumberFlexible(match.groupValues[1]) ?: return null
        if (num <= 0.0) return null

        val unitToken = match.groupValues[2].trim()
        if (unitToken.isEmpty()) {
            val isX = cleaned.startsWith("x", ignoreCase = true)
            return Pair(num, if (isX) QuantityUnit.PIECES else null)
        }
        val (unit, mult) = parseUnitWithMultiplier(unitToken) ?: return null
        return Pair(num * mult, unit)
    }

    private fun parseUnitWithMultiplier(raw: String): Pair<QuantityUnit, Double>? {
        val token = raw.trim().lowercase().trimEnd('.')
        if (token.isEmpty()) return null
        return when (token) {
            "kg", "kilo", "chili", "kilogrammi", "kilogrammo", "kilogram", "kilograms" ->
                Pair(QuantityUnit.GRAMS, 1000.0)
            "g", "gr", "gram", "grams", "grammo", "grammi" ->
                Pair(QuantityUnit.GRAMS, 1.0)
            "pz", "pzs", "pezzo", "pezzi", "pc", "pcs", "piece", "pieces",
            "porzione", "porzioni", "serving", "servings", "u", "n", "x",
            "conf", "confezione", "confezioni", "scatola", "scatole",
            "vasetto", "vasetti", "bottiglia", "bottiglie", "pacco", "pacchi" ->
                Pair(QuantityUnit.PIECES, 1.0)
            else -> null
        }
    }

    private fun parseUnitToken(raw: String): QuantityUnit? = parseUnitWithMultiplier(raw)?.first

    private fun inferUnitFromQuantity(qty: Double): QuantityUnit {
        return if (qty >= 25.0) QuantityUnit.GRAMS else QuantityUnit.PIECES
    }

    private fun parseNumberFlexible(raw: String): Double? {
        val s = raw.trim().replace(" ", "")
        if (s.isEmpty()) return null
        // Gestisce "1,5" (italiano) oppure "1.5"
        val normalized = if (s.contains(",") && !s.contains(".")) {
            s.replace(",", ".")
        } else if (s.contains(",") && s.contains(".")) {
            // Se usa entrambi (es. 1.250,5 -> 1250.5)
            s.replace(".", "").replace(",", ".")
        } else {
            s
        }
        return normalized.toDoubleOrNull()
    }

    private fun cleanFoodName(raw: String): String {
        return raw.trim()
            .replace(Regex("""^(?:\s*(?:[-*•□☐☑✓✔]+|\[\s*[xX✓✔]?\s*\]))+\s*"""), "")
            .replace(Regex("""\s+"""), " ")
            .trim()
    }

    private fun isNameHeader(lower: String): Boolean {
        return lower in setOf(
            "alimento", "alimenti", "prodotto", "prodotti", "nome", "articolo", "articoli",
            "descrizione", "food", "foods", "item", "items", "product", "products", "name", "ingredient", "ingredienti"
        ) || lower.contains("alimento") || lower.contains("prodotto") || lower.contains("articolo")
    }

    private fun isQtyHeader(lower: String): Boolean {
        return lower in setOf(
            "quantità", "quantita", "qta", "qtà", "qt", "qty", "quantity", "peso", "dose", "amount"
        ) || lower.startsWith("quantit") || lower.startsWith("peso") || lower.startsWith("qty")
    }

    private fun isUnitHeader(lower: String): Boolean {
        return lower in setOf("unità", "unita", "unit", "units", "um", "u.m.", "misura")
    }

    private fun extractUnitHintFromHeader(lower: String): QuantityUnit? {
        return when {
            lower.contains("(g)") || lower.contains("gramm") -> QuantityUnit.GRAMS
            lower.contains("(pz)") || lower.contains("pezz") || lower.contains("pcs") -> QuantityUnit.PIECES
            else -> null
        }
    }

    private fun detectDelimiter(lines: List<String>, extensionHint: String): Char? {
        if (extensionHint == "tsv") return '\t'
        val sample = lines.take(10)
        val candidates = listOf('\t', ';', ',')
        for (delim in candidates) {
            val counts = sample.map { countUnquotedOccurrences(it, delim) }
            if (counts.all { it >= 1 } && counts.distinct().size <= 2) {
                return delim
            }
        }
        if (extensionHint == "csv") {
            return if (sample.any { it.contains(';') }) ';' else ','
        }
        return null
    }

    private fun countUnquotedOccurrences(line: String, target: Char): Int {
        var inQuotes = false
        var count = 0
        for (ch in line) {
            if (ch == '"') inQuotes = !inQuotes
            else if (ch == target && !inQuotes) count++
        }
        return count
    }

    private fun splitDelimitedLine(line: String, delimiter: Char): List<String> {
        val cells = mutableListOf<String>()
        val current = StringBuilder()
        var inQuotes = false
        var i = 0
        while (i < line.length) {
            val ch = line[i]
            when {
                ch == '"' -> {
                    if (inQuotes && i + 1 < line.length && line[i + 1] == '"') {
                        current.append('"')
                        i++
                    } else {
                        inQuotes = !inQuotes
                    }
                }
                ch == delimiter && !inQuotes -> {
                    cells.add(current.toString().trim())
                    current.setLength(0)
                }
                else -> current.append(ch)
            }
            i++
        }
        cells.add(current.toString().trim())
        return cells
    }

    private fun columnRefToIndex(ref: String): Int {
        var result = 0
        for (ch in ref) {
            if (ch.isLetter()) {
                result = result * 26 + (ch.uppercaseChar() - 'A' + 1)
            } else {
                break
            }
        }
        return (result - 1).coerceAtLeast(0)
    }

    private fun localTagName(raw: String?): String {
        if (raw == null) return ""
        val idx = raw.indexOf(':')
        return if (idx >= 0) raw.substring(idx + 1) else raw
    }

    private fun cleanExcelNumericString(raw: String): String {
        val d = raw.toDoubleOrNull() ?: return raw
        return if (d % 1.0 == 0.0 && kotlin.math.abs(d) < 1e9) {
            d.toLong().toString()
        } else {
            raw
        }
    }

    private fun decodeTextSmart(bytes: ByteArray): String {
        // UTF-16 BOM detection (es. alcuni export Excel Unicode Text)
        if (bytes.size >= 2) {
            if (bytes[0] == 0xFF.toByte() && bytes[1] == 0xFE.toByte()) {
                return String(bytes, 2, bytes.size - 2, Charset.forName("UTF-16LE"))
            }
            if (bytes[0] == 0xFE.toByte() && bytes[1] == 0xFF.toByte()) {
                return String(bytes, 2, bytes.size - 2, Charset.forName("UTF-16BE"))
            }
        }
        return String(bytes, Charsets.UTF_8)
    }

    private fun resolveDisplayName(context: Context, uri: Uri): String? {
        return try {
            context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { c ->
                if (c.moveToFirst()) c.getString(0) else null
            } ?: uri.lastPathSegment
        } catch (_: Exception) {
            uri.lastPathSegment
        }
    }
}
