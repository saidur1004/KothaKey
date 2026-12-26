package io.github.saidur1004.kothakey.tools.lexicon

import io.github.saidur1004.kothakey.engine.phonetic.BanglaUnicodeNormalizer
import io.github.saidur1004.kothakey.engine.suggestions.BinaryLexiconWord
import io.github.saidur1004.kothakey.engine.suggestions.KothaKeyBinaryLexicon
import java.io.File

/**
 * Dev-only CLI tool for compiling verified permissive-licensed Bangla/English wordlists
 * into compact KKLX binary assets (<= 2.5 MB budget) without bloating the Android APK.
 *
 * Strictly enforces license hygiene: ONLY CC0, PUBLIC_DOMAIN, MIT, APACHE-2.0, CC-BY, or
 * ORIGINAL_PROPRIETARY sources are accepted. GPL, LGPL, MPL, and CC-BY-SA are rejected.
 */
object LexiconBuilderCli {

    val ALLOWED_LICENSES: Set<String> = setOf(
        "CC0",
        "PUBLIC_DOMAIN",
        "MIT",
        "APACHE-2.0",
        "CC-BY",
        "ORIGINAL_PROPRIETARY",
    )

    fun validateLicense(licenseId: String) {
        val norm = licenseId.trim().uppercase()
        require(norm in ALLOWED_LICENSES) {
            "Rejected license '$licenseId'. Only permissive licenses ($ALLOWED_LICENSES) are permitted; GPL/MPL/CC-BY-SA are strictly forbidden."
        }
    }

    /**
     * Parses TSV lines ("word\tfrequency\tlang") where lang is "bn" or "en", normalizes
     * Bangla via BanglaUnicodeNormalizer, deduplicates by max frequency, ranks descending,
     * and encodes into KKLX binary format respecting [maxBytes].
     */
    fun buildBinaryFromTsv(
        tsvLines: Sequence<String>,
        licenseId: String,
        maxBytes: Int = KothaKeyBinaryLexicon.MAX_RECOMMENDED_BYTES,
    ): ByteArray {
        validateLicense(licenseId)

        val dedup = HashMap<Pair<String, Boolean>, Int>()
        for (rawLine in tsvLines) {
            val line = rawLine.trim()
            if (line.isEmpty() || line.startsWith("#")) continue
            val parts = line.split('\t')
            if (parts.isEmpty()) continue
            val rawWord = parts[0].trim()
            if (rawWord.length < 2) continue
            val freq = parts.getOrNull(1)?.trim()?.toIntOrNull()?.coerceIn(1, 65_535) ?: 100
            val isEnglish = parts.getOrNull(2)?.trim()?.equals("en", ignoreCase = true) == true
            val normalizedWord = if (isEnglish) {
                rawWord.lowercase()
            } else {
                BanglaUnicodeNormalizer.normalize(rawWord)
            }
            val key = normalizedWord to isEnglish
            val prev = dedup[key] ?: 0
            if (freq > prev) {
                dedup[key] = freq
            }
        }

        val sorted = dedup.entries
            .map { (k, freq) -> BinaryLexiconWord(word = k.first, frequency = freq, isEnglish = k.second) }
            .sortedByDescending { it.frequency }

        // Trim cleanly if needed to stay within binary size budget
        val accepted = mutableListOf<BinaryLexiconWord>()
        var estimatedBytes = 10
        for (item in sorted) {
            val entryBytes = 5 + item.word.encodeToByteArray().size
            if (estimatedBytes + entryBytes > maxBytes) break
            accepted += item
            estimatedBytes += entryBytes
        }

        return KothaKeyBinaryLexicon.encode(accepted)
    }

    @JvmStatic
    fun main(args: Array<String>) {
        if (args.size < 3) {
            println("Usage: LexiconBuilderCli <input.tsv> <output.kklx> <licenseId>")
            println("Allowed licenses: $ALLOWED_LICENSES")
            return
        }
        val inputFile = File(args[0])
        val outputFile = File(args[1])
        val licenseId = args[2]

        val binary = inputFile.useLines(Charsets.UTF_8) { lines ->
            buildBinaryFromTsv(lines, licenseId)
        }
        outputFile.parentFile?.mkdirs()
        outputFile.writeBytes(binary)
        println("Built ${outputFile.name}: ${binary.size} bytes (${KothaKeyBinaryLexicon.decode(binary).size} words)")
    }
}
