package com.wael.tvlauncher.shared

import android.content.Context
import android.content.SharedPreferences

/**
 * Unified settings store (Config / SharedPreferences) for the 17 settings sections.
 * Holds every preference key extracted from the web layer with its default value,
 * plus type-safe readers that never crash on Int/Float/Long/String mismatches.
 */
object SettingsStore {
    const val PREFS_NAME = "mihwar_settings"
    const val WEB_PREFS_NAME = "mihwar_web_prefs"
    const val KEY_WEB_PREFS_JSON = "__web_prefs_json"
    const val KEY_DOCK_CONFIGURED = "__dock_configured"

    private val NATIVE_PROTECTED_WEB_KEYS = setOf(
        "dockOrder",
        "dockFavorites",
        "dockSortByUsage",
        "appLaunchCounts",
        "isHomeSetupCompleted",
        "autoUpdateCheck",
        "lastUpdateCheckMs",
        "updateAvailableVersion",
        "updateAvailableUrl",
        "updateAvailableName",
        "updateAvailableNotes",
        KEY_DOCK_CONFIGURED,
        KEY_WEB_PREFS_JSON
    )

    // Preference keys (mirroring the web defaults in src/main.js loadPreferences).
    const val KEY_CITYID = "cityId"
    const val KEY_LOCATION = "location"
    const val KEY_DRAFTCOUNTRYCODE = "draftCountryCode"
    const val KEY_LOCATIONSEARCHQUERY = "locationSearchQuery"
    const val KEY_LOCATIONSEARCHRESULTS = "locationSearchResults"
    const val KEY_LOCATIONSEARCHING = "locationSearching"
    const val KEY_LOCATIONSEARCHDONE = "locationSearchDone"
    const val KEY_LOCATIONDETECTING = "locationDetecting"
    const val KEY_LOCATIONSTATUSTEXT = "locationStatusText"
    const val KEY_WALLPAPERIDX = "wallpaperIdx"
    const val KEY_WALLPAPERROTATEMINUTES = "wallpaperRotateMinutes"
    const val KEY_AUTOROTATEWALLPAPERS = "autoRotateWallpapers"
    const val KEY_WALLPAPERTRANSITION = "wallpaperTransition"
    const val KEY_CUSTOMWALLPAPERS = "customWallpapers"
    const val KEY_WALLPAPER_SOURCE = "wallpaperSource"
    const val KEY_WALLPAPER_SEEN_URLS = "wallpaperSeenUrls"
    const val KEY_WALLPAPER_AUTOREFILL = "wallpaperAutoRefill"
    const val KEY_WALLPAPER_REDDIT_AFTER = "wallpaperRedditAfter"
    const val KEY_THEMECOLORMODE = "themeColorMode"
    const val KEY_TICKERADAPTIVECOLOR = "tickerAdaptiveColor"
    const val KEY_COLORPULLDEGREE = "colorPullDegree"
    const val KEY_CUSTOMCOLORHEX = "customColorHex"
    const val KEY_CLOCKNUMERALS = "clockNumerals"
    const val KEY_CLOCKSTYLE = "clockStyle"
    const val KEY_CLOCKADAPTIVECOLOR = "clockAdaptiveColor"
    const val KEY_CLOCKGRADIENTDIRECTION = "clockGradientDirection"
    const val KEY_CLOCKMINUTEPULSE = "clockMinutePulse"
    const val KEY_ACTIVETABIDX = "activeTabIdx"
    const val KEY_TABORDER = "tabOrder"
    const val KEY_ENABLEDTABS = "enabledTabs"
    const val KEY_CARDROTATESECONDS = "cardRotateSeconds"
    const val KEY_CARDSCALE = "cardScale"
    const val KEY_CARDALPHA = "cardAlpha"
    const val KEY_CARDNOBLUR = "cardNoBlur"
    const val KEY_SAFEPACKMODE = "safePackMode"
    const val KEY_BALANCEDPACKMODE = "balancedPackMode"
    const val KEY_PERFPACKMODE = "perfPackMode"
    const val KEY_PROMODE = "proMode"
    const val KEY_EXPERIMENTALMODE = "experimentalMode"
    const val KEY_SIMPLELISTMODE = "simpleListMode"
    const val KEY_GRIDLISTMODE = "gridListMode"
    const val KEY_ICONMOTIONHOME = "iconMotionHome"
    const val KEY_ICONMOTIONCARD = "iconMotionCard"
    const val KEY_ICONMOTIONSS = "iconMotionSs"
    const val KEY_PROLISTMODE = "proListMode"
    const val KEY_EXPSHOWAPPNAMES = "expShowAppNames"
    const val KEY_EXPCARDSCALE = "expCardScale"
    const val KEY_EXPCARDGAP = "expCardGap"
    const val KEY_EXPCARDRADIUS = "expCardRadius"
    const val KEY_EXPCARDALPHA = "expCardAlpha"
    const val KEY_EXPFOCUSEFFECT = "expFocusEffect"
    const val KEY_EXPGLOWSHAPE = "expGlowShape"
    const val KEY_EXPGLOWSPREAD = "expGlowSpread"
    const val KEY_EXPGLOWCOLORMODE = "expGlowColorMode"
    const val KEY_EXPGLOWOPACITY = "expGlowOpacity"
    const val KEY_EXPAPPHIDDEN = "expAppHidden"
    const val KEY_CUSTOMTICKERFAST = "customTickerFast"
    const val KEY_CUSTOMPERF = "customPerf"
    const val KEY_PERFLABMODE = "perfLabMode"
    const val KEY_PERFLABHUD = "perfLabHud"
    const val KEY_PERFLABPREVMODES = "perfLabPrevModes"
    const val KEY_LABNOBLUR = "labNoBlur"
    const val KEY_LABNOSHADOW = "labNoShadow"
    const val KEY_LABNOFOCUSSHADOWANIM = "labNoFocusShadowAnim"
    const val KEY_LABNOFILTER = "labNoFilter"
    const val KEY_LABNOMOTION = "labNoMotion"
    const val KEY_LABNOANIM = "labNoAnim"
    const val KEY_CARDGLOW = "cardGlow"
    const val KEY_CARDLIGHT = "cardLight"
    const val KEY_CARDFRAME = "cardFrame"
    const val KEY_SHOWMAINCARD = "showMainCard"
    const val KEY_PHOTOCARDMODEHOME = "photoCardModeHome"
    const val KEY_PHOTOCARDMODESS = "photoCardModeSs"
    const val KEY_PHOTOCARDINTERVALSEC = "photoCardIntervalSec"
    const val KEY_PHOTOCARDSHOWDOTS = "photoCardShowDots"
    const val KEY_PHOTOCARDSHOWPROGRESS = "photoCardShowProgress"
    const val KEY_PHOTOCARDFIT = "photoCardFit"
    const val KEY_PHOTOCARDTRANSITION = "photoCardTransition"
    const val KEY_PHOTOCARDIMAGES = "photoCardImages"
    const val KEY_PHOTOCARDINDEX = "photoCardIndex"
    const val KEY_PHOTOCARDSIZE = "photoCardSize"
    const val KEY_PHOTOCARDSIZESS = "photoCardSizeSs"
    const val KEY_DETAILTABSENABLED = "detailTabsEnabled"
    const val KEY_DETAILTABSORDER = "detailTabsOrder"
    const val KEY_DETAILAUTOSWITCH = "detailAutoSwitch"
    const val KEY_DETAILROTATESECONDS = "detailRotateSeconds"
    const val KEY_UISOUNDSENABLED = "uiSoundsEnabled"
    const val KEY_UISOUNDSMENU = "uiSoundsMenu"
    const val KEY_UISOUNDSTOPBAR = "uiSoundsTopbar"
    const val KEY_UISOUNDSAPPS = "uiSoundsApps"
    const val KEY_SWAPCENTERSTAGE = "swapCenterStage"
    const val KEY_NOTESTASKS = "notesTasks"
    const val KEY_BIRTHDAYS = "birthdays"
    const val KEY_SELECTEDNEWSSOURCES = "selectedNewsSources"
    const val KEY_SHOWADDNOTEFORM = "showAddNoteForm"
    const val KEY_SHOWADDBIRTHDAYFORM = "showAddBirthdayForm"
    const val KEY_DRAFTNOTETEXT = "draftNoteText"
    const val KEY_DRAFTNOTEKIND = "draftNoteKind"
    const val KEY_DRAFTBDNAME = "draftBdName"
    const val KEY_DRAFTBDDAY = "draftBdDay"
    const val KEY_DRAFTBDMONTH = "draftBdMonth"
    const val KEY_NEWSCATEGORYIDX = "newsCategoryIdx"
    const val KEY_NEWSARTICLEIDX = "newsArticleIdx"
    const val KEY_LEAGUEID = "leagueId"
    const val KEY_FAVORITETEAM = "favoriteTeam"
    const val KEY_SACREDIDX = "sacredIdx"
    const val KEY_HADITHMODALIDX = "hadithModalIdx"
    const val KEY_HADITHTOPICFILTER = "hadithTopicFilter"
    const val KEY_HADITHSOURCEFILTER = "hadithSourceFilter"
    const val KEY_HADITHFAVORITESONLY = "hadithFavoritesOnly"
    const val KEY_HADITHSEARCHOPEN = "hadithSearchOpen"
    const val KEY_HADITHSEARCHQUERY = "hadithSearchQuery"
    const val KEY_SELECTEDHADITHID = "selectedHadithId"
    const val KEY_FAVORITEHADITHIDS = "favoriteHadithIds"
    const val KEY_ACTIVESURAHNUM = "activeSurahNum"
    const val KEY_MUSHAFBOOKMARKSURAH = "mushafBookmarkSurah"
    const val KEY_MUSHAFBOOKMARKAYAH = "mushafBookmarkAyah"
    const val KEY_MUSHAFSIDEBARMODE = "mushafSidebarMode"
    const val KEY_MUSHAFFULLSCREEN = "mushafFullscreen"
    const val KEY_MUSHAFSEARCHOPEN = "mushafSearchOpen"
    const val KEY_MUSHAFSEARCHQUERY = "mushafSearchQuery"
    const val KEY_MUSHAFRECITERID = "mushafReciterId"
    const val KEY_MUSHAFAUTONEXT = "mushafAutoNext"
    const val KEY_FONTUI = "fontUi"
    const val KEY_FONTSACRED = "fontSacred"
    const val KEY_FONTCLOCK = "fontClock"
    const val KEY_FONTSCALE = "fontScale"
    const val KEY_FONTWEIGHTMODE = "fontWeightMode"
    const val KEY_RADIOSTATIONID = "radioStationId"
    const val KEY_RADIOPLAYING = "radioPlaying"
    const val KEY_RADIOVOLUME = "radioVolume"
    const val KEY_RADIOPLAYBACKSCOPE = "radioPlaybackScope"
    const val KEY_RADIOCATALOGTAB = "radioCatalogTab"
    const val KEY_RADIOSEARCHQUERY = "radioSearchQuery"
    const val KEY_FAVORITERADIOIDS = "favoriteRadioIds"
    const val KEY_CUSTOMRADIOSTATIONS = "customRadioStations"
    const val KEY_DRAFTCUSTOMRADIONAME = "draftCustomRadioName"
    const val KEY_DRAFTCUSTOMRADIOURL = "draftCustomRadioUrl"
    const val KEY_ADHANENABLED = "adhanEnabled"
    const val KEY_ADHANSCOPE = "adhanScope"
    const val KEY_ADHANAUTOPLAY = "adhanAutoPlay"
    const val KEY_ADHANPLAYMODE = "adhanPlayMode"
    const val KEY_ADHANSNIPPETSECONDS = "adhanSnippetSeconds"
    const val KEY_ADHANREMINDERENABLED = "adhanReminderEnabled"
    const val KEY_ADHANREMINDERMINUTES = "adhanReminderMinutes"
    const val KEY_ADHANREMINDERSOUND = "adhanReminderSound"
    const val KEY_ADHANDUAENABLED = "adhanDuaEnabled"
    const val KEY_ADHANVOLUME = "adhanVolume"
    const val KEY_ADHANDUCKLEVEL = "adhanDuckLevel"
    const val KEY_SELECTEDADHANID = "selectedAdhanId"
    const val KEY_SELECTEDFAJRADHANID = "selectedFajrAdhanId"
    const val KEY_PRAYERMETHOD = "prayerMethod"
    const val KEY_PRAYEROFFSETS = "prayerOffsets"
    const val KEY_ADHANPRAYERS = "adhanPrayers"
    const val KEY_ADHANPRAYERMODES = "adhanPrayerModes"
    const val KEY_ADHANHISTORYLOG = "adhanHistoryLog"
    const val KEY_ADHANSUBPANEL = "adhanSubPanel"
    const val KEY_SCREENDIM = "screenDim"
    const val KEY_USE24HOURCLOCK = "use24HourClock"
    const val KEY_SHOWWIFIBADGE = "showWifiBadge"
    const val KEY_SHOWTOPWEATHER = "showTopWeather"
    const val KEY_TOPBARALPHA = "topbarAlpha"
    const val KEY_TOPBARSCALE = "topbarScale"
    const val KEY_TOOLSPINNEDOPEN = "toolsPinnedOpen"
    const val KEY_TOPBARCIRCULARMODE = "topbarCircularMode"
    const val KEY_TOPBARSWAPPEDSIDES = "topbarSwappedSides"
    const val KEY_TOPBARORDER = "topBarOrder"
    const val KEY_TOOLSORDER = "toolsOrder"
    const val KEY_HIDDENTOPIDS = "hiddenTopIds"
    const val KEY_MODALVEILMODE = "modalVeilMode"
    const val KEY_MODALAUTOROTATE = "modalAutoRotate"
    const val KEY_MODALROTATESECONDS = "modalRotateSeconds"
    const val KEY_MODALORDER = "modalOrder"
    const val KEY_HIDDENMODALIDS = "hiddenModalIds"
    const val KEY_SHOWNAVHINTS = "showNavHints"
    const val KEY_SHOWAPPDOCK = "showAppDock"
    const val KEY_OPENAPPSGRIDONDOCKDOWN = "openAppsGridOnDockDown"
    const val KEY_APPSGRIDVISIBLE = "appsGridVisible"
    const val KEY_APPSSEARCHQUERY = "appsSearchQuery"
    const val KEY_CUSTOMAPPS = "customApps"
    const val KEY_APPOPTIONSID = "appOptionsId"
    const val KEY_ENABLEDAPPIDS = "enabledAppIds"
    const val KEY_DOCKORDER = "dockOrder"
    const val KEY_DOCKSCALE = "dockScale"
    const val KEY_DOCKSPACING = "dockSpacing"
    const val KEY_DOCKFOCUSSCALE = "dockFocusScale"
    const val KEY_DOCKGLOW = "dockGlow"
    const val KEY_DOCKGLOWINTENSITY = "dockGlowIntensity"
    const val KEY_DOCKGLOWCOLORMODE = "dockGlowColorMode"
    const val KEY_DOCKGLOWCOLORHEX = "dockGlowColorHex"
    const val KEY_DOCKGLOWSTYLE = "dockGlowStyle"
    const val KEY_DOCKBORDERWIDTH = "dockBorderWidth"
    const val KEY_DOCKRIPPLE = "dockRipple"
    const val KEY_WEATHERADAPTIVEBORDER = "weatherAdaptiveBorder"
    const val KEY_WEATHERBORDERTHICKNESS = "weatherBorderThickness"
    const val KEY_WEATHERBGALPHA = "weatherBgAlpha"
    const val KEY_SSWEATHERBORDERWIDTH = "ssWeatherBorderWidth"
    const val KEY_SSWEATHERBGALPHA = "ssWeatherBgAlpha"
    const val KEY_SSCLOCKGRADIENTDIRECTION = "ssClockGradientDirection"
    const val KEY_WEATHERICONMOTION = "weatherIconMotion"
    const val KEY_DOCKBGALPHA = "dockBgAlpha"
    const val KEY_DOCKSHAPE = "dockShape"
    const val KEY_DOCKROUNDNESS = "dockRoundness"
    const val KEY_DOCKSORTBYUSAGE = "dockSortByUsage"
    const val KEY_DRAFTCUSTOMAPPNAME = "draftCustomAppName"
    const val KEY_DRAFTCUSTOMAPPICON = "draftCustomAppIcon"
    const val KEY_DRAFTCUSTOMAPPCOLOR = "draftCustomAppColor"
    const val KEY_SHOWCOMPACTBAR = "showCompactBar"
    const val KEY_COMPACTBARALPHA = "compactBarAlpha"
    const val KEY_COMPACTBARNOBLUR = "compactBarNoBlur"
    const val KEY_COMPACTBARGLASS = "compactBarGlass"
    const val KEY_COMPACTBARSTYLE = "compactBarStyle"
    const val KEY_COMPACTBARCOLORPULL = "compactBarColorPull"
    const val KEY_COMPACTBARSLOTS = "compactBarSlots"
    const val KEY_COMPACTBARDIVIDERS = "compactBarDividers"
    const val KEY_SHOWCOMPACTPRAYER = "showCompactPrayer"
    const val KEY_SHOWCOMPACTOCCASION = "showCompactOccasion"
    const val KEY_SHOWCOMPACTMATCH = "showCompactMatch"
    const val KEY_SHOWTICKERBAR = "showTickerBar"
    const val KEY_TICKERSPEED = "tickerSpeed"
    const val KEY_TICKERALPHA = "tickerAlpha"
    const val KEY_TICKERSCALE = "tickerScale"
    const val KEY_TICKERNOBLUR = "tickerNoBlur"
    const val KEY_TICKERCOLORPULL = "tickerColorPull"
    const val KEY_TICKERSECTIONS = "tickerSections"
    const val KEY_FOREXITEMS = "forexItems"
    const val KEY_DRAFTFOREXBASE = "draftForexBase"
    const val KEY_DRAFTFOREXQUOTE = "draftForexQuote"
    const val KEY_SETTINGSSECTIONIDX = "settingsSectionIdx"
    const val KEY_SETTINGSVIEW = "settingsView"
    const val KEY_SETTINGSGROUPIDX = "settingsGroupIdx"
    const val KEY_SETTINGSGROUPSEC = "settingsGroupSec"
    const val KEY_SETTINGSLASTGROUP = "settingsLastGroup"
    const val KEY_ONBOARDINGDONE = "onboardingDone"
    const val KEY_ONBOARDING_SKIPPED = "onboardingSkipped"
    const val KEY_ONBOARDINGSTEP = "onboardingStep"
    const val KEY_NOTIFICATIONSENABLED = "notificationsEnabled"
    const val KEY_NOTIFTASKS = "notifTasks"
    const val KEY_NOTIFBIRTHDAYS = "notifBirthdays"
    const val KEY_NOTIFNATIONAL = "notifNational"
    const val KEY_NOTIFGLOBAL = "notifGlobal"
    const val KEY_NOTIFISLAMIC = "notifIslamic"
    const val KEY_NOTIFLEADDAYS = "notifLeadDays"
    const val KEY_NOTIFLEADHOURS = "notifLeadHours"
    const val KEY_NOTIFREPEATCOUNT = "notifRepeatCount"
    const val KEY_NOTIFREPEATEVERYMINUTES = "notifRepeatEveryMinutes"
    const val KEY_NOTIFTASKSREMINDERHOUR = "notifTasksReminderHour"
    const val KEY_NOTIFQUIETENABLED = "notifQuietEnabled"
    const val KEY_NOTIFQUIETSTART = "notifQuietStart"
    const val KEY_NOTIFQUIETEND = "notifQuietEnd"
    const val KEY_NOTIFSOUND = "notifSound"
    const val KEY_AUTOROTATE = "autoRotate"
    const val KEY_TICKERMODE = "tickerMode"
    const val KEY_MODALTYPE = "modalType"
    const val KEY_SCREENSAVER = "screensaver"
    const val KEY_SCREENSAVERENABLED = "screensaverEnabled"
    const val KEY_SCREENSAVERTIMEOUT = "screensaverTimeout"
    const val KEY_SCREENSAVERSLEEPTIMEOUT = "screensaverSleepTimeout"
    const val KEY_SCREENSAVEROLEDPROTECTION = "screensaverOledProtection"
    const val KEY_SCREENSAVERROTATESECONDS = "screensaverRotateSeconds"
    const val KEY_SCREENSAVERFONTSIZE = "screensaverFontSize"
    const val KEY_SCREENSAVERCARDALPHA = "screensaverCardAlpha"
    const val KEY_SCREENSAVERCLOCKSTYLE = "screensaverClockStyle"
    const val KEY_SCREENSAVERCLOCKSCALE = "screensaverClockScale"
    const val KEY_SCREENSAVERCLOCKALPHA = "screensaverClockAlpha"
    const val KEY_SCREENSAVERTICKERMODE = "screensaverTickerMode"
    const val KEY_SCREENSAVERSHOWINFOBAR = "screensaverShowInfobar"
    const val KEY_SCREENSAVERSWAPLAYOUT = "screensaverSwapLayout"
    const val KEY_SCREENSAVERTABS = "screensaverTabs"
    const val KEY_SCREENSAVERINFOSOURCE = "screensaverInfoSource"
    const val KEY_SCREENSAVERSLOTS = "screensaverSlots"
    const val KEY_SCREENSAVERSHOWPRAYERLINE = "screensaverShowPrayerLine"
    const val KEY_SMARTFAVORITESENABLED = "smartFavoritesEnabled"
    const val KEY_APPLAUNCHCOUNTS = "appLaunchCounts"
    const val KEY_SEARCHOPEN = "searchOpen"
    const val KEY_SEARCHQUERY = "searchQuery"
    const val KEY_SEARCHINDEX = "searchIndex"
    const val KEY_PERFHINTSHOWN = "perfHintShown"
    const val KEY_RESETARMED = "resetArmed"
    const val KEY_SELFCHECKRESULTS = "selfCheckResults"
    const val KEY_MUSHAFSELECTEDAYAH = "mushafSelectedAyah"
    const val KEY_MATCHESFILTERMODE = "matchesFilterMode"
    const val KEY_TOOLSOPEN = "toolsOpen"
    const val KEY_ADHKARREMAINING = "adhkarRemaining"
    const val KEY_DOCKFAVORITES = "dockFavorites"
    const val KEY_DATEFORMAT = "dateFormat"
    const val KEY_ADHKARALPHA = "adhkarAlpha"
    const val KEY_SCREENSAVERADHKARALPHA = "screensaverAdhkarAlpha"
    const val KEY_SCREENSAVERINFOBARALPHA = "screensaverInfoBarAlpha"
    const val KEY_SCREENSAVERINFOBARNOBLUR = "screensaverInfoBarNoBlur"
    const val KEY_SCREENSAVERINFOBARSTYLE = "screensaverInfoBarStyle"
    const val KEY_SCREENSAVERINFOBARCOLORPULL = "screensaverInfoBarColorPull"
    const val KEY_SCREENSAVERINFOBARDIVIDERS = "screensaverInfoBarDividers"
    const val KEY_SCREENSAVERTICKERNOBLUR = "screensaverTickerNoBlur"
    const val KEY_SCREENSAVERTICKERADAPTIVECOLOR = "screensaverTickerAdaptiveColor"
    const val KEY_SCREENSAVERTICKERCOLORPULL = "screensaverTickerColorPull"
    const val KEY_SCREENSAVERTICKERALPHA = "screensaverTickerAlpha"
    const val KEY_SCREENSAVERTICKERSCALE = "screensaverTickerScale"
    const val KEY_SCREENSAVERTICKERSPEED = "screensaverTickerSpeed"
    const val KEY_SCREENSAVERDATEFORMAT = "screensaverDateFormat"
    const val KEY_PAGEBGTHEME = "pageBgTheme"
    const val KEY_PAGEBGCUSTOMHEX = "pageBgCustomHex"
    const val KEY_CARDFOCUSGLOW = "cardFocusGlow"
    const val KEY_CARDGLASSMODE = "cardGlassMode"
    const val KEY_SSCARDGLASSMODE = "ssCardGlassMode"
    const val KEY_CARDFEATUREDMODE = "cardFeaturedMode"
    const val KEY_SSCARDFEATUREDMODE = "ssCardFeaturedMode"
    const val KEY_IMSAKIYYAHMODE = "imsakiyyahMode"
    const val KEY_HIJRIOFFSETDAYS = "hijriOffsetDays"
    const val KEY_IMSAKOFFSETMINUTES = "imsakOffsetMinutes"
    const val KEY_SUHOORREMINDERENABLED = "suhoorReminderEnabled"
    const val KEY_SUHOORREMINDERMINUTES = "suhoorReminderMinutes"
    const val KEY_IMSAKALERTENABLED = "imsakAlertEnabled"
    const val KEY_IMSAKALERTMINUTES = "imsakAlertMinutes"
    const val KEY_ADHANOVERLAYSTYLE = "adhanOverlayStyle"
    const val KEY_REMINDEROVERLAYSTYLE = "reminderOverlayStyle"
    const val KEY_RESOLVEDACCENTRGB = "__resolved_accent_rgb"
    const val KEY_RESOLVEDPALETTE = "__resolved_adaptive_palette"
    const val KEY_HOME_SETUP_COMPLETED = "isHomeSetupCompleted"
    const val KEY_AUTO_UPDATE_CHECK = "autoUpdateCheck"
    const val KEY_LAST_UPDATE_CHECK_MS = "lastUpdateCheckMs"
    const val KEY_UPDATE_AVAILABLE_VER = "updateAvailableVersion"
    const val KEY_UPDATE_AVAILABLE_VER_NAME = "updateAvailableVersionName"
    const val KEY_UPDATE_AVAILABLE_URL = "updateAvailableUrl"
    const val KEY_UPDATE_AVAILABLE_NAME = "updateAvailableName"
    const val KEY_UPDATE_AVAILABLE_NOTES = "updateAvailableNotes"
    const val KEY_KIDS_SHOW_IN_TOPBAR = "kidsShowInTopBar"
    const val KEY_KIDS_SHOW_IN_APPSGRID = "kidsShowInAppsGrid"
    const val KEY_KIDS_PARENTAL_LOCK = "kidsParentalLock"
    const val KEY_KIDS_LOCK_MODE = "kidsLockMode"
    const val KEY_KIDS_PIN = "kidsPin"
    const val KEY_KIDS_TIMER_MINUTES = "kidsTimerMinutes"
    const val KEY_KIDS_STARS = "kidsStarsCount"
    const val KEY_KIDS_ARCHIVE_DISPLAY_MODE = "kidsArchiveDisplayMode"
    const val KEY_SHOW_SMART_GREETING = "showSmartGreeting"
    const val KEY_ACTIVE_THEME_PRESET = "activeThemePreset"
    const val KEY_FAMILY_PROFILES = "familyProfilesJson"
    const val KEY_ACTIVE_PROFILE_ID = "activeProfileId"
    const val KEY_KAHF_DONE_DATE = "kahfDoneDate"
    const val KEY_ADDON_SHOW_GAMES = "addonShowGamesGrid"
    const val KEY_ADDON_SHOW_CLEANER = "addonShowCleanerGrid"
    const val KEY_ADDON_SHOW_ISLAMIC = "addonShowIslamicGrid"
    const val KEY_ADDON_SHOW_LIVE_WP = "addonShowLiveWpGrid"
    const val KEY_SHOW_FRIDAY_KAHF = "showFridayKahfPill"
    const val KEY_ADHAN_BACKGROUND_MODE = "adhanBackgroundMode"
    const val KEY_LIVEWP_SOURCE = "liveWpSource"
    const val KEY_LIVEWP_SOUND = "liveWpSound"
    const val KEY_LIVEWP_TIMER_MIN = "liveWpTimerMin"
    const val KEY_LIVEWP_HOME_ENABLED = "liveWpHomeEnabled"
    const val KEY_LIVEWP_SCREENSAVER_ENABLED = "liveWpScreensaverEnabled"
    const val KEY_LIVEWP_SCREENSAVER_MIN = "liveWpScreensaverMin"
    const val KEY_LIVEWP_ROTATE_MIN = "liveWpRotateMin"
    const val KEY_SLEEP_AUDIO_ID = "sleepAudioId"
    const val LOCAL_WP_URL_PREFIX = "https://appassets.androidplatform.net/local-wp/"

