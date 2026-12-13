package com.bmsoft.mandooblite.utils

import android.content.Context
import android.util.Xml
import com.bmsoft.mandooblite.data.Customer
import com.bmsoft.mandooblite.data.Product
import com.bmsoft.mandooblite.data.Supplier
import org.xmlpull.v1.XmlPullParser
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.OutputStream
import java.util.Locale
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream

enum class ExcelEntityType(val key: String, val labelAr: String, val labelEn: String, val defaultFilePrefix: String) {
    CUSTOMERS("customers", "العملاء", "Customers", "mandoob_customers"),
    SUPPLIERS("suppliers", "الموردين", "Suppliers", "mandoob_suppliers"),
    PRODUCTS("products", "الأصناف والمخزون", "Products & Stock", "mandoob_products")
}

object ExcelXlsxManager {

    private fun escapeXml(raw: String): String = buildString(raw.length + 8) {
        for (ch in raw) {
            when (ch) {
                '&' -> append("&amp;")
                '<' -> append("&lt;")
                '>' -> append("&gt;")
                '"' -> append("&quot;")
                '\'' -> append("&apos;")
                else -> if (ch.code >= 0x20 || ch == '\t' || ch == '\n' || ch == '\r') append(ch)
            }
        }
    }

    private fun colRef(colIndex: Int): String {
        var idx = colIndex
        val sb = StringBuilder()
        while (idx >= 0) {
            sb.append(('A'.code + (idx % 26)).toChar())
            idx = (idx / 26) - 1
        }
        return sb.reverse().toString()
    }

    private fun colIndexFromCellRef(ref: String): Int {
        var col = 0
        for (ch in ref) {
            if (ch in 'A'..'Z' || ch in 'a'..'z') {
                col = col * 26 + (ch.uppercaseChar().code - 'A'.code + 1)
            } else {
                break
            }
        }
        return (col - 1).coerceAtLeast(0)
    }

    fun writeXlsxToStream(
        outputStream: OutputStream,
        sheetName: String,
        headers: List<String>,
        rows: List<List<Any?>>
    ) {
        val safeSheetName = escapeXml(sheetName.take(30).ifBlank { "Data" })
        val sheetXml = buildString(8192) {
            append("""<?xml version="1.0" encoding="UTF-8" standalone="yes"?>""")
            append("""<worksheet xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main">""")
            append("""<sheetViews><sheetView tabSelected="1" rightToLeft="1" workbookViewId="0"/></sheetViews>""")
            append("""<sheetData>""")

            // Header row (row 1, bold style s="1")
            append("""<row r="1">""")
            headers.forEachIndexed { colIdx, h ->
                val ref = "${colRef(colIdx)}1"
                append("""<c r="$ref" t="inlineStr" s="1"><is><t>${escapeXml(h)}</t></is></c>""")
            }
            append("""</row>""")

            // Data rows
            rows.forEachIndexed { rIdx, row ->
                val excelRow = rIdx + 2
                append("""<row r="$excelRow">""")
                row.forEachIndexed { colIdx, cell ->
                    val ref = "${colRef(colIdx)}$excelRow"
                    when (cell) {
                        is Number -> {
                            val numVal = cell.toDouble()
                            val cleanNum = if (numVal.isNaN() || numVal.isInfinite()) "0" else {
                                if (cell is Int || cell is Long) cell.toString()
                                else String.format(Locale.US, "%.4f", numVal).trimEnd('0').trimEnd('.')
                            }
                            append("""<c r="$ref" t="n"><v>${cleanNum.ifBlank { "0" }}</v></c>""")
                        }
                        else -> {
                            val txt = cell?.toString().orEmpty()
                            append("""<c r="$ref" t="inlineStr"><is><t>${escapeXml(txt)}</t></is></c>""")
                        }
                    }
                }
                append("""</row>""")
            }

            append("""</sheetData></worksheet>""")
        }

        val contentTypesXml = """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<Types xmlns="http://schemas.openxmlformats.org/package/2006/content-types">
  <Default Extension="rels" ContentType="application/vnd.openxmlformats-package.relationships+xml"/>
  <Default Extension="xml" ContentType="application/xml"/>
  <Override PartName="/xl/workbook.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.sheet.main+xml"/>
  <Override PartName="/xl/worksheets/sheet1.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.worksheet+xml"/>
  <Override PartName="/xl/styles.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.styles+xml"/>
</Types>"""

        val rootRelsXml = """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships">
  <Relationship Id="rId1" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/officeDocument" Target="xl/workbook.xml"/>
</Relationships>"""

        val workbookXml = """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<workbook xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main" xmlns:r="http://schemas.openxmlformats.org/officeDocument/2006/relationships">
  <sheets><sheet name="$safeSheetName" sheetId="1" r:id="rId1"/></sheets>
</workbook>"""

        val workbookRelsXml = """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships">
  <Relationship Id="rId1" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/worksheet" Target="worksheets/sheet1.xml"/>
  <Relationship Id="rId2" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/styles" Target="styles.xml"/>
</Relationships>"""

        val stylesXml = """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<styleSheet xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main">
  <fonts count="2">
    <font><sz val="11"/><name val="Arial"/></font>
    <font><b/><sz val="11"/><color rgb="FFFFFFFF"/><name val="Arial"/></font>
  </fonts>
  <fills count="3">
    <fill><patternFill patternType="none"/></fill>
    <fill><patternFill patternType="gray125"/></fill>
    <fill><patternFill patternType="solid"><fgColor rgb="FF0A3B8A"/></patternFill></fill>
  </fills>
  <borders count="1"><border><left/><right/><top/><bottom/><diagonal/></border></borders>
  <cellStyleXfs count="1"><xf numFmtId="0" fontId="0" fillId="0" borderId="0"/></cellStyleXfs>
  <cellXfs count="2">
    <xf numFmtId="0" fontId="0" fillId="0" borderId="0" xfId="0"/>
    <xf numFmtId="0" fontId="1" fillId="2" borderId="0" xfId="0" applyFont="1" applyFill="1"/>
  </cellXfs>
</styleSheet>"""

        ZipOutputStream(outputStream).use { zip ->
            fun addEntry(name: String, content: String) {
                zip.putNextEntry(ZipEntry(name))
                zip.write(content.toByteArray(Charsets.UTF_8))
                zip.closeEntry()
            }
            addEntry("[Content_Types].xml", contentTypesXml)
            addEntry("_rels/.rels", rootRelsXml)
            addEntry("xl/workbook.xml", workbookXml)
            addEntry("xl/_rels/workbook.xml.rels", workbookRelsXml)
            addEntry("xl/styles.xml", stylesXml)
            addEntry("xl/worksheets/sheet1.xml", sheetXml)
        }
    }

