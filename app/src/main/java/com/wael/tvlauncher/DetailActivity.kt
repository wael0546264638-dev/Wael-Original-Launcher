package com.wael.tvlauncher

class DetailActivity : WebModalActivity() {
    override val modalParam: String
        get() {
            val raw = intent.getStringExtra("panel")
                ?: intent.getStringExtra("type")
                ?: "prayer"
            return when (raw) {
                "quran" -> "mushaf"
                "hadith" -> "hadith"
                "adhkar" -> "adhkar"
                "radio" -> "radio"
                "prayer", "prayers" -> "prayer"
                "weather", "news", "worldNews", "localNews", "techNews",
                "standings", "matches", "sacred", "notes", "birthdays",
                "islamicEvents", "nationalEvents", "globalEvents", "apps" -> raw
                else -> "prayer"
            }
        }
}