    fun isHomeSetupCompleted(context: Context): Boolean {
        return try {
            getBooleanSafely(prefs(context), KEY_HOME_SETUP_COMPLETED, false)
        } catch (_: Throwable) {
            false
        }
    }

    fun setHomeSetupCompleted(context: Context, completed: Boolean) {
        try {
            val sp = prefs(context)
            sp.edit().putBoolean(KEY_HOME_SETUP_COMPLETED, completed).apply()
            savePersistentState(context)
        } catch (_: Throwable) {
        }
    }

    fun prefs(context: Context): SharedPreferences {
        restorePersistentStateIfNeeded(context)
        return context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    }

    fun webPrefs(context: Context): SharedPreferences {
        return context.getSharedPreferences(WEB_PREFS_NAME, Context.MODE_PRIVATE)
    }

    /** Read bulky web JSON snapshot from dedicated prefs, migrating once from legacy mihwar_settings if present. */
    fun getWebPrefsJson(context: Context): String {
        return try {
            val wp = webPrefs(context)
            val current = wp.getString(KEY_WEB_PREFS_JSON, null)
            if (current != null) return current
            val sp = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            val legacy = sp.getString(KEY_WEB_PREFS_JSON, null)
            if (legacy != null) {
                wp.edit().putString(KEY_WEB_PREFS_JSON, legacy).apply()
                sp.edit().remove(KEY_WEB_PREFS_JSON).apply()
                return legacy
            }
            ""
        } catch (_: Throwable) {
            ""
        }
    }

    /** Write bulky web JSON snapshot into dedicated prefs and strip any legacy copy from mihwar_settings. */
    fun putWebPrefsJson(context: Context, json: String, commitSync: Boolean = false) {
        try {
            val wpEdit = webPrefs(context).edit().putString(KEY_WEB_PREFS_JSON, json)
            if (commitSync) wpEdit.commit() else wpEdit.apply()
            val sp = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            if (sp.contains(KEY_WEB_PREFS_JSON)) {
                sp.edit().remove(KEY_WEB_PREFS_JSON).apply()
            }
        } catch (_: Throwable) {
        }
    }

    @Volatile
    private var restoreChecked = false

    private val prefsCache = java.util.concurrent.ConcurrentHashMap<String, Any>()
    @Volatile
    private var prefsCacheLoaded = false
    @Volatile
    private var prefsListenerRegistered = false
    private val NULL_SENTINEL = Any()

    private val prefsChangeListener = SharedPreferences.OnSharedPreferenceChangeListener { sp, key ->
        if (key == null) {
            prefsCache.clear()
            prefsCacheLoaded = false
            return@OnSharedPreferenceChangeListener
        }
        try {
            val v = sp.all[key]
            if (v == null) prefsCache[key] = NULL_SENTINEL else prefsCache[key] = v
        } catch (_: Throwable) {
            prefsCache.remove(key)
        }
    }

    private fun ensurePrefsCache(sp: SharedPreferences) {
        if (!prefsListenerRegistered) {
            synchronized(prefsCache) {
                if (!prefsListenerRegistered) {
                    try {
                        sp.registerOnSharedPreferenceChangeListener(prefsChangeListener)
                        prefsListenerRegistered = true
                    } catch (_: Throwable) { }
                }
            }
        }
        if (!prefsCacheLoaded) {
            synchronized(prefsCache) {
                if (!prefsCacheLoaded) {
                    try {
                        val all = sp.all
                        prefsCache.clear()
                        for ((k, v) in all) {
                            if (v != null) prefsCache[k] = v
                        }
                        prefsCacheLoaded = true
                    } catch (_: Throwable) { }
                }
            }
        }
    }

    private fun readCached(sp: SharedPreferences, key: String): Any? {
        ensurePrefsCache(sp)
        val cached = prefsCache[key]
        if (cached === NULL_SENTINEL) return null
        if (cached != null) return cached
        val raw = try { sp.all[key] } catch (_: Throwable) { null }
        prefsCache[key] = raw ?: NULL_SENTINEL
        return raw
    }

    private fun putCacheValue(key: String, value: Any?) {
        if (value == null) prefsCache[key] = NULL_SENTINEL else prefsCache[key] = value
    }

    /** Explicitly clear the in-memory preferences index if needed under reset. */
    fun invalidatePrefsCache() {
        prefsCache.clear()
        prefsCacheLoaded = false
    }

    fun getIntSafely(sp: SharedPreferences, key: String, def: Int): Int {
        val raw = readCached(sp, key) ?: return def
        return when (raw) {
            is Int -> raw
            is Long -> raw.toInt()
            is Float -> raw.toInt()
            is Double -> raw.toInt()
            is String -> raw.trim().toDoubleOrNull()?.toInt() ?: def
            else -> def
        }
    }

    fun getFloatSafely(sp: SharedPreferences, key: String, def: Float): Float {
        val raw = readCached(sp, key) ?: return def
        return when (raw) {
            is Float -> raw
            is Int -> raw.toFloat()
            is Long -> raw.toFloat()
            is Double -> raw.toFloat()
            is String -> raw.trim().toFloatOrNull() ?: def
            else -> def
        }
    }

    fun getBooleanSafely(sp: SharedPreferences, key: String, def: Boolean): Boolean {
        val raw = readCached(sp, key) ?: return def
        return when (raw) {
            is Boolean -> raw
            is Number -> raw.toDouble() != 0.0
            is String -> raw.equals("true", true) || raw == "1" || (raw.toDoubleOrNull()?.let { it != 0.0 } == true)
            else -> def
        }
    }

    fun getStringSafely(sp: SharedPreferences, key: String, def: String = ""): String {
        val raw = readCached(sp, key) ?: return def
        return raw.toString()
    }

    fun getLongSafely(sp: SharedPreferences, key: String, def: Long): Long {
        val raw = readCached(sp, key) ?: return def
        return when (raw) {
            is Long -> raw
            is Int -> raw.toLong()
            is Float -> raw.toLong()
            is Double -> raw.toLong()
            is Number -> raw.toLong()
            is String -> raw.trim().toLongOrNull() ?: def
            else -> def
        }
    }

    /**
     * Resolve dock glow spread size in realistic dp (2dp..14dp).
     * Automatically converts legacy 0.0..1.5 normalized floats to dp for seamless upgrades.
     */
    fun resolveDockGlowDp(sp: SharedPreferences, defaultDp: Float = 8.0f): Float {
        return try {
            val raw = sp.all[KEY_DOCKGLOW] ?: return defaultDp
            when (raw) {
                is Boolean -> if (raw) defaultDp else 0f
                is Number -> {
                    val v = raw.toFloat()
                    if (!v.isFinite()) defaultDp
                    else if (v <= 0.01f) 0f
                    else if (v <= 1.55f) (2f + (v / 1.5f) * 12f).coerceIn(2f, 14f)
                    else v.coerceIn(2f, 14f)
                }
                is String -> {
                    val v = raw.trim().toFloatOrNull() ?: return defaultDp
                    if (v <= 0.01f) 0f
                    else if (v <= 1.55f) (2f + (v / 1.5f) * 12f).coerceIn(2f, 14f)
                    else v.coerceIn(2f, 14f)
                }
                else -> defaultDp
            }
        } catch (_: Throwable) {
            defaultDp
        }
    }

    /** Resolve horizontal spacing between dock tiles in dp (4dp..36dp). */
    fun resolveDockSpacingDp(sp: SharedPreferences, defaultDp: Float = 10f): Float {
        return getFloatSafely(sp, KEY_DOCKSPACING, defaultDp).coerceIn(4f, 36f)
    }

    /** Resolve canonical dock card height in dp (36dp..110dp), backed by KEY_DOCKSCALE. */
    fun resolveDockTileHeightDp(sp: SharedPreferences, baseHeightDp: Float = 78f): Float {
        val scale = getFloatSafely(sp, KEY_DOCKSCALE, 1.0f)
        val safeScale = if (scale.isFinite()) scale.coerceIn(36f / baseHeightDp, 110f / baseHeightDp) else 1.0f
        return (baseHeightDp * safeScale).coerceIn(36f, 110f)
    }

    private fun externalSilentBackupFile(context: Context): java.io.File? {
        return try {
            val base = context.getExternalFilesDir(null) ?: return null
            val dir = java.io.File(base, "wael_backup")
            if (!dir.exists()) dir.mkdirs()
            java.io.File(dir, "launcher_state_backup.json")
        } catch (_: Throwable) {
            null
        }
    }

    private fun readBestBackupFile(context: Context): java.io.File? {
        val internal = java.io.File(context.filesDir, "launcher_state.json")
        if (internal.exists() && internal.length() > 2L) return internal
        val external = externalSilentBackupFile(context)
        if (external != null && external.exists() && external.length() > 2L) return external
        return null
    }

    /** Returns true when user already completed setup (persisted flag, configured dock, or saved backup). */
    fun hasCompletedSetupBefore(context: Context): Boolean {
        return try {
            restorePersistentStateIfNeeded(context)
            val sp = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            if (getBooleanSafely(sp, KEY_ONBOARDINGDONE, false)) return true
            if (getBooleanSafely(sp, KEY_ONBOARDING_SKIPPED, false)) return true
            if (getBooleanSafely(sp, KEY_DOCK_CONFIGURED, false)) return true
            val wp = webPrefs(context)
            val webRaw = wp.getString(KEY_WEB_PREFS_JSON, "") ?: ""
            if (webRaw.trim().length > 2) return true
            val backup = readBestBackupFile(context)
            if (backup != null) {
                val root = org.json.JSONObject(backup.readText(Charsets.UTF_8))
                val pObj = root.optJSONObject("prefs")
                if (pObj != null && (pObj.optBoolean(KEY_ONBOARDINGDONE, false) || pObj.optBoolean(KEY_DOCK_CONFIGURED, false))) {
                    return true
                }
            }
            false
        } catch (_: Throwable) {
            false
        }
    }

    /** Restore persisted launcher_state.json (internal or silent external backup) into SharedPreferences if prefs are empty/reset. */
    @Synchronized
    fun restorePersistentStateIfNeeded(context: Context) {
        if (restoreChecked) return
        restoreChecked = true
        try {
            val sp = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            val wp = webPrefs(context)
            // Transparent one-time migration out of the hot mihwar_settings XML file.
            if (sp.contains(KEY_WEB_PREFS_JSON)) {
                val legacyWeb = sp.getString(KEY_WEB_PREFS_JSON, "") ?: ""
                if (!wp.contains(KEY_WEB_PREFS_JSON) && legacyWeb.isNotBlank()) {
                    wp.edit().putString(KEY_WEB_PREFS_JSON, legacyWeb).apply()
                }
                sp.edit().remove(KEY_WEB_PREFS_JSON).apply()
            }
            val hasPrefs = wp.contains(KEY_WEB_PREFS_JSON) || sp.getBoolean("__defaults_seeded_v2", false)
            if (hasPrefs) {
                // Guard onboarding flag against accidental reset on upgrades when user data is intact.
                if (!getBooleanSafely(sp, KEY_ONBOARDINGDONE, false) &&
                    !getBooleanSafely(sp, KEY_ONBOARDING_SKIPPED, false) &&
                    (getBooleanSafely(sp, KEY_DOCK_CONFIGURED, false) || (wp.getString(KEY_WEB_PREFS_JSON, "")?.trim()?.length ?: 0) > 2)
                ) {
                    sp.edit().putBoolean(KEY_ONBOARDINGDONE, true).commit()
                }
                return
            }
            val file = readBestBackupFile(context) ?: return
            val raw = file.readText(Charsets.UTF_8)
            val root = org.json.JSONObject(raw)
            val edit = sp.edit()
            val webJson = root.optString("webPrefsJson", "")
            var restoredAnyUserData = false
            if (webJson.isNotBlank()) {
                putWebPrefsJson(context, webJson)
                restoredAnyUserData = true
            }
            val pObj = root.optJSONObject("prefs")
            if (pObj != null) {
                val keys = pObj.keys()
                while (keys.hasNext()) {
                    val k = keys.next()
                    val v = pObj.opt(k) ?: continue
                    restoredAnyUserData = true
                    when (v) {
                        is Boolean -> edit.putBoolean(k, v)
                        is Int -> edit.putInt(k, v)
                        is Long -> {
                            if (v in Int.MIN_VALUE..Int.MAX_VALUE) edit.putInt(k, v.toInt())
                            else edit.putLong(k, v)
                        }
                        is Double -> {
                            if (v.isFinite() && v == kotlin.math.floor(v) && v >= Int.MIN_VALUE && v <= Int.MAX_VALUE) {
                                edit.putInt(k, v.toInt())
                            } else {
                                edit.putFloat(k, v.toFloat())
                            }
                        }
                        is Float -> edit.putFloat(k, v)
                        is String -> edit.putString(k, v)
                        else -> if (v !== org.json.JSONObject.NULL) edit.putString(k, v.toString())
                    }
                }
            }
            if (restoredAnyUserData) {
                edit.putBoolean("__defaults_seeded_v2", true)
                if (pObj?.has(KEY_ONBOARDINGDONE) != true) {
                    edit.putBoolean(KEY_ONBOARDINGDONE, true)
                }
            }
            edit.commit()

            val dockCsv = root.optString("dockApps", "")
            if (dockCsv.isNotBlank()) {
                context.getSharedPreferences("dock", Context.MODE_PRIVATE)
                    .edit()
                    .putString("dock_apps", dockCsv)
                    .commit()
            }
        } catch (_: Throwable) {
        }
    }

