package io.github.saidur1004.kothakey.engine.suggestions

/**
 * 100% Pure Kotlin (KMP commonMain-clean) expanded Offline Emoji Catalog (550+ everyday Unicode emojis)
 * with bilingual Bangla + English keyword search and Paint.hasGlyph() anti-tofu filter hook.
 */
enum class EmojiCategory(val id: String, val icon: String, val label: String) {
    RECENT("recent", "🕒", "Recent"),
    SMILEYS("smileys", "😀", "Smileys"),
    GESTURES("gestures", "👍", "Hands & People"),
    HEARTS("hearts", "❤️", "Hearts"),
    NATURE("nature", "🌙", "Nature"),
    FOOD("food", "☕", "Food"),
    FLAGS_BD("flags", "🇧🇩", "BD & Travel"),
    OBJECTS("objects", "💻", "Tech & Work"),
    SYMBOLS("symbols", "✨", "Symbols"),
}

data class EmojiEntry(
    val glyph: String,
    val category: EmojiCategory,
    val keywords: List<String>,
)

object OfflineEmojiCatalog {

    private fun pack(category: EmojiCategory, sharedTags: List<String>, vararg glyphs: String): List<EmojiEntry> =
        glyphs.map { g -> EmojiEntry(g, category, sharedTags) }

