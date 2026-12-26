package io.github.saidur1004.kothakey.engine.suggestions

import io.github.saidur1004.kothakey.engine.phonetic.BanglaUnicodeNormalizer

/**
 * 100% Pure Kotlin (KMP commonMain-clean) compact binary lexicon format (`KKLX` v1).
 *
 * Designed to scale KothaKey to 15,000–50,000+ permissive-licensed words within <= 1.5–2.5 MB
 * with zero java.io.File or Android dependencies (operates strictly on ByteArray).
 *
 * Binary layout (big-endian):
 * - Header (8 bytes): magic 'K','K','L','X' | version (u8=1) | reserved (u8=0) | entryCount (u16/u32 -> u32 uses 4 bytes -> 10 bytes header)
 *   Actual Header (10 bytes): [K, K, L, X, version=1, flags=0, count_b3, count_b2, count_b1, count_b0]
 * - Per entry:
 *   - langFlag (u8): 0 = Bangla, 1 = English
 *   - frequency (u16): 0..65535
 *   - utf8ByteLen (u16): 0..65535
 *   - utf8Bytes[utf8ByteLen]
 */
data class BinaryLexiconWord(
    val word: String,
    val frequency: Int,
    val isEnglish: Boolean,
)

interface LexiconAssetLoader {
    fun loadLexiconBytes(): ByteArray?
}

object KothaKeyBinaryLexicon {
    private val MAGIC = byteArrayOf('K'.code.toByte(), 'K'.code.toByte(), 'L'.code.toByte(), 'X'.code.toByte())
    const val FORMAT_VERSION: Int = 1
    const val MAX_RECOMMENDED_BYTES: Int = 2_500_000 // 2.5 MB budget

    fun encode(entries: List<BinaryLexiconWord>): ByteArray {
        val encodedItems = ArrayList<Pair<BinaryLexiconWord, ByteArray>>(entries.size)
        var totalSize = 10
        for (entry in entries) {
            val normalized = if (entry.isEnglish) entry.word.trim() else BanglaUnicodeNormalizer.normalize(entry.word.trim())
            if (normalized.isEmpty()) continue
            val utf8 = normalized.encodeToByteArray()
            if (utf8.size > 0xFFFF) continue
            encodedItems += entry.copy(word = normalized) to utf8
            totalSize += 5 + utf8.size
        }

        val out = ByteArray(totalSize)
        out[0] = MAGIC[0]
        out[1] = MAGIC[1]
        out[2] = MAGIC[2]
        out[3] = MAGIC[3]
        out[4] = FORMAT_VERSION.toByte()
        out[5] = 0
        val count = encodedItems.size
        out[6] = ((count ushr 24) and 0xFF).toByte()
        out[7] = ((count ushr 16) and 0xFF).toByte()
        out[8] = ((count ushr 8) and 0xFF).toByte()
        out[9] = (count and 0xFF).toByte()

        var pos = 10
        for ((entry, utf8) in encodedItems) {
            out[pos++] = if (entry.isEnglish) 1 else 0
            val freq = entry.frequency.coerceIn(0, 0xFFFF)
            out[pos++] = ((freq ushr 8) and 0xFF).toByte()
            out[pos++] = (freq and 0xFF).toByte()
            val len = utf8.size
            out[pos++] = ((len ushr 8) and 0xFF).toByte()
            out[pos++] = (len and 0xFF).toByte()
            utf8.copyInto(out, destinationOffset = pos)
            pos += len
        }
        return out
    }

    fun decode(bytes: ByteArray): List<BinaryLexiconWord> {
        if (bytes.size < 10) return emptyList()
        if (bytes[0] != MAGIC[0] || bytes[1] != MAGIC[1] || bytes[2] != MAGIC[2] || bytes[3] != MAGIC[3]) {
            return emptyList()
        }
        val version = bytes[4].toInt() and 0xFF
        if (version != FORMAT_VERSION) return emptyList()

        val count = ((bytes[6].toInt() and 0xFF) shl 24) or
            ((bytes[7].toInt() and 0xFF) shl 16) or
            ((bytes[8].toInt() and 0xFF) shl 8) or
            (bytes[9].toInt() and 0xFF)
        if (count <= 0 || count > 200_000) return emptyList()

        val result = ArrayList<BinaryLexiconWord>(count.coerceAtMost(4096))
        var pos = 10
        var read = 0
        while (read < count && pos + 5 <= bytes.size) {
            val isEnglish = (bytes[pos++].toInt() and 0xFF) == 1
            val freq = ((bytes[pos++].toInt() and 0xFF) shl 8) or (bytes[pos++].toInt() and 0xFF)
            val len = ((bytes[pos++].toInt() and 0xFF) shl 8) or (bytes[pos++].toInt() and 0xFF)
            if (len <= 0 || pos + len > bytes.size) break
            val word = bytes.decodeToString(startIndex = pos, endIndex = pos + len)
            pos += len
            result += BinaryLexiconWord(
                word = if (isEnglish) word else BanglaUnicodeNormalizer.normalize(word),
                frequency = freq,
                isEnglish = isEnglish,
            )
            read++
        }
        return result
    }
}
