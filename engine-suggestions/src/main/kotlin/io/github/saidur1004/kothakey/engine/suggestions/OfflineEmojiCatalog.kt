package io.github.saidur1004.kothakey.engine.suggestions

/**
 * 100% Pure Kotlin (KMP commonMain-clean) lightweight offline Emoji Catalog
 * with bilingual Bangla + English keyword search.
 */
enum class EmojiCategory(val id: String, val icon: String, val label: String) {
    RECENT("recent", "🕒", "Recent"),
    SMILEYS("smileys", "😀", "Smileys"),
    GESTURES("gestures", "👍", "Hands"),
    HEARTS("hearts", "❤️", "Hearts"),
    NATURE("nature", "🌙", "Nature"),
    FOOD("food", "☕", "Food"),
    FLAGS_BD("flags", "🇧🇩", "BD & Travel"),
    SYMBOLS("symbols", "✨", "Symbols"),
}

data class EmojiEntry(
    val glyph: String,
    val category: EmojiCategory,
    val keywords: List<String>,
)

object OfflineEmojiCatalog {

    val all: List<EmojiEntry> = listOf(
        // Smileys
        EmojiEntry("😀", EmojiCategory.SMILEYS, listOf("smile", "happy", "hashi", "হাসি", "khushi", "খুশি")),
        EmojiEntry("😃", EmojiCategory.SMILEYS, listOf("grin", "happy", "hashi", "হাসি")),
        EmojiEntry("😄", EmojiCategory.SMILEYS, listOf("smile", "laugh", "hashi", "হাসি")),
        EmojiEntry("😁", EmojiCategory.SMILEYS, listOf("grin", "beam", "hashi", "হাসি")),
        EmojiEntry("😂", EmojiCategory.SMILEYS, listOf("lol", "laugh", "joy", "hashi", "হাসি", "মজা")),
        EmojiEntry("🤣", EmojiCategory.SMILEYS, listOf("rofl", "laugh", "funny", "hashi", "হাসি")),
        EmojiEntry("😊", EmojiCategory.SMILEYS, listOf("blush", "smile", "warm", "hashi", "হাসি", "ভালো")),
        EmojiEntry("😇", EmojiCategory.SMILEYS, listOf("angel", "innocent", "bless", "দোয়া")),
        EmojiEntry("🙂", EmojiCategory.SMILEYS, listOf("slightly", "smile", "ok", "হাসি")),
        EmojiEntry("😉", EmojiCategory.SMILEYS, listOf("wink", "flirt", "ইশারা")),
        EmojiEntry("😍", EmojiCategory.SMILEYS, listOf("love", "heart", "bhalobasha", "ভালোবাসা", "প্রিয়")),
        EmojiEntry("🥰", EmojiCategory.SMILEYS, listOf("love", "affection", "bhalobasha", "ভালোবাসা", "আদর")),
        EmojiEntry("😘", EmojiCategory.SMILEYS, listOf("kiss", "love", "bhalobasha", "ভালোবাসা")),
        EmojiEntry("😋", EmojiCategory.SMILEYS, listOf("yum", "delicious", "moja", "মজা", "খাবার")),
        EmojiEntry("😎", EmojiCategory.SMILEYS, listOf("cool", "sunglasses", "smart", "বস")),
        EmojiEntry("🤩", EmojiCategory.SMILEYS, listOf("star", "wow", "amazing", "দারুণ")),
        EmojiEntry("🥳", EmojiCategory.SMILEYS, listOf("party", "celebrate", "birthday", "উৎসব", "জন্মদিন")),
        EmojiEntry("🤔", EmojiCategory.SMILEYS, listOf("think", "hmm", "chinta", "চিন্তা", "ভাবনা")),
        EmojiEntry("🤗", EmojiCategory.SMILEYS, listOf("hug", "warm", "welcome", "স্বাগতম")),
        EmojiEntry("😌", EmojiCategory.SMILEYS, listOf("relieved", "peace", "shanti", "শান্তি")),
        EmojiEntry("😴", EmojiCategory.SMILEYS, listOf("sleep", "night", "ghum", "ঘুম", "রাত")),
        EmojiEntry("😢", EmojiCategory.SMILEYS, listOf("cry", "sad", "kanna", "কান্না", "দুঃখ")),
        EmojiEntry("😭", EmojiCategory.SMILEYS, listOf("sob", "cry", "kanna", "কান্না", "দুঃখ")),
        EmojiEntry("😔", EmojiCategory.SMILEYS, listOf("sad", "pensive", "mon", "দুঃখ")),
        EmojiEntry("😠", EmojiCategory.SMILEYS, listOf("angry", "mad", "rag", "রাগ")),
        EmojiEntry("😡", EmojiCategory.SMILEYS, listOf("rage", "angry", "rag", "রাগ")),
        EmojiEntry("😱", EmojiCategory.SMILEYS, listOf("shock", "fear", "bhoy", "ভয়", "অবাক")),
        EmojiEntry("😅", EmojiCategory.SMILEYS, listOf("sweat", "awkward", "relief", "হাসি")),
        EmojiEntry("🙏", EmojiCategory.SMILEYS, listOf("pray", "thanks", "please", "dhonnobad", "ধন্যবাদ", "দোয়া", "নমস্কার")),
        EmojiEntry("🤲", EmojiCategory.SMILEYS, listOf("dua", "pray", "doa", "দোয়া", "মোনাজাত")),

        // Gestures
        EmojiEntry("👍", EmojiCategory.GESTURES, listOf("thumbs", "ok", "yes", "good", "thik", "ঠিক", "ভালো")),
        EmojiEntry("👎", EmojiCategory.GESTURES, listOf("no", "bad", "thumbsdown", "না")),
        EmojiEntry("👏", EmojiCategory.GESTURES, listOf("clap", "bravo", "congrats", "অভিনন্দন")),
        EmojiEntry("🙌", EmojiCategory.GESTURES, listOf("hurray", "celebrate", "joy", "আনন্দ")),
        EmojiEntry("🤝", EmojiCategory.GESTURES, listOf("handshake", "deal", "friend", "বন্ধু")),
        EmojiEntry("✌️", EmojiCategory.GESTURES, listOf("peace", "victory", "joy", "বিজয়")),
        EmojiEntry("👌", EmojiCategory.GESTURES, listOf("ok", "perfect", "darun", "দারুণ", "ঠিক")),
        EmojiEntry("👋", EmojiCategory.GESTURES, listOf("wave", "hello", "hi", "bye", "হ্যালো", "সালাম")),
        EmojiEntry("💪", EmojiCategory.GESTURES, listOf("strong", "power", "shokti", "শক্তি")),
        EmojiEntry("✍️", EmojiCategory.GESTURES, listOf("write", "likha", "লেখা", "কলম")),
        EmojiEntry("☝️", EmojiCategory.GESTURES, listOf("point", "one", "ek", "এক")),
        EmojiEntry("🫶", EmojiCategory.GESTURES, listOf("heart", "love", "bhalobasha", "ভালোবাসা")),

        // Hearts
        EmojiEntry("❤️", EmojiCategory.HEARTS, listOf("heart", "love", "red", "bhalobasha", "ভালোবাসা", "মন")),
        EmojiEntry("🧡", EmojiCategory.HEARTS, listOf("orange", "heart", "love", "ভালোবাসা")),
        EmojiEntry("💛", EmojiCategory.HEARTS, listOf("yellow", "heart", "love", "ভালোবাসা")),
        EmojiEntry("💚", EmojiCategory.HEARTS, listOf("green", "heart", "bangladesh", "সবুজ", "ভালোবাসা")),
        EmojiEntry("💙", EmojiCategory.HEARTS, listOf("blue", "heart", "nil", "নীল", "ভালোবাসা")),
        EmojiEntry("💜", EmojiCategory.HEARTS, listOf("purple", "heart", "love", "ভালোবাসা")),
        EmojiEntry("🖤", EmojiCategory.HEARTS, listOf("black", "heart", "kalo", "কালো")),
        EmojiEntry("🤍", EmojiCategory.HEARTS, listOf("white", "heart", "sada", "সাদা")),
        EmojiEntry("💔", EmojiCategory.HEARTS, listOf("broken", "sad", "dukho", "দুঃখ")),
        EmojiEntry("💖", EmojiCategory.HEARTS, listOf("sparkle", "heart", "love", "ভালোবাসা")),
        EmojiEntry("💘", EmojiCategory.HEARTS, listOf("cupid", "love", "bhalobasha", "ভালোবাসা")),
        EmojiEntry("💯", EmojiCategory.HEARTS, listOf("100", "perfect", "full", "শতভাগ")),

        // Nature
        EmojiEntry("🌙", EmojiCategory.NATURE, listOf("moon", "eid", "night", "chad", "চাঁদ", "ঈদ", "রাত")),
        EmojiEntry("☀️", EmojiCategory.NATURE, listOf("sun", "morning", "day", "surjo", "সূর্য", "সকাল")),
        EmojiEntry("⭐", EmojiCategory.NATURE, listOf("star", "tara", "তারা")),
        EmojiEntry("🌧️", EmojiCategory.NATURE, listOf("rain", "brishti", "বৃষ্টি")),
        EmojiEntry("🌈", EmojiCategory.NATURE, listOf("rainbow", "rongdhonu", "রংধনু")),
        EmojiEntry("🔥", EmojiCategory.NATURE, listOf("fire", "lit", "hot", "agun", "আগুন")),
        EmojiEntry("🌸", EmojiCategory.NATURE, listOf("flower", "blossom", "phul", "ফুল")),
        EmojiEntry("🌹", EmojiCategory.NATURE, listOf("rose", "flower", "golap", "গোলাপ", "ফুল")),
        EmojiEntry("🌻", EmojiCategory.NATURE, listOf("sunflower", "phul", "ফুল")),
        EmojiEntry("🌿", EmojiCategory.NATURE, listOf("leaf", "green", "pata", "পাতা", "সবুজ")),
        EmojiEntry("🌊", EmojiCategory.NATURE, listOf("wave", "river", "sea", "nodi", "নদী", "সাগর")),
        EmojiEntry("🐯", EmojiCategory.NATURE, listOf("tiger", "bengal", "bagh", "বাঘ")),

        // Food
        EmojiEntry("☕", EmojiCategory.FOOD, listOf("tea", "coffee", "cha", "চা", "কফি")),
        EmojiEntry("🍵", EmojiCategory.FOOD, listOf("tea", "cha", "চা")),
        EmojiEntry("🍛", EmojiCategory.FOOD, listOf("rice", "curry", "biryani", "bhat", "ভাত", "বিরিয়ানি")),
        EmojiEntry("🍚", EmojiCategory.FOOD, listOf("rice", "bhat", "ভাত")),
        EmojiEntry("🐟", EmojiCategory.FOOD, listOf("fish", "ilish", "machh", "মাছ", "ইলিশ")),
        EmojiEntry("🥭", EmojiCategory.FOOD, listOf("mango", "aam", "আম")),
        EmojiEntry("🍌", EmojiCategory.FOOD, listOf("banana", "kola", "কলা")),
        EmojiEntry("🍰", EmojiCategory.FOOD, listOf("cake", "birthday", "sweet", "কেক", "মিষ্টি")),
        EmojiEntry("🎂", EmojiCategory.FOOD, listOf("birthday", "cake", "jonmodin", "জন্মদিন")),
        EmojiEntry("🍕", EmojiCategory.FOOD, listOf("pizza", "food", "খাবার")),
        EmojiEntry("🍔", EmojiCategory.FOOD, listOf("burger", "food", "খাবার")),
        EmojiEntry("🥤", EmojiCategory.FOOD, listOf("drink", "juice", "পানি")),

        // BD & Travel
        EmojiEntry("🇧🇩", EmojiCategory.FLAGS_BD, listOf("bangladesh", "bd", "flag", "desh", "বাংলাদেশ", "দেশ", "পতাকা")),
        EmojiEntry("🕌", EmojiCategory.FLAGS_BD, listOf("mosque", "eid", "ramadan", "মসজিদ", "ঈদ")),
        EmojiEntry("🏏", EmojiCategory.FLAGS_BD, listOf("cricket", "sport", "khela", "ক্রিকেট", "খেলা")),
        EmojiEntry("⚽", EmojiCategory.FLAGS_BD, listOf("football", "sport", "khela", "ফুটবল", "খেলা")),
        EmojiEntry("🚗", EmojiCategory.FLAGS_BD, listOf("car", "gari", "গাড়ি")),
        EmojiEntry("🚆", EmojiCategory.FLAGS_BD, listOf("train", "ট্রেন")),
        EmojiEntry("✈️", EmojiCategory.FLAGS_BD, listOf("plane", "flight", "travel", "ভ্রমণ")),
        EmojiEntry("🏠", EmojiCategory.FLAGS_BD, listOf("home", "house", "bari", "বাড়ি", "ঘর")),
        EmojiEntry("🏢", EmojiCategory.FLAGS_BD, listOf("office", "building", "অফিস")),
        EmojiEntry("🎓", EmojiCategory.FLAGS_BD, listOf("graduation", "study", "university", "শিক্ষা")),
        EmojiEntry("📱", EmojiCategory.FLAGS_BD, listOf("phone", "mobile", "ফোন", "মোবাইল")),
        EmojiEntry("💻", EmojiCategory.FLAGS_BD, listOf("laptop", "computer", "code", "কম্পিউটার")),

        // Symbols
        EmojiEntry("✨", EmojiCategory.SYMBOLS, listOf("sparkle", "magic", "shine", "সুন্দর")),
        EmojiEntry("🎉", EmojiCategory.SYMBOLS, listOf("party", "congrats", "celebrate", "অভিনন্দন", "উৎসব")),
        EmojiEntry("🎊", EmojiCategory.SYMBOLS, listOf("confetti", "party", "উৎসব")),
        EmojiEntry("✅", EmojiCategory.SYMBOLS, listOf("check", "done", "yes", "ok", "ঠিক")),
        EmojiEntry("❌", EmojiCategory.SYMBOLS, listOf("cross", "no", "wrong", "না", "ভুল")),
        EmojiEntry("⚠️", EmojiCategory.SYMBOLS, listOf("warning", "alert", "সতর্কতা")),
        EmojiEntry("📌", EmojiCategory.SYMBOLS, listOf("pin", "note", "পিন")),
        EmojiEntry("🔒", EmojiCategory.SYMBOLS, listOf("lock", "privacy", "secure", "নিরাপত্তা")),
        EmojiEntry("💡", EmojiCategory.SYMBOLS, listOf("idea", "bulb", "বুদ্ধি")),
        EmojiEntry("📅", EmojiCategory.SYMBOLS, listOf("date", "calendar", "tarikh", "তারিখ")),
        EmojiEntry("💰", EmojiCategory.SYMBOLS, listOf("money", "taka", "টাকা")),
        EmojiEntry("🎵", EmojiCategory.SYMBOLS, listOf("music", "song", "gan", "গান")),
    )

    fun byCategory(
        category: EmojiCategory,
        recentGlyphs: List<String> = emptyList(),
        isGlyphSupported: (String) -> Boolean = { true },
    ): List<String> {
        if (category == EmojiCategory.RECENT) {
            return recentGlyphs.filter(isGlyphSupported)
        }
        return all
            .asSequence()
            .filter { it.category == category && isGlyphSupported(it.glyph) }
            .map { it.glyph }
            .toList()
    }

    fun search(
        query: String,
        limit: Int = 24,
        isGlyphSupported: (String) -> Boolean = { true },
    ): List<String> {
        val q = query.trim().lowercase()
        if (q.isEmpty()) return emptyList()
        return all
            .asSequence()
            .filter { entry ->
                isGlyphSupported(entry.glyph) &&
                    entry.keywords.any { kw -> kw.lowercase().contains(q) }
            }
            .map { it.glyph }
            .distinct()
            .take(limit)
            .toList()
    }
}
