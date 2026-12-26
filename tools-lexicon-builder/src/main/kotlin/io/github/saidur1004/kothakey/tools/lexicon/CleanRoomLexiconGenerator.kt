package io.github.saidur1004.kothakey.tools.lexicon

import io.github.saidur1004.kothakey.engine.phonetic.BanglaUnicodeNormalizer
import io.github.saidur1004.kothakey.engine.suggestions.BinaryLexiconWord
import io.github.saidur1004.kothakey.engine.suggestions.KothaKeyBinaryLexicon
import java.io.File

/**
 * 100% Clean-Room Original Curated Lexicon Seed Generator (Dev-only JVM tool).
 *
 * Generates `ime-service/src/main/assets/kothakey_lexicon.kklx` under license ORIGINAL_PROPRIETARY
 * with zero GPL/LGPL/MPL/CC-BY-SA or third-party scraped dictionaries.
 * Combines curated everyday Bangladeshi Bangla vocabulary (all 64 districts, verbs, nouns,
 * adjectives, family, education, health, banking, tech, daily chat) + common inflections +
 * high-frequency English words.
 */
object CleanRoomLexiconGenerator {

    private val banglaDistricts64 = listOf(
        "ঢাকা", "গাজীপুর", "নারায়ণগঞ্জ", "নরসিংদী", "মানিকগঞ্জ", "মুন্সীগঞ্জ", "টাঙ্গাইল", "কিশোরগঞ্জ",
        "ফরিদপুর", "গোপালগঞ্জ", "মাদারীপুর", "রাজবাড়ী", "শরীয়তপুর",
        "চট্টগ্রাম", "কক্সবাজার", "কুমিল্লা", "ব্রাহ্মণবাড়িয়া", "চাঁদপুর", "লক্ষ্মীপুর", "নোয়াখালী", "ফেনী",
        "খাগড়াছড়ি", "রাঙ্গামাটি", "বান্দরবান",
        "রাজশাহী", "বগুড়া", "পাবনা", "সিরাজগঞ্জ", "নাটোর", "নওগাঁ", "চাঁপাইনবাবগঞ্জ", "জয়পুরহাট",
        "খুলনা", "যশোর", "সাতক্ষীরা", "বাগেরহাট", "নড়াইল", "মাগুরা", "ঝিনাইদহ", "কুষ্টিয়া", "চুয়াডাঙ্গা", "মেহেরপুর",
        "বরিশাল", "পটুয়াখালী", "ভোলা", "পিরোজপুর", "ঝালকাঠি", "বরগুনা",
        "সিলেট", "মৌলভীবাজার", "হবিগঞ্জ", "সুনামগঞ্জ",
        "রংপুর", "দিনাজপুর", "কুড়িগ্রাম", "গাইবান্ধা", "নীলফামারী", "লালমনিরহাট", "ঠাকুরগাঁও", "পঞ্চগড়",
        "ময়মনসিংহ", "জামালপুর", "নেত্রকোণা", "শেরপুর",
    )

