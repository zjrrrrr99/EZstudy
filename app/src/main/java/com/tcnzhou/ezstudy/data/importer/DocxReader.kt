package com.tcnzhou.ezstudy.data.importer

import java.io.InputStream
import java.util.zip.ZipInputStream

/**
 * 读 .docx 的纯文本。
 *
 * 不引 Apache POI（能让 APK 涨 15MB）。docx 本质是 zip，正文在 `word/document.xml`：
 * - 每个 `<w:p>` 是一段
 * - 段内文字在 `<w:t>` 里
 *
 * 做法：把 `</w:p>` 换成换行，再剥掉所有标签、还原实体。对"一题一段"的题库足够用。
 */
object DocxReader {

    fun readText(input: InputStream): String {
        ZipInputStream(input.buffered()).use { zip ->
            var entry = zip.nextEntry
            while (entry != null) {
                if (entry.name == "word/document.xml") {
                    val xml = zip.readBytes().toString(Charsets.UTF_8)
                    return toPlainText(xml)
                }
                entry = zip.nextEntry
            }
        }
        return ""
    }

    private fun toPlainText(documentXml: String): String {
        val withBreaks = documentXml
            .replace("</w:p>", "\n")
            .replace("<w:br/>", "\n")
            .replace("<w:tab/>", "\t")
        val withoutTags = withBreaks.replace(Regex("<[^>]+>"), "")
        return withoutTags
            .replace("&amp;", "&")
            .replace("&lt;", "<")
            .replace("&gt;", ">")
            .replace("&quot;", "\"")
            .replace("&apos;", "'")
            .replace("\u00A0", " ")
            .lines()
            .joinToString("\n") { it.trim() }
    }
}
