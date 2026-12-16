package com.wael.tvlauncher

class DetailActivity : WebModalActivity() {
    override val modalParam: String
        get() = when (intent.getStringExtra("type")) {
            "quran" -> "mushaf"
            "hadith" -> "hadith"
            "radio" -> "settings"
            else -> "settings"
        }
}