    private val banglaVerbsAndForms = listOf(
        "করা", "করি", "করো", "করে", "করেন", "করছি", "করছো", "করছে", "করছেন", "করেছি", "করেছো", "করেছে", "করেছেন", "করব", "করবো", "করবে", "করবেন", "করতে", "করলে", "করলাম", "করেছিলাম",
        "যাওয়া", "যাই", "যাও", "যায়", "যান", "যাচ্ছি", "যাচ্ছো", "যাচ্ছে", "যাচ্ছেন", "গিয়েছি", "গিয়েছো", "গিয়েছে", "গিয়েছেন", "যাব", "যাবো", "যাবে", "যাবেন", "যেতে", "গেলে", "গেলাম", "গিয়েছিলাম",
        "আসা", "আসি", "আসো", "এসো", "আসে", "আসেন", "আসছি", "আসছো", "আসছে", "আসছেন", "এসেছি", "এসেছো", "এসেছে", "এসেছেন", "আসব", "আসবো", "আসবে", "আসবেন", "আসতে", "এলে", "এলাম", "এসেছিলাম",
        "খাওয়া", "খাই", "খাও", "খায়", "খান", "খাচ্ছি", "খাচ্ছো", "খাচ্ছে", "খাচ্ছেন", "খেয়েছি", "খেয়েছো", "খেয়েছে", "খেয়েছেন", "খাব", "খাবো", "খাবে", "খাবেন", "খেতে", "খেলে", "খেলাম",
        "দেখা", "দেখি", "দেখো", "দেখে", "দেখেন", "দেখছি", "দেখছো", "দেখছে", "দেখছেন", "দেখেছি", "দেখেছে", "দেখব", "দেখবো", "দেখবে", "দেখবেন", "দেখতে", "দেখলে", "দেখলাম",
        "বলা", "বলি", "বলো", "বলে", "বলেন", "বলছি", "বলছো", "বলছে", "বলছেন", "বলেছি", "বলেছে", "বলব", "বলবো", "বলবে", "বলবেন", "বলতে", "বললে", "বললাম",
        "শোনা", "শুনি", "শোনো", "শোনে", "শোনেন", "শুনছি", "শুনছে", "শুনেছি", "শুনেছে", "শুনব", "শুনবো", "শুনবে", "শুনতে", "শুনলে", "শুনলাম",
        "লেখা", "লিখি", "লিখো", "লেখে", "লিখেন", "লিখছি", "লিখছে", "লিখেছি", "লিখেছে", "লিখব", "লিখবো", "লিখবে", "লিখতে", "লিখলে", "লিখলাম",
        "পড়া", "পড়ি", "পড়ো", "পড়ে", "পড়েন", "পড়ছি", "পড়ছে", "পড়েছি", "পড়েছে", "পড়ব", "পড়বো", "পড়বে", "পড়তে", "পড়লে", "পড়লাম",
        "দেওয়া", "দিই", "দাও", "দেয়", "দেন", "দিচ্ছি", "দিচ্ছে", "দিয়েছি", "দিয়েছে", "দেব", "দেবো", "দেবে", "দেবেন", "দিতে", "দিলে", "দিলাম",
        "নেওয়া", "নিই", "নাও", "নেয়", "নেন", "নিচ্ছি", "নিচ্ছে", "নিয়েছি", "নিয়েছে", "নেব", "নেবো", "নেবে", "নেবেন", "নিতে", "নিলে", "নিলাম",
        "থাকা", "থাকি", "থাকো", "থাকে", "থাকেন", "থাকছি", "থাকছে", "থাকব", "থাকবো", "থাকবে", "থাকবেন", "থাকতে", "থাকলে", "থেকো",
        "জানা", "জানি", "জানো", "জানে", "জানেন", "জানছি", "জেনেছি", "জানব", "জানবো", "জানবে", "জানতে", "জানলে", "জানান", "জানাবেন", "জানাই",
        "বোঝা", "বুঝি", "বোঝো", "বোঝে", "বোঝেন", "বুঝছি", "বুঝেছি", "বুঝব", "বুঝবো", "বুঝতে", "বুঝলে", "বুঝলাম",
        "পাওয়া", "পাই", "পাও", "পায়", "পান", "পাচ্ছি", "পাচ্ছে", "পেয়েছি", "পেয়েছে", "পাব", "পাবো", "পাবে", "পাবেন", "পেতে", "পেলে", "পেলাম",
        "হওয়া", "হই", "হও", "হয়", "হন", "হচ্ছি", "হচ্ছে", "হয়েছি", "হয়েছে", "হব", "হবো", "হবে", "হবেন", "হতে", "হলে", "হলাম", "হয়েছিল",
        "চাওয়া", "চাই", "চাও", "চায়", "চান", "চাচ্ছি", "চাচ্ছে", "চেয়েছি", "চাইব", "চাইলে", "চাইলাম",
        "রাখা", "রাখি", "রাখো", "রাখে", "রাখেন", "রাখছি", "রেখেছি", "রাখব", "রাখবো", "রাখতে", "রাখলে",
        "বসা", "বসি", "বসো", "বসে", "বসেন", "বসছি", "বসেছি", "বসব", "বসতে", "বসলে",
        "ওঠা", "উঠি", "ওঠো", "ওঠে", "উঠছি", "উঠেছি", "উঠব", "উঠতে",
        "চলা", "চলি", "চলো", "চলে", "চলছে", "চলবে", "চলতে", "চলুক",
        "ধরা", "ধরি", "ধরো", "ধরে", "ধরছি", "ধরেছি", "ধরব", "ধরতে",
        "খোলা", "খুলি", "খোলো", "খোলে", "খুলছি", "খুলেছি", "খুলব", "খুলতে",
        "পাঠানো", "পাঠাই", "পাঠাও", "পাঠায়", "পাঠান", "পাঠাচ্ছি", "পাঠিয়েছি", "পাঠিয়েছে", "পাঠাব", "পাঠাবো", "পাঠাতে",
        "দেখানো", "দেখাই", "দেখাও", "দেখায়", "দেখান", "দেখিয়েছি", "দেখাব", "দেখাতে",
        "শেখা", "শিখি", "শেখো", "শেখে", "শিখছি", "শিখেছি", "শিখব", "শিখবো", "শিখতে", "শেখানো",
        "ভাবা", "ভাবি", "ভাবো", "ভাবে", "ভাবছি", "ভেবেছি", "ভাবব", "ভাবতে",
        "হাসা", "হাসি", "হাসো", "হাসে", "হাসছে", "হেসেছি", "হাসতে",
        "কাঁদা", "কাঁদি", "কাঁদো", "কাঁদে", "কাঁদছে", "কেঁদেছি", "কাঁদতে",
        "ঘুমানো", "ঘুমাই", "ঘুমাও", "ঘুমায়", "ঘুমাচ্ছি", "ঘুমিয়েছি", "ঘুমাব", "ঘুমাতে",
        "কেনা", "কিনি", "কেনো", "কেনে", "কিনছি", "কিনেছি", "কিনব", "কিনবো", "কিনতে",
        "বেচা", "বেচি", "বেচো", "বেচে", "বিক্রি", "কেনাকাটা",
        "খোঁজা", "খুঁজি", "খোঁজো", "খোঁজে", "খুঁজছি", "খুঁজেছি", "খুঁজব", "খুঁজতে",
        "লাগা", "লাগে", "লাগছে", "লেগেছে", "লাগবে", "লাগতে", "লাগলে",
        "পারা", "পারি", "পারো", "পারে", "পারেন", "পারছি", "পেরেছি", "পারব", "পারবো", "পারবে", "পারবেন", "পারতে", "পারলে",
        "মনে", "মনেহয়", "ভুলে", "ভুলব", "ডাকা", "ডাকি", "ডাকো", "ডাকে", "ডাকছি", "ডেকেছি",
        "কমানো", "বাড়ানো", "বানানো", "বানাই", "বানাচ্ছি", "বানিয়েছি", "বানাব", "তৈরি",
        "সাজানো", "গোছানো", "শুরু", "শেষ", "বন্ধ", "চালু", "চেষ্টা", "অপেক্ষা", "সাহায্য", "সহযোগিতা",
    )