    val all: List<EmojiEntry> = buildList(620) {
        // --- 1. SMILEYS & EMOTIONS (~110) ---
        add(EmojiEntry("😀", EmojiCategory.SMILEYS, listOf("smile", "happy", "hashi", "হাসি", "khushi", "খুশি")))
        add(EmojiEntry("😃", EmojiCategory.SMILEYS, listOf("grin", "happy", "hashi", "হাসি")))
        add(EmojiEntry("😄", EmojiCategory.SMILEYS, listOf("smile", "laugh", "hashi", "হাসি")))
        add(EmojiEntry("😁", EmojiCategory.SMILEYS, listOf("grin", "beam", "hashi", "হাসি")))
        add(EmojiEntry("😆", EmojiCategory.SMILEYS, listOf("laugh", "squint", "hashi", "হাসি", "মজা")))
        add(EmojiEntry("😅", EmojiCategory.SMILEYS, listOf("sweat", "awkward", "relief", "হাসি")))
        add(EmojiEntry("🤣", EmojiCategory.SMILEYS, listOf("rofl", "laugh", "funny", "hashi", "হাসি", "মজা")))
        add(EmojiEntry("😂", EmojiCategory.SMILEYS, listOf("lol", "laugh", "joy", "hashi", "হাসি", "মজা")))
        add(EmojiEntry("🙂", EmojiCategory.SMILEYS, listOf("slightly", "smile", "ok", "হাসি")))
        add(EmojiEntry("🙃", EmojiCategory.SMILEYS, listOf("upside", "silly", "fun", "মজা")))
        add(EmojiEntry("😉", EmojiCategory.SMILEYS, listOf("wink", "flirt", "ইশারা")))
        add(EmojiEntry("😊", EmojiCategory.SMILEYS, listOf("blush", "smile", "warm", "hashi", "হাসি", "ভালো")))
        add(EmojiEntry("😇", EmojiCategory.SMILEYS, listOf("angel", "innocent", "bless", "দোয়া")))
        add(EmojiEntry("🥰", EmojiCategory.SMILEYS, listOf("love", "affection", "bhalobasha", "ভালোবাসা", "আদর")))
        add(EmojiEntry("😍", EmojiCategory.SMILEYS, listOf("love", "heart", "bhalobasha", "ভালোবাসা", "প্রিয়")))
        add(EmojiEntry("🤩", EmojiCategory.SMILEYS, listOf("star", "wow", "amazing", "দারুণ")))
        add(EmojiEntry("😘", EmojiCategory.SMILEYS, listOf("kiss", "love", "bhalobasha", "ভালোবাসা")))
        add(EmojiEntry("😗", EmojiCategory.SMILEYS, listOf("kiss", "love", "ভালোবাসা")))
        add(EmojiEntry("☺️", EmojiCategory.SMILEYS, listOf("relaxed", "smile", "হাসি")))
        add(EmojiEntry("😚", EmojiCategory.SMILEYS, listOf("kiss", "blush", "ভালোবাসা")))
        add(EmojiEntry("😙", EmojiCategory.SMILEYS, listOf("kiss", "smile", "ভালোবাসা")))
        add(EmojiEntry("🥲", EmojiCategory.SMILEYS, listOf("tear", "smile", "proud", "আবেগ")))
        add(EmojiEntry("😋", EmojiCategory.SMILEYS, listOf("yum", "delicious", "moja", "মজা", "খাবার")))
        add(EmojiEntry("😛", EmojiCategory.SMILEYS, listOf("tongue", "playful", "মজা")))
        add(EmojiEntry("😜", EmojiCategory.SMILEYS, listOf("wink", "tongue", "crazy", "দুষ্টু")))
        add(EmojiEntry("🤪", EmojiCategory.SMILEYS, listOf("zany", "silly", "funny", "মজা")))
        add(EmojiEntry("😝", EmojiCategory.SMILEYS, listOf("tongue", "laugh", "মজা")))
        add(EmojiEntry("🤑", EmojiCategory.SMILEYS, listOf("money", "rich", "taka", "টাকা")))
        add(EmojiEntry("🤗", EmojiCategory.SMILEYS, listOf("hug", "warm", "welcome", "স্বাগতম")))
        add(EmojiEntry("🤭", EmojiCategory.SMILEYS, listOf("oops", "giggle", "shy", "লজ্জা")))
        add(EmojiEntry("🤫", EmojiCategory.SMILEYS, listOf("shh", "quiet", "secret", "চুপ")))
        add(EmojiEntry("🤔", EmojiCategory.SMILEYS, listOf("think", "hmm", "chinta", "চিন্তা", "ভাবনা")))
        add(EmojiEntry("🤐", EmojiCategory.SMILEYS, listOf("zip", "secret", "চুপ")))
        add(EmojiEntry("🤨", EmojiCategory.SMILEYS, listOf("raised", "doubt", "সন্দেহ")))
        add(EmojiEntry("😐", EmojiCategory.SMILEYS, listOf("neutral", "meh", "সাধারণ")))
        add(EmojiEntry("😑", EmojiCategory.SMILEYS, listOf("expressionless", "blank", "বিরক্ত")))
        add(EmojiEntry("😶", EmojiCategory.SMILEYS, listOf("silent", "speechless", "নির্বাক")))
        add(EmojiEntry("😏", EmojiCategory.SMILEYS, listOf("smirk", "sly", "ইশারা")))
        add(EmojiEntry("😒", EmojiCategory.SMILEYS, listOf("unamused", "bored", "বিরক্ত")))
        add(EmojiEntry("🙄", EmojiCategory.SMILEYS, listOf("eyeroll", "whatever", "বিরক্ত")))
        add(EmojiEntry("😬", EmojiCategory.SMILEYS, listOf("grimace", "awkward", "অস্বস্তি")))
        add(EmojiEntry("😌", EmojiCategory.SMILEYS, listOf("relieved", "peace", "shanti", "শান্তি")))
        add(EmojiEntry("😔", EmojiCategory.SMILEYS, listOf("sad", "pensive", "mon", "দুঃখ")))
        add(EmojiEntry("😪", EmojiCategory.SMILEYS, listOf("sleepy", "tired", "ঘুম", "ক্লান্ত")))
        add(EmojiEntry("🤤", EmojiCategory.SMILEYS, listOf("drool", "yummy", "লোভ")))
        add(EmojiEntry("😴", EmojiCategory.SMILEYS, listOf("sleep", "night", "ghum", "ঘুম", "রাত")))
        add(EmojiEntry("😷", EmojiCategory.SMILEYS, listOf("mask", "sick", "অসুস্থ")))
        add(EmojiEntry("🤒", EmojiCategory.SMILEYS, listOf("fever", "sick", "জ্বর", "অসুস্থ")))
        add(EmojiEntry("🤕", EmojiCategory.SMILEYS, listOf("hurt", "bandage", "ব্যথা")))
        add(EmojiEntry("🤢", EmojiCategory.SMILEYS, listOf("nausea", "sick", "অসুস্থ")))
        add(EmojiEntry("🤮", EmojiCategory.SMILEYS, listOf("vomit", "sick", "অসুস্থ")))
        add(EmojiEntry("🤧", EmojiCategory.SMILEYS, listOf("sneeze", "cold", "ঠান্ডা")))
        add(EmojiEntry("🥵", EmojiCategory.SMILEYS, listOf("hot", "heat", "gorom", "গরম")))
        add(EmojiEntry("🥶", EmojiCategory.SMILEYS, listOf("cold", "freezing", "shit", "শীত", "ঠান্ডা")))
        add(EmojiEntry("🥴", EmojiCategory.SMILEYS, listOf("woozy", "dizzy", "মাথাঘোরা")))
        add(EmojiEntry("😵", EmojiCategory.SMILEYS, listOf("dizzy", "shock", "অবাক")))
        add(EmojiEntry("🤯", EmojiCategory.SMILEYS, listOf("mindblown", "wow", "অবাক")))
        add(EmojiEntry("🤠", EmojiCategory.SMILEYS, listOf("cowboy", "cool", "বস")))
        add(EmojiEntry("🥳", EmojiCategory.SMILEYS, listOf("party", "celebrate", "birthday", "উৎসব", "জন্মদিন")))
        add(EmojiEntry("😎", EmojiCategory.SMILEYS, listOf("cool", "sunglasses", "smart", "বস")))
        add(EmojiEntry("🤓", EmojiCategory.SMILEYS, listOf("nerd", "study", "glasses", "পড়া")))
        add(EmojiEntry("🧐", EmojiCategory.SMILEYS, listOf("monocle", "inspect", "চিন্তা")))
        add(EmojiEntry("😕", EmojiCategory.SMILEYS, listOf("confused", "sad", "বিভ্রান্ত")))
        add(EmojiEntry("😟", EmojiCategory.SMILEYS, listOf("worried", "anxious", "চিন্তা")))
        add(EmojiEntry("🙁", EmojiCategory.SMILEYS, listOf("frown", "sad", "দুঃখ")))
        add(EmojiEntry("😮", EmojiCategory.SMILEYS, listOf("wow", "open", "অবাক")))
        add(EmojiEntry("😯", EmojiCategory.SMILEYS, listOf("hushed", "surprised", "অবাক")))
        add(EmojiEntry("😲", EmojiCategory.SMILEYS, listOf("astonished", "shock", "অবাক")))
        add(EmojiEntry("😳", EmojiCategory.SMILEYS, listOf("flushed", "shy", "লজ্জা")))
        add(EmojiEntry("🥺", EmojiCategory.SMILEYS, listOf("pleading", "please", "দয়া", "মন")))
        add(EmojiEntry("😦", EmojiCategory.SMILEYS, listOf("frown", "shock", "অবাক")))
        add(EmojiEntry("😧", EmojiCategory.SMILEYS, listOf("anguished", "sad", "কষ্ট")))
        add(EmojiEntry("😨", EmojiCategory.SMILEYS, listOf("fearful", "scared", "ভয়")))
        add(EmojiEntry("😰", EmojiCategory.SMILEYS, listOf("anxious", "sweat", "ভয়")))
        add(EmojiEntry("😥", EmojiCategory.SMILEYS, listOf("sad", "relieved", "দুঃখ")))
        add(EmojiEntry("😢", EmojiCategory.SMILEYS, listOf("cry", "sad", "kanna", "কান্না", "দুঃখ")))
        add(EmojiEntry("😭", EmojiCategory.SMILEYS, listOf("sob", "cry", "kanna", "কান্না", "দুঃখ")))
        add(EmojiEntry("😱", EmojiCategory.SMILEYS, listOf("shock", "fear", "bhoy", "ভয়", "অবাক")))
        add(EmojiEntry("😖", EmojiCategory.SMILEYS, listOf("confounded", "frustrated", "কষ্ট")))
        add(EmojiEntry("😣", EmojiCategory.SMILEYS, listOf("persevere", "struggle", "কষ্ট")))
        add(EmojiEntry("😞", EmojiCategory.SMILEYS, listOf("disappointed", "sad", "দুঃখ")))
        add(EmojiEntry("😓", EmojiCategory.SMILEYS, listOf("downcast", "tired", "ক্লান্ত")))
        add(EmojiEntry("😩", EmojiCategory.SMILEYS, listOf("weary", "tired", "ক্লান্ত")))
        add(EmojiEntry("😫", EmojiCategory.SMILEYS, listOf("tired", "exhausted", "ক্লান্ত")))
        add(EmojiEntry("🥱", EmojiCategory.SMILEYS, listOf("yawn", "sleepy", "ঘুম")))
        add(EmojiEntry("😤", EmojiCategory.SMILEYS, listOf("triumph", "angry", "রাগ")))
        add(EmojiEntry("😡", EmojiCategory.SMILEYS, listOf("rage", "angry", "rag", "রাগ")))
        add(EmojiEntry("😠", EmojiCategory.SMILEYS, listOf("angry", "mad", "rag", "রাগ")))
        add(EmojiEntry("🤬", EmojiCategory.SMILEYS, listOf("cursing", "angry", "রাগ")))
        add(EmojiEntry("😈", EmojiCategory.SMILEYS, listOf("devil", "naughty", "দুষ্টু")))
        add(EmojiEntry("💀", EmojiCategory.SMILEYS, listOf("skull", "dead", "lol", "মজা")))
        add(EmojiEntry("🤡", EmojiCategory.SMILEYS, listOf("clown", "funny", "মজা")))
        add(EmojiEntry("👻", EmojiCategory.SMILEYS, listOf("ghost", "boo", "ভূত")))
        add(EmojiEntry("👽", EmojiCategory.SMILEYS, listOf("alien", "space")))
        add(EmojiEntry("🤖", EmojiCategory.SMILEYS, listOf("robot", "ai", "bot", "রোবট")))
        add(EmojiEntry("😺", EmojiCategory.SMILEYS, listOf("cat", "smile", "বিড়াল")))
        add(EmojiEntry("😸", EmojiCategory.SMILEYS, listOf("cat", "laugh", "বিড়াল")))
        add(EmojiEntry("😹", EmojiCategory.SMILEYS, listOf("cat", "joy", "বিড়াল")))
        add(EmojiEntry("😻", EmojiCategory.SMILEYS, listOf("cat", "love", "বিড়াল")))
        add(EmojiEntry("🙈", EmojiCategory.SMILEYS, listOf("monkey", "shy", "লজ্জা")))
        add(EmojiEntry("🙉", EmojiCategory.SMILEYS, listOf("monkey", "hear", "বানর")))
        add(EmojiEntry("🙊", EmojiCategory.SMILEYS, listOf("monkey", "oops", "চুপ")))
        add(EmojiEntry("🙏", EmojiCategory.SMILEYS, listOf("pray", "thanks", "please", "dhonnobad", "ধন্যবাদ", "দোয়া", "নমস্কার")))
        add(EmojiEntry("🤲", EmojiCategory.SMILEYS, listOf("dua", "pray", "doa", "দোয়া", "মোনাজাত")))

        // --- 2. HANDS, GESTURES & PEOPLE (~80) ---
        add(EmojiEntry("👍", EmojiCategory.GESTURES, listOf("thumbs", "ok", "yes", "good", "thik", "ঠিক", "ভালো")))
        add(EmojiEntry("👎", EmojiCategory.GESTURES, listOf("no", "bad", "thumbsdown", "না")))
        add(EmojiEntry("👏", EmojiCategory.GESTURES, listOf("clap", "bravo", "congrats", "অভিনন্দন")))
        add(EmojiEntry("🙌", EmojiCategory.GESTURES, listOf("hurray", "celebrate", "joy", "আনন্দ")))
        add(EmojiEntry("🤝", EmojiCategory.GESTURES, listOf("handshake", "deal", "friend", "বন্ধু")))
        add(EmojiEntry("✌️", EmojiCategory.GESTURES, listOf("peace", "victory", "joy", "বিজয়")))
        add(EmojiEntry("👌", EmojiCategory.GESTURES, listOf("ok", "perfect", "darun", "দারুণ", "ঠিক")))
        add(EmojiEntry("👋", EmojiCategory.GESTURES, listOf("wave", "hello", "hi", "bye", "হ্যালো", "সালাম")))
        add(EmojiEntry("💪", EmojiCategory.GESTURES, listOf("strong", "power", "shokti", "শক্তি")))
        add(EmojiEntry("✍️", EmojiCategory.GESTURES, listOf("write", "likha", "লেখা", "কলম")))
        add(EmojiEntry("🫶", EmojiCategory.GESTURES, listOf("heart", "love", "bhalobasha", "ভালোবাসা")))
        add(EmojiEntry("🤞", EmojiCategory.GESTURES, listOf("luck", "hope", "আশা")))
        add(EmojiEntry("🤟", EmojiCategory.GESTURES, listOf("love", "rock", "ভালোবাসা")))
        add(EmojiEntry("🤘", EmojiCategory.GESTURES, listOf("rock", "cool", "দারুণ")))
        add(EmojiEntry("🤙", EmojiCategory.GESTURES, listOf("call", "chill", "ফোন")))
        add(EmojiEntry("👊", EmojiCategory.GESTURES, listOf("fist", "bro", "ভাই")))
        add(EmojiEntry("✊", EmojiCategory.GESTURES, listOf("power", "unity", "শক্তি")))
        add(EmojiEntry("🫡", EmojiCategory.GESTURES, listOf("salute", "respect", "স্যালুট", "সম্মান")))
        addAll(
            pack(
                EmojiCategory.GESTURES,
                listOf("hand", "finger", "point", "হাত", "ইশারা"),
                "🤚", "🖐️", "✋", "🖖", "🤏", "👈", "👉", "👆", "🖕", "👇", "☝️", "🤛", "🤜", "👐", "💅", "🤳",
            )
        )
        addAll(
            pack(
                EmojiCategory.GESTURES,
                listOf("person", "people", "family", "মানুষ", "পরিবার", "বন্ধু"),
                "👶", "🧒", "👦", "👧", "🧑", "👨", "👩", "🧓", "👴", "👵",
                "👨‍🎓", "👩‍🎓", "👨‍🏫", "👩‍🏫", "👨‍⚕️", "👩‍⚕️", "👨‍💻", "👩‍💻", "👨‍🔧", "👩‍🎨",
                "👮", "👷", "💂", "🕵️", "🤴", "👸", "👳", "🧕", "🤵", "👰",
                "🤰", "🤱", "👼", "🎅", "🦸", "🦹", "🧙", "🧚", "🏃", "🚶",
                "💃", "🕺", "🧘", "🏋️", "🚴", "🏊", "👫", "👬", "👭", "👪",
            )
        )

        // --- 3. HEARTS & FEELINGS (~45) ---
        add(EmojiEntry("❤️", EmojiCategory.HEARTS, listOf("heart", "love", "red", "bhalobasha", "ভালোবাসা", "মন")))
        add(EmojiEntry("🧡", EmojiCategory.HEARTS, listOf("orange", "heart", "love", "ভালোবাসা")))
        add(EmojiEntry("💛", EmojiCategory.HEARTS, listOf("yellow", "heart", "love", "ভালোবাসা")))
        add(EmojiEntry("💚", EmojiCategory.HEARTS, listOf("green", "heart", "bangladesh", "সবুজ", "ভালোবাসা")))
        add(EmojiEntry("💙", EmojiCategory.HEARTS, listOf("blue", "heart", "nil", "নীল", "ভালোবাসা")))
        add(EmojiEntry("💜", EmojiCategory.HEARTS, listOf("purple", "heart", "love", "ভালোবাসা")))
        add(EmojiEntry("🖤", EmojiCategory.HEARTS, listOf("black", "heart", "kalo", "কালো")))
        add(EmojiEntry("🤍", EmojiCategory.HEARTS, listOf("white", "heart", "sada", "সাদা")))
        add(EmojiEntry("🤎", EmojiCategory.HEARTS, listOf("brown", "heart", "ভালোবাসা")))
        add(EmojiEntry("💔", EmojiCategory.HEARTS, listOf("broken", "sad", "dukho", "দুঃখ")))
        add(EmojiEntry("❤️‍🔥", EmojiCategory.HEARTS, listOf("fire", "heart", "passion", "ভালোবাসা")))
        add(EmojiEntry("💖", EmojiCategory.HEARTS, listOf("sparkle", "heart", "love", "ভালোবাসা")))
        add(EmojiEntry("💘", EmojiCategory.HEARTS, listOf("cupid", "love", "bhalobasha", "ভালোবাসা")))
        add(EmojiEntry("💯", EmojiCategory.HEARTS, listOf("100", "perfect", "full", "শতভাগ")))
        addAll(
            pack(
                EmojiCategory.HEARTS,
                listOf("love", "heart", "emotion", "ভালোবাসা", "আবেগ"),
                "❣️", "💕", "💞", "💓", "💗", "💝", "💟", "💌", "💋", "💍",
                "💎", "💐", "🎁", "🎀", "🎈", "💢", "💥", "💫", "💦", "💨",
                "💬", "💭", "🗯️", "💤", "🕳️", "👁️", "👀", "🧠", "🫀", "🗣️",
            )
        )

        // --- 4. NATURE, WEATHER & ANIMALS (~95) ---
        add(EmojiEntry("🌙", EmojiCategory.NATURE, listOf("moon", "eid", "night", "chad", "চাঁদ", "ঈদ", "রাত")))
        add(EmojiEntry("☀️", EmojiCategory.NATURE, listOf("sun", "morning", "day", "surjo", "সূর্য", "সকাল")))
        add(EmojiEntry("⭐", EmojiCategory.NATURE, listOf("star", "tara", "তারা")))
        add(EmojiEntry("🌟", EmojiCategory.NATURE, listOf("star", "glow", "tara", "তারা")))
        add(EmojiEntry("🌧️", EmojiCategory.NATURE, listOf("rain", "brishti", "বৃষ্টি")))
        add(EmojiEntry("🌈", EmojiCategory.NATURE, listOf("rainbow", "rongdhonu", "রংধনু")))
        add(EmojiEntry("🔥", EmojiCategory.NATURE, listOf("fire", "lit", "hot", "agun", "আগুন")))
        add(EmojiEntry("🌸", EmojiCategory.NATURE, listOf("flower", "blossom", "phul", "ফুল")))
        add(EmojiEntry("🌹", EmojiCategory.NATURE, listOf("rose", "flower", "golap", "গোলাপ", "ফুল")))
        add(EmojiEntry("🌻", EmojiCategory.NATURE, listOf("sunflower", "phul", "ফুল")))
        add(EmojiEntry("🌺", EmojiCategory.NATURE, listOf("hibiscus", "flower", "জবা", "ফুল")))
        add(EmojiEntry("🪷", EmojiCategory.NATURE, listOf("lotus", "shapla", "শাপলা", "পদ্ম", "ফুল")))
        add(EmojiEntry("🌿", EmojiCategory.NATURE, listOf("leaf", "green", "pata", "পাতা", "সবুজ")))
        add(EmojiEntry("🌊", EmojiCategory.NATURE, listOf("wave", "river", "sea", "nodi", "নদী", "সাগর")))
        add(EmojiEntry("🐯", EmojiCategory.NATURE, listOf("tiger", "bengal", "bagh", "বাঘ")))
        add(EmojiEntry("🐅", EmojiCategory.NATURE, listOf("tiger", "bengal", "bagh", "বাঘ")))
        addAll(
            pack(
                EmojiCategory.NATURE,
                listOf("weather", "sky", "moon", "sun", "আকাশ", "বৃষ্টি", "প্রকৃতি"),
                "🌑", "🌒", "🌓", "🌔", "🌕", "🌖", "🌗", "🌘", "🌛", "🌜",
                "🌝", "🌞", "⛅", "🌤️", "🌥️", "🌦️", "⛈️", "🌩️", "🌨️", "☁️",
                "❄️", "☃️", "⛄", "🌬️", "🌪️", "🌫️", "⚡", "☄️", "💧", "☔",
            )
        )
        addAll(
            pack(
                EmojiCategory.NATURE,
                listOf("plant", "tree", "flower", "গাছ", "ফুল", "পাতা", "প্রকৃতি"),
                "🌷", "🌼", "🌱", "🌲", "🌳", "🌴", "🌵", "🌾", "☘️", "🍀",
                "🍁", "🍂", "🍃", "🪴", "🍄", "🌍", "🌎", "🌏", "🏔️", "⛰️",
            )
        )
        addAll(
            pack(
                EmojiCategory.NATURE,
                listOf("animal", "pet", "bird", "প্রাণী", "পাখি", "মাছ"),
                "🐶", "🐱", "🐭", "🐹", "🐰", "🦊", "🐻", "🐼", "🐨", "🦁",
                "🐮", "🐷", "🐸", "🐵", "🐔", "🐧", "🐦", "🐤", "🦆", "🦅",
                "🦉", "🐴", "🦄", "🐝", "🦋", "🐌", "🐞", "🐢", "🐍", "🐬",
                "🐳", "🦈", "🐘", "🐪", "🦒", "🦘", "🐄", "🐐", "🐇", "🦜",
            )
        )

        // --- 5. FOOD & DRINK (~75) ---
        add(EmojiEntry("☕", EmojiCategory.FOOD, listOf("tea", "coffee", "cha", "চা", "কফি")))
        add(EmojiEntry("🍵", EmojiCategory.FOOD, listOf("tea", "cha", "চা")))
        add(EmojiEntry("🍛", EmojiCategory.FOOD, listOf("rice", "curry", "biryani", "bhat", "ভাত", "বিরিয়ানি")))
        add(EmojiEntry("🍚", EmojiCategory.FOOD, listOf("rice", "bhat", "ভাত")))
        add(EmojiEntry("🐟", EmojiCategory.FOOD, listOf("fish", "ilish", "machh", "মাছ", "ইলিশ")))
        add(EmojiEntry("🥭", EmojiCategory.FOOD, listOf("mango", "aam", "আম", "ফল")))
        add(EmojiEntry("🍌", EmojiCategory.FOOD, listOf("banana", "kola", "কলা", "ফল")))
        add(EmojiEntry("🍰", EmojiCategory.FOOD, listOf("cake", "birthday", "sweet", "কেক", "মিষ্টি")))
        add(EmojiEntry("🎂", EmojiCategory.FOOD, listOf("birthday", "cake", "jonmodin", "জন্মদিন")))
        add(EmojiEntry("🍕", EmojiCategory.FOOD, listOf("pizza", "food", "খাবার")))
        add(EmojiEntry("🍔", EmojiCategory.FOOD, listOf("burger", "food", "খাবার")))
        add(EmojiEntry("🥤", EmojiCategory.FOOD, listOf("drink", "juice", "পানি", "শরবত")))
        addAll(
            pack(
                EmojiCategory.FOOD,
                listOf("fruit", "food", "ফল", "খাবার"),
                "🍏", "🍎", "🍐", "🍊", "🍋", "🍉", "🍇", "🍓", "🫐", "🍈",
                "🍒", "🍑", "🍍", "🥥", "🥝", "🍅", "🍆", "🥑", "🥦", "🥬",
                "🥒", "🌶️", "🌽", "🥕", "🧄", "🧅", "🥔", "🍠", "🥜", "🍯",
            )
        )
        addAll(
            pack(
                EmojiCategory.FOOD,
                listOf("meal", "snack", "sweet", "drink", "খাবার", "নাস্তা", "মিষ্টি"),
                "🥐", "🍞", "🥖", "🧀", "🥚", "🍳", "🥞", "🧇", "🍗", "🍖",
                "🌭", "🍟", "🥪", "🌮", "🌯", "🥗", "🥘", "🍝", "🍜", "🍲",
                "🍣", "🍤", "🥟", "🍦", "🍨", "🍩", "🍪", "🍫", "🍬", "🍭",
                "🍮", "🥛", "🧃", "🧋", "🧊", "🍽️", "🍴", "🥄",
            )
        )

        // --- 6. BD, TRAVEL, PLACES & SPORTS (~70) ---
        add(EmojiEntry("🇧🇩", EmojiCategory.FLAGS_BD, listOf("bangladesh", "bd", "flag", "desh", "বাংলাদেশ", "দেশ", "পতাকা")))
        add(EmojiEntry("🕌", EmojiCategory.FLAGS_BD, listOf("mosque", "eid", "ramadan", "মসজিদ", "ঈদ", "রমজান")))
        add(EmojiEntry("🕋", EmojiCategory.FLAGS_BD, listOf("kaaba", "hajj", "umrah", "মক্কা", "হজ")))
        add(EmojiEntry("🏏", EmojiCategory.FLAGS_BD, listOf("cricket", "sport", "khela", "ক্রিকেট", "খেলা")))
        add(EmojiEntry("⚽", EmojiCategory.FLAGS_BD, listOf("football", "sport", "khela", "ফুটবল", "খেলা")))
        add(EmojiEntry("🚗", EmojiCategory.FLAGS_BD, listOf("car", "gari", "গাড়ি")))
        add(EmojiEntry("🚆", EmojiCategory.FLAGS_BD, listOf("train", "metro", "ট্রেন", "মেট্রো")))
        add(EmojiEntry("✈️", EmojiCategory.FLAGS_BD, listOf("plane", "flight", "travel", "ভ্রমণ", "বিমান")))
        add(EmojiEntry("🏠", EmojiCategory.FLAGS_BD, listOf("home", "house", "bari", "বাড়ি", "ঘর")))
        add(EmojiEntry("🏢", EmojiCategory.FLAGS_BD, listOf("office", "building", "অফিস")))
        add(EmojiEntry("🏥", EmojiCategory.FLAGS_BD, listOf("hospital", "doctor", "হাসপাতাল")))
        add(EmojiEntry("🏫", EmojiCategory.FLAGS_BD, listOf("school", "study", "স্কুল")))
        add(EmojiEntry("🏦", EmojiCategory.FLAGS_BD, listOf("bank", "money", "ব্যাংক")))
        add(EmojiEntry("🛕", EmojiCategory.FLAGS_BD, listOf("temple", "puja", "মন্দির", "পূজা")))
        add(EmojiEntry("⛪", EmojiCategory.FLAGS_BD, listOf("church", "গির্জা")))
        addAll(
            pack(
                EmojiCategory.FLAGS_BD,
                listOf("travel", "transport", "place", "ভ্রমণ", "গাড়ি", "যাতায়াত"),
                "🏡", "🏘️", "🏗️", "🏭", "🏪", "🏨", "🏛️", "🏟️", "🏝️", "🏖️",
                "🏕️", "🏞️", "🌅", "🌄", "🌆", "🌇", "🌉", "🌃", "🚲", "🛵",
                "🏍️", "🛺", "🚕", "🚌", "🚎", "🚐", "🚑", "🚒", "🚓", "🚚",
                "🚜", "🚊", "🚇", "🚄", "🚢", "⛵", "🚤", "⛴️", "🚁", "🚀",
                "🛸", "⛽", "🚦", "🗺️", "🧭", "🧳", "⛱️",
            )
        )
        addAll(
            pack(
                EmojiCategory.FLAGS_BD,
                listOf("sport", "game", "trophy", "খেলা", "জয়"),
                "🏀", "🏐", "🎾", "🏸", "🏓", "🥊", "🎯", "🏆", "🥇", "🥈", "🥉", "🏅",
            )
        )

        // --- 7. TECH, WORK, STUDY & OBJECTS (~65) ---
        add(EmojiEntry("🎓", EmojiCategory.OBJECTS, listOf("graduation", "study", "university", "শিক্ষা")))
        add(EmojiEntry("📱", EmojiCategory.OBJECTS, listOf("phone", "mobile", "ফোন", "মোবাইল")))
        add(EmojiEntry("💻", EmojiCategory.OBJECTS, listOf("laptop", "computer", "code", "কম্পিউটার")))
        add(EmojiEntry("⌨️", EmojiCategory.OBJECTS, listOf("keyboard", "kothakey", "কিবোর্ড")))
        add(EmojiEntry("💰", EmojiCategory.OBJECTS, listOf("money", "taka", "টাকা")))
        add(EmojiEntry("🎵", EmojiCategory.OBJECTS, listOf("music", "song", "gan", "গান")))
        add(EmojiEntry("📚", EmojiCategory.OBJECTS, listOf("books", "study", "boi", "বই", "পড়া")))
        add(EmojiEntry("📅", EmojiCategory.OBJECTS, listOf("date", "calendar", "tarikh", "তারিখ")))
        add(EmojiEntry("🔒", EmojiCategory.OBJECTS, listOf("lock", "privacy", "secure", "নিরাপত্তা")))
        add(EmojiEntry("💡", EmojiCategory.OBJECTS, listOf("idea", "bulb", "বুদ্ধি")))
        add(EmojiEntry("📌", EmojiCategory.OBJECTS, listOf("pin", "note", "পিন")))
        addAll(
            pack(
                EmojiCategory.OBJECTS,
                listOf("tech", "work", "office", "study", "কাজ", "অফিস", "শিক্ষা"),
                "🖥️", "🖨️", "🖱️", "💾", "💿", "🔋", "🔌", "📷", "📹", "🎥",
                "🎧", "🎤", "🎙️", "📻", "📺", "⏰", "⏱️", "⏳", "⌚", "📡",
                "💵", "💴", "💶", "💷", "💳", "🧾", "✉️", "📧", "📨", "📦",
                "📝", "✏️", "✒️", "🖊️", "📖", "📒", "📓", "📔", "📑", "🔖",
                "📎", "✂️", "📏", "📐", "📁", "📂", "🗂️", "📊", "📈", "📉",
                "🔑", "🗝️", "🔓", "🛡️", "🔧", "🔨", "⚙️", "🔬", "🔭", "💊", "🩺", "🎸",
            )
        )

        // --- 8. SYMBOLS & CELEBRATION (~55) ---
        add(EmojiEntry("✨", EmojiCategory.SYMBOLS, listOf("sparkle", "magic", "shine", "সুন্দর")))
        add(EmojiEntry("🎉", EmojiCategory.SYMBOLS, listOf("party", "congrats", "celebrate", "অভিনন্দন", "উৎসব")))
        add(EmojiEntry("🎊", EmojiCategory.SYMBOLS, listOf("confetti", "party", "উৎসব")))
        add(EmojiEntry("✅", EmojiCategory.SYMBOLS, listOf("check", "done", "yes", "ok", "ঠিক")))
        add(EmojiEntry("❌", EmojiCategory.SYMBOLS, listOf("cross", "no", "wrong", "না", "ভুল")))
        add(EmojiEntry("⚠️", EmojiCategory.SYMBOLS, listOf("warning", "alert", "সতর্কতা")))
        addAll(
            pack(
                EmojiCategory.SYMBOLS,
                listOf("symbol", "sign", "arrow", "চিহ্ন", "সংকেত"),
                "☑️", "✔️", "✖️", "❎", "➕", "➖", "➗", "🟰", "❓", "❔",
                "❗", "❕", "‼️", "⁉️", "🔴", "🟠", "🟡", "🟢", "🔵", "🟣",
                "⚫", "⚪", "🟤", "🔺", "🔻", "🔶", "🔷", "🔸", "🔹", "▪️",
                "▫️", "⭐", "♻️", "✳️", "✴️", "❇️", "🔔", "🔕", "🔇", "🔊",
                "📢", "📣", "⬆️", "⬇️", "⬅️", "➡️", "↗️", "↘️", "↙️", "↖️",
                "↕️", "↔️", "🔄", "🔁", "▶️", "⏸️", "⏹️", "⏩", "⏪", "♾️",
                "©️", "®️", "™️", "☪️", "🕉️", "✝️", "☮️", "🎆", "🎇", "🧨",
            )
        )
    }.distinctBy { it.glyph }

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
        limit: Int = 35,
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