    fun exportCustomersXlsxBytes(customers: List<Customer>): ByteArray {
        val out = ByteArrayOutputStream()
        writeXlsxToStream(
            outputStream = out,
            sheetName = "العملاء",
            headers = listOf("الاسم", "الهاتف", "العنوان", "الرصيد", "العملة", "سقف الائتمان", "التصنيف", "ملاحظات"),
            rows = customers.map { c ->
                listOf(c.name, c.phone, c.address, c.balance, c.currency, c.creditLimit, c.tier, c.notes)
            }
        )
        return out.toByteArray()
    }

    fun exportSuppliersXlsxBytes(suppliers: List<Supplier>): ByteArray {
        val out = ByteArrayOutputStream()
        writeXlsxToStream(
            outputStream = out,
            sheetName = "الموردين",
            headers = listOf("الاسم", "الهاتف", "العنوان", "الرصيد", "العملة", "ملاحظات"),
            rows = suppliers.map { s ->
                listOf(s.name, s.phone, s.address, s.balance, s.currency, s.notes)
            }
        )
        return out.toByteArray()
    }

    fun exportProductsXlsxBytes(products: List<Product>): ByteArray {
        val out = ByteArrayOutputStream()
        writeXlsxToStream(
            outputStream = out,
            sheetName = "الأصناف",
            headers = listOf(
                "الاسم", "الباركود", "الوحدة", "سعر التكلفة", "سعر التجزئة",
                "سعر الجملة", "سعر الخاص", "كمية السيارة", "كمية المخزن", "حد النقص", "الوزن بالطن"
            ),
            rows = products.map { p ->
                listOf(
                    p.name, p.barcode, p.unit, p.costPrice, p.priceRetail,
                    p.priceWholesale, p.priceSpecial, p.quantityCar, p.quantityStore,
                    p.minQuantityCar, p.weightPerUnit
                )
            }
        )
        return out.toByteArray()
    }

    fun exportToCacheFile(context: Context, fileName: String, bytes: ByteArray): File {
        val dir = File(context.cacheDir, "excel_exports").apply { mkdirs() }
        val file = File(dir, fileName)
        file.writeBytes(bytes)
        return file
    }