    private val banglaDailyNounsAdjectives = listOf(
        // Pronouns, Conjunctions, Adverbs
        "আমি", "তুমি", "আপনি", "সে", "তিনি", "আমরা", "তোমরা", "আপনারা", "তারা", "ওরা", "এটা", "ওটা", "সেটা", "এগুলো", "ওগুলো", "সেগুলো",
        "আমার", "তোমার", "আপনার", "তার", "তাঁর", "আমাদের", "তোমাদের", "আপনাদের", "তাদের", "নিজের", "নিজে", "নিজেরা",
        "আমাকে", "তোমাকে", "আপনাকে", "তাকে", "তাঁকে", "আমাদেরকে", "তাদেরকে",
        "কে", "কী", "কি", "কোন", "কোনো", "কোথায়", "কখন", "কেন", "কীভাবে", "কেমন", "কত", "কয়টা", "কার", "কাকে",
        "এখানে", "সেখানে", "ওখানে", "যেখানে", "সবখানে", "চারদিকে", "ভেতরে", "বাইরে", "উপরে", "নিচে", "সামনে", "পেছনে", "পাশে", "কাছে", "দূরে", "মাঝে",
        "এখন", "তখন", "যখন", "কখনো", "সবসময়", "সর্বদা", "প্রায়ই", "মাঝেমাঝে", "হঠাৎ", "আগে", "পরে", "সাথে", "সঙ্গে", "ছাড়া", "দিয়ে", "নিয়ে", "থেকে", "পর্যন্ত", "দিকে", "প্রতি", "জন্য", "কারণে",
        "এবং", "আর", "ও", "বা", "অথবা", "কিন্তু", "তবে", "যদি", "যদিও", "তবুও", "তাহলে", "কারণ", "যেহেতু", "সুতরাং", "অর্থাৎ", "যেমন", "নাকি", "যেন",
        "হ্যাঁ", "না", "নয়", "নেই", "নাই", "ঠিক", "অবশ্যই", "নিশ্চয়ই", "সম্ভবত", "হয়তো", "একদম", "সত্যিই", "আসলে", "মূলত", "প্রকৃতপক্ষে", "শুধু", "কেবল", "মাত্র", "আরও", "খুব", "অনেক", "বেশ", "বেশি", "কম", "একটু", "অল্প", "প্রায়", "সম্পূর্ণ", "পুরো", "সব", "সবাই", "সকল", "সমস্ত", "কিছু", "কিছুই", "অন্য", "আরেক", "প্রতিটি", "প্রত্যেক",

        // Time, Days, Months, Numbers
        "সময়", "মুহূর্ত", "সেকেন্ড", "মিনিট", "ঘণ্টা", "দিন", "রাত", "সকাল", "ভোর", "দুপুর", "বিকেল", "সন্ধ্যা", "মধ্যরাত",
        "আজ", "আজকে", "আগামীকাল", "গতকাল", "পরশু", "সপ্তাহ", "মাস", "বছর", "যুগ", "শতাব্দী", "তারিখ", "ক্যালেন্ডার",
        "শনিবার", "রবিবার", "সোমবার", "মঙ্গলবার", "বুধবার", "বৃহস্পতিবার", "শুক্রবার",
        "জানুয়ারি", "ফেব্রুয়ারি", "মার্চ", "এপ্রিল", "মে", "জুন", "জুলাই", "আগস্ট", "সেপ্টেম্বর", "অক্টোবর", "নভেম্বর", "ডিসেম্বর",
        "বৈশাখ", "জ্যৈষ্ঠ", "আষাঢ়", "শ্রাবণ", "ভাদ্র", "আশ্বিন", "কার্তিক", "অগ্রহায়ণ", "পৌষ", "মাঘ", "ফাল্গুন", "চৈত্র",
        "গ্রীষ্ম", "বর্ষা", "শরৎ", "হেমন্ত", "শীত", "বসন্ত",
        "এক", "দুই", "তিন", "চার", "পাঁচ", "ছয়", "সাত", "আট", "নয়", "দশ", "বিশ", "ত্রিশ", "চল্লিশ", "পঞ্চাশ", "ষাট", "সত্তর", "আশি", "নব্বই", "শত", "হাজার", "লাখ", "কোটি", "প্রথম", "দ্বিতীয়", "তৃতীয়", "চতুর্থ", "পঞ্চম", "শেষ",

        // Family, People & Society
        "মানুষ", "ব্যক্তি", "জনগণ", "সমাজ", "পরিবার", "আত্মীয়", "বন্ধু", "বান্ধব", "সহকর্মী", "প্রতিবেশী", "অতিথি",
        "বাবা", "মা", "আব্বু", "আম্মু", "ভাই", "বোন", "আপু", "ভাইয়া", "দাদা", "দাদি", "নানা", "নানি", "চাচা", "চাচি", "মামা", "মামি", "খালা", "খালু", "ফুফু", "ফুফা", "স্বামী", "স্ত্রী", "ছেলে", "মেয়ে", "সন্তান", "শিশু", "বাচ্চা", "তরুণ", "যুবক", "বৃদ্ধ",
        "শিক্ষক", "শিক্ষিকা", "ছাত্র", "ছাত্রী", "শিক্ষার্থী", "ডাক্তার", "চিকিৎসক", "নার্স", "প্রকৌশলী", "ইঞ্জিনিয়ার", "ডেভেলপার", "প্রোগ্রামার", "ডিজাইনার", "লেখক", "কবি", "সাংবাদিক", "আইনজীবী", "বিচারক", "ব্যবসায়ী", "কৃষক", "শ্রমিক", "চালক", "পুলিশ", "সৈনিক", "কর্মকর্তা", "কর্মচারী", "পরিচালক", "সভাপতি", "সদস্য",

        // Greetings, Culture, Religion & Emotions
        "আসসালামু", "আলাইকুম", "ওয়ালাইকুম", "সালাম", "আলহামদুলিল্লাহ", "ইনশাআল্লাহ", "মাশাআল্লাহ", "সুবহানাল্লাহ", "জাযাকাল্লাহ", "আমিন", "দোয়া", "মোনাজাত", "নামাজ", "রোজা", "রমজান", "ইফতার", "সেহরি", "ঈদ", "মোবারক", "কুরবানি", "জুম্মা", "মসজিদ", "হজ", "ওমরাহ", "যাকাত",
        "নমস্কার", "আদাব", "পূজা", "মন্দির", "বড়দিন", "শুভেচ্ছা", "অভিনন্দন", "ধন্যবাদ", "স্বাগতম", "বিদায়", "শুভ", "জন্মদিন", "বিবাহ", "অনুষ্ঠান", "উৎসব", "নববর্ষ", "পহেলা", "বৈশাখ", "একুশে", "স্বাধীনতা", "বিজয়", "মুক্তিযুদ্ধ", "শহীদ", "ভাষা", "সংস্কৃতি", "ঐতিহ্য",
        "ভালোবাসা", "স্নেহ", "মায়া", "মমতা", "শ্রদ্ধা", "সম্মান", "বিশ্বাস", "আস্থা", "আশা", "স্বপ্ন", "আনন্দ", "খুশি", "সুখ", "শান্তি", "স্বস্তি", "উৎসাহ", "আগ্রহ", "গর্ব", "সাহস", "ধৈর্য", "ক্ষমা", "দয়া", "করুণা", "কৃতজ্ঞতা",
        "দুঃখ", "কষ্ট", "বেদনা", "চিন্তা", "দুশ্চিন্তা", "উদ্বেগ", "ভয়", "আতঙ্ক", "রাগ", "ক্ষোভ", "বিরক্তি", "অভিমান", "লজ্জা", "অবাক", "বিস্ময়", "আশ্চর্য", "সন্দেহ", "হতাশা", "ক্লান্তি", "অবসাদ",

        // Adjectives
        "ভালো", "ভাল", "মন্দ", "খারাপ", "সুন্দর", "চমৎকার", "দারুণ", "অসাধারণ", "অনন্য", "সেরা", "শ্রেষ্ঠ", "উত্তম", "নিখুঁত", "আধুনিক", "নতুন", "পুরোনো", "পুরাতন", "তাজা", "টাটকা",
        "বড়", "ছোট", "লম্বা", "খাটো", "উঁচু", "নিচু", "চওড়া", "সরু", "মোটা", "পাতলা", "ভারী", "হালকা", "গভীর", "প্রশস্ত", "বিশাল", "ক্ষুদ্র",
        "দ্রুত", "ধীর", "তাড়াতাড়ি", "আস্তে", "সহজ", "কঠিন", "জটিল", "সরল", "স্বাভাবিক", "অস্বাভাবিক", "সাধারণ", "বিশেষ", "গুরুত্বপূর্ণ", "জরুরি", "আবশ্যক", "প্রয়োজনীয়", "দরকারি", "অপ্রয়োজনীয়", "উপকারী", "ক্ষতিকর", "নিরাপদ", "ঝুঁকিপূর্ণ",
        "সত্য", "মিথ্যা", "সঠিক", "ভুল", "ন্যায্য", "অন্যায়", "পরিষ্কার", "নোংরা", "শুকনো", "ভেজা", "গরম", "ঠান্ডা", "উষ্ণ", "শীতল", "নরম", "শক্ত", "মসৃণ", "খসখসে",
        "মিষ্টি", "টক", "ঝাল", "তিতা", "নোনতা", "সুস্বাদু", "মজাদার", "স্বাস্থ্যকর",
        "সাদা", "কালো", "লাল", "সবুজ", "নীল", "হলুদ", "কমলা", "বেগুনি", "গোলাপি", "বাদামি", "ধূসর", "সোনালি", "রুপালি",
        "ধনী", "গরিব", "দরিদ্র", "সফল", "ব্যর্থ", "ব্যস্ত", "অবসর", "ফ্রি", "খোলা", "বন্ধ", "পূর্ণ", "খালি", "শক্তিশালী", "দুর্বল", "সুস্থ", "অসুস্থ", "বুদ্ধিমান", "দক্ষ", "অভিজ্ঞ", "বিশ্বস্ত", "আন্তরিক", "ভদ্র", "বিনয়ী", "সৎ", "দয়ালু", "সাহসী", "স্বাধীন", "মুক্ত", "নীরব", "শান্ত",

        // Home, Food, Nature & Geography
        "বাড়ি", "বাসা", "ঘর", "কক্ষ", "দরজা", "জানালা", "ছাদ", "বারান্দা", "উঠান", "রান্নাঘর", "বাথরুম", "বিছানা", "বালিশ", "টেবিল", "চেয়ার", "আলমারি", "আয়না", "আলো", "বাতি", "পাখা", "ফ্যান", "এসি", "ফ্রিজ", "টিভি", "ঘড়ি", "তালা", "চাবি", "পোশাক", "জামা", "শার্ট", "প্যান্ট", "শাড়ি", "পাঞ্জাবি", "জুতা", "ব্যাগ", "ছাতা", "চশমা",
        "খাবার", "খাদ্য", "নাস্তা", "ভাত", "রুটি", "পরোটা", "ডাল", "সবজি", "মাছ", "ইলিশ", "রুই", "কাতলা", "চিংড়ি", "শুঁটকি", "মাংস", "মুরগি", "গরু", "খাসি", "ডিম", "দুধ", "দই", "ঘি", "মাখন", "পানি", "জল", "চা", "কফি", "শরবত", "জুস", "বিরিয়ানি", "কাচ্চি", "তেহারি", "খিচুড়ি", "পোলাও", "পিঠা", "মিষ্টি", "রসগোল্লা", "সন্দেশ", "চমচম", "ফুচকা", "চটপটি", "সিঙ্গারা", "সমুচা", "জিলাপি", "হালিম", "কাবাব", "ফল", "আম", "জাম", "কাঁঠাল", "লিচু", "কলা", "পেয়ারা", "নারিকেল", "ডাব", "তরমুজ", "আনারস", "পেঁপে", "কমলা", "আপেল", "আঙুর", "খেজুর", "লবণ", "চিনি", "তেল", "মসলা", "পেঁয়াজ", "রসুন", "আদা", "মরিচ", "হলুদ",
        "প্রকৃতি", "পরিবেশ", "পৃথিবী", "বিশ্ব", "দেশ", "বাংলাদেশ", "শহর", "নগর", "গ্রাম", "রাস্তা", "সড়ক", "মহাসড়ক", "সেতু", "পদ্মা", "মেঘনা", "যমুনা", "ব্রহ্মপুত্র", "কর্ণফুলী", "সুন্দরবন", "নদী", "খাল", "বিল", "হাওর", "পুকুর", "সমুদ্র", "সাগর", "সৈকত", "পাহাড়", "পর্বত", "বন", "জঙ্গল", "মাঠ", "বাগান", "মাটি", "বালি", "পাথর",
        "আকাশ", "মেঘ", "বৃষ্টি", "ঝড়", "বাতাস", "রোদ", "সূর্য", "চাঁদ", "তারা", "রংধনু", "কুয়াশা", "শিশির", "আগুন", "ধোঁয়া", "গাছ", "পাতা", "ফুল", "গোলাপ", "শাপলা", "বেলি", "জবা", "কদম", "পাখি", "দোয়েল", "কাক", "চড়ুই", "কবুতর", "বাঘ", "হরিণ", "গরু", "ছাগল", "বিড়াল", "কুকুর",

        // Education, Tech, Business, Banking, Transport & Health
        "শিক্ষা", "বিদ্যালয়", "স্কুল", "কলেজ", "মাদ্রাসা", "বিশ্ববিদ্যালয়", "ক্লাস", "পাঠ", "বই", "খাতা", "কলম", "পেন্সিল", "পরীক্ষা", "প্রশ্ন", "উত্তর", "নম্বর", "ফলাফল", "সার্টিফিকেট", "বৃত্তি", "গবেষণা", "বিজ্ঞান", "বৈজ্ঞানিক", "গণিত", "ইতিহাস", "ভূগোল", "সাহিত্য", "কবিতা", "গল্প", "উপন্যাস", "প্রবন্ধ", "ব্যাকরণ", "বর্ণমালা", "শব্দ", "বাক্য", "অর্থ", "বানান", "জ্ঞান", "বুদ্ধি", "মেধা", "অভিজ্ঞতা", "দক্ষতা", "প্রশিক্ষণ",
        "প্রযুক্তি", "কম্পিউটার", "ল্যাপটপ", "মোবাইল", "ফোন", "স্মার্টফোন", "ট্যাবলেট", "কিবোর্ড", "মাউস", "স্ক্রিন", "ব্যাটারি", "চার্জার", "ক্যামেরা", "স্পিকার", "হেডফোন", "সফটওয়্যার", "অ্যাপ", "অ্যান্ড্রয়েড", "উইন্ডোজ", "ওয়েবসাইট", "ইন্টারনেট", "ওয়াইফাই", "নেটওয়ার্ক", "ডেটা", "তথ্য", "ফাইল", "ফোল্ডার", "ডকুমেন্ট", "ছবি", "ভিডিও", "অডিও", "গান", "বার্তা", "মেসেজ", "ইমেইল", "কল", "লিঙ্ক", "পাসওয়ার্ড", "অ্যাকাউন্ট", "লগইন", "সেটিংস", "থিম", "আপডেট", "ডাউনলোড", "আপলোড", "ব্যাকআপ", "সার্ভার", "সিকিউরিটি", "নিরাপত্তা", "গোপনীয়তা", "অফলাইন", "অনলাইন", "কোড", "প্রোগ্রাম", "সিস্টেম", "ইঞ্জিন", "সার্চ", "ভয়েস", "ক্লিপবোর্ড", "ইমোজি", "স্নিপেট",
        "কাজ", "চাকরি", "অফিস", "কোম্পানি", "প্রতিষ্ঠান", "সংগঠন", "ব্যবসা", "বাণিজ্য", "উদ্যোক্তা", "প্রজেক্ট", "মিটিং", "রিপোর্ট", "পরিকল্পনা", "উদ্দেশ্য", "লক্ষ্য", "সিদ্ধান্ত", "প্রস্তাব", "চুক্তি", "দায়িত্ব", "কর্তব্য", "নিয়ম", "শৃঙ্খলা", "আইন", "সংবিধান", "সরকার", "প্রশাসন", "নির্বাচন", "সংবাদ", "খবর", "পত্রিকা", "মাধ্যম", "উন্নয়ন", "উন্নতি", "অগ্রগতি", "অর্থনীতি", "বাজার", "দোকান", "মার্কেট", "পণ্য", "সেবা", "মান", "দাম", "মূল্য", "ছাড়", "বিল", "রসিদ", "অর্ডার", "ডেলিভারি", "টাকা", "পয়সা", "বেতন", "বোনাস", "আয়", "ব্যয়", "লাভ", "ক্ষতি", "হিসাব", "বাজেট", "ব্যাংক", "চেক", "কার্ড", "বিকাশ", "নগদ", "রকেট", "ক্যাশ", "লেনদেন", "পেমেন্ট", "ঋণ", "সঞ্চয়", "বিনিয়োগ", "কর",
        "গাড়ি", "বাস", "ট্রেন", "মেট্রোরেল", "রিকশা", "অটো", "সিএনজি", "মোটরসাইকেল", "সাইকেল", "নৌকা", "লঞ্চ", "জাহাজ", "বিমান", "ফ্লাইট", "টিকিট", "স্টেশন", "টার্মিনাল", "বিমানবন্দর", "ভ্রমণ", "যাত্রা", "যানজট", "ঠিকানা", "অবস্থান", "মানচিত্র",
        "স্বাস্থ্য", "শরীর", "মন", "মাথা", "চোখ", "কান", "নাক", "মুখ", "দাঁত", "হাত", "পা", "বুক", "পেট", "হৃদয়", "রক্ত", "জ্বর", "সর্দি", "কাশি", "ব্যথা", "রোগ", "অসুখ", "চিকিৎসা", "ওষুধ", "হাসপাতাল", "ক্লিনিক", "ফার্মেসি", "রোগী", "ব্যায়াম", "বিশ্রাম", "ঘুম", "পুষ্টি",
        "খেলা", "ক্রিকেট", "ফুটবল", "ব্যাডমিন্টন", "দাবা", "দল", "খেলোয়াড়", "মাঠ", "স্টেডিয়াম", "গোল", "রান", "উইকেট", "জয়", "পরাজয়", "প্রতিযোগিতা", "পুরস্কার",
        "সমস্যা", "সমাধান", "কারণ", "ফলাফল", "উদাহরণ", "পার্থক্য", "তুলনা", "সম্পর্ক", "যোগাযোগ", "আলোচনা", "বিতর্ক", "মতামত", "পরামর্শ", "অনুরোধ", "অভিযোগ", "সতর্কতা", "ঘোষণা", "বিজ্ঞপ্তি", "তালিকা", "সংখ্যা", "পরিমাণ", "অনুপাত", "শতাংশ", "গড়", "মোট",
        "র‍্যাম", "র‍্যাংক", "র‍্যাব", "র‍্যালি", "সৌন্দর্য", "তত্ত্ব", "অঞ্জলি", "কৃষ্ণ", "বর্ণনা", "ব্যাখ্যা", "বিশ্লেষণ", "সংরক্ষণ", "সংশোধন", "সম্পাদনা", "প্রকাশনা", "অভিবাদন", "স্বাক্ষর", "পরিচয়", "পরিচয়পত্র", "পাসপোর্ট", "ভিসা", "আবেদন", "অনুমোদন", "নিবন্ধন", "সদস্যপদ",
    )