    /** Public helper to force a synchronous silent backup (internal + app-external) right before APK upgrade. */
    fun saveSilentBackup(context: Context) {
        savePersistentState(context.applicationContext)
    }

    /** Strips bulky non-essential history keys from the web-prefs JSON before writing the backup file. */
    private fun trimmedWebPrefsForBackup(context: Context): String {
        val raw = getWebPrefsJson(context)
        if (raw.isBlank() || !raw.contains(KEY_WALLPAPER_SEEN_URLS)) return raw
        return try {
            org.json.JSONObject(raw).apply { remove(KEY_WALLPAPER_SEEN_URLS) }.toString()
        } catch (_: Throwable) {
            raw
        }
    }

    /** Atomically save SharedPreferences + Dock snapshot to internal filesDir AND app-external silent backup. */
    @Synchronized
    fun savePersistentState(context: Context) {
        try {
            val sp = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            val dockSp = context.getSharedPreferences("dock", Context.MODE_PRIVATE)
            val pObj = org.json.JSONObject()
            for ((k, v) in sp.all) {
                if (k == KEY_WEB_PREFS_JSON || k == KEY_WALLPAPER_SEEN_URLS || v == null) continue
                when (v) {
                    is Boolean, is Int, is Long, is Double, is String -> pObj.put(k, v)
                    is Float -> pObj.put(k, v.toDouble())
                    else -> pObj.put(k, v.toString())
                }
            }
            val root = org.json.JSONObject().apply {
                put("version", 2)
                put("updatedAt", System.currentTimeMillis())
                put("webPrefsJson", trimmedWebPrefsForBackup(context))
                put("dockApps", dockSp.getString("dock_apps", "") ?: "")
                put("prefs", pObj)
            }
            val bytes = root.toString().toByteArray(Charsets.UTF_8)
            val tmp = java.io.File(context.filesDir, "launcher_state.json.tmp")
            val target = java.io.File(context.filesDir, "launcher_state.json")
            java.io.FileOutputStream(tmp).use { fos ->
                fos.write(bytes)
                fos.fd.sync()
            }
            if (!tmp.renameTo(target)) {
                target.writeBytes(bytes)
                tmp.delete()
            }
            // Mirror silent backup into app-specific external storage (survives internal reset, zero extra permissions).
            val extTarget = externalSilentBackupFile(context)
            if (extTarget != null) {
                try {
                    val extTmp = java.io.File(extTarget.parentFile, "launcher_state_backup.json.tmp")
                    java.io.FileOutputStream(extTmp).use { fos ->
                        fos.write(bytes)
                        fos.fd.sync()
                    }
                    if (!extTmp.renameTo(extTarget)) {
                        extTarget.writeBytes(bytes)
                        extTmp.delete()
                    }
                } catch (_: Throwable) {
                }
            }
        } catch (_: Throwable) {
        }
    }

    /** Write defaults for any key that is not yet present, restoring backup first if present. */
    fun ensureDefaults(context: Context) {
        restorePersistentStateIfNeeded(context)
        val sp = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        if (sp.getBoolean("__defaults_seeded_v2", false)) return
        val e = sp.edit()
        if (!sp.contains(KEY_WALLPAPERROTATEMINUTES)) e.putInt(KEY_WALLPAPERROTATEMINUTES, 5)
        if (!sp.contains(KEY_AUTOROTATEWALLPAPERS)) e.putBoolean(KEY_AUTOROTATEWALLPAPERS, true)
        if (!sp.contains(KEY_WALLPAPERTRANSITION)) e.putString(KEY_WALLPAPERTRANSITION, "fade")
        if (!sp.contains(KEY_WALLPAPER_SOURCE)) e.putString(KEY_WALLPAPER_SOURCE, "all")
        if (!sp.contains(KEY_WALLPAPER_AUTOREFILL)) e.putBoolean(KEY_WALLPAPER_AUTOREFILL, true)
        if (!sp.contains(KEY_CITYID)) e.putString(KEY_CITYID, "jericho")
        if (!sp.contains(KEY_LOCATION)) {
            e.putString(
                KEY_LOCATION,
                """{"cityId":"jericho","cityName":"أريحا","countryCode":"PS","countryName":"فلسطين","lat":31.8667,"lon":35.45,"timeZone":"Asia/Hebron","method":4}"""
            )
        }
        if (!sp.contains(KEY_TABORDER)) {
            e.putString(KEY_TABORDER, """["prayer","imsakiyyah","weather","news","standings","matches","sacred","notes"]""")
        }
        if (!sp.contains(KEY_ENABLEDTABS)) {
            e.putString(KEY_ENABLEDTABS, """["prayer","imsakiyyah","weather","news","standings","matches","sacred","notes"]""")
        }
        if (!sp.contains(KEY_PRAYERMETHOD)) e.putString(KEY_PRAYERMETHOD, "auto")
        if (!sp.contains(KEY_TOPBARALPHA)) e.putFloat(KEY_TOPBARALPHA, 0.78f)
        if (!sp.contains(KEY_TOPBARSCALE)) e.putFloat(KEY_TOPBARSCALE, 1.0f)
        if (!sp.contains(KEY_CARDALPHA)) e.putFloat(KEY_CARDALPHA, 0.50f)
        if (!sp.contains(KEY_SCREENSAVERCARDALPHA)) e.putFloat(KEY_SCREENSAVERCARDALPHA, 0.50f)
        if (!sp.contains(KEY_CARDLIGHT)) e.putFloat(KEY_CARDLIGHT, 0.35f)
        if (!sp.contains(KEY_CARDGLOW)) e.putFloat(KEY_CARDGLOW, 0.25f)
        if (!sp.contains(KEY_CARDFOCUSGLOW)) e.putBoolean(KEY_CARDFOCUSGLOW, true)
        if (!sp.contains(KEY_CARDGLASSMODE)) e.putBoolean(KEY_CARDGLASSMODE, true)
        if (!sp.contains(KEY_SSCARDGLASSMODE)) e.putBoolean(KEY_SSCARDGLASSMODE, true)
        if (!sp.contains(KEY_CARDFEATUREDMODE)) e.putBoolean(KEY_CARDFEATUREDMODE, true)
        if (!sp.contains(KEY_SSCARDFEATUREDMODE)) e.putBoolean(KEY_SSCARDFEATUREDMODE, true)
        if (!sp.contains(KEY_DOCKSCALE)) e.putFloat(KEY_DOCKSCALE, 1.0f)
        if (!sp.contains(KEY_DOCKSPACING)) e.putFloat(KEY_DOCKSPACING, 10.0f)
        if (!sp.contains(KEY_DOCKFOCUSSCALE)) e.putFloat(KEY_DOCKFOCUSSCALE, 1.08f)
        if (!sp.contains(KEY_DOCKGLOW)) e.putFloat(KEY_DOCKGLOW, 8.0f)
        if (!sp.contains(KEY_DOCKGLOWINTENSITY)) e.putFloat(KEY_DOCKGLOWINTENSITY, 0.72f)
        if (!sp.contains(KEY_DOCKGLOWCOLORMODE)) e.putString(KEY_DOCKGLOWCOLORMODE, "white")
        if (!sp.contains(KEY_DOCKGLOWSTYLE)) e.putString(KEY_DOCKGLOWSTYLE, "shine")
        if (!sp.contains(KEY_DOCKBORDERWIDTH)) e.putFloat(KEY_DOCKBORDERWIDTH, 2.2f)
        if (!sp.contains(KEY_DOCKBGALPHA)) e.putFloat(KEY_DOCKBGALPHA, 0.0f)
        if (!sp.contains(KEY_DOCKRIPPLE)) e.putBoolean(KEY_DOCKRIPPLE, false)
        if (!sp.contains(KEY_WEATHERADAPTIVEBORDER)) e.putBoolean(KEY_WEATHERADAPTIVEBORDER, true)
        if (!sp.contains(KEY_WEATHERBORDERTHICKNESS)) e.putFloat(KEY_WEATHERBORDERTHICKNESS, 1.5f)
        if (!sp.contains(KEY_WEATHERBGALPHA)) e.putFloat(KEY_WEATHERBGALPHA, 0.62f)
        if (!sp.contains(KEY_SSWEATHERBORDERWIDTH)) e.putFloat(KEY_SSWEATHERBORDERWIDTH, 1.5f)
        if (!sp.contains(KEY_SSWEATHERBGALPHA)) e.putFloat(KEY_SSWEATHERBGALPHA, 0.62f)
        if (!sp.contains(KEY_SSCLOCKGRADIENTDIRECTION)) e.putString(KEY_SSCLOCKGRADIENTDIRECTION, "to-bottom")
        if (!sp.contains(KEY_WEATHERICONMOTION)) e.putString(KEY_WEATHERICONMOTION, "default")
        if (!sp.contains(KEY_OPENAPPSGRIDONDOCKDOWN)) e.putBoolean(KEY_OPENAPPSGRIDONDOCKDOWN, true)
        if (!sp.contains(KEY_ADHANENABLED)) e.putBoolean(KEY_ADHANENABLED, true)
        if (!sp.contains(KEY_ADHANSCOPE)) e.putString(KEY_ADHANSCOPE, "both")
        if (!sp.contains(KEY_ADHAN_BACKGROUND_MODE)) e.putString(KEY_ADHAN_BACKGROUND_MODE, "launcher_only")
        if (!sp.contains(KEY_ADHANAUTOPLAY)) e.putString(KEY_ADHANAUTOPLAY, "auto")
        if (!sp.contains(KEY_ADHANPLAYMODE)) e.putString(KEY_ADHANPLAYMODE, "full")
        if (!sp.contains(KEY_ADHANSNIPPETSECONDS)) e.putInt(KEY_ADHANSNIPPETSECONDS, 25)
        if (!sp.contains(KEY_ADHANVOLUME)) e.putFloat(KEY_ADHANVOLUME, 0.85f)
        if (!sp.contains(KEY_ADHANDUCKLEVEL)) e.putFloat(KEY_ADHANDUCKLEVEL, 0.1f)
        if (!sp.contains(KEY_SELECTEDADHANID)) e.putString(KEY_SELECTEDADHANID, "adhan-makkah-haram")
        if (!sp.contains(KEY_SELECTEDFAJRADHANID)) e.putString(KEY_SELECTEDFAJRADHANID, "fajr-same")
        if (!sp.contains(KEY_ADHANREMINDERENABLED)) e.putBoolean(KEY_ADHANREMINDERENABLED, true)
        if (!sp.contains(KEY_ADHANREMINDERMINUTES)) e.putInt(KEY_ADHANREMINDERMINUTES, 10)
        if (!sp.contains(KEY_IMSAKIYYAHMODE)) e.putString(KEY_IMSAKIYYAHMODE, "always")
        if (!sp.contains(KEY_HIJRIOFFSETDAYS)) e.putInt(KEY_HIJRIOFFSETDAYS, 0)
        if (!sp.contains(KEY_IMSAKOFFSETMINUTES)) e.putInt(KEY_IMSAKOFFSETMINUTES, 10)
        if (!sp.contains(KEY_SUHOORREMINDERENABLED)) e.putBoolean(KEY_SUHOORREMINDERENABLED, false)
        if (!sp.contains(KEY_SUHOORREMINDERMINUTES)) e.putInt(KEY_SUHOORREMINDERMINUTES, 30)
        if (!sp.contains(KEY_IMSAKALERTENABLED)) e.putBoolean(KEY_IMSAKALERTENABLED, false)
        if (!sp.contains(KEY_IMSAKALERTMINUTES)) e.putInt(KEY_IMSAKALERTMINUTES, 10)
        if (!sp.contains(KEY_RADIOVOLUME)) e.putFloat(KEY_RADIOVOLUME, 0.8f)
        if (!sp.contains(KEY_SCREENSAVERENABLED)) e.putBoolean(KEY_SCREENSAVERENABLED, true)
        if (!sp.contains(KEY_SCREENSAVERTIMEOUT)) e.putInt(KEY_SCREENSAVERTIMEOUT, 5)
        if (!sp.contains(KEY_SCREENSAVERSLEEPTIMEOUT)) e.putInt(KEY_SCREENSAVERSLEEPTIMEOUT, 0)
        if (!sp.contains(KEY_SCREENSAVEROLEDPROTECTION)) e.putBoolean(KEY_SCREENSAVEROLEDPROTECTION, true)
        if (!sp.contains(KEY_SCREENSAVERROTATESECONDS)) e.putInt(KEY_SCREENSAVERROTATESECONDS, 10)
        if (!sp.contains(KEY_SCREENSAVERCLOCKSTYLE)) e.putString(KEY_SCREENSAVERCLOCKSTYLE, "analog-simple")
        if (!sp.contains(KEY_SCREENSAVERFONTSIZE)) e.putFloat(KEY_SCREENSAVERFONTSIZE, 1.0f)
        if (!sp.contains(KEY_FONTCLOCK)) e.putString(KEY_FONTCLOCK, "tajawal")
        if (!sp.contains(KEY_CLOCKADAPTIVECOLOR)) e.putBoolean(KEY_CLOCKADAPTIVECOLOR, false)
        if (!sp.contains(KEY_CLOCKGRADIENTDIRECTION)) e.putString(KEY_CLOCKGRADIENTDIRECTION, "to-bottom")
        if (!sp.contains(KEY_CLOCKMINUTEPULSE)) e.putBoolean(KEY_CLOCKMINUTEPULSE, true)
        if (!sp.contains(KEY_FONTUI)) e.putString(KEY_FONTUI, "tajawal")
        if (!sp.contains(KEY_FONTSACRED)) e.putString(KEY_FONTSACRED, "amiri")
        if (!sp.contains(KEY_DATEFORMAT)) e.putString(KEY_DATEFORMAT, "both")
        if (!sp.contains(KEY_ADHKARALPHA)) e.putFloat(KEY_ADHKARALPHA, 0.78f)
        if (!sp.contains(KEY_SHOWCOMPACTBAR)) e.putBoolean(KEY_SHOWCOMPACTBAR, true)
        if (!sp.contains(KEY_COMPACTBARALPHA)) e.putFloat(KEY_COMPACTBARALPHA, 0.85f)
        if (!sp.contains(KEY_COMPACTBARGLASS)) e.putBoolean(KEY_COMPACTBARGLASS, false)
        if (!sp.contains(KEY_COMPACTBARSTYLE)) e.putString(KEY_COMPACTBARSTYLE, "dark-glass")
        if (!sp.contains(KEY_COMPACTBARCOLORPULL)) e.putFloat(KEY_COMPACTBARCOLORPULL, 0.0f)
        if (!sp.contains(KEY_COMPACTBARNOBLUR)) e.putBoolean(KEY_COMPACTBARNOBLUR, false)
        if (!sp.contains(KEY_COMPACTBARDIVIDERS)) e.putBoolean(KEY_COMPACTBARDIVIDERS, true)
        if (!sp.contains(KEY_SHOWTICKERBAR)) e.putBoolean(KEY_SHOWTICKERBAR, true)
        if (!sp.contains(KEY_TICKERALPHA)) e.putFloat(KEY_TICKERALPHA, 1.0f)
        if (!sp.contains(KEY_TICKERNOBLUR)) e.putBoolean(KEY_TICKERNOBLUR, false)
        if (!sp.contains(KEY_TICKERADAPTIVECOLOR)) e.putBoolean(KEY_TICKERADAPTIVECOLOR, true)
        if (!sp.contains(KEY_TICKERCOLORPULL)) e.putFloat(KEY_TICKERCOLORPULL, 0.0f)
        if (!sp.contains(KEY_SCREENSAVERSHOWINFOBAR)) e.putBoolean(KEY_SCREENSAVERSHOWINFOBAR, true)
        if (!sp.contains(KEY_SCREENSAVERINFOBARALPHA)) e.putFloat(KEY_SCREENSAVERINFOBARALPHA, 0.82f)
        if (!sp.contains(KEY_SCREENSAVERINFOBARNOBLUR)) e.putBoolean(KEY_SCREENSAVERINFOBARNOBLUR, false)
        if (!sp.contains(KEY_SCREENSAVERINFOBARSTYLE)) e.putString(KEY_SCREENSAVERINFOBARSTYLE, "dark-glass")
        if (!sp.contains(KEY_SCREENSAVERINFOBARCOLORPULL)) e.putFloat(KEY_SCREENSAVERINFOBARCOLORPULL, 0.0f)
        if (!sp.contains(KEY_SCREENSAVERINFOBARDIVIDERS)) e.putBoolean(KEY_SCREENSAVERINFOBARDIVIDERS, true)
        if (!sp.contains(KEY_SCREENSAVERTICKERNOBLUR)) e.putBoolean(KEY_SCREENSAVERTICKERNOBLUR, false)
        if (!sp.contains(KEY_SCREENSAVERTICKERADAPTIVECOLOR)) e.putBoolean(KEY_SCREENSAVERTICKERADAPTIVECOLOR, true)
        if (!sp.contains(KEY_SCREENSAVERTICKERCOLORPULL)) e.putFloat(KEY_SCREENSAVERTICKERCOLORPULL, 0.72f)
        if (!sp.contains(KEY_SCREENSAVERTICKERALPHA)) e.putFloat(KEY_SCREENSAVERTICKERALPHA, 1.0f)
        if (!sp.contains(KEY_SCREENSAVERTICKERSCALE)) e.putFloat(KEY_SCREENSAVERTICKERSCALE, 1.0f)
        if (!sp.contains(KEY_SCREENSAVERTICKERSPEED)) e.putInt(KEY_SCREENSAVERTICKERSPEED, 45)
        if (!sp.contains(KEY_SCREENSAVERADHKARALPHA)) e.putFloat(KEY_SCREENSAVERADHKARALPHA, 0.78f)
        if (!sp.contains(KEY_SCREENSAVERDATEFORMAT)) e.putString(KEY_SCREENSAVERDATEFORMAT, "both")
        if (!sp.contains(KEY_PAGEBGTHEME)) e.putString(KEY_PAGEBGTHEME, "adaptive")
        if (!sp.contains(KEY_PAGEBGCUSTOMHEX)) e.putString(KEY_PAGEBGCUSTOMHEX, "#0e1524")
        if (!sp.contains(KEY_ADHANOVERLAYSTYLE)) e.putString(KEY_ADHANOVERLAYSTYLE, "islamic-glass")
        if (!sp.contains(KEY_REMINDEROVERLAYSTYLE)) e.putString(KEY_REMINDEROVERLAYSTYLE, "top-capsule")
        if (!sp.contains(KEY_AUTO_UPDATE_CHECK)) e.putBoolean(KEY_AUTO_UPDATE_CHECK, true)
        if (!sp.contains(KEY_KIDS_SHOW_IN_TOPBAR)) e.putBoolean(KEY_KIDS_SHOW_IN_TOPBAR, false)
        if (!sp.contains(KEY_KIDS_SHOW_IN_APPSGRID)) e.putBoolean(KEY_KIDS_SHOW_IN_APPSGRID, true)
        if (!sp.contains(KEY_KIDS_PARENTAL_LOCK)) e.putBoolean(KEY_KIDS_PARENTAL_LOCK, true)
        if (!sp.contains(KEY_KIDS_LOCK_MODE)) e.putString(KEY_KIDS_LOCK_MODE, "math")
        if (!sp.contains(KEY_KIDS_PIN)) e.putString(KEY_KIDS_PIN, "1234")
        if (!sp.contains(KEY_KIDS_TIMER_MINUTES)) e.putInt(KEY_KIDS_TIMER_MINUTES, 30)
        if (!sp.contains(KEY_KIDS_STARS)) e.putInt(KEY_KIDS_STARS, 0)
        if (!sp.contains(KEY_KIDS_ARCHIVE_DISPLAY_MODE)) e.putString(KEY_KIDS_ARCHIVE_DISPLAY_MODE, "full")
        if (!sp.contains(KEY_SHOW_SMART_GREETING)) e.putBoolean(KEY_SHOW_SMART_GREETING, true)
        // One-time v3 bar defaults reset so upgraded installs get the exact 4 requested default looks.
        if (!sp.getBoolean("__bar_color_defaults_v3", false)) {
            e.putBoolean(KEY_COMPACTBARGLASS, false)
            e.putBoolean(KEY_COMPACTBARNOBLUR, false)
            e.putFloat(KEY_COMPACTBARALPHA, 0.85f)
            e.putFloat(KEY_COMPACTBARCOLORPULL, 0.0f)
            e.putBoolean(KEY_TICKERNOBLUR, false)
            e.putFloat(KEY_TICKERALPHA, 0.88f)
            e.putFloat(KEY_TICKERCOLORPULL, 0.0f)
            e.putBoolean(KEY_SCREENSAVERINFOBARNOBLUR, false)
            e.putFloat(KEY_SCREENSAVERINFOBARALPHA, 0.82f)
            e.putFloat(KEY_SCREENSAVERINFOBARCOLORPULL, 0.0f)
            e.putBoolean(KEY_SCREENSAVERTICKERNOBLUR, false)
            e.putFloat(KEY_SCREENSAVERTICKERALPHA, 0.94f)
            e.putFloat(KEY_SCREENSAVERTICKERCOLORPULL, 0.72f)
            e.putBoolean("__bar_color_defaults_v3", true)
        }
        // One-time v4 default: switch both bottom info bars to Dark Black Glass Gradient ("dark-glass").
        if (!sp.getBoolean("__bar_color_defaults_v4", false)) {
            e.putString(KEY_COMPACTBARSTYLE, "dark-glass")
            e.putString(KEY_SCREENSAVERINFOBARSTYLE, "dark-glass")
            e.putBoolean(KEY_COMPACTBARGLASS, false)
            e.putBoolean("__bar_color_defaults_v4", true)
        }
        // One-time v5 calibration: medium-transparency card with light inner & border glow, and opaque info bar by default.
        if (!sp.getBoolean("__ui_defaults_v5", false)) {
            e.putFloat(KEY_CARDALPHA, 0.50f)
            e.putFloat(KEY_SCREENSAVERCARDALPHA, 0.50f)
            e.putFloat(KEY_CARDLIGHT, 0.35f)
            e.putFloat(KEY_CARDGLOW, 0.25f)
            e.putBoolean(KEY_COMPACTBARNOBLUR, false)
            e.putFloat(KEY_COMPACTBARALPHA, 1.0f)
            e.putString(KEY_COMPACTBARSTYLE, "solid")
            e.putBoolean(KEY_COMPACTBARGLASS, false)
            e.putBoolean(KEY_SCREENSAVERINFOBARNOBLUR, false)
            e.putFloat(KEY_SCREENSAVERINFOBARALPHA, 1.0f)
            e.putString(KEY_SCREENSAVERINFOBARSTYLE, "solid")
            e.putBoolean("__ui_defaults_v5", true)
        }
        // One-time v6 calibration: dark-glass gradient Info Bar and fully opaque (no transparency) Ticker by default.
        if (!sp.getBoolean("__ui_defaults_v6", false)) {
            e.putString(KEY_COMPACTBARSTYLE, "dark-glass")
            e.putBoolean(KEY_COMPACTBARGLASS, false)
            e.putBoolean(KEY_COMPACTBARNOBLUR, false)
            e.putFloat(KEY_COMPACTBARALPHA, 0.85f)
            e.putString(KEY_SCREENSAVERINFOBARSTYLE, "dark-glass")
            e.putBoolean(KEY_SCREENSAVERINFOBARNOBLUR, false)
            e.putFloat(KEY_SCREENSAVERINFOBARALPHA, 0.82f)
            e.putBoolean(KEY_TICKERNOBLUR, false)
            e.putFloat(KEY_TICKERALPHA, 1.0f)
            e.putBoolean(KEY_SCREENSAVERTICKERNOBLUR, false)
            e.putFloat(KEY_SCREENSAVERTICKERALPHA, 1.0f)
            e.putBoolean("__ui_defaults_v6", true)
        }
        e.putBoolean("__defaults_seeded_v2", true)
        e.putBoolean("__defaults_seeded", true)
        e.apply()
        savePersistentState(context)
    }