    // ==================== قراءة ملفات Excel (.xlsx) أو CSV ====================

    fun readRowsFromBytes(rawBytes: ByteArray): List<List<String>> {
        if (rawBytes.isEmpty()) return emptyList()
        val isZip = rawBytes.size >= 2 && rawBytes[0] == 0x50.toByte() && rawBytes[1] == 0x4B.toByte()
        return if (isZip) parseXlsxBytes(rawBytes) else parseCsvBytes(rawBytes)
    }

    private fun parseXlsxBytes(rawBytes: ByteArray): List<List<String>> {
        var sharedStringsBytes: ByteArray? = null
        var firstSheetBytes: ByteArray? = null
        var sheet1Bytes: ByteArray? = null

        ZipInputStream(ByteArrayInputStream(rawBytes)).use { zis ->
            var entry = zis.nextEntry
            while (entry != null) {
                val entryName = entry.name.lowercase(Locale.US)
                if (!entry.isDirectory) {
                    val data = zis.readBytes()
                    when {
                        entryName == "xl/sharedstrings.xml" -> sharedStringsBytes = data
                        entryName == "xl/worksheets/sheet1.xml" -> sheet1Bytes = data
                        entryName.startsWith("xl/worksheets/sheet") && entryName.endsWith(".xml") && firstSheetBytes == null -> {
                            firstSheetBytes = data
                        }
                    }
                }
                zis.closeEntry()
                entry = zis.nextEntry
            }
        }

        val targetSheet = sheet1Bytes ?: firstSheetBytes ?: error("لم يتم العثور على ورقة بيانات صالحة داخل ملف Excel")
        val sharedStrings = sharedStringsBytes?.let { parseSharedStrings(it) }.orEmpty()
        return parseSheetXml(targetSheet, sharedStrings)
    }

    private fun parseSharedStrings(xmlBytes: ByteArray): List<String> {
        val list = mutableListOf<String>()
        val parser = Xml.newPullParser()
        parser.setInput(ByteArrayInputStream(xmlBytes), "UTF-8")
        var inSi = false
        var inT = false
        val current = StringBuilder()

        var event = parser.eventType
        while (event != XmlPullParser.END_DOCUMENT) {
            when (event) {
                XmlPullParser.START_TAG -> {
                    when (parser.name) {
                        "si" -> {
                            inSi = true
                            current.setLength(0)
                        }
                        "t" -> if (inSi) inT = true
                    }
                }
                XmlPullParser.TEXT -> {
                    if (inSi && inT) current.append(parser.text.orEmpty())
                }
                XmlPullParser.END_TAG -> {
                    when (parser.name) {
                        "t" -> inT = false
                        "si" -> {
                            inSi = false
                            list.add(current.toString())
                        }
                    }
                }
            }
            event = parser.next()
        }
        return list
    }

    private fun parseSheetXml(xmlBytes: ByteArray, sharedStrings: List<String>): List<List<String>> {
        val rows = mutableListOf<List<String>>()
        val parser = Xml.newPullParser()
        parser.setInput(ByteArrayInputStream(xmlBytes), "UTF-8")

        var inRow = false
        var currentRow = mutableListOf<String>()
        var currentColIdx = 0
        var currentCellType = ""
        var inValue = false
        var inInlineText = false
        val cellText = StringBuilder()

        var event = parser.eventType
        while (event != XmlPullParser.END_DOCUMENT) {
            when (event) {
                XmlPullParser.START_TAG -> {
                    when (parser.name) {
                        "row" -> {
                            inRow = true
                            currentRow = mutableListOf()
                        }
                        "c" -> if (inRow) {
                            val ref = parser.getAttributeValue(null, "r").orEmpty()
                            currentColIdx = if (ref.isNotBlank()) colIndexFromCellRef(ref) else currentRow.size
                            currentCellType = parser.getAttributeValue(null, "t").orEmpty()
                            cellText.setLength(0)
                        }
                        "v" -> if (inRow) inValue = true
                        "t" -> if (inRow && currentCellType == "inlineStr") inInlineText = true
                    }
                }
                XmlPullParser.TEXT -> {
                    if (inRow && (inValue || inInlineText)) {
                        cellText.append(parser.text.orEmpty())
                    }
                }
                XmlPullParser.END_TAG -> {
                    when (parser.name) {
                        "v" -> inValue = false
                        "t" -> inInlineText = false
                        "c" -> if (inRow) {
                            val raw = cellText.toString().trim()
                            val value = if (currentCellType == "s") {
                                val idx = raw.toIntOrNull()
                                if (idx != null && idx in sharedStrings.indices) sharedStrings[idx] else raw
                            } else {
                                raw
                            }
                            while (currentRow.size <= currentColIdx) {
                                currentRow.add("")
                            }
                            currentRow[currentColIdx] = value
                        }
                        "row" -> {
                            inRow = false
                            if (currentRow.any { it.isNotBlank() }) {
                                rows.add(currentRow)
                            }
                        }
                    }
                }
            }
            event = parser.next()
        }
        return rows
    }