    private val banglaCommonInflectionSuffixes = listOf("গুলো", "দের", "এর", "তে", "কে", "টা", "টি", "ও", "ই")
    private val banglaInflectableRoots = listOf(
        "বই", "খাতা", "কলম", "ফোন", "ছবি", "গান", "কথা", "কাজ", "দিন", "রাত", "সময়", "মানুষ", "বন্ধু", "ভাই", "বোন",
        "বাড়ি", "ঘর", "শহর", "গ্রাম", "দেশ", "রাস্তা", "গাড়ি", "বাজার", "দোকান", "অফিস", "স্কুল", "কলেজ", "খাবার",
        "ফল", "ফুল", "গাছ", "নদী", "পাহাড়", "আকাশ", "বৃষ্টি", "সমস্যা", "সমাধান", "প্রশ্ন", "উত্তর", "খবর", "বার্তা",
        "ফাইল", "অ্যাপ", "কিবোর্ড", "থিম", "টাকা", "দাম", "বিল", "অর্ডার", "টিকিট", "স্বপ্ন", "আশা", "ভালোবাসা", "দুঃখ",
        "আনন্দ", "পরীক্ষা", "ফলাফল", "শিক্ষা", "চাকরি", "ব্যবসা", "ব্যাংক", "হাসপাতাল", "ওষুধ", "খেলা", "দল",
    )

