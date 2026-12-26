package io.github.saidur1004.kothakey.engine.phonetic

import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Verifies per-keystroke phonetic parsing latency stays well under the 1.0 ms target.
 */
class PhoneticPerformanceTest {

    @Test
    fun incrementalKeystrokeParsing_averagesWellUnderOneMillisecond() {
        val sampleWords = listOf(
            "kShoma", "brahmoNobaRiya", "swadhInota", "rZangk", "sUrzo",
            "bOIjNGanik", "sOUndorzo", "shrriNgkhola", "bishwobidyaloy",
            "atmobishwas", "songskrriti", "drriShTibhoNggi", "porzobekShoN",
            "uddeshZo", "protZek", "krriSNo", "tottwo", "ingreji", "bangladesh",
            "du:kho", "cha^d", "hoThat`", "proshno", "onjoli", "muktizuddho",
        )

        // Warmup JIT
        repeat(200) {
            val session = AvroPhoneticSession()
            for (word in sampleWords) {
                session.clear()
                for (ch in word) {
                    session.append(ch)
                }
            }
        }

        // Timed run: simulate incremental typing across 500 full passes
        var totalKeystrokes = 0L
        val startNs = System.nanoTime()
        repeat(500) {
            val session = AvroPhoneticSession()
            for (word in sampleWords) {
                session.clear()
                for (ch in word) {
                    session.append(ch)
                    totalKeystrokes++
                }
            }
        }
        val elapsedNs = System.nanoTime() - startNs
        val avgMsPerKeystroke = (elapsedNs.toDouble() / totalKeystrokes.toDouble()) / 1_000_000.0

        println(
            "PhoneticPerformanceTest: $totalKeystrokes keystrokes in ${elapsedNs / 1_000_000} ms " +
                "(avg = ${"%.5f".format(avgMsPerKeystroke)} ms/keystroke)"
        )
        assertTrue(
            "Average parse time $avgMsPerKeystroke ms/keystroke exceeded 1.0 ms budget",
            avgMsPerKeystroke < 1.0,
        )
    }
}