    private fun parseCsvBytes(rawBytes: ByteArray): List<List<String>> {
        val text = rawBytes.toString(Charsets.UTF_8).removePrefix("\uFEFF")
        val lines = text.lines().filter { it.isNotBlank() }
        if (lines.isEmpty()) return emptyList()
        val firstLine = lines.first()
        val sep = if (firstLine.count { it == ';' } > firstLine.count { it == ',' }) ';' else ','
        return lines.map { parseCsvLine(it, sep) }
    }

    private fun parseCsvLine(line: String, sep: Char): List<String> {
        val out = mutableListOf<String>()
        val cur = StringBuilder()
        var inQuotes = false
        var i = 0
        while (i < line.length) {
            val ch = line[i]
            when {
                ch == '"' -> {
                    if (inQuotes && i + 1 < line.length && line[i + 1] == '"') {
                        cur.append('"')
                        i++
                    } else {
                        inQuotes = !inQuotes
                    }
                }
                ch == sep && !inQuotes -> {
                    out.add(cur.toString().trim())
                    cur.setLength(0)
                }
                else -> cur.append(ch)
            }
            i++
        }
        out.add(cur.toString().trim())
        return out
    }

    // ==================== تحويل الصفوف إلى كيانات التطبيق ====================

    private fun normalizeHeader(h: String): String =
        h.trim().lowercase(Locale.US)
            .replace("أ", "ا").replace("إ", "ا").replace("آ", "ا")
            .replace("ة", "ه").replace("ى", "ي")

    private fun findCol(headers: List<String>, aliases: List<String>, fallbackIdx: Int): Int {
        val normHeaders = headers.map { normalizeHeader(it) }
        for (alias in aliases) {
            val normAlias = normalizeHeader(alias)
            val idx = normHeaders.indexOfFirst { it == normAlias || it.contains(normAlias) }
            if (idx >= 0) return idx
        }
        return fallbackIdx
    }

    private fun List<String>.cell(idx: Int): String =
        if (idx in indices) this[idx].trim() else ""

    private fun List<String>.num(idx: Int, default: Double = 0.0): Double =
        cell(idx).replace(",", "").toDoubleOrNull() ?: default

    fun parseCustomersFromRows(rows: List<List<String>>, defaultCurrency: String): List<Customer> {
        if (rows.isEmpty()) return emptyList()
        val first = rows.first()
        val hasHeader = first.any { h ->
            val n = normalizeHeader(h)
            n.contains("اسم") || n.contains("name") || n.contains("هاتف") || n.contains("phone")
        }
        val dataRows = if (hasHeader) rows.drop(1) else rows
        val nameCol = if (hasHeader) findCol(first, listOf("الاسم", "name", "العميل"), 0) else 0
        val phoneCol = if (hasHeader) findCol(first, listOf("الهاتف", "الجوال", "phone", "mobile"), 1) else 1
        val addrCol = if (hasHeader) findCol(first, listOf("العنوان", "address"), 2) else 2
        val balCol = if (hasHeader) findCol(first, listOf("الرصيد", "balance", "الدين"), 3) else 3
        val currCol = if (hasHeader) findCol(first, listOf("العمله", "currency"), 4) else 4
        val limitCol = if (hasHeader) findCol(first, listOf("سقف الائتمان", "الحد", "credit", "limit"), 5) else 5
        val tierCol = if (hasHeader) findCol(first, listOf("التصنيف", "tier"), 6) else 6
        val notesCol = if (hasHeader) findCol(first, listOf("ملاحظات", "notes"), 7) else 7

        return dataRows.mapNotNull { row ->
            val name = row.cell(nameCol)
            if (name.isBlank()) null else {
                Customer(
                    name = name,
                    phone = row.cell(phoneCol),
                    address = row.cell(addrCol),
                    balance = row.num(balCol, 0.0),
                    currency = row.cell(currCol).ifBlank { defaultCurrency },
                    creditLimit = row.num(limitCol, 0.0),
                    tier = row.cell(tierCol).ifBlank { "تلقائي" },
                    notes = row.cell(notesCol)
                )
            }
        }
    }