    private val englishCoreWords = listOf(
        // Top everyday English vocabulary (~950 clean-room words)
        "the", "be", "to", "of", "and", "a", "in", "that", "have", "i", "it", "for", "not", "on", "with", "he", "as", "you", "do", "at",
        "this", "but", "his", "by", "from", "they", "we", "say", "her", "she", "or", "an", "will", "my", "one", "all", "would", "there", "their", "what",
        "so", "up", "out", "if", "about", "who", "get", "which", "go", "me", "when", "make", "can", "like", "time", "no", "just", "him", "know", "take",
        "people", "into", "year", "your", "good", "some", "could", "them", "see", "other", "than", "then", "now", "look", "only", "come", "its", "over", "think", "also",
        "back", "after", "use", "two", "how", "our", "work", "first", "well", "way", "even", "new", "want", "because", "any", "these", "give", "day", "most", "us",
        "hello", "hi", "hey", "thanks", "thank", "please", "sorry", "excuse", "welcome", "goodbye", "bye", "okay", "ok", "yes", "yeah", "nope", "sure", "fine", "great", "awesome",
        "nice", "cool", "amazing", "wonderful", "perfect", "excellent", "fantastic", "happy", "glad", "sad", "angry", "tired", "busy", "free", "ready", "late", "early", "soon", "later", "always",
        "never", "sometimes", "often", "usually", "maybe", "perhaps", "probably", "definitely", "really", "very", "quite", "pretty", "too", "much", "many", "more", "less", "few", "little", "enough",
        "morning", "afternoon", "evening", "night", "today", "tomorrow", "yesterday", "tonight", "week", "weekend", "month", "season", "minute", "hour", "second", "moment", "today", "daily", "weekly", "monthly",
        "monday", "tuesday", "wednesday", "thursday", "friday", "saturday", "sunday", "january", "february", "march", "april", "may", "june", "july", "august", "september", "october", "november", "december",
        "home", "house", "room", "door", "window", "kitchen", "bed", "table", "chair", "light", "water", "food", "rice", "fish", "meat", "chicken", "egg", "milk", "tea", "coffee",
        "bread", "fruit", "mango", "banana", "apple", "orange", "cake", "sweet", "sugar", "salt", "lunch", "dinner", "breakfast", "snack", "drink", "juice", "hotel", "restaurant", "shop", "market",
        "family", "father", "mother", "dad", "mom", "brother", "sister", "son", "daughter", "child", "children", "baby", "friend", "friends", "husband", "wife", "uncle", "aunt", "cousin", "neighbor",
        "man", "woman", "boy", "girl", "person", "everyone", "someone", "anyone", "nobody", "team", "group", "member", "leader", "manager", "director", "boss", "client", "customer", "user", "guest",
        "teacher", "student", "doctor", "nurse", "engineer", "developer", "designer", "writer", "lawyer", "driver", "police", "officer", "worker", "farmer", "artist", "player", "singer", "actor", "coach", "admin",
        "school", "college", "university", "class", "course", "lesson", "subject", "book", "books", "page", "note", "notes", "pen", "paper", "exam", "test", "quiz", "grade", "marks", "result",
        "degree", "study", "learn", "learning", "teach", "teaching", "read", "reading", "write", "writing", "speak", "speaking", "listen", "listening", "language", "english", "bangla", "bengali", "word", "sentence",
        "office", "company", "business", "startup", "agency", "project", "task", "tasks", "plan", "planning", "goal", "target", "meeting", "call", "zoom", "schedule", "deadline", "report", "review", "feedback",
        "proposal", "contract", "invoice", "receipt", "budget", "salary", "bonus", "income", "expense", "profit", "loss", "tax", "bank", "banking", "account", "balance", "card", "cash", "payment", "transfer",
        "order", "orders", "delivery", "shipping", "product", "products", "service", "services", "price", "cost", "discount", "offer", "deal", "sale", "buy", "sell", "purchase", "refund", "return", "warranty",
        "phone", "mobile", "smartphone", "tablet", "laptop", "computer", "desktop", "monitor", "screen", "keyboard", "mouse", "battery", "charger", "cable", "camera", "speaker", "headphone", "mic", "microphone", "printer",
        "app", "apps", "application", "software", "program", "system", "android", "windows", "macos", "linux", "ios", "web", "website", "browser", "chrome", "firefox", "google", "github", "gmail", "youtube",
        "whatsapp", "messenger", "facebook", "telegram", "instagram", "linkedin", "twitter", "slack", "discord", "notion", "figma", "vercel", "firebase", "kotlin", "java", "python", "javascript", "typescript", "flutter", "react",
        "code", "coding", "commit", "branch", "merge", "pull", "push", "release", "build", "debug", "error", "bug", "fix", "issue", "feature", "update", "upgrade", "version", "install", "uninstall",
        "download", "upload", "backup", "restore", "export", "import", "sync", "offline", "online", "internet", "wifi", "network", "data", "database", "server", "cloud", "local", "storage", "memory", "cache",
        "file", "files", "folder", "document", "pdf", "image", "photo", "picture", "video", "audio", "music", "song", "link", "url", "email", "mail", "inbox", "message", "messages", "chat",
        "password", "passcode", "pin", "otp", "login", "logout", "signin", "signup", "register", "profile", "settings", "config", "theme", "dark", "light", "color", "font", "size", "layout", "design",
        "privacy", "private", "security", "secure", "safe", "safety", "trust", "verified", "permission", "permissions", "incognito", "clipboard", "snippet", "snippets", "emoji", "voice", "typing", "phonetic", "kothakey", "dictionary",
        "city", "town", "village", "country", "world", "earth", "bangladesh", "dhaka", "chittagong", "chattogram", "sylhet", "rajshahi", "khulna", "barisal", "rangpur", "mymensingh", "cumilla", "gazipur", "narayanganj", "coxsbazar",
        "street", "road", "highway", "bridge", "station", "airport", "port", "park", "garden", "beach", "river", "sea", "ocean", "mountain", "hill", "forest", "island", "weather", "rain", "storm",
        "wind", "cloud", "sun", "sunny", "moon", "star", "sky", "hot", "warm", "cold", "cool", "winter", "summer", "spring", "autumn", "nature", "tree", "flower", "bird", "animal",
        "car", "bus", "train", "metro", "bike", "bicycle", "motorcycle", "taxi", "rickshaw", "boat", "ship", "plane", "flight", "ticket", "travel", "trip", "tour", "journey", "traffic", "map",
        "location", "address", "direction", "north", "south", "east", "west", "left", "right", "front", "back", "top", "bottom", "center", "middle", "inside", "outside", "near", "far", "here",
        "health", "healthy", "hospital", "clinic", "pharmacy", "medicine", "doctor", "patient", "pain", "fever", "cold", "cough", "headache", "sleep", "rest", "exercise", "gym", "walk", "run", "body",
        "heart", "mind", "brain", "head", "eye", "eyes", "hand", "hands", "face", "smile", "laugh", "cry", "love", "care", "hope", "dream", "peace", "joy", "luck", "wish",
        "birthday", "wedding", "party", "festival", "holiday", "eid", "ramadan", "puja", "congrats", "congratulations", "celebrate", "gift", "present", "surprise", "prayer", "bless", "blessing", "respect", "support", "help",
        "sport", "sports", "game", "games", "cricket", "football", "soccer", "tennis", "badminton", "chess", "match", "score", "win", "winner", "lose", "draw", "champion", "trophy", "medal", "stadium",
        "start", "begin", "open", "close", "stop", "finish", "end", "continue", "keep", "hold", "wait", "stay", "leave", "arrive", "reach", "move", "turn", "change", "switch", "toggle",
        "add", "create", "build", "make", "edit", "modify", "remove", "delete", "clear", "reset", "save", "load", "copy", "paste", "cut", "undo", "redo", "select", "choose", "pick",
        "find", "search", "filter", "sort", "check", "verify", "confirm", "approve", "reject", "accept", "cancel", "submit", "send", "receive", "share", "reply", "forward", "post", "comment", "follow",
        "show", "hide", "view", "watch", "play", "pause", "record", "capture", "print", "scan", "connect", "disconnect", "enable", "disable", "lock", "unlock", "allow", "block", "skip", "retry",
        "ask", "answer", "question", "problem", "solution", "idea", "reason", "cause", "effect", "fact", "truth", "story", "news", "article", "guide", "manual", "rule", "rules", "policy", "terms",
        "number", "count", "total", "average", "percent", "amount", "quantity", "weight", "height", "width", "length", "speed", "rate", "level", "rank", "score", "step", "phase", "stage", "part",
        "big", "large", "huge", "small", "tiny", "short", "long", "tall", "high", "low", "wide", "narrow", "fast", "quick", "slow", "easy", "simple", "hard", "difficult", "complex",
        "clean", "clear", "bright", "smooth", "sharp", "soft", "strong", "weak", "heavy", "fresh", "old", "young", "modern", "classic", "smart", "clever", "kind", "honest", "true", "false",
        "wrong", "real", "fake", "full", "empty", "same", "different", "similar", "special", "common", "normal", "regular", "extra", "super", "ultra", "pro", "lite", "mini", "max", "best",
        "better", "worse", "worst", "important", "urgent", "necessary", "useful", "helpful", "ready", "available", "possible", "impossible", "certain", "exact", "direct", "public", "open", "free", "paid", "complete",
    )