    fun resolveCompactBarStyle(sp: SharedPreferences): String {
        val style = getStringSafely(sp, KEY_COMPACTBARSTYLE, "").trim()
        if (style == "dark-glass" || style == "glass" || style == "solid") return style
        return if (getBooleanSafely(sp, KEY_COMPACTBARGLASS, false)) "glass" else "dark-glass"
    }

    fun resolveSsInfoBarStyle(sp: SharedPreferences): String {
        val style = getStringSafely(sp, KEY_SCREENSAVERINFOBARSTYLE, "").trim()
        if (style == "dark-glass" || style == "glass" || style == "solid") return style
        return "dark-glass"
    }

    /** Atomically merge native updates into SharedPreferences + dedicated web prefs, persist to disk, and broadcast. */
    @Synchronized
    fun updatePrefs(
        context: Context,
        updates: Map<String, Any?>,
        broadcast: Boolean = true,
        useApply: Boolean = false,
        persist: Boolean = true,
        commitSync: Boolean = false
    ) {
        try {
            val sp = prefs(context)
            val edit = sp.edit()
            val rawWeb = getWebPrefsJson(context)
            val webObj = try {
                if (rawWeb.trim().startsWith("{")) org.json.JSONObject(rawWeb) else org.json.JSONObject()
            } catch (_: Throwable) {
                org.json.JSONObject()
            }
            for ((k, v) in updates) {
                when (v) {
                    null -> {
                        edit.remove(k)
                        webObj.remove(k)
                        putCacheValue(k, null)
                    }
                    is Boolean -> {
                        edit.putBoolean(k, v)
                        webObj.put(k, v)
                        putCacheValue(k, v)
                    }
                    is Int -> {
                        edit.putInt(k, v)
                        webObj.put(k, v)
                        putCacheValue(k, v)
                    }
                    is Long -> {
                        if (v in Int.MIN_VALUE..Int.MAX_VALUE) {
                            edit.putInt(k, v.toInt())
                            putCacheValue(k, v.toInt())
                        } else {
                            edit.putLong(k, v)
                            putCacheValue(k, v)
                        }
                        webObj.put(k, v)
                    }
                    is Float -> {
                        edit.putFloat(k, v)
                        webObj.put(k, v.toDouble())
                        putCacheValue(k, v)
                    }
                    is Double -> {
                        edit.putFloat(k, v.toFloat())
                        webObj.put(k, v)
                        putCacheValue(k, v.toFloat())
                    }
                    is org.json.JSONArray, is org.json.JSONObject -> {
                        val s = v.toString()
                        edit.putString(k, s)
                        webObj.put(k, v)
                        putCacheValue(k, s)
                    }
                    is String -> {
                        edit.putString(k, v)
                        putCacheValue(k, v)
                        val trimmed = v.trim()
                        if ((trimmed.startsWith("[") && trimmed.endsWith("]"))) {
                            try { webObj.put(k, org.json.JSONArray(trimmed)) } catch (_: Throwable) { webObj.put(k, v) }
                        } else if (trimmed.startsWith("{") && trimmed.endsWith("}")) {
                            try { webObj.put(k, org.json.JSONObject(trimmed)) } catch (_: Throwable) { webObj.put(k, v) }
                        } else {
                            webObj.put(k, v)
                        }
                    }
                    else -> {
                        val s = v.toString()
                        edit.putString(k, s)
                        webObj.put(k, s)
                        putCacheValue(k, s)
                    }
                }
            }
            if (updates.containsKey(KEY_DOCKORDER)) {
                edit.putBoolean(KEY_DOCK_CONFIGURED, true)
                webObj.put(KEY_DOCK_CONFIGURED, true)
                putCacheValue(KEY_DOCK_CONFIGURED, true)
            }
            val affectsHome = updates.keys.any { !isNonHomeKey(it) } || updates.containsKey(KEY_DOCKORDER)
            if (affectsHome) {
                val ts = System.currentTimeMillis()
                edit.putLong("__last_updated_ms", ts)
                putCacheValue("__last_updated_ms", ts)
            }
            // Keep the bulky 500-URL anti-repeat log out of the hot web-prefs JSON file.
            webObj.remove(KEY_WALLPAPER_SEEN_URLS)
            putWebPrefsJson(context, webObj.toString(), commitSync = commitSync)
            if (commitSync) edit.commit() else edit.apply()
            if (persist) {
                val onMainThread = try {
                    android.os.Looper.myLooper() == android.os.Looper.getMainLooper()
                } catch (_: Throwable) { false }
                // Never block the UI thread on the big backup file: move it to a worker thread.
                if ((useApply || onMainThread) && !commitSync) {
                    val appCtx = context.applicationContext ?: context
                    Thread { try { savePersistentState(appCtx) } catch (_: Throwable) { } }.start()
                } else {
                    savePersistentState(context)
                }
            }
            if (broadcast) {
                val changedKeys = ArrayList(updates.keys.filter { !isNonHomeKey(it) })
                if (changedKeys.isNotEmpty()) {
                    val intent = android.content.Intent("com.wael.tvlauncher.SETTINGS_CHANGED")
                        .setPackage(context.packageName)
                        .putStringArrayListExtra("changedKeys", changedKeys)
                    context.sendBroadcast(intent)
                }
            }
        } catch (_: Throwable) {
        }
    }

    private val debounceLock = Any()
    private val debounceHandler = android.os.Handler(android.os.Looper.getMainLooper())
    private val pendingBatchUpdates = LinkedHashMap<String, Any?>()
    private var pendingBatchBroadcast = false
    private var pendingBatchPersist = false
    private var pendingBatchCtx: Context? = null
    private val flushBatchRunnable = Runnable { flushPendingPrefs() }

    /** Coalesce rapid slider updates into a single SharedPreferences batch commit (~80ms). */
    fun updatePrefsDebounced(
        context: Context,
        updates: Map<String, Any?>,
        broadcast: Boolean = true,
        persist: Boolean = true,
        delayMs: Long = 80L
    ) {
        val appCtx = context.applicationContext ?: context
        synchronized(debounceLock) {
            pendingBatchCtx = appCtx
            pendingBatchUpdates.putAll(updates)
            if (broadcast) pendingBatchBroadcast = true
            if (persist) pendingBatchPersist = true
            // Update in-memory cache immediately so UI reads reflect latest value on frame 0
            for ((k, v) in updates) {
                putCacheValue(k, v)
            }
        }
        debounceHandler.removeCallbacks(flushBatchRunnable)
        debounceHandler.postDelayed(flushBatchRunnable, delayMs.coerceIn(16L, 400L))
    }

    /** Flush any queued debounced preference updates immediately (safe on onPause/onDestroy). */
    fun flushPendingPrefs(commitSync: Boolean = false) {
        val ctx: Context
        val snap: LinkedHashMap<String, Any?>
        val bcast: Boolean
        val persist: Boolean
        synchronized(debounceLock) {
            if (pendingBatchUpdates.isEmpty()) return
            ctx = pendingBatchCtx ?: return
            snap = LinkedHashMap(pendingBatchUpdates)
            bcast = pendingBatchBroadcast
            persist = pendingBatchPersist
            pendingBatchUpdates.clear()
            pendingBatchBroadcast = false
            pendingBatchPersist = false
        }
        debounceHandler.removeCallbacks(flushBatchRunnable)
        updatePrefs(ctx, snap, broadcast = bcast, useApply = !commitSync, commitSync = commitSync, persist = persist)
    }