    fun parseSuppliersFromRows(rows: List<List<String>>, defaultCurrency: String): List<Supplier> {
        if (rows.isEmpty()) return emptyList()
        val first = rows.first()
        val hasHeader = first.any { h ->
            val n = normalizeHeader(h)
            n.contains("اسم") || n.contains("name") || n.contains("مورد") || n.contains("supplier")
        }
        val dataRows = if (hasHeader) rows.drop(1) else rows
        val nameCol = if (hasHeader) findCol(first, listOf("الاسم", "name", "المورد"), 0) else 0
        val phoneCol = if (hasHeader) findCol(first, listOf("الهاتف", "الجوال", "phone"), 1) else 1
        val addrCol = if (hasHeader) findCol(first, listOf("العنوان", "address"), 2) else 2
        val balCol = if (hasHeader) findCol(first, listOf("الرصيد", "balance"), 3) else 3
        val currCol = if (hasHeader) findCol(first, listOf("العمله", "currency"), 4) else 4
        val notesCol = if (hasHeader) findCol(first, listOf("ملاحظات", "notes"), 5) else 5

        return dataRows.mapNotNull { row ->
            val name = row.cell(nameCol)
            if (name.isBlank()) null else {
                Supplier(
                    name = name,
                    phone = row.cell(phoneCol),
                    address = row.cell(addrCol),
                    balance = row.num(balCol, 0.0),
                    currency = row.cell(currCol).ifBlank { defaultCurrency },
                    notes = row.cell(notesCol)
                )
            }
        }
    }

    fun parseProductsFromRows(rows: List<List<String>>, defaultCurrency: String): List<Product> {
        if (rows.isEmpty()) return emptyList()
        val first = rows.first()
        val hasHeader = first.any { h ->
            val n = normalizeHeader(h)
            n.contains("اسم") || n.contains("name") || n.contains("صنف") || n.contains("product") || n.contains("باركود")
        }
        val dataRows = if (hasHeader) rows.drop(1) else rows
        val nameCol = if (hasHeader) findCol(first, listOf("الاسم", "الصنف", "name", "product"), 0) else 0
        val barcodeCol = if (hasHeader) findCol(first, listOf("الباركود", "barcode", "كود"), 1) else 1
        val unitCol = if (hasHeader) findCol(first, listOf("الوحده", "unit"), 2) else 2
        val costCol = if (hasHeader) findCol(first, listOf("التكلفه", "cost", "شراء"), 3) else 3
        val retailCol = if (hasHeader) findCol(first, listOf("التجزئه", "retail", "البيع"), 4) else 4
        val wholesaleCol = if (hasHeader) findCol(first, listOf("الجمله", "wholesale"), 5) else 5
        val specialCol = if (hasHeader) findCol(first, listOf("الخاص", "special"), 6) else 6
        val carQtyCol = if (hasHeader) findCol(first, listOf("السياره", "car", "الكميه"), 7) else 7
        val storeQtyCol = if (hasHeader) findCol(first, listOf("المخزن", "store", "المستودع"), 8) else 8
        val minQtyCol = if (hasHeader) findCol(first, listOf("حد النقص", "min"), 9) else 9
        val weightCol = if (hasHeader) findCol(first, listOf("الوزن", "weight", "طن"), 10) else 10

        return dataRows.mapNotNull { row ->
            val name = row.cell(nameCol)
            if (name.isBlank()) null else {
                val retail = row.num(retailCol, 0.0)
                val wholesale = row.num(wholesaleCol, retail)
                val special = row.num(specialCol, retail)
                Product(
                    name = name,
                    barcode = row.cell(barcodeCol),
                    unit = row.cell(unitCol).ifBlank { "حبة" },
                    costPrice = row.num(costCol, 0.0),
                    priceRetail = retail,
                    priceWholesale = if (wholesale > 0.0) wholesale else retail,
                    priceSpecial = if (special > 0.0) special else retail,
                    quantityCar = row.num(carQtyCol, 0.0).toInt().coerceAtLeast(0),
                    quantityStore = row.num(storeQtyCol, 0.0).toInt().coerceAtLeast(0),
                    minQuantityCar = row.num(minQtyCol, 5.0).toInt().coerceAtLeast(0),
                    weightPerUnit = row.num(weightCol, 0.0),
                    currency = defaultCurrency
                )
            }
        }
    }
}