    fun buildSeedEntries(): List<BinaryLexiconWord> {
        val seenBn = LinkedHashMap<String, Int>()
        fun addBn(word: String, freq: Int) {
            val norm = BanglaUnicodeNormalizer.normalize(word.trim())
            if (norm.isNotEmpty()) {
                val prev = seenBn[norm] ?: 0
                if (freq > prev) seenBn[norm] = freq
            }
        }

        banglaDailyNounsAdjectives.forEachIndexed { idx, w -> addBn(w, (950 - (idx / 2)).coerceAtLeast(300)) }
        banglaVerbsAndForms.forEachIndexed { idx, w -> addBn(w, (930 - (idx / 2)).coerceAtLeast(320)) }
        banglaDistricts64.forEachIndexed { idx, w -> addBn(w, (880 - idx).coerceAtLeast(700)) }

        // Add clean-room inflected forms of high-frequency Bangla roots
        for (root in banglaInflectableRoots) {
            for (suffix in banglaCommonInflectionSuffixes) {
                addBn(root + suffix, 520)
            }
        }

        val seenEn = LinkedHashMap<String, Int>()
        englishCoreWords.forEachIndexed { idx, raw ->
            val lower = raw.trim().lowercase()
            if (lower.isNotEmpty() && !seenEn.containsKey(lower)) {
                seenEn[lower] = (980 - (idx / 2)).coerceAtLeast(250)
            }
        }

        val out = ArrayList<BinaryLexiconWord>(seenBn.size + seenEn.size)
        seenBn.forEach { (w, f) -> out += BinaryLexiconWord(w, f, isEnglish = false) }
        seenEn.forEach { (w, f) -> out += BinaryLexiconWord(w, f, isEnglish = true) }
        return out
    }

    @JvmStatic
    fun main(args: Array<String>) {
        val outPath = args.firstOrNull() ?: "ime-service/src/main/assets/kothakey_lexicon.kklx"
        val entries = buildSeedEntries()
        val bytes = KothaKeyBinaryLexicon.encode(entries)
        require(bytes.size <= KothaKeyBinaryLexicon.MAX_RECOMMENDED_BYTES) {
            "Lexicon exceeded 2.5 MB budget: ${bytes.size}"
        }
        val outFile = File(outPath)
        outFile.parentFile?.mkdirs()
        outFile.writeBytes(bytes)
        val bnCount = entries.count { !it.isEnglish }
        val enCount = entries.count { it.isEnglish }
        println("GENERATED_KKLX path=${outFile.absolutePath} total=${entries.size} bn=$bnCount en=$enCount bytes=${bytes.size}")
    }
}