    /** Resolve an Android Typeface matching KEY_FONTWEIGHTMODE (300..900) cleanly across API 23..34+. */
    fun resolveFontWeightTypeface(sp: SharedPreferences, base: android.graphics.Typeface? = null): android.graphics.Typeface {
        val weight = getIntSafely(sp, KEY_FONTWEIGHTMODE, 400).coerceIn(100, 900)
        val safeBase = base ?: android.graphics.Typeface.DEFAULT
        return try {
            if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.P) {
                android.graphics.Typeface.create(safeBase, weight, false)
            } else {
                android.graphics.Typeface.create(safeBase, if (weight >= 600) android.graphics.Typeface.BOLD else android.graphics.Typeface.NORMAL)
            }
        } catch (_: Throwable) {
            if (weight >= 600) android.graphics.Typeface.DEFAULT_BOLD else safeBase
        }
    }

    /** Keys owned by sub-activities/background workers that never change Home screen rendering. */
    fun isNonHomeKey(key: String): Boolean {
        return key == "kahf_done" ||
            key == KEY_KAHF_DONE_DATE ||
            key == "khatmah_page" ||
            key == KEY_SLEEP_AUDIO_ID ||
            key == KEY_LIVEWP_SOURCE ||
            key == KEY_LIVEWP_SOUND ||
            key == KEY_LIVEWP_TIMER_MIN ||
            key == KEY_LIVEWP_SCREENSAVER_ENABLED ||
            key == KEY_LIVEWP_SCREENSAVER_MIN ||
            key == KEY_LIVEWP_ROTATE_MIN ||
            key == KEY_ACTIVESURAHNUM ||
            key == KEY_MUSHAFRECITERID ||
            key == KEY_MUSHAFFULLSCREEN ||
            key == KEY_MUSHAFBOOKMARKSURAH ||
            key == KEY_MUSHAFBOOKMARKAYAH ||
            key == KEY_FAVORITEHADITHIDS ||
            key == KEY_ADHKARREMAINING ||
            key == KEY_PAGEBGTHEME ||
            key == KEY_PAGEBGCUSTOMHEX ||
            key == KEY_AUTO_UPDATE_CHECK ||
            key == "settingsLivePreviewEnabled" ||
            key == "appLaunchCounts" ||
            key.startsWith("mushaf") ||
            key.startsWith("hadith") ||
            key.startsWith("lastUpdate") ||
            key.startsWith("updateAvailable") ||
            key.startsWith("pendingUpdate") ||
            key.startsWith("installedApk") ||
            key.startsWith("setup") ||
            key.startsWith("boot") ||
            key.startsWith("ss") ||
            key.startsWith("screensaver") ||
            key == KEY_PHOTOCARDMODESS ||
            key == KEY_PHOTOCARDSIZESS ||
            key.startsWith("detail")
    }

    /**
     * Safely merge incoming WebView prefs JSON into native SharedPreferences without
     * overwriting native-owned keys (dockOrder, dockFavorites, dockName_*, updater, etc.).
     * Returns true if at least one key changed.
     */
    @Synchronized
    fun mergeWebPrefsJson(context: Context, json: String): Boolean {
        return mergeWebPrefsJsonKeys(context, json).isNotEmpty()
    }

    /** Same as [mergeWebPrefsJson] but returns the exact set of modified keys. */
    @Synchronized
    fun mergeWebPrefsJsonKeys(context: Context, json: String): Set<String> {
        return try {
            val trimmed = json.trim()
            if (!trimmed.startsWith("{")) return emptySet()
            val incoming = org.json.JSONObject(trimmed)
            val sp = prefs(context)
            val currentRaw = getWebPrefsJson(context)
            val mergedWeb = try {
                if (currentRaw.trim().startsWith("{")) org.json.JSONObject(currentRaw) else org.json.JSONObject()
            } catch (_: Throwable) {
                org.json.JSONObject()
            }
            val edit = sp.edit()
            val changedKeys = LinkedHashSet<String>()
            val keys = incoming.keys()
            while (keys.hasNext()) {
                val k = keys.next()
                if (k in NATIVE_PROTECTED_WEB_KEYS || k.startsWith("dockName_") || k.startsWith("__")) {
                    continue
                }
                val v = incoming.get(k)
                val prev = mergedWeb.opt(k)
                val same = when {
                    prev == null && v === org.json.JSONObject.NULL -> true
                    prev != null && prev.toString() == v.toString() -> true
                    else -> false
                }
                if (same && (sp.contains(k) || v === org.json.JSONObject.NULL)) continue
                changedKeys.add(k)
                when (v) {
                    is Boolean -> { edit.putBoolean(k, v); mergedWeb.put(k, v); putCacheValue(k, v) }
                    is Int -> { edit.putInt(k, v); mergedWeb.put(k, v); putCacheValue(k, v) }
                    is Long -> {
                        if (v in Int.MIN_VALUE..Int.MAX_VALUE) { edit.putInt(k, v.toInt()); putCacheValue(k, v.toInt()) }
                        else { edit.putLong(k, v); putCacheValue(k, v) }
                        mergedWeb.put(k, v)
                    }
                    is Double -> {
                        if (v.isFinite() && v == kotlin.math.floor(v) && v >= Int.MIN_VALUE && v <= Int.MAX_VALUE) {
                            edit.putInt(k, v.toInt())
                            putCacheValue(k, v.toInt())
                        } else {
                            edit.putFloat(k, v.toFloat())
                            putCacheValue(k, v.toFloat())
                        }
                        mergedWeb.put(k, v)
                    }
                    is Float -> { edit.putFloat(k, v); mergedWeb.put(k, v.toDouble()); putCacheValue(k, v) }
                    is Number -> { edit.putFloat(k, v.toFloat()); mergedWeb.put(k, v); putCacheValue(k, v.toFloat()) }
                    is org.json.JSONObject, is org.json.JSONArray -> { val s = v.toString(); edit.putString(k, s); mergedWeb.put(k, v); putCacheValue(k, s) }
                    org.json.JSONObject.NULL -> { edit.remove(k); mergedWeb.remove(k); putCacheValue(k, null) }
                    is String -> { edit.putString(k, v); mergedWeb.put(k, v); putCacheValue(k, v) }
                    else -> { val s = v.toString(); edit.putString(k, s); mergedWeb.put(k, s); putCacheValue(k, s) }
                }
            }
            if (changedKeys.isEmpty()) return emptySet()
            // Always keep authoritative native dock values mirrored inside web prefs JSON.
            if (sp.contains(KEY_DOCKORDER)) mergedWeb.put(KEY_DOCKORDER, getStringSafely(sp, KEY_DOCKORDER, ""))
            if (sp.contains(KEY_DOCKFAVORITES)) mergedWeb.put(KEY_DOCKFAVORITES, getStringSafely(sp, KEY_DOCKFAVORITES, ""))
            if (sp.contains(KEY_DOCK_CONFIGURED)) mergedWeb.put(KEY_DOCK_CONFIGURED, getBooleanSafely(sp, KEY_DOCK_CONFIGURED, false))
            if (changedKeys.any { !isNonHomeKey(it) }) {
                edit.putLong("__last_updated_ms", System.currentTimeMillis())
            }
            putWebPrefsJson(context, mergedWeb.toString(), commitSync = false)
            edit.apply()
            changedKeys
        } catch (_: Throwable) {
            emptySet()
        }
    }

    /** Resolve consistent dark glass page background across Quran, Hadith, Adhkar, and Detail screens. */
    fun resolvePageBgColor(context: Context, accentColor: Int): Int {
        val sp = prefs(context)
        val mode = getStringSafely(sp, KEY_PAGEBGTHEME, "adaptive")
        return when (mode) {
            "dark" -> android.graphics.Color.rgb(11, 15, 23)
            "custom" -> {
                val hex = getStringSafely(sp, KEY_PAGEBGCUSTOMHEX, "#0e1524")
                try {
                    android.graphics.Color.parseColor(hex)
                } catch (_: Throwable) {
                    android.graphics.Color.rgb(14, 21, 36)
                }
            }
            else -> {
                val r = (12 * 0.80f + android.graphics.Color.red(accentColor) * 0.20f).toInt().coerceIn(8, 52)
                val g = (17 * 0.80f + android.graphics.Color.green(accentColor) * 0.20f).toInt().coerceIn(10, 56)
                val b = (28 * 0.80f + android.graphics.Color.blue(accentColor) * 0.20f).toInt().coerceIn(16, 68)
                android.graphics.Color.rgb(r, g, b)
            }
        }
    }

    /** Resolve active adaptive accent color from live resolved RGB, custom color mode, or wallpaper index. */
    fun resolveAccentColor(context: Context): Int {
        val sp = prefs(context)
        val mode = getStringSafely(sp, KEY_THEMECOLORMODE, "adaptive")
        if (mode == "custom") {
            val hex = getStringSafely(sp, KEY_CUSTOMCOLORHEX, "#38bdf8").trim()
            try { return android.graphics.Color.parseColor(hex) } catch (_: Throwable) { }
        }
        val cachedRgb = getStringSafely(sp, KEY_RESOLVEDACCENTRGB, "").trim()
        if (cachedRgb.isNotBlank()) {
            val parts = cachedRgb.split(",")
            if (parts.size == 3) {
                try {
                    return android.graphics.Color.rgb(
                        parts[0].trim().toInt().coerceIn(0, 255),
                        parts[1].trim().toInt().coerceIn(0, 255),
                        parts[2].trim().toInt().coerceIn(0, 255)
                    )
                } catch (_: Throwable) { }
            }
        }
        val idx = getIntSafely(sp, KEY_WALLPAPERIDX, 0)
        return when (idx % 4) {
            0 -> android.graphics.Color.rgb(224, 158, 72)
            1 -> android.graphics.Color.rgb(74, 222, 128)
            2 -> android.graphics.Color.rgb(56, 189, 248)
            else -> android.graphics.Color.rgb(167, 139, 250)
        }
    }

    fun isEasternNumerals(sp: android.content.SharedPreferences): Boolean {
        val raw = getStringSafely(sp, KEY_CLOCKNUMERALS, "en").trim().lowercase(java.util.Locale.US)
        return raw == "ar" || raw == "arab" || raw == "arabic" || raw == "eastern"
    }

    /**
     * Full 10+2 adaptive color palette derived from the active wallpaper or custom accent
     * with guaranteed WCAG >= 4.5 contrast ratios for TV legibility.
     */
    data class AdaptivePalette(
        val panel: Int,
        val text: Int,
        val sub: Int,
        val pill: Int,
        val onPill: Int,
        val onPillSub: Int,
        val accent: Int,
        val highlightPh: Int,
        val deepPk: Int,
        val tile: Int,
        val divider: Int,
        val onAccentInk: Int
    ) {
        fun serialize(): String = listOf(
            panel, text, sub, pill, onPill, onPillSub,
            accent, highlightPh, deepPk, tile, divider, onAccentInk
        ).joinToString(",")

        companion object {
            fun deserialize(raw: String?): AdaptivePalette? {
                if (raw.isNullOrBlank()) return null
                val parts = raw.split(",")
                if (parts.size != 12) return null
                return try {
                    AdaptivePalette(
                        panel = parts[0].toInt(),
                        text = parts[1].toInt(),
                        sub = parts[2].toInt(),
                        pill = parts[3].toInt(),
                        onPill = parts[4].toInt(),
                        onPillSub = parts[5].toInt(),
                        accent = parts[6].toInt(),
                        highlightPh = parts[7].toInt(),
                        deepPk = parts[8].toInt(),
                        tile = parts[9].toInt(),
                        divider = parts[10].toInt(),
                        onAccentInk = parts[11].toInt()
                    )
                } catch (_: Throwable) {
                    null
                }
            }
        }
    }

    @Volatile
    private var cachedAdaptivePalette: AdaptivePalette? = null

    @Volatile
    private var cachedPaletteSourceColor: Int = 0

    private fun mixArgb(a: Int, b: Int, t: Float): Int {
        val f = t.coerceIn(0f, 1f)
        val inv = 1f - f
        val r = (android.graphics.Color.red(a) * inv + android.graphics.Color.red(b) * f).toInt().coerceIn(0, 255)
        val g = (android.graphics.Color.green(a) * inv + android.graphics.Color.green(b) * f).toInt().coerceIn(0, 255)
        val bl = (android.graphics.Color.blue(a) * inv + android.graphics.Color.blue(b) * f).toInt().coerceIn(0, 255)
        return android.graphics.Color.rgb(r, g, bl)
    }

    private fun hslToRgbInt(hDeg: Float, sIn: Float, lIn: Float): Int {
        val h = (((hDeg % 360f) + 360f) % 360f) / 360f
        val s = sIn.coerceIn(0f, 1f)
        val l = lIn.coerceIn(0f, 1f)
        if (s <= 0.0001f) {
            val v = (l * 255f).toInt().coerceIn(0, 255)
            return android.graphics.Color.rgb(v, v, v)
        }
        val q = if (l < 0.5f) l * (1f + s) else l + s - l * s
        val p = 2f * l - q
        fun hue2rgb(tIn: Float): Float {
            var t = tIn
            if (t < 0f) t += 1f
            if (t > 1f) t -= 1f
            return when {
                t < 1f / 6f -> p + (q - p) * 6f * t
                t < 0.5f -> q
                t < 2f / 3f -> p + (q - p) * (2f / 3f - t) * 6f
                else -> p
            }
        }
        val r = (hue2rgb(h + 1f / 3f) * 255f).toInt().coerceIn(0, 255)
        val g = (hue2rgb(h) * 255f).toInt().coerceIn(0, 255)
        val b = (hue2rgb(h - 1f / 3f) * 255f).toInt().coerceIn(0, 255)
        return android.graphics.Color.rgb(r, g, b)
    }

    @Volatile
    private var cachedCardLumaWpKey: String = ""

    @Volatile
    private var cachedCardLumaVal: Float = 0.55f

    /** Estimate 75th-percentile perceptual brightness (0..1) behind the center card from cached wallpaper bitmap. */
    fun estimateCardWallpaperLuma(context: Context): Float {
        val bmp = getCachedWallpaperBitmapOrNull() ?: return 0.55f
        val wpKey = cachedWallpaperKey
        if (wpKey.isNotEmpty() && cachedCardLumaWpKey == wpKey) return cachedCardLumaVal
        return try {
            val w = bmp.width
            val h = bmp.height
            if (w < 8 || h < 8) return 0.55f
            val lumas = FloatArray(25)
            var idx = 0
            for (iy in 0 until 5) {
                val py = ((0.22f + iy * 0.13f) * h).toInt().coerceIn(0, h - 1)
                for (ix in 0 until 5) {
                    val px = ((0.25f + ix * 0.125f) * w).toInt().coerceIn(0, w - 1)
                    val c = bmp.getPixel(px, py)
                    val l = (0.2126f * android.graphics.Color.red(c) +
                        0.7152f * android.graphics.Color.green(c) +
                        0.0722f * android.graphics.Color.blue(c)) / 255f
                    lumas[idx++] = l
                }
            }
            java.util.Arrays.sort(lumas)
            val p75 = lumas[18].coerceIn(0.08f, 0.96f)
            cachedCardLumaWpKey = wpKey
            cachedCardLumaVal = p75
            p75
        } catch (_: Throwable) {
            0.55f
        }
    }

    fun relLum(color: Int): Double {
        fun lin(c: Int): Double {
            val v = c / 255.0
            return if (v <= 0.03928) v / 12.92 else Math.pow((v + 0.055) / 1.055, 2.4)
        }
        return 0.2126 * lin(android.graphics.Color.red(color)) +
            0.7152 * lin(android.graphics.Color.green(color)) +
            0.0722 * lin(android.graphics.Color.blue(color))
    }

    fun wcagContrast(c1: Int, c2: Int): Double {
        val l1 = relLum(c1)
        val l2 = relLum(c2)
        val hi = maxOf(l1, l2)
        val lo = minOf(l1, l2)
        return (hi + 0.05) / (lo + 0.05)
    }

    /** Guarantee WCAG contrast ratio against an estimated effective background color by lifting luminance smoothly. */
    fun ensureContrastOnBg(fgColor: Int, bgColor: Int, minContrast: Double = 4.5): Int {
        if (wcagContrast(fgColor, bgColor) >= minContrast) return fgColor
        val bgLum = relLum(bgColor)
        val targetTarget = if (bgLum < 0.45) android.graphics.Color.WHITE else android.graphics.Color.rgb(12, 16, 24)
        for (step in 1..14) {
            val cand = mixArgb(fgColor, targetTarget, step / 14f)
            if (wcagContrast(cand, bgColor) >= minContrast) return cand
        }
        return targetTarget
    }

    private fun rgbToHsl(color: Int): FloatArray {
        val r = android.graphics.Color.red(color) / 255f
        val g = android.graphics.Color.green(color) / 255f
        val b = android.graphics.Color.blue(color) / 255f
        val mx = maxOf(r, g, b)
        val mn = minOf(r, g, b)
        val l = (mx + mn) * 0.5f
        val c = mx - mn
        if (c < 1e-4f) return floatArrayOf(214f, 0f, l)
        val h = when (mx) {
            r -> 60f * (((g - b) / c) % 6f)
            g -> 60f * (((b - r) / c) + 2f)
            else -> 60f * (((r - g) / c) + 4f)
        }.let { if (it < 0f) it + 360f else it }
        val denom = (1f - kotlin.math.abs(mx + mn - 1f)).coerceAtLeast(1e-4f)
        val s = (c / denom).coerceIn(0f, 1f)
        return floatArrayOf(h, s, l.coerceIn(0f, 1f))
    }

    /**
     * Unifies and locks adaptive accent colors across all wallpapers:
     * enforces minimum Saturation >= 65% and Lightness strictly within 58%..70%
     * so extracted hues never wash out toward white on bright/pale backgrounds.
     */
    fun normalizeAdaptiveAccent(color: Int, minSat: Float = 0.65f, minL: Float = 0.58f, maxL: Float = 0.70f): Int {
        val hsl = rgbToHsl(color)
        val hue = if (hsl[1] < 0.04f) 214f else hsl[0]
        val sat = hsl[1].coerceIn(minSat, 0.90f)
        val lig = hsl[2].coerceIn(minL, maxL)
        return hslToRgbInt(hue, sat, lig)
    }

    private fun readableHsl(hDeg: Float, s: Float, startL: Float, stepL: Float, onColor: Int): Int {
        var l = startL
        for (step in 0 until 12) {
            val c = hslToRgbInt(hDeg, s, l)
            if (wcagContrast(c, onColor) >= 4.5) return c
            l = (l + stepL).coerceIn(0f, 1f)
        }
        return hslToRgbInt(hDeg, s, l)
    }

    private fun scaleRgbHalf(color: Int): Int = android.graphics.Color.rgb(
        (android.graphics.Color.red(color) * 0.5f).toInt().coerceIn(0, 255),
        (android.graphics.Color.green(color) * 0.5f).toInt().coerceIn(0, 255),
        (android.graphics.Color.blue(color) * 0.5f).toInt().coerceIn(0, 255)
    )

    fun computeAdaptivePaletteFromHsl(hDeg: Float, sat: Float, isGrey: Boolean): AdaptivePalette {
        fun satFn(v: Float): Float = if (isGrey) 0.08f else v
        val panel = hslToRgbInt(hDeg, satFn(minOf(sat, 0.35f)), 0.12f)
        val text = readableHsl(hDeg, satFn(0.20f), 0.92f, +0.02f, panel)
        val sub = hslToRgbInt(hDeg, satFn(0.12f), 0.66f)
        val pill = hslToRgbInt(hDeg, satFn(0.35f), 0.90f)
        val onPill = readableHsl(hDeg, satFn(0.35f), 0.11f, -0.02f, pill)
        val onPillSub = hslToRgbInt(hDeg, satFn(0.25f), 0.32f)

        // Strict saturation floor (>= 65%) and bounded lightness (58%..70%) across ALL wallpapers
        val accentHue = if (isGrey) 214f else hDeg
        val asSat = if (isGrey) 0.65f else sat.coerceIn(0.65f, 0.90f)
        var al = 0.68f
        while (al > 0.58f) {
            val deepCandidate = scaleRgbHalf(hslToRgbInt(accentHue, asSat, al))
            val nextL = (al - 0.02f).coerceAtLeast(0.58f)
            val panelCandidate = hslToRgbInt(accentHue, asSat, nextL)
            if (wcagContrast(deepCandidate, pill) < 4.5 && wcagContrast(panelCandidate, panel) >= 4.5) {
                al = nextL
            } else {
                break
            }
        }
        var finalAl = al.coerceIn(0.58f, 0.70f)
        for (step in 0 until 8) {
            val cand = hslToRgbInt(accentHue, asSat, finalAl)
            if (wcagContrast(cand, panel) >= 4.5 || finalAl >= 0.70f) break
            finalAl = (finalAl + 0.02f).coerceAtMost(0.70f)
        }
        val accent = hslToRgbInt(accentHue, asSat, finalAl.coerceIn(0.58f, 0.70f))
        val highlightPh = mixArgb(accent, android.graphics.Color.WHITE, 0.36f)
        val deepPk = scaleRgbHalf(accent)
        val tile = hslToRgbInt(hDeg, satFn(0.22f), 0.18f)
        val divider = hslToRgbInt(hDeg, satFn(0.18f), 0.24f)
        val onAccentInk = if (wcagContrast(onPill, accent) >= 4.5) onPill else panel
        return AdaptivePalette(
            panel = panel,
            text = text,
            sub = sub,
            pill = pill,
            onPill = onPill,
            onPillSub = onPillSub,
            accent = accent,
            highlightPh = highlightPh,
            deepPk = deepPk,
            tile = tile,
            divider = divider,
            onAccentInk = onAccentInk
        )
    }

    fun computeAdaptivePaletteForColor(color: Int): AdaptivePalette {
        val r = android.graphics.Color.red(color) / 255f
        val g = android.graphics.Color.green(color) / 255f
        val b = android.graphics.Color.blue(color) / 255f
        val mx = maxOf(r, g, b)
        val mn = minOf(r, g, b)
        val c = mx - mn
        if (c < 0.04f) {
            return computeAdaptivePaletteFromHsl(214f, 0.65f, isGrey = true)
        }
        val h = when (mx) {
            r -> 60f * (((g - b) / c) % 6f)
            g -> 60f * (((b - r) / c) + 2f)
            else -> 60f * (((r - g) / c) + 4f)
        }.let { if (it < 0f) it + 360f else it }
        val denom = (1f - kotlin.math.abs(mx + mn - 1f)).coerceAtLeast(1e-4f)
        val sat = (c / denom).coerceIn(0f, 1f)
        return computeAdaptivePaletteFromHsl(h, sat, isGrey = false)
    }

    /** Resolve the complete 12-token AdaptivePalette for current wallpaper or custom theme color. */
    fun resolveAdaptivePalette(context: Context): AdaptivePalette {
        val sp = prefs(context)
        val mode = getStringSafely(sp, KEY_THEMECOLORMODE, "adaptive")
        if (mode == "custom") {
            val hex = getStringSafely(sp, KEY_CUSTOMCOLORHEX, "#38bdf8").trim()
            val customCol = try { android.graphics.Color.parseColor(hex) } catch (_: Throwable) { android.graphics.Color.rgb(56, 189, 248) }
            val existing = cachedAdaptivePalette
            if (existing != null && cachedPaletteSourceColor == customCol) return existing
            return computeAdaptivePaletteForColor(customCol).also {
                cachedAdaptivePalette = it
                cachedPaletteSourceColor = customCol
            }
        }
        val accent = resolveAccentColor(context)
        val existing = cachedAdaptivePalette
        if (existing != null && cachedPaletteSourceColor == accent) return existing
        val stored = AdaptivePalette.deserialize(getStringSafely(sp, KEY_RESOLVEDPALETTE, ""))
        if (stored != null) {
            val normAccent = normalizeAdaptiveAccent(stored.accent)
            val normalized = if (normAccent != stored.accent) {
                stored.copy(
                    accent = normAccent,
                    highlightPh = mixArgb(normAccent, android.graphics.Color.WHITE, 0.36f),
                    deepPk = scaleRgbHalf(normAccent)
                )
            } else stored
            cachedAdaptivePalette = normalized
            cachedPaletteSourceColor = normalized.accent
            return normalized
        }
        return computeAdaptivePaletteForColor(accent).also {
            cachedAdaptivePalette = it
            cachedPaletteSourceColor = it.accent
        }
    }

    /** Persist extracted accent RGB cleanly without bumping __last_updated_ms or triggering WebView reload loops. */
    fun persistResolvedAccentRgb(
        context: Context,
        rgb: String,
        resolvedColor: Int,
        forceBroadcast: Boolean = false,
        palette: AdaptivePalette? = null
    ) {
        try {
            val clean = rgb.trim()
            if (clean.isBlank()) return
            val sp = prefs(context)
            val prev = getStringSafely(sp, KEY_RESOLVEDACCENTRGB, "").trim()
            val palObj = palette ?: computeAdaptivePaletteForColor(resolvedColor)
            val palSerialized = palObj.serialize()
            val prevPal = getStringSafely(sp, KEY_RESOLVEDPALETTE, "").trim()
            val changed = prev != clean || prevPal != palSerialized
            cachedAdaptivePalette = palObj
            cachedPaletteSourceColor = resolvedColor
            if (changed) {
                sp.edit()
                    .putString(KEY_RESOLVEDACCENTRGB, clean)
                    .putString(KEY_RESOLVEDPALETTE, palSerialized)
                    .apply()
                putCacheValue(KEY_RESOLVEDACCENTRGB, clean)
                putCacheValue(KEY_RESOLVEDPALETTE, palSerialized)
            }
            if (changed || forceBroadcast) {
                context.sendBroadcast(
                    android.content.Intent("com.wael.tvlauncher.ACCENT_CHANGED")
                        .setPackage(context.packageName)
                        .putExtra("accentColor", resolvedColor)
                        .putExtra("rgb", clean)
                )
            }
        } catch (_: Throwable) {
        }
    }

    /** App-private folder storing permanently copied local device wallpapers. */
    fun localWallpapersDir(context: Context): java.io.File {
        val dir = java.io.File(context.filesDir, "custom_wallpapers")
        if (!dir.exists()) {
            try { dir.mkdirs() } catch (_: Throwable) { }
        }
        return dir
    }

    /** Resolve a /local-wp/<name> WebView path safely against custom_wallpapers (no traversal). */
    fun resolveLocalWallpaperFile(context: Context, relativePath: String): java.io.File? {
        val cleanName = relativePath.trimStart('/').substringAfterLast('/')
        if (cleanName.isBlank() || cleanName.contains("..") || cleanName.contains("/") || cleanName.contains("\\")) {
            return null
        }
        val f = java.io.File(localWallpapersDir(context), cleanName)
        return if (f.exists() && f.isFile) f else null
    }

    /** Detect MIME type for a local wallpaper file extension. */
    fun mimeForImageFile(file: java.io.File): String = when (file.extension.lowercase(java.util.Locale.US)) {
        "png" -> "image/png"
        "webp" -> "image/webp"
        "gif" -> "image/gif"
        "bmp" -> "image/bmp"
        else -> "image/jpeg"
    }

    /** Delete all copied local wallpapers inside custom_wallpapers. */
    fun clearLocalWallpapers(context: Context) {
        try {
            val dir = java.io.File(context.filesDir, "custom_wallpapers")
            if (dir.exists()) {
                dir.listFiles()?.forEach { try { it.delete() } catch (_: Throwable) { } }
            }
        } catch (_: Throwable) { }
    }

    /** Increment launch count for an app package to support usage-based dock sorting. */
    fun recordAppLaunch(context: Context, pkg: String) {
        try {
            if (pkg.isBlank()) return
            val sp = prefs(context)
            val raw = getStringSafely(sp, KEY_APPLAUNCHCOUNTS, "{}").trim()
            val obj = try {
                if (raw.startsWith("{")) org.json.JSONObject(raw) else org.json.JSONObject()
            } catch (_: Throwable) {
                org.json.JSONObject()
            }
            val next = obj.optInt(pkg, 0) + 1
            obj.put(pkg, next)
            updatePrefs(context, mapOf(KEY_APPLAUNCHCOUNTS to obj), broadcast = false)
        } catch (_: Throwable) {
        }
    }

    /**
     * Build smart local currency pairs (USD, JOD, EUR, SAR, EGP, AED, KWD, QAR, TRY -> quote)
     * plus Gold / Silver / Oil commodities when resetting or seeding from scratch.
     */
    fun buildLocalCurrencyForexArray(
        context: Context,
        countryCode: String
    ): org.json.JSONArray {
        val out = org.json.JSONArray()
        try {
            val countriesJson = context.assets.open("data/cities/countries.json").bufferedReader(Charsets.UTF_8).use {
                org.json.JSONObject(it.readText())
            }
            val miscJson = context.assets.open("data/main/misc.json").bufferedReader(Charsets.UTF_8).use {
                org.json.JSONObject(it.readText())
            }
            val countriesArr = countriesJson.optJSONArray("countries") ?: org.json.JSONArray()
            var qCode = "ILS"
            var qShort = "شيكل"
            var qSymbol = "₪"
            val cc = countryCode.trim().uppercase(java.util.Locale.US).ifBlank { "PS" }
            for (i in 0 until countriesArr.length()) {
                val cObj = countriesArr.optJSONObject(i) ?: continue
                if (cObj.optString("code", "").equals(cc, ignoreCase = true)) {
                    val curObj = cObj.optJSONObject("currency")
                    if (curObj != null) {
                        qCode = curObj.optString("code", qCode).ifBlank { qCode }
                        qSymbol = curObj.optString("symbol", qCode).ifBlank { qCode }
                        qShort = curObj.optString("name", qCode).ifBlank { qCode }
                    }
                    break
                }
            }
            val currenciesArr = miscJson.optJSONArray("FOREX_CURRENCIES_AR") ?: org.json.JSONArray()
            val curMap = LinkedHashMap<String, org.json.JSONObject>()
            for (i in 0 until currenciesArr.length()) {
                val c = currenciesArr.optJSONObject(i) ?: continue
                val code = c.optString("code", "")
                if (code.isNotBlank()) curMap[code] = c
            }
            curMap[qCode]?.let { meta ->
                qShort = meta.optString("shortName", qShort).ifBlank { qShort }
                qSymbol = meta.optString("symbol", qSymbol).ifBlank { qSymbol }
            }
            val baseCodes = listOf("USD", "JOD", "EUR", "SAR", "EGP", "AED", "KWD", "QAR", "TRY")
            for (bCode in baseCodes) {
                if (bCode.equals(qCode, ignoreCase = true)) continue
                val bMeta = curMap[bCode]
                val bName = bMeta?.optString("shortName", bCode)?.ifBlank { bCode } ?: bCode
                out.put(org.json.JSONObject().apply {
                    put("id", "fx-$bCode-$qCode")
                    put("kind", "forex")
                    put("base", bCode)
                    put("quote", qCode)
                    put("label", "$bName / $qShort")
                    put("symbol", qSymbol)
                    put("value", "تحديث...")
                    put("delta", "")
                    put("trend", "up")
                    put("isAutoLocal", true)
                })
            }
        } catch (_: Throwable) {
        }
        return out
    }

    /** Return Gold, Silver, and Brent Oil commodity items from misc.json catalog (with fallback). */
    fun buildDefaultCommodities(context: Context): List<org.json.JSONObject> {
        val out = ArrayList<org.json.JSONObject>()
        try {
            val miscJson = context.assets.open("data/main/misc.json").bufferedReader(Charsets.UTF_8).use {
                org.json.JSONObject(it.readText())
            }
            val cmds = miscJson.optJSONArray("FOREX_COMMODITIES_CATALOG") ?: org.json.JSONArray()
            val wanted = setOf("cmd-gold", "cmd-silver", "cmd-brent")
            for (i in 0 until cmds.length()) {
                val o = cmds.optJSONObject(i) ?: continue
                if (o.optString("id") in wanted) out.add(org.json.JSONObject(o.toString()))
            }
        } catch (_: Throwable) {
        }
        if (out.none { it.optString("id") == "cmd-gold" }) {
            out.add(org.json.JSONObject().apply {
                put("id", "cmd-gold"); put("kind", "commodity"); put("symbolKey", "gold")
                put("label", "الذهب (أونصة)"); put("value", "$2,648"); put("delta", "+0.62%"); put("trend", "up")
            })
        }
        if (out.none { it.optString("id") == "cmd-silver" }) {
            out.add(org.json.JSONObject().apply {
                put("id", "cmd-silver"); put("kind", "commodity"); put("symbolKey", "silver")
                put("label", "الفضة (أونصة)"); put("value", "$31.40"); put("delta", "+0.48%"); put("trend", "up")
            })
        }
        if (out.none { it.optString("id") == "cmd-brent" }) {
            out.add(org.json.JSONObject().apply {
                put("id", "cmd-brent"); put("kind", "commodity"); put("symbolKey", "brent")
                put("label", "نفط برنت"); put("value", "$72.40"); put("delta", "-0.45%"); put("trend", "down")
            })
        }
        return out
    }

    /**
     * Sync smart local currency pairs whenever country changes or user restores defaults.
     * Preserves custom user-added pairs (items without isAutoLocal) and adds default commodities if resetting/empty.
     */
    fun syncLocalCurrenciesForCountry(
        context: Context,
        countryCode: String,
        seedCommoditiesIfReset: Boolean = false,
        broadcast: Boolean = true
    ) {
        try {
            val sp = prefs(context)
            val localPairs = buildLocalCurrencyForexArray(context, countryCode)
            val merged = org.json.JSONArray()
            val seenIds = HashSet<String>()
            for (i in 0 until localPairs.length()) {
                val o = localPairs.optJSONObject(i) ?: continue
                val id = o.optString("id")
                if (seenIds.add(id)) merged.put(o)
            }
            if (seedCommoditiesIfReset) {
                for (c in buildDefaultCommodities(context)) {
                    val id = c.optString("id")
                    if (seenIds.add(id)) merged.put(c)
                }
            } else {
                val raw = getStringSafely(sp, KEY_FOREXITEMS, "[]")
                val existing = try { if (raw.trim().startsWith("[")) org.json.JSONArray(raw) else org.json.JSONArray() } catch (_: Throwable) { org.json.JSONArray() }
                if (existing.length() == 0) {
                    for (c in buildDefaultCommodities(context)) {
                        val id = c.optString("id")
                        if (seenIds.add(id)) merged.put(c)
                    }
                } else {
                    for (i in 0 until existing.length()) {
                        val item = existing.optJSONObject(i) ?: continue
                        val isAuto = item.optBoolean("isAutoLocal", false)
                        val id = item.optString("id")
                        if (!isAuto && seenIds.add(id)) {
                            merged.put(item)
                        }
                    }
                }
            }
            updatePrefs(context, mapOf(KEY_FOREXITEMS to merged), broadcast = broadcast)
        } catch (_: Throwable) {
        }
    }

    /** Returns true on low-RAM Android TV devices (<= 2GB physical RAM or ActivityManager.isLowRamDevice). */
    fun isLowRamDevice(context: Context): Boolean {
        return try {
            val am = context.getSystemService(Context.ACTIVITY_SERVICE) as? android.app.ActivityManager
            if (am != null) {
                if (am.isLowRamDevice) return true
                val info = android.app.ActivityManager.MemoryInfo()
                am.getMemoryInfo(info)
                if (info.totalMem > 0L && info.totalMem <= 2_600_000_000L) return true
            }
            false
        } catch (_: Throwable) {
            false
        }
    }

    private val BUNDLED_WALLPAPER_ASSETS = arrayOf(
        "images/wallpapers/wallpaper_desert_sunrise_1796509235907.jpg",
        "images/wallpapers/wallpaper_emerald_valley_1796509235868.jpg",
        "images/wallpapers/wallpaper_twilight_coast_1796509236364.jpg",
        "images/wallpapers/wallpaper_alpine_dusk_1796509236632.jpg"
    )

    @Volatile
    private var cachedWallpaperKey: String = ""
    @Volatile
    private var lastAccentBroadcastWpKey: String = ""

    @Volatile
    private var cachedWallpaperBitmap: android.graphics.Bitmap? = null

    /** Returns the already-decoded wallpaper bitmap in 0ms if available in RAM cache. */
    fun getCachedWallpaperBitmapOrNull(): android.graphics.Bitmap? {
        val existing = cachedWallpaperBitmap
        return if (existing != null && !existing.isRecycled) existing else null
    }

    private sealed class WallpaperSpec(val cacheKey: String) {
        class Bundled(cacheKey: String, val assetPath: String) : WallpaperSpec(cacheKey)
        class LocalFile(cacheKey: String, val file: java.io.File) : WallpaperSpec(cacheKey)
        class RemoteUrl(cacheKey: String, val url: String) : WallpaperSpec(cacheKey)
    }

    private fun buildWallpaperSpecs(context: Context): List<WallpaperSpec> {
        val sp = prefs(context)
        val specs = ArrayList<WallpaperSpec>(BUNDLED_WALLPAPER_ASSETS.size + 16)
        for (asset in BUNDLED_WALLPAPER_ASSETS) {
            specs.add(WallpaperSpec.Bundled("asset:$asset", asset))
        }
        val customRaw = getStringSafely(sp, KEY_CUSTOMWALLPAPERS, "[]")
        try {
            if (customRaw.trim().startsWith("[")) {
                val arr = org.json.JSONArray(customRaw)
                for (i in 0 until arr.length()) {
                    val u = arr.optJSONObject(i)?.optString("url", "")?.trim() ?: ""
                    when {
                        u.startsWith(LOCAL_WP_URL_PREFIX) -> {
                            resolveLocalWallpaperFile(context, u.removePrefix(LOCAL_WP_URL_PREFIX))?.let { f ->
                                specs.add(WallpaperSpec.LocalFile("file:${f.absolutePath}:${f.lastModified()}", f))
                            }
                        }
                        u.startsWith("http://", ignoreCase = true) || u.startsWith("https://", ignoreCase = true) -> {
                            specs.add(WallpaperSpec.RemoteUrl("http:$u", u))
                        }
                    }
                }
            }
        } catch (_: Throwable) { }
        return specs
    }

    fun getWallpaperCount(context: Context): Int = buildWallpaperSpecs(context).size

    @Volatile
    private var autoRefillInFlight: Boolean = false
    @Volatile
    private var lastAutoRefillAttemptMs: Long = 0L

    data class OnlineWallpaperItem(
        val name: String,
        val url: String,
        val thumbUrl: String,
        val source: String
    )

    private fun makeWallpaperThumbUrl(url: String): String {
        val u = url.trim()
        return when {
            u.contains("picsum.photos/seed/") -> u.replace("/1280/720", "/320/180")
            u.contains("i.redd.it/") || u.contains("upload.wikimedia.org/") || u.contains("bing.com/") -> u
            else -> u
        }
    }

    /** Returns up to the last 500 seen wallpaper URLs to prevent repeating across refreshes. */
    fun getSeenWallpaperUrls(context: Context): List<String> {
        val sp = prefs(context)
        val raw = getStringSafely(sp, KEY_WALLPAPER_SEEN_URLS, "[]")
        return try {
            val arr = org.json.JSONArray(raw)
            ArrayList<String>(arr.length()).apply {
                for (i in 0 until arr.length()) {
                    val u = arr.optString(i, "").trim()
                    if (u.startsWith("http", ignoreCase = true)) add(u)
                }
            }
        } catch (_: Throwable) {
            emptyList()
        }
    }

    /** Appends newly used URLs into the rolling anti-repeat history (capped at maxKeep = 500). */
    fun recordSeenWallpaperUrls(context: Context, newUrls: Collection<String>, maxKeep: Int = 500) {
        if (newUrls.isEmpty()) return
        val existing = getSeenWallpaperUrls(context)
        val merged = LinkedHashSet<String>(existing.size + newUrls.size)
        for (u in existing) {
            if (u.startsWith("http", ignoreCase = true)) merged.add(u)
        }
        for (raw in newUrls) {
            val u = raw.trim()
            if (u.startsWith("http", ignoreCase = true)) {
                merged.remove(u)
                merged.add(u)
            }
        }
        val list = merged.toList()
        val trimmed = if (list.size > maxKeep) list.subList(list.size - maxKeep, list.size) else list
        val arr = org.json.JSONArray()
        for (u in trimmed) arr.put(u)
        updatePrefs(context, mapOf(KEY_WALLPAPER_SEEN_URLS to arr.toString()), broadcast = false)
    }

    /**
     * LRU Disk Cache pruning for remote wallpaper images:
     * Keeps active batch images intact and evicts oldest unused cached files beyond maxBytes/maxFiles.
     */
    fun pruneWallpaperDiskCache(
        context: Context,
        activeUrls: Set<String>,
        maxBytes: Long = 28L * 1024L * 1024L,
        maxFiles: Int = 36
    ) {
        try {
            val dir = java.io.File(context.filesDir, "wallpaper_cache")
            if (!dir.exists()) return
            val activeNames = activeUrls
                .filter { it.startsWith("http", ignoreCase = true) }
                .map { remoteWallpaperCacheFile(context, it).name }
                .toSet()
            val files = dir.listFiles()?.filter { it.isFile }?.toMutableList() ?: return
            // First drop obviously unused files if we're replacing or over limits
            val unused = files.filter { it.name !in activeNames }.sortedBy { it.lastModified() }
            var totalBytes = files.sumOf { it.length() }
            var totalCount = files.size
            for (f in unused) {
                if (totalCount <= maxFiles && totalBytes <= maxBytes) break
                val sz = f.length()
                if (try { f.delete() } catch (_: Throwable) { false }) {
                    totalBytes -= sz
                    totalCount--
                }
            }
        } catch (_: Throwable) { }
    }

    private fun readRedditCursorMap(sp: SharedPreferences): MutableMap<String, String> {
        val out = LinkedHashMap<String, String>()
        val raw = getStringSafely(sp, KEY_WALLPAPER_REDDIT_AFTER, "{}")
        try {
            val obj = org.json.JSONObject(raw)
            val keys = obj.keys()
            while (keys.hasNext()) {
                val k = keys.next()
                val v = obj.optString(k, "").trim()
                if (k.isNotBlank() && v.isNotBlank()) out[k] = v
            }
        } catch (_: Throwable) { }
        return out
    }

    private fun saveRedditCursorMap(context: Context, cursors: Map<String, String>) {
        val obj = org.json.JSONObject()
        cursors.forEach { (k, v) -> if (v.isNotBlank()) obj.put(k, v) }
        updatePrefs(context, mapOf(KEY_WALLPAPER_REDDIT_AFTER to obj.toString()), broadcast = false)
    }

    private fun httpGetJsonString(urlStr: String, timeoutMs: Int = 5500, userAgent: String = "WaelTVLauncher/1.1 (Android TV Wallpaper Engine)"): String {
        var conn: java.net.HttpURLConnection? = null
        return try {
            conn = (java.net.URL(urlStr).openConnection() as java.net.HttpURLConnection).apply {
                connectTimeout = timeoutMs
                readTimeout = timeoutMs
                instanceFollowRedirects = true
                setRequestProperty("User-Agent", userAgent)
                setRequestProperty("Accept", "application/json")
            }
            if (conn.responseCode in 200..299) {
                conn.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
            } else ""
        } finally {
            try { conn?.disconnect() } catch (_: Throwable) { }
        }
    }

    private fun isLandscapeImageUrl(url: String): Boolean {
        val u = url.trim().replace("&amp;", "&")
        if (!u.startsWith("http", ignoreCase = true)) return false
        val low = u.lowercase(java.util.Locale.ROOT)
        if (low.contains("gallery") || low.contains("v.redd.it") || low.contains(".gif") || low.contains(".svg") || low.contains(".mp4")) return false
        return low.contains(".jpg") || low.contains(".jpeg") || low.contains(".png") || low.contains(".webp") || low.contains("i.redd.it/") || low.contains("picsum.photos/")
    }

    /**
     * Unified multi-source high-res landscape wallpaper fetcher with anti-repeat 500-URL history,
     * Wikimedia Commons random Featured/Quality categories, Reddit cursor pagination + Arctic Shift
     * fallback, Bing UHD, Wallhaven 4K, NASA, and dynamic Picsum fallback.
     *
     * When replaceExisting = true, local wallpapers (localwp://) are preserved, old online entries
     * are cleanly replaced with the fresh batch, unused disk cache is pruned, and
     * KEY_WALLPAPER_AUTOREFILL stays ENABLED (true) when keepAutoRefillEnabled = true!
     */
    fun fetchWallpaperBatch(
        context: Context,
        sourceId: String = getStringSafely(prefs(context), KEY_WALLPAPER_SOURCE, "all"),
        desiredCount: Int = 12,
        replaceExisting: Boolean = false,
        extraExcludedUrls: Set<String> = emptySet(),
        persistToWallpapers: Boolean = true,
        keepAutoRefillEnabled: Boolean = true
    ): List<OnlineWallpaperItem> {
        val sp = prefs(context)
        val rng = java.util.Random(System.nanoTime() xor System.currentTimeMillis())
        val cb = System.currentTimeMillis()
        val seenHistory = getSeenWallpaperUrls(context).toMutableSet()
        seenHistory.addAll(extraExcludedUrls)

        // Include currently active online wallpapers so we never pick duplicates on refresh
        val existingArr = try {
            org.json.JSONArray(getStringSafely(sp, KEY_CUSTOMWALLPAPERS, "[]"))
        } catch (_: Throwable) { org.json.JSONArray() }
        for (i in 0 until existingArr.length()) {
            val u = existingArr.optJSONObject(i)?.optString("url", "")?.trim().orEmpty()
            if (u.startsWith("http", ignoreCase = true) && !u.startsWith(LOCAL_WP_URL_PREFIX)) {
                seenHistory.add(u)
            }
        }

        val sessionSeen = HashSet<String>(seenHistory)
        val candidates = ArrayList<OnlineWallpaperItem>()
        fun addCandidate(name: String, url: String, thumbUrl: String, source: String) {
            val u = url.trim().replace("&amp;", "&")
            if (!u.startsWith("http", ignoreCase = true)) return
            if (!sessionSeen.add(u)) return
            val cleanThumb = thumbUrl.trim().replace("&amp;", "&").ifBlank { makeWallpaperThumbUrl(u) }
            candidates.add(OnlineWallpaperItem(name.trim().ifBlank { "خلفية عالية الدقة" }.take(34), u, cleanThumb, source))
        }

        val normSource = sourceId.trim().lowercase(java.util.Locale.ROOT).ifBlank { "all" }
        val useWallhaven = normSource == "all" || normSource == "wallhaven"
        val useBing = normSource == "all" || normSource == "bing"
        val useWikimedia = normSource == "all" || normSource == "wikimedia"
        val useReddit = normSource == "all" || normSource == "reddit"
        val useNasa = normSource == "all" || normSource == "nasa"

        val randHexSeed = buildString {
            val chars = "abcdefghijklmnopqrstuvwxyz0123456789"
            repeat(6) { append(chars[rng.nextInt(chars.length)]) }
        }

        // 1) Wallhaven public search API (true random seed + randomized page + random query)
        if (useWallhaven) {
            val whQueries = listOf(
                "mountain landscape", "ocean sunset", "forest sunlight", "desert dunes",
                "waterfall nature", "aurora night", "alpine lake", "islamic architecture"
            ).shuffled(rng).take(if (normSource == "wallhaven") 3 else 2)
            for (q in whQueries) {
                try {
                    val page = 1 + rng.nextInt(10)
                    val encQ = java.net.URLEncoder.encode(q, "UTF-8")
                    val endpoint = "https://wallhaven.cc/api/v1/search?q=$encQ&categories=100&purity=100&atleast=1920x1080&ratios=16x9,16x10&sorting=random&seed=$randHexSeed&page=$page&cb=$cb"
                    val body = httpGetJsonString(endpoint, timeoutMs = 4500)
                    if (body.isNotBlank()) {
                        val arr = org.json.JSONObject(body).optJSONArray("data")
                        if (arr != null) {
                            for (idx in (0 until arr.length()).shuffled(rng)) {
                                val item = arr.optJSONObject(idx) ?: continue
                                val fullUrl = item.optString("path", "")
                                val smallThumb = item.optJSONObject("thumbs")?.optString("small", "").orEmpty()
                                val dw = item.optInt("dimension_x", 0)
                                val dh = item.optInt("dimension_y", 0)
                                if (fullUrl.startsWith("http") && (dw == 0 || (dw > dh && dw >= 1280))) {
                                    addCandidate("Wallhaven • ${q.substringBefore(' ')}", fullUrl, smallThumb.ifBlank { fullUrl }, "wallhaven")
                                }
                            }
                        }
                    }
                } catch (_: Throwable) { }
            }
        }

        // 2) Bing UHD Wallpaper Feed (randomized index + randomized regional market)
        if (useBing) {
            val bingMarkets = listOf("en-US", "ar-EG", "de-DE", "ja-JP", "en-GB", "fr-FR").shuffled(rng)
            val bingIndices = (0..7).shuffled(rng).take(if (normSource == "bing") 8 else 4)
            for (i in bingIndices.indices) {
                try {
                    val idx = bingIndices[i]
                    val mkt = bingMarkets[i % bingMarkets.size]
                    val body = httpGetJsonString("https://bing.biturl.top/?resolution=UHD&format=json&index=$idx&mkt=$mkt&cb=$cb", timeoutMs = 4000)
                    if (body.isNotBlank()) {
                        val obj = org.json.JSONObject(body)
                        val fullUrl = obj.optString("url", "")
                        val title = obj.optString("copyright", "Bing UHD").substringBefore("(").trim()
                        if (fullUrl.startsWith("http")) {
                            addCandidate(title.ifBlank { "Bing UHD" }, fullUrl, makeWallpaperThumbUrl(fullUrl), "bing")
                        }
                    }
                } catch (_: Throwable) { }
            }
        }

        // 3) Wikimedia Commons (UPGRADED: generator=random on Featured & Quality Pictures + strict landscape width>=1280)
        if (useWikimedia) {
            val wmLimit = if (normSource == "wikimedia") 18 else 10
            val wmUrls = listOf(
                "https://commons.wikimedia.org/w/api.php?action=query&generator=random&grnnamespace=6&grnlimit=$wmLimit&prop=imageinfo&iiprop=url|size|mime&iiurlwidth=1920&format=json&cb=$cb",
                "https://commons.wikimedia.org/w/api.php?action=query&generator=categorymembers&gcmtitle=Category:Featured_pictures_on_Wikimedia_Commons&gcmtype=file&gcmlimit=16&prop=imageinfo&iiprop=url|size|mime&iiurlwidth=1920&format=json&cb=$cb",
                "https://commons.wikimedia.org/w/api.php?action=query&generator=categorymembers&gcmtitle=Category:Quality_images&gcmtype=file&gcmlimit=16&prop=imageinfo&iiprop=url|size|mime&iiurlwidth=1920&format=json&cb=$cb"
            ).shuffled(rng)
            val badTitleTokens = listOf("logo", "icon", "flag", "map", "diagram", "coat_of_arms", "scan", "stamp", "manuscript", "chart", "page", "document", "portrait", "poster")
            for (wmUrl in wmUrls) {
                try {
                    val body = httpGetJsonString(wmUrl, timeoutMs = 5000)
                    if (body.isBlank()) continue
                    val pages = org.json.JSONObject(body).optJSONObject("query")?.optJSONObject("pages") ?: continue
                    val keys = ArrayList<String>().apply { pages.keys().forEach { add(it) } }.shuffled(rng)
                    for (k in keys) {
                        val pageObj = pages.optJSONObject(k) ?: continue
                        val rawTitle = pageObj.optString("title", "")
                        val lowTitle = rawTitle.lowercase(java.util.Locale.ROOT)
                        if (badTitleTokens.any { it in lowTitle }) continue
                        val ii = pageObj.optJSONArray("imageinfo")?.optJSONObject(0) ?: continue
                        val mime = ii.optString("mime", "").lowercase(java.util.Locale.ROOT)
                        if (mime != "image/jpeg" && mime != "image/png" && mime != "image/webp") continue
                        val iw = ii.optInt("width", 0)
                        val ih = ii.optInt("height", 0)
                        if (iw < 1280 || ih <= 0 || iw <= ih) continue
                        val u = ii.optString("thumburl", "").ifBlank { ii.optString("url", "") }
                        if (u.startsWith("http") && isLandscapeImageUrl(u)) {
                            val title = rawTitle.replace("File:", "").substringBeforeLast('.').replace('_', ' ').take(26)
                            addCandidate("ويكيميديا • $title", u, makeWallpaperThumbUrl(u), "wikimedia")
                        }
                    }
                } catch (_: Throwable) { }
                if (candidates.count { it.source == "wikimedia" } >= (if (normSource == "wikimedia") desiredCount else 4)) break
            }
            // Existing scenic Wikimedia search kept as extra fallback!
            if (candidates.count { it.source == "wikimedia" } < (if (normSource == "wikimedia") 6 else 2)) {
                val wmTopics = listOf(
                    "mountain valley sunrise panorama",
                    "ocean cliff sunset landscape",
                    "islamic mosque courtyard architecture",
                    "alpine lake pine forest",
                    "sahara desert dunes twilight",
                    "waterfall tropical canyon"
                ).shuffled(rng).take(2)
                for (topic in wmTopics) {
                    try {
                        val offset = rng.nextInt(45)
                        val q = java.net.URLEncoder.encode(topic, "UTF-8")
                        val wmUrl = "https://commons.wikimedia.org/w/api.php?action=query&generator=search&gsrsearch=$q&gsrnamespace=6&gsrlimit=10&gsroffset=$offset&prop=imageinfo&iiprop=url|size|mime&iiurlwidth=1920&format=json&cb=$cb"
                        val body = httpGetJsonString(wmUrl, timeoutMs = 4500)
                        if (body.isBlank()) continue
                        val pages = org.json.JSONObject(body).optJSONObject("query")?.optJSONObject("pages") ?: continue
                        val keys = ArrayList<String>().apply { pages.keys().forEach { add(it) } }.shuffled(rng)
                        for (k in keys) {
                            val pageObj = pages.optJSONObject(k) ?: continue
                            val ii = pageObj.optJSONArray("imageinfo")?.optJSONObject(0) ?: continue
                            val mime = ii.optString("mime", "").lowercase(java.util.Locale.ROOT)
                            val iw = ii.optInt("width", 0)
                            val ih = ii.optInt("height", 0)
                            if (iw < 1280 || ih <= 0 || iw <= ih) continue
                            if (mime.isNotBlank() && mime != "image/jpeg" && mime != "image/png" && mime != "image/webp") continue
                            val u = ii.optString("thumburl", "").ifBlank { ii.optString("url", "") }
                            if (u.startsWith("http") && isLandscapeImageUrl(u)) {
                                val title = pageObj.optString("title", "معلم").replace("File:", "").substringBeforeLast('.').replace('_', ' ').take(24)
                                addCandidate(title, u, makeWallpaperThumbUrl(u), "wikimedia")
                            }
                        }
                    } catch (_: Throwable) { }
                }
            }
        }

        // 4) Reddit Wallpapers (r/EarthPorn, r/wallpapers, r/NaturePorn, r/MinimalWallpaper) with cursor pagination + Arctic Shift fallback
        if (useReddit) {
            val subs = listOf("EarthPorn", "wallpapers", "NaturePorn", "MinimalWallpaper").shuffled(rng)
            val cursors = readRedditCursorMap(sp)
            var cursorsChanged = false
            val targetSubs = if (normSource == "reddit") subs else subs.take(2)
            for (sub in targetSubs) {
                var gotFromSub = 0
                try {
                    val after = cursors[sub].orEmpty()
                    val afterParam = if (after.isNotBlank()) "&after=${java.net.URLEncoder.encode(after, "UTF-8")}" else ""
                    val url = "https://www.reddit.com/r/$sub/hot.json?limit=25$afterParam"
                    val body = httpGetJsonString(url, timeoutMs = 5500, userAgent = "android:com.wael.tvlauncher:v1.1.0 (by /u/wael_tv_launcher)")
                    if (body.isNotBlank()) {
                        val dataObj = org.json.JSONObject(body).optJSONObject("data")
                        val nextAfter = dataObj?.optString("after", "").orEmpty().takeIf { it != "null" }.orEmpty()
                        if (nextAfter.isNotBlank()) {
                            cursors[sub] = nextAfter
                        } else if (after.isNotBlank()) {
                            cursors.remove(sub)
                        }
                        cursorsChanged = true
                        val children = dataObj?.optJSONArray("children")
                        if (children != null) {
                            for (i in (0 until children.length()).shuffled(rng)) {
                                val post = children.optJSONObject(i)?.optJSONObject("data") ?: continue
                                if (post.optBoolean("over_18", false) || post.optBoolean("is_video", false) || post.optBoolean("is_gallery", false)) continue
                                if (post.optBoolean("stickied", false)) continue
                                val imgUrl = post.optString("url_overridden_by_dest", post.optString("url", "")).trim()
                                if (!isLandscapeImageUrl(imgUrl)) continue
                                val srcObj = post.optJSONObject("preview")?.optJSONArray("images")?.optJSONObject(0)?.optJSONObject("source")
                                val pw = srcObj?.optInt("width", 0) ?: 0
                                val ph = srcObj?.optInt("height", 0) ?: 0
                                if (pw > 0 && ph > 0 && (pw <= ph || pw < 1280)) continue
                                val title = post.optString("title", "Reddit").replace(Regex("\\[[^\\]]*\\]"), "").trim().take(28)
                                addCandidate("r/$sub • $title", imgUrl, imgUrl, "reddit")
                                gotFromSub++
                            }
                        }
                    }
                } catch (_: Throwable) { }

                // Arctic Shift fallback mirror when reddit.com is rate-limited or empty
                if (gotFromSub == 0) {
                    try {
                        val arcticUrl = "https://arctic-shift.photon-reddit.com/api/posts/search?subreddit=$sub&limit=25&sort=desc"
                        val body = httpGetJsonString(arcticUrl, timeoutMs = 5500)
                        if (body.isNotBlank()) {
                            val dataArr = org.json.JSONObject(body).optJSONArray("data")
                            if (dataArr != null) {
                                for (i in (0 until dataArr.length()).shuffled(rng)) {
                                    val post = dataArr.optJSONObject(i) ?: continue
                                    if (post.optBoolean("over_18", false) || post.optBoolean("is_video", false) || post.optBoolean("is_gallery", false)) continue
                                    val imgUrl = post.optString("url", "").trim()
                                    if (!isLandscapeImageUrl(imgUrl)) continue
                                    val srcObj = post.optJSONObject("preview")?.optJSONArray("images")?.optJSONObject(0)?.optJSONObject("source")
                                    val pw = srcObj?.optInt("width", 0) ?: 0
                                    val ph = srcObj?.optInt("height", 0) ?: 0
                                    if (pw > 0 && ph > 0 && (pw <= ph || pw < 1280)) continue
                                    val title = post.optString("title", "Reddit").replace(Regex("\\[[^\\]]*\\]"), "").trim().take(28)
                                    addCandidate("r/$sub • $title", imgUrl, imgUrl, "reddit")
                                    gotFromSub++
                                }
                            }
                        }
                    } catch (_: Throwable) { }
                }
            }
            if (cursorsChanged) saveRedditCursorMap(context, cursors)
        }

        // 5) NASA Image & Video Library (randomized cosmic topic + random page)
        if (useNasa) {
            try {
                val nasaTopic = listOf("nebula", "aurora", "earth from space", "galaxy", "cosmos").shuffled(rng).first()
                val page = 1 + rng.nextInt(5)
                val nasaUrl = "https://images-api.nasa.gov/search?q=${java.net.URLEncoder.encode(nasaTopic, "UTF-8")}&media_type=image&page=$page&page_size=12&cb=$cb"
                val body = httpGetJsonString(nasaUrl, timeoutMs = 4500)
                if (body.isNotBlank()) {
                    val items = org.json.JSONObject(body).optJSONObject("collection")?.optJSONArray("items")
                    if (items != null) {
                        for (idx in (0 until items.length()).shuffled(rng).take(if (normSource == "nasa") 10 else 4)) {
                            val item = items.optJSONObject(idx) ?: continue
                            val href = item.optJSONArray("links")?.optJSONObject(0)?.optString("href", "").orEmpty()
                            val title = item.optJSONArray("data")?.optJSONObject(0)?.optString("title", "فضاء") ?: "فضاء"
                            if (href.startsWith("http") && !href.endsWith(".srt")) {
                                addCandidate("NASA • ${title.take(18)}", href, href, "nasa")
                            }
                        }
                    }
                }
            } catch (_: Throwable) { }
        }

        val picked = candidates.shuffled(rng).take(desiredCount).toMutableList()

        // 6) Fallback dynamic random Picsum seeds (always unique via timestamp + random nonce)
        if (picked.size < desiredCount) {
            val needed = minOf(if (picked.isEmpty()) desiredCount else 4, desiredCount - picked.size)
            for (i in 0 until needed) {
                val randNum = 100000 + rng.nextInt(899999)
                val seed = "w${cb % 1000000}-$randNum-$i"
                val full = "https://picsum.photos/seed/$seed/1280/720"
                val thumb = "https://picsum.photos/seed/$seed/320/180"
                if (sessionSeen.add(full)) {
                    picked.add(OnlineWallpaperItem("لقطة متجددة #${1 + rng.nextInt(999)}", full, thumb, "picsum"))
                }
            }
        }

        if (picked.isNotEmpty() && persistToWallpapers) {
            val stamp = System.currentTimeMillis()
            val curArr = try {
                org.json.JSONArray(getStringSafely(sp, KEY_CUSTOMWALLPAPERS, "[]"))
            } catch (_: Throwable) { org.json.JSONArray() }

            val outArr = org.json.JSONArray()
            var firstNewOnlineCustomIdx = -1
            if (replaceExisting) {
                // Keep all local device wallpapers, cleanly replace previous online batch!
                for (i in 0 until curArr.length()) {
                    val o = curArr.optJSONObject(i) ?: continue
                    val u = o.optString("url", "").trim()
                    if (u.startsWith(LOCAL_WP_URL_PREFIX)) {
                        outArr.put(o)
                    }
                }
                firstNewOnlineCustomIdx = outArr.length()
            } else {
                for (i in 0 until curArr.length()) {
                    curArr.optJSONObject(i)?.let { outArr.put(it) }
                }
            }

            val existingOutUrls = HashSet<String>()
            for (i in 0 until outArr.length()) {
                outArr.optJSONObject(i)?.optString("url")?.takeIf { it.isNotBlank() }?.let { existingOutUrls.add(it) }
            }
            val addedUrls = ArrayList<String>()
            picked.forEachIndexed { idx, item ->
                if (existingOutUrls.add(item.url)) {
                    outArr.put(org.json.JSONObject().apply {
                        put("id", "wp-$stamp-$idx")
                        put("name", item.name)
                        put("url", item.url)
                        put("thumbUrl", item.thumbUrl)
                        put("source", item.source)
                    })
                    addedUrls.add(item.url)
                }
            }

            // Record into rolling 500-URL seen history across ALL wallpaper sources
            recordSeenWallpaperUrls(context, addedUrls, maxKeep = 500)

            val updates = LinkedHashMap<String, Any>()
            updates[KEY_CUSTOMWALLPAPERS] = outArr.toString()
            if (replaceExisting && firstNewOnlineCustomIdx >= 0 && addedUrls.isNotEmpty()) {
                updates[KEY_WALLPAPERIDX] = BUNDLED_WALLPAPER_ASSETS.size + firstNewOnlineCustomIdx
            }
            // Mandatory rule: Manual or automatic refresh ALWAYS keeps auto-refill enabled!
            if (keepAutoRefillEnabled) {
                updates[KEY_WALLPAPER_AUTOREFILL] = true
            }
            updatePrefs(context, updates, broadcast = false)

            // Prune unused cached remote wallpapers cleanly after replacement
            val activeUrls = HashSet<String>()
            for (i in 0 until outArr.length()) {
                val u = outArr.optJSONObject(i)?.optString("url", "").orEmpty()
                if (u.startsWith("http", ignoreCase = true) && !u.startsWith(LOCAL_WP_URL_PREFIX)) activeUrls.add(u)
            }
            pruneWallpaperDiskCache(context, activeUrls)
        }

        return picked
    }

    /** Silently triggers a background replacement refill when the active wallpaper batch ends. */
    fun maybeTriggerAutoRefillAsync(context: Context, force: Boolean = false, desiredCount: Int = 20) {
        val sp = prefs(context)
        if (!getBooleanSafely(sp, KEY_WALLPAPER_AUTOREFILL, true)) return
        val now = System.currentTimeMillis()
        if (autoRefillInFlight || (!force && (now - lastAutoRefillAttemptMs) < 120_000L)) return
        autoRefillInFlight = true
        lastAutoRefillAttemptMs = now
        val appCtx = context.applicationContext
        val src = getStringSafely(sp, KEY_WALLPAPER_SOURCE, "all")
        Thread {
            try {
                fetchWallpaperBatch(
                    context = appCtx,
                    sourceId = src,
                    desiredCount = desiredCount.coerceIn(8, 30),
                    replaceExisting = true,
                    persistToWallpapers = true,
                    keepAutoRefillEnabled = true
                )
            } catch (_: Throwable) {
            } finally {
                autoRefillInFlight = false
            }
        }.start()
    }

    /** Number of currently stored online (http/https) wallpapers. */
    fun getOnlineWallpaperCount(context: Context): Int {
        return try {
            val arr = org.json.JSONArray(getStringSafely(prefs(context), KEY_CUSTOMWALLPAPERS, "[]"))
            var n = 0
            for (i in 0 until arr.length()) {
                val u = arr.optJSONObject(i)?.optString("url", "")?.trim().orEmpty()
                if (u.startsWith("http", ignoreCase = true) && !u.startsWith(LOCAL_WP_URL_PREFIX)) n++
            }
            n
        } catch (_: Throwable) {
            0
        }
    }

    /**
     * Startup / toggle hook: when auto-refill is enabled and the list still contains only the 4
     * bundled wallpapers (or force = true), fetch a fresh batch of 20 high-res online wallpapers now.
     */
    fun ensureAutoRefillBatchAsync(context: Context, force: Boolean = false) {
        try {
            val sp = prefs(context)
            if (!getBooleanSafely(sp, KEY_WALLPAPER_AUTOREFILL, true)) return
            val onlineCount = getOnlineWallpaperCount(context)
            if (!force && onlineCount > 0) return
            maybeTriggerAutoRefillAsync(context.applicationContext, force = true, desiredCount = 20)
        } catch (_: Throwable) { }
    }

    /** Advance KEY_WALLPAPERIDX to the next wallpaper smoothly and auto-refill batch on wrap-around. */
    fun advanceWallpaperIndex(context: Context): Int {
        val sp = prefs(context)
        val total = getWallpaperCount(context).coerceAtLeast(1)
        val cur = getIntSafely(sp, KEY_WALLPAPERIDX, 0).coerceAtLeast(0) % total
        val next = if (total > 1) (cur + 1) % total else 0
        if (next != cur) {
            updatePrefs(context, mapOf(KEY_WALLPAPERIDX to next), broadcast = false)
        }
        // Automatically refill a brand-new unseen batch when wrapping around past end of current batch
        if ((next == 0 && total > BUNDLED_WALLPAPER_ASSETS.size) || (total > BUNDLED_WALLPAPER_ASSETS.size && cur == total - 1)) {
            maybeTriggerAutoRefillAsync(context)
        }
        return next
    }

    private fun remoteWallpaperCacheFile(context: Context, urlStr: String): java.io.File {
        val dir = java.io.File(context.filesDir, "wallpaper_cache")
        if (!dir.exists()) try { dir.mkdirs() } catch (_: Throwable) { }
        val hash = try {
            java.security.MessageDigest.getInstance("SHA-256")
                .digest(urlStr.toByteArray(Charsets.UTF_8))
                .joinToString("") { "%02x".format(it) }
                .take(32)
        } catch (_: Throwable) {
            urlStr.hashCode().toUInt().toString(16)
        }
        return java.io.File(dir, "$hash.img")
    }

    /**
     * Decodes (and caches in memory) the active wallpaper bitmap (bundled, local file, or online URL)
     * so both Home and Screensaver display the real wallpaper behind all native views.
     */
    fun loadWallpaperUnderlayBitmap(context: Context): android.graphics.Bitmap? {
        return try {
            val sp = prefs(context)
            val idxRaw = getIntSafely(sp, KEY_WALLPAPERIDX, 0).coerceAtLeast(0)
            val specs = buildWallpaperSpecs(context)
            val activeSpec = specs[idxRaw % specs.size]
            val sourceKey = activeSpec.cacheKey

            val existing = cachedWallpaperBitmap
            if (existing != null && !existing.isRecycled && cachedWallpaperKey == sourceKey) {
                if (getStringSafely(sp, KEY_THEMECOLORMODE, "adaptive") == "adaptive" &&
                    lastAccentBroadcastWpKey != sourceKey
                ) {
                    extractAdaptivePaletteFromBitmap(existing)?.let { pal ->
                        val col = pal.accent
                        val rgbCsv = "${android.graphics.Color.red(col)},${android.graphics.Color.green(col)},${android.graphics.Color.blue(col)}"
                        val switched = lastAccentBroadcastWpKey != sourceKey
                        lastAccentBroadcastWpKey = sourceKey
                        persistResolvedAccentRgb(context, rgbCsv, col, forceBroadcast = switched, palette = pal)
                    }
                }
                return existing
            }

            val dm = context.resources.displayMetrics
            val reqW = dm.widthPixels.coerceAtLeast(640)
            val reqH = dm.heightPixels.coerceAtLeast(360)

            fun decodeAsset(assetPath: String): android.graphics.Bitmap? {
                val bounds = android.graphics.BitmapFactory.Options().apply { inJustDecodeBounds = true }
                context.assets.open(assetPath).use { ins ->
                    android.graphics.BitmapFactory.decodeStream(ins, null, bounds)
                }
                var sample = 1
                val bw = bounds.outWidth.coerceAtLeast(1)
                val bh = bounds.outHeight.coerceAtLeast(1)
                while (bw / (sample * 2) >= reqW && bh / (sample * 2) >= reqH) sample *= 2
                val opts = android.graphics.BitmapFactory.Options().apply {
                    inSampleSize = sample
                    inPreferredConfig = android.graphics.Bitmap.Config.RGB_565
                    inDither = true
                    inMutable = false
                }
                return context.assets.open(assetPath).use { ins ->
                    android.graphics.BitmapFactory.decodeStream(ins, null, opts)
                }
            }

            fun decodeLocalFile(f: java.io.File): android.graphics.Bitmap? {
                val bounds = android.graphics.BitmapFactory.Options().apply { inJustDecodeBounds = true }
                android.graphics.BitmapFactory.decodeFile(f.absolutePath, bounds)
                var sample = 1
                val bw = bounds.outWidth.coerceAtLeast(1)
                val bh = bounds.outHeight.coerceAtLeast(1)
                while (bw / (sample * 2) >= reqW && bh / (sample * 2) >= reqH) sample *= 2
                val fn = f.name.lowercase()
                val isOpaque = !(fn.endsWith(".png") || fn.endsWith(".webp"))
                val opts = android.graphics.BitmapFactory.Options().apply {
                    inSampleSize = sample
                    inPreferredConfig = if (isOpaque) {
                        android.graphics.Bitmap.Config.RGB_565
                    } else {
                        android.graphics.Bitmap.Config.ARGB_8888
                    }
                    inDither = isOpaque
                    inMutable = false
                }
                return android.graphics.BitmapFactory.decodeFile(f.absolutePath, opts)
            }

            var resolvedFromFallback = false
            val rawDecoded: android.graphics.Bitmap? = when (activeSpec) {
                is WallpaperSpec.Bundled -> {
                    try { decodeAsset(activeSpec.assetPath) }
                    catch (_: Throwable) { try { decodeAsset(BUNDLED_WALLPAPER_ASSETS[0]) } catch (_: Throwable) { null } }
                }
                is WallpaperSpec.LocalFile -> {
                    decodeLocalFile(activeSpec.file)
                        ?: try { decodeAsset(BUNDLED_WALLPAPER_ASSETS[0]) } catch (_: Throwable) { null }
                }
                is WallpaperSpec.RemoteUrl -> {
                    val cacheFile = remoteWallpaperCacheFile(context, activeSpec.url)
                    var bmp: android.graphics.Bitmap? = if (cacheFile.exists() && cacheFile.length() > 256L) {
                        decodeLocalFile(cacheFile)
                    } else null
                    if (bmp == null && android.os.Looper.myLooper() != android.os.Looper.getMainLooper()) {
                        var conn: java.net.HttpURLConnection? = null
                        try {
                            conn = (java.net.URL(activeSpec.url).openConnection() as java.net.HttpURLConnection).apply {
                                connectTimeout = 7_500
                                readTimeout = 9_500
                                instanceFollowRedirects = true
                                setRequestProperty("User-Agent", "WaelTVLauncher/1.0")
                            }
                            if (conn.responseCode in 200..299) {
                                val bytes = conn.inputStream.use { it.readBytes() }
                                if (bytes.size > 256) {
                                    try { cacheFile.writeBytes(bytes) } catch (_: Throwable) { }
                                    bmp = decodeLocalFile(cacheFile) ?: run {
                                        val b = android.graphics.BitmapFactory.Options().apply { inJustDecodeBounds = true }
                                        android.graphics.BitmapFactory.decodeByteArray(bytes, 0, bytes.size, b)
                                        var s = 1
                                        while (b.outWidth / (s * 2) >= reqW && b.outHeight / (s * 2) >= reqH) s *= 2
                                        val o = android.graphics.BitmapFactory.Options().apply {
                                            inSampleSize = s
                                            inPreferredConfig = android.graphics.Bitmap.Config.RGB_565
                                            inDither = true
                                            inMutable = false
                                        }
                                        android.graphics.BitmapFactory.decodeByteArray(bytes, 0, bytes.size, o)
                                    }
                                }
                            }
                        } catch (_: Throwable) { } finally {
                            try { conn?.disconnect() } catch (_: Throwable) { }
                        }
                    }
                    if (bmp == null) {
                        resolvedFromFallback = true
                        try { decodeAsset(BUNDLED_WALLPAPER_ASSETS[0]) } catch (_: Throwable) { null }
                    } else bmp
                }
            }

            // Exact screen-fit downscale if decoded bitmap still exceeds display bounds by >1.25x.
            val decoded = if (rawDecoded != null && (rawDecoded.width > reqW * 1.25f || rawDecoded.height > reqH * 1.25f)) {
                val scale = kotlin.math.max(reqW.toFloat() / rawDecoded.width, reqH.toFloat() / rawDecoded.height)
                val targetW = (rawDecoded.width * scale).toInt().coerceAtLeast(1)
                val targetH = (rawDecoded.height * scale).toInt().coerceAtLeast(1)
                val scaled = android.graphics.Bitmap.createScaledBitmap(rawDecoded, targetW, targetH, true)
                if (scaled !== rawDecoded) rawDecoded.recycle()
                scaled
            } else {
                rawDecoded
            }
            if (decoded != null && !resolvedFromFallback) {
                cachedWallpaperKey = sourceKey
                cachedWallpaperBitmap = decoded
                if (getStringSafely(sp, KEY_THEMECOLORMODE, "adaptive") == "adaptive") {
                    extractAdaptivePaletteFromBitmap(decoded)?.let { pal ->
                        val col = pal.accent
                        val rgbCsv = "${android.graphics.Color.red(col)},${android.graphics.Color.green(col)},${android.graphics.Color.blue(col)}"
                        val switched = lastAccentBroadcastWpKey != sourceKey
                        lastAccentBroadcastWpKey = sourceKey
                        persistResolvedAccentRgb(context, rgbCsv, col, forceBroadcast = switched, palette = pal)
                    }
                }
            }
            decoded
        } catch (_: Throwable) {
            null
        }
    }

    /**
     * SaudiTV-grade palFromPixels adaptive palette extractor:
     * Samples a 24x14 thumbnail, quantizes hue into 24 bins (15deg each) with neighbor smoothing,
     * applies PAL_GREY=0.04 grayscale fallback, and solves the 12-token WCAG >= 4.5 palette.
     */
    fun extractAdaptivePaletteFromBitmap(bitmap: android.graphics.Bitmap): AdaptivePalette? {
        return try {
            val w = 24
            val h = 14
            val tiny = android.graphics.Bitmap.createScaledBitmap(bitmap, w, h, true)
            val bins = FloatArray(24)
            val hSum = FloatArray(24)
            val sSum = FloatArray(24)
            val cArr = IntArray(24)
            val palGrey = 0.04f

            for (y in 0 until tiny.height) {
                for (x in 0 until tiny.width) {
                    val px = tiny.getPixel(x, y)
                    if (android.graphics.Color.alpha(px) < 128) continue
                    val r = android.graphics.Color.red(px) / 255f
                    val g = android.graphics.Color.green(px) / 255f
                    val b = android.graphics.Color.blue(px) / 255f
                    val mx = maxOf(r, g, b)
                    val mn = minOf(r, g, b)
                    val c = mx - mn
                    if (c < palGrey) continue
                    var hue = when (mx) {
                        r -> 60f * (((g - b) / c) % 6f)
                        g -> 60f * (((b - r) / c) + 2f)
                        else -> 60f * (((r - g) / c) + 4f)
                    }
                    if (hue < 0f) hue += 360f
                    val denom = (1f - kotlin.math.abs(mx + mn - 1f)).coerceAtLeast(1e-4f)
                    val sat = (c / denom).coerceIn(0f, 1f)
                    val bin = ((hue / 15f).toInt()).coerceIn(0, 23)
                    bins[bin] += c * (0.25f + 0.75f * sat)
                    hSum[bin] += hue
                    sSum[bin] += sat
                    cArr[bin]++
                }
            }
            if (tiny !== bitmap) tiny.recycle()

            var best = 0
            var bestVal = -1f
            for (i in 0 until 24) {
                val fill = bins[i] + 0.5f * (bins[(i + 23) % 24] + bins[(i + 1) % 24])
                if (fill > bestVal) {
                    bestVal = fill
                    best = i
                }
            }

            val isGrey = bestVal <= 0f || cArr[best] == 0
            val finalHue = if (isGrey) 220f else (hSum[best] / cArr[best])
            val finalSat = if (isGrey) 0f else (sSum[best] / cArr[best])
            computeAdaptivePaletteFromHsl(finalHue, finalSat, isGrey = isGrey)
        } catch (_: Throwable) {
            null
        }
    }

    /** Backwards-compatible wrapper returning (accentColor, "r,g,b"). */
    fun extractDominantAccentFromBitmap(bitmap: android.graphics.Bitmap): Pair<Int, String>? {
        val pal = extractAdaptivePaletteFromBitmap(bitmap) ?: return null
        val col = pal.accent
        val fr = android.graphics.Color.red(col)
        val fg = android.graphics.Color.green(col)
        val fb = android.graphics.Color.blue(col)
        return col to "$fr,$fg,$fb"
    }

    /** Lightweight key check so screensaver and home skip redundant bitmap lookups on unchanged broadcasts. */
    fun getActiveWallpaperCacheKey(context: Context): String {
        val sp = prefs(context)
        val idxRaw = getIntSafely(sp, KEY_WALLPAPERIDX, 0).coerceAtLeast(0)
        val specs = buildWallpaperSpecs(context)
        return specs[idxRaw % specs.size].cacheKey
    }

    // ---- Instant 0ms Local Snapshot Cache for Native Home & Screensaver overlays ----
    private const val NATIVE_CACHE_PREFS = "native_overlay_cache"

    private fun nativeCache(context: Context): SharedPreferences =
        context.applicationContext.getSharedPreferences(NATIVE_CACHE_PREFS, Context.MODE_PRIVATE)

    data class NativeOverlaySnapshot(
        val weatherTemp: String,
        val weatherCond: String,
        val weatherSub: String,
        val weatherIcon: String,
        val adhkarTitle: String,
        val adhkarMeta: String,
        val compactJson: String,
        val ssInfoJson: String,
        val tickerJson: String,
        val adhkarLeftCss: Float,
        val adhkarTopCss: Float,
        val adhkarWidthCss: Float,
        val adhkarHeightCss: Float,
        val adhkarViewHeightCss: Float,
        val hasAdhkarRect: Boolean,
        val accentRgb: Int
    )

    fun loadNativeOverlaySnapshot(context: Context): NativeOverlaySnapshot {
        val c = nativeCache(context)
        val w = c.getFloat("ar_w", 0f)
        val h = c.getFloat("ar_h", 0f)
        return NativeOverlaySnapshot(
            weatherTemp = c.getString("w_temp", "") ?: "",
            weatherCond = c.getString("w_cond", "") ?: "",
            weatherSub = c.getString("w_sub", "") ?: "",
            weatherIcon = c.getString("w_icon", "") ?: "",
            adhkarTitle = c.getString("a_title", "") ?: "",
            adhkarMeta = c.getString("a_meta", "") ?: "",
            compactJson = c.getString("compact_json", "") ?: "",
            ssInfoJson = c.getString("ss_info_json", "") ?: "",
            tickerJson = c.getString("ticker_json", "") ?: "",
            adhkarLeftCss = c.getFloat("ar_l", 0f),
            adhkarTopCss = c.getFloat("ar_t", 0f),
            adhkarWidthCss = w,
            adhkarHeightCss = h,
            adhkarViewHeightCss = c.getFloat("ar_vh", 0f),
            hasAdhkarRect = w > 1f && h > 1f,
            accentRgb = c.getInt("accent_rgb", 0)
        )
    }

    fun saveNativeWeather(context: Context, temp: String, cond: String, sub: String, icon: String) {
        if (temp.isBlank() || temp == "—") return
        try {
            val c = nativeCache(context)
            if (c.getString("w_temp", "") == temp &&
                c.getString("w_cond", "") == cond &&
                c.getString("w_sub", "") == sub &&
                c.getString("w_icon", "") == icon
            ) return
            c.edit()
                .putString("w_temp", temp)
                .putString("w_cond", cond)
                .putString("w_sub", sub)
                .putString("w_icon", icon)
                .apply()
        } catch (_: Throwable) { }
    }

    fun saveNativeAdhkar(context: Context, title: String, meta: String) {
        if (title.isBlank()) return
        try {
            val c = nativeCache(context)
            if (c.getString("a_title", "") == title && c.getString("a_meta", "") == meta) return
            c.edit()
                .putString("a_title", title)
                .putString("a_meta", meta)
                .apply()
        } catch (_: Throwable) { }
    }

    fun saveNativeAdhkarRect(context: Context, l: Float, t: Float, w: Float, h: Float, vh: Float) {
        if (w <= 1f || h <= 1f) return
        try {
            val c = nativeCache(context)
            if (kotlin.math.abs(c.getFloat("ar_l", -1f) - l) < 1f &&
                kotlin.math.abs(c.getFloat("ar_t", -1f) - t) < 1f &&
                kotlin.math.abs(c.getFloat("ar_vh", -1f) - vh) < 1f
            ) return
            c.edit()
                .putFloat("ar_l", l)
                .putFloat("ar_t", t)
                .putFloat("ar_w", w)
                .putFloat("ar_h", h)
                .putFloat("ar_vh", vh)
                .apply()
        } catch (_: Throwable) { }
    }

    fun saveNativeCompactJson(context: Context, json: String) {
        if (json.length <= 2) return
        try {
            val c = nativeCache(context)
            if (c.getString("compact_json", "") == json) return
            c.edit().putString("compact_json", json).apply()
        } catch (_: Throwable) { }
    }

    fun saveNativeSsInfoJson(context: Context, json: String) {
        if (json.length <= 2) return
        try {
            val c = nativeCache(context)
            if (c.getString("ss_info_json", "") == json) return
            c.edit().putString("ss_info_json", json).apply()
        } catch (_: Throwable) { }
    }

    fun saveNativeTickerJson(context: Context, json: String) {
        if (json.length <= 2) return
        try {
            val c = nativeCache(context)
            if (c.getString("ticker_json", "") == json) return
            c.edit().putString("ticker_json", json).apply()
        } catch (_: Throwable) { }
    }

    fun saveNativeAccent(context: Context, color: Int) {
        try {
            val c = nativeCache(context)
            if (c.getInt("accent_rgb", 0) == color) return
            c.edit().putInt("accent_rgb", color).apply()
        } catch (_: Throwable) { }
    }

    // ---- Family Profiles (v1.2.0) ----
    data class FamilyProfile(
        val id: String,
        val name: String,
        val greetingName: String,
        val icon: String,
        val dockFavorites: String,
        val showMainCard: Boolean
    )

    private fun defaultFamilyProfiles(): List<FamilyProfile> = listOf(
        FamilyProfile(
            id = "main",
            name = "الملف الرئيسي",
            greetingName = "أبو وائل",
            icon = "👤",
            dockFavorites = "",
            showMainCard = true
        ),
        FamilyProfile(
            id = "family",
            name = "العائلة",
            greetingName = "العائلة الكريمة",
            icon = "👨‍👩‍👧‍👦",
            dockFavorites = "",
            showMainCard = true
        ),
        FamilyProfile(
            id = "kids",
            name = "الأطفال",
            greetingName = "أبطالنا الصغار",
            icon = "🧸",
            dockFavorites = "com.wael.tvlauncher.kids,com.wael.tvlauncher.games",
            showMainCard = false
        )
    )

    fun getFamilyProfiles(context: Context): List<FamilyProfile> {
        val raw = getStringSafely(prefs(context), KEY_FAMILY_PROFILES, "")
        if (raw.isBlank()) return defaultFamilyProfiles()
        return try {
            val arr = org.json.JSONArray(raw)
            val list = ArrayList<FamilyProfile>(arr.length())
            for (i in 0 until arr.length()) {
                val o = arr.optJSONObject(i) ?: continue
                val id = o.optString("id", "").trim()
                val name = o.optString("name", "").trim()
                if (id.isEmpty() || name.isEmpty()) continue
                list.add(
                    FamilyProfile(
                        id = id,
                        name = name,
                        greetingName = o.optString("greetingName", name).ifBlank { name },
                        icon = o.optString("icon", "👤").ifBlank { "👤" },
                        dockFavorites = o.optString("dockFavorites", ""),
                        showMainCard = o.optBoolean("showMainCard", true)
                    )
                )
            }
            if (list.isEmpty()) defaultFamilyProfiles() else list
        } catch (_: Throwable) {
            defaultFamilyProfiles()
        }
    }

    private fun serializeFamilyProfiles(list: List<FamilyProfile>): String {
        val arr = org.json.JSONArray()
        for (p in list) {
            val o = org.json.JSONObject()
            o.put("id", p.id)
            o.put("name", p.name)
            o.put("greetingName", p.greetingName)
            o.put("icon", p.icon)
            o.put("dockFavorites", p.dockFavorites)
            o.put("showMainCard", p.showMainCard)
            arr.put(o)
        }
        return arr.toString()
    }

    fun getActiveProfile(context: Context): FamilyProfile {
        val profiles = getFamilyProfiles(context)
        val activeId = getStringSafely(prefs(context), KEY_ACTIVE_PROFILE_ID, "main")
        return profiles.firstOrNull { it.id == activeId } ?: profiles.first()
    }

    fun setActiveProfile(context: Context, profileId: String) {
        val profiles = getFamilyProfiles(context)
        val target = profiles.firstOrNull { it.id == profileId } ?: profiles.first()
        val sp = prefs(context)
        val curId = getStringSafely(sp, KEY_ACTIVE_PROFILE_ID, "main")
        // Snapshot current dock favorites & main card state into outgoing profile before switching.
        val updated = profiles.map { p ->
            if (p.id == curId) {
                p.copy(
                    dockFavorites = getStringSafely(sp, KEY_DOCKFAVORITES, p.dockFavorites),
                    showMainCard = getBooleanSafely(sp, KEY_SHOWMAINCARD, p.showMainCard)
                )
            } else {
                p
            }
        }
        val next = updated.firstOrNull { it.id == target.id } ?: target
        updatePrefs(
            context,
            mapOf(
                KEY_FAMILY_PROFILES to serializeFamilyProfiles(updated),
                KEY_ACTIVE_PROFILE_ID to next.id,
                KEY_DOCKFAVORITES to next.dockFavorites,
                KEY_SHOWMAINCARD to next.showMainCard
            ),
            broadcast = true,
            persist = true,
            commitSync = true
        )
    }

    fun saveFamilyProfile(context: Context, profile: FamilyProfile) {
        val list = getFamilyProfiles(context).toMutableList()
        val idx = list.indexOfFirst { it.id == profile.id }
        if (idx >= 0) list[idx] = profile else list.add(profile)
        updatePrefs(
            context,
            mapOf(KEY_FAMILY_PROFILES to serializeFamilyProfiles(list)),
            broadcast = true,
            persist = true,
            commitSync = true
        )
    }

    fun deleteFamilyProfile(context: Context, profileId: String): Boolean {
        if (profileId == "main") return false
        val list = getFamilyProfiles(context).filterNot { it.id == profileId }
        if (list.isEmpty()) return false
        val activeId = getStringSafely(prefs(context), KEY_ACTIVE_PROFILE_ID, "main")
        val nextActive = if (activeId == profileId) list.first().id else activeId
        updatePrefs(
            context,
            mapOf(
                KEY_FAMILY_PROFILES to serializeFamilyProfiles(list),
                KEY_ACTIVE_PROFILE_ID to nextActive
            ),
            broadcast = true,
            persist = true,
            commitSync = true
        )
        return true
    }

    // ---- Friday Surah Al-Kahf auto-reminder (v1.2.0) ----
    private fun todayDateKey(context: Context): String {
        val tzId = try {
            val locRaw = getStringSafely(prefs(context), KEY_LOCATION, "")
            org.json.JSONObject(locRaw).optString("timeZone", "auto")
        } catch (_: Throwable) { "auto" }
        val tz = PrayerTimeCalculator.resolveTimeZone(tzId)
        val cal = java.util.Calendar.getInstance(tz)
        return String.format(
            java.util.Locale.US,
            "%04d-%02d-%02d",
            cal.get(java.util.Calendar.YEAR),
            cal.get(java.util.Calendar.MONTH) + 1,
            cal.get(java.util.Calendar.DAY_OF_MONTH)
        )
    }

    fun isKahfDoneToday(context: Context): Boolean {
        return getStringSafely(prefs(context), KEY_KAHF_DONE_DATE, "") == todayDateKey(context)
    }

    fun markKahfDoneToday(context: Context) {
        updatePrefs(
            context,
            mapOf(
                KEY_KAHF_DONE_DATE to todayDateKey(context),
                "kahf_done" to true
            ),
            broadcast = true,
            persist = true,
            commitSync = true
        )
    }

    /** True only on Fridays from Fajr until end of Friday prayer / Asr window if enabled and not already completed today. */
    fun isFridayKahfWindow(context: Context): Boolean {
        val sp = prefs(context)
        if (!getBooleanSafely(sp, KEY_SHOW_FRIDAY_KAHF, true)) return false
        if (isKahfDoneToday(context)) return false
        val locRaw = getStringSafely(sp, KEY_LOCATION, "")
        val loc = try { org.json.JSONObject(locRaw) } catch (_: Throwable) { org.json.JSONObject() }
        val tzId = loc.optString("timeZone", "auto")
        val tz = PrayerTimeCalculator.resolveTimeZone(tzId)
        val cal = java.util.Calendar.getInstance(tz)
        if (cal.get(java.util.Calendar.DAY_OF_WEEK) != java.util.Calendar.FRIDAY) return false
        val nowMin = cal.get(java.util.Calendar.HOUR_OF_DAY) * 60 + cal.get(java.util.Calendar.MINUTE)
        return try {
            val lat = loc.optDouble("lat", 31.8667)
            val lon = loc.optDouble("lon", 35.45)
            val method = getIntSafely(sp, KEY_PRAYERMETHOD, 4)
            val offsets = getStringSafely(sp, KEY_PRAYEROFFSETS, "{}")
            val prayers = PrayerTimeCalculator.calculate(lat, lon, tzId, method, cal.timeInMillis, offsets)
            val fajrMin = prayers.firstOrNull { it.id == "fajr" }?.minutes ?: (5 * 60)
            val asrMin = prayers.firstOrNull { it.id == "asr" }?.minutes ?: (15 * 60 + 30)
            nowMin in fajrMin..asrMin
        } catch (_: Throwable) {
            nowMin in (5 * 60)..(15 * 60 + 30)
        }
    }
}
