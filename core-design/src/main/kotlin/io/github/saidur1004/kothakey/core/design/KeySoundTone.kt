package io.github.saidur1004.kothakey.core.design

/**
 * Relaxing keyboard keypress sound profiles (zero external audio assets, zero permissions).
 *
 * [DEFAULT_SOFT] strictly preserves Android's original AudioManager system keypress tone
 * that existing KothaKey users love. All additional tones are synthesized in-memory once
 * as short, cushioned, smooth-envelope PCM clicks with zero clipping and < 5ms latency.
 */
enum class KeySoundTone(val storageKey: String, val labelEn: String, val labelBn: String) {
    DEFAULT_SOFT("DEFAULT_SOFT", "Classic Soft", "ক্লাসিক সফট"),
    WATER_DROP("WATER_DROP", "Water Drop", "জলবিন্দু"),
    MECHANICAL_THOCK("MECHANICAL_THOCK", "Soft Thock", "সফট থক"),
    KALIMBA_WHISPER("KALIMBA_WHISPER", "Kalimba", "কালিম্বা"),
    BAMBOO_CLICK("BAMBOO_CLICK", "Bamboo", "বাঁশের ট্যাপ"),
    SILK_VELVET("SILK_VELVET", "Silk Velvet", "সিল্ক সফট");

    companion object {
        fun fromStorage(raw: String?): KeySoundTone =
            entries.firstOrNull { it.storageKey == raw || it.name == raw } ?: DEFAULT_SOFT
    }
}
