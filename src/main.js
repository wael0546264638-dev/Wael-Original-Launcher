import {
  applyAdaptiveTheme,
  extractDominantColors,
  hexToRgb,
  normalizeAccentForDarkGlass,
} from './colorEngine.js';
import {
  ADHAN_DUA_AUDIO_URL,
  ADHAN_DUA_TEXT,
  ADHKAR_LIST,
  CITIES,
  DEFAULT_BIRTHDAYS,
  DEFAULT_DOCK_APP_IDS,
  DEFAULT_NOTES_TASKS,
  FAJR_ADHANS,
  FAMOUS_ADHANS,
  FONT_FAMILIES_CLOCK,
  FONT_FAMILIES_SACRED,
  FONT_FAMILIES_UI,
  FOREX_COMMODITIES_CATALOG,
  FOREX_CURRENCIES_AR,
  HADITH_COLLECTION,
  LEAGUES,
  LOCAL_RADIO_BY_COUNTRY,
  MATCHES,
  MUSHAF_SURAH_INDEX,
  NEWS_CATEGORIES,
  NEWS_SOURCES_CATALOG,
  NEWS_SOURCE_FALLBACK_ITEMS,
  PRAYER_CALCULATION_METHODS,
  QURAN_AUDIO_RECITERS,
  QURAN_RECITERS_CATALOG,
  RADIO_STATIONS,
  TICKER_HEADLINES,
  TICKER_MARKETS,
  TV_APPS,
  VERSES_AND_HADITHS,
  WALLPAPERS,
  buildLocalCurrencyForexPairs,
} from './data.js';
import {
  getUpcomingBirthdays,
  getUpcomingGlobalEvents,
  getUpcomingIslamicEvents,
  getUpcomingNationalEvents,
} from './eventsHelper.js';
import { renderAppIcon, renderWeatherIcon } from './icons.js';
import {
  clearLiveNewsCache,
  fetchLiveLocalRadios,
  fetchLiveMarkets,
  fetchLiveNewsBySources,
  fetchLiveNewsCategories,
  fetchLivePrayers,
  fetchLiveQuranReciters,
  fetchLiveSacred,
  fetchLiveSports,
  fetchLiveSurah,
  fetchLocalSurah,
  fetchLiveWeather,
  fetchOnlineWallpapers,
  reverseGeocodeLocation,
  searchLocationsOnline,
} from './liveApi.js';
import { ARAB_COUNTRIES, findCountryAndCityById, getCountryByCode } from './locationsData.js';

/** @type {{ renderModalContent: (ctx: any) => string } | null} */
let modalsModuleCache = null;
/** @type {Promise<{ renderModalContent: (ctx: any) => string }> | null} */
let modalsModulePromise = null;
let homePaused = false;

function loadModalsModule() {
  if (modalsModuleCache) return Promise.resolve(modalsModuleCache);
  if (!modalsModulePromise) {
    modalsModulePromise = import('./modals.js')
      .then((mod) => {
        modalsModuleCache = mod;
        return mod;
      })
      .catch((err) => {
        modalsModulePromise = null;
        throw err;
      });
  }
  return modalsModulePromise;
}

function detectDefaultUltraPerf() {
  try {
    if (window.AndroidSettings && typeof window.AndroidSettings.isLowRamDevice === 'function') {
      return Boolean(window.AndroidSettings.isLowRamDevice());
    }
    if (typeof navigator !== 'undefined' && typeof navigator.deviceMemory === 'number' && navigator.deviceMemory > 0) {
      return navigator.deviceMemory <= 2;
    }
  } catch (e) {}
  return false;
}

const SETTINGS_SECTION_TITLES = {
  device: 'إعدادات الجهاز',
  modes: 'الأوضاع',
  location: 'الموقع',
  appearance: 'الخلفيات والساعة',
  topbar: 'الشريط العلوي',
  card: 'البطاقة والتبويبات',
  modals: 'نوافذ التوسعة',
  dock: 'شريط التطبيقات المفضلة',
  infobar: 'شريط المعلومات',
  ticker: 'الشريط المتحرك',
  fonts: 'الخطوط',
  radioWorship: 'الإذاعة والعبادة',
  notifications: 'الإشعارات',
  screensaver: 'شاشة التوقف',
  setup: 'الإعداد الكامل',
  backup: 'النسخ الاحتياطي والفحص',
};

const TAB_ORDER = [
  'prayer',
  'imsakiyyah',
  'weather',
  'news',
  'standings',
  'matches',
  'sacred',
  'notes',
  'birthdays',
  'islamicEvents',
  'nationalEvents',
  'globalEvents',
  'worldNews',
  'localNews',
  'techNews',
];
/** @type {Record<string, string>} */
const TAB_TITLES = {
  prayer: 'مواقيت اليوم',
  imsakiyyah: 'إمساكية رمضان',
  weather: 'الطقس',
  news: 'الأخبار',
  standings: 'ترتيب الدوري',
  matches: 'مباريات فرقك',
  sacred: 'آية اليوم / حديث اليوم',
  notes: 'المذكرة والمهام',
  birthdays: 'أعياد الميلاد والذكريات',
  islamicEvents: 'المناسبات الدينية',
  nationalEvents: 'المناسبات الوطنية',
  globalEvents: 'المناسبات العالمية',
  worldNews: 'الأخبار العالمية',
  localNews: 'الأخبار المحلية',
  techNews: 'الأخبار التقنية',
};

const STORAGE_KEY = 'mihwar_tv_launcher_prefs_v1';
const TOP_BAR_DEFAULT_ORDER = ['search', 'settings', 'apps', 'tools', 'wifi'];
const TOOLS_DEFAULT_ORDER = ['mushaf', 'hadith', 'radio', 'device'];
const TOPBAR_MIN_ALPHA = 0.15;
const TOPBAR_MAX_ALPHA = 0.95;
const TOPBAR_MIN_SCALE = 0.85;
const TOPBAR_MAX_SCALE = 1.15;
const CARD_MIN_SCALE = 0.85;
const CARD_MAX_SCALE = 1.12;
const CARD_MIN_ALPHA = 0.25;
const CARD_MAX_ALPHA = 0.95;
const CARD_MIN_GLOW = 0;
const CARD_MAX_GLOW = 2;
const CARD_MIN_LIGHT = 0.5;
const CARD_MAX_LIGHT = 1.6;
const CARD_MIN_FRAME = 0.5;
const CARD_MAX_FRAME = 4;
const TICKER_MIN_ALPHA = 0.15;
const TICKER_MAX_ALPHA = 0.95;
const TICKER_MIN_SCALE = 0.8;
const TICKER_MAX_SCALE = 1.35;
const DOCK_MIN_SCALE = 0.46;
const DOCK_MAX_SCALE = 1.42;
const DOCK_MIN_FOCUS = 1.0;
const DOCK_MAX_FOCUS = 1.35;
const DOCK_MIN_GLOW = 0;
const DOCK_MAX_GLOW = 1.8;
const FONT_MIN_SCALE = 0.85;
const FONT_MAX_SCALE = 1.25;
/** @type {Record<string, number>} */
const DOCK_PRESET_ROUNDNESS = {
  sharp: 0,
  rounded: 25,
  pill: 60,
  circle: 100,
  chamfer: 15,
  hexagon: 50,
  leaf: 40,
};
/** @type {Record<string, { bg: string, color: string, glowRgb: string }>} */
const CUSTOM_APP_PALETTES = {
  blue: { bg: 'linear-gradient(135deg, #0f172a 0%, #1d4ed8 100%)', color: '#eff6ff', glowRgb: '59, 130, 246' },
  emerald: { bg: 'linear-gradient(135deg, #064e3b 0%, #059669 100%)', color: '#ecfdf5', glowRgb: '16, 185, 129' },
  crimson: { bg: 'linear-gradient(135deg, #450a0a 0%, #dc2626 100%)', color: '#fef2f2', glowRgb: '239, 68, 68' },
  violet: { bg: 'linear-gradient(135deg, #2e1065 0%, #7c3aed 100%)', color: '#f5f3ff', glowRgb: '139, 92, 246' },
  amber: { bg: 'linear-gradient(135deg, #451a03 0%, #d97706 100%)', color: '#fffbeb', glowRgb: '245, 158, 11' },
};

const DEFAULT_MODAL_ORDER = [
  'prayer',
  'weather',
  'notes',
  'birthdays',
  'islamicEvents',
  'nationalEvents',
  'globalEvents',
  'standings',
  'matches',
  'sacred',
  'worldNews',
  'localNews',
  'techNews',
  'news',
];

const ALLOWED_INFO_TYPES = [
  'prayer',
  'islamicEvents',
  'match',
  'notes',
  'birthdays',
  'nationalEvents',
  'globalEvents',
  'weather',
];

const DEFAULT_COMPACT_SLOTS = [
  { id: 'slot-1', type: 'prayer', visible: true },
  { id: 'slot-2', type: 'islamicEvents', visible: true },
  { id: 'slot-3', type: 'match', visible: true },
];

const DEFAULT_TICKER_SECTIONS = {
  markets: true,
  localNews: true,
  worldNews: true,
  techNews: true,
  sportsNews: true,
};

/** @type {Record<'worldNews' | 'localNews' | 'techNews', string[]>} */
const DEFAULT_SELECTED_NEWS_SOURCES = {
  worldNews: NEWS_SOURCES_CATALOG.worldNews.map((s) => s.id),
  localNews: NEWS_SOURCES_CATALOG.localNews.map((s) => s.id),
  techNews: NEWS_SOURCES_CATALOG.techNews.map((s) => s.id),
};

/**
 * Safely escape plain text for HTML rendering.
 * @param {string} raw
 * @returns {string}
 */
function escapePlain(raw) {
  return String(raw || '')
    .replace(/&/g, '&amp;')
    .replace(/</g, '&lt;')
    .replace(/>/g, '&gt;')
    .replace(/"/g, '&quot;');
}

function hexToRgbCss(hex) {
  const clean = String(hex || '').replace('#', '').trim();
  if (clean.length !== 6) return '96, 178, 224';
  const r = parseInt(clean.slice(0, 2), 16);
  const g = parseInt(clean.slice(2, 4), 16);
  const b = parseInt(clean.slice(4, 6), 16);
  if ([r, g, b].some((n) => Number.isNaN(n))) return '96, 178, 224';
  return `${r}, ${g}, ${b}`;
}

/**
 * Wrap Quran brackets ﴿ and ﴾ with adaptive accent spans.
 * @param {string} raw
 * @returns {string}
 */
function formatQuranVerseHtml(raw) {
  return escapePlain(raw).replace(
    /[﴿﴾]/g,
    (m) => `<span class="quran-bracket">${m}</span>`
  );
}

/**
 * @param {unknown} savedOrder
 * @param {string[]} defaultOrder
 * @returns {string[]}
 */
function normalizeOrderList(savedOrder, defaultOrder) {
  if (!Array.isArray(savedOrder)) return [...defaultOrder];
  const valid = savedOrder.filter(
    (id, idx) => typeof id === 'string' && defaultOrder.includes(id) && savedOrder.indexOf(id) === idx
  );
  for (const id of defaultOrder) {
    if (!valid.includes(id)) valid.push(id);
  }
  return valid;
}

/** @type {any} */
const __initSearchParams = new URLSearchParams(window.location.search || '');
const IS_MODAL_ACTIVITY = Boolean(__initSearchParams.get('modal') || __initSearchParams.get('onboarding') === '1');
const IS_DREAM = __initSearchParams.get('dream') === '1';
if (IS_MODAL_ACTIVITY) {
  document.documentElement.classList.add('is-modal-only-activity');
}
try {
  const __ap = (window.AndroidSettings && typeof window.AndroidSettings.getPrefs === 'function')
    ? window.AndroidSettings.getPrefs() : '';
  if (__ap) localStorage.setItem(STORAGE_KEY, __ap);
} catch (e) { }
const state = loadPreferences();

/** @type {HTMLElement | null} */
let activeFocusEl = null;
// The card tabs only accept ◄ ► after the user enters the card with OK.
let cardTabsActive = false;
let cardElapsedMs = 0;
let modalElapsedMs = 0;
let lastModalWindowSwitchAt = 0;
// True only while a modal really auto-rotates: that bar is painted per frame, so it is
// the one case that still needs frames on the home screen.
let modalNeedsFrames = false;
// The card rotate bar is a compositor animation (see syncCardProgress); these track it.
/** @type {Animation | null} */
let cardProgressAnim = null;
let cardProgressDuration = 0;
/** @type {HTMLElement | null} */
let cardProgressFillEl = null;
/** @type {WeakMap<Element, string>} */
const lastHtmlCache = new WeakMap();
let lastFrameTs = performance.now();
let activeWallpaperLayer = 'a';
/** @type {number | null} */
let wallpaperRotateTimerId = null;
/** @type {{ dominantRgb: [number, number, number], accentRgb: [number, number, number] }} */
let lastExtractedColors = {
  dominantRgb: [28, 72, 114],
  accentRgb: [96, 178, 224],
};
/** @type {HTMLAudioElement | null} */
let radioAudio = null;
let radioStatusText = 'متوقف';
let wasPlayingMainBeforeScreensaver = false;
/** @type {HTMLAudioElement | null} */
let adhanAudio = null;
/** @type {HTMLAudioElement | null} */
let adhanDuaAudio = null;
let wasRadioPlayingBeforeAdhan = false;
let wasMushafPlayingBeforeAdhan = false;
let savedRadioVolBeforeAdhan = 0.8;
let savedMushafVolBeforeAdhan = 0.85;
let adhanDuckedActive = false;
let audioAutoplayUnlocked = false;
/** @type {AudioContext | null} */
let sharedAudioCtx = null;
let activeAdhanFallbackUrl = '';
let activeAdhanUsedFallback = false;
/** @type {any} */
let activeAdhanSessionMeta = null;
/** @type {{ prayerObj: any, opts?: any } | null} */
let pendingAutoplayPrayer = null;
/** Adhan waiting behind the deliberate "إشعار فقط" choice — never auto-started by other clicks. */
/** @type {{ prayerObj: any, opts?: any } | null} */
let notifyOnlyPendingPrayer = null;
let preloadedAdhanKey = '';
/** @type {Record<string, { ymd: string, minute: number }>} */
const lastAdhanMinuteByCity = {};
let lastPrayerFetchYmd = '';
/** @type {HTMLAudioElement | null} */
let mushafAudio = null;
let mushafAudioPlaying = false;
let mushafCurrentTime = 0;
let mushafDuration = 0;
let mushafAudioStatus = 'جاهز';
/** @type {Record<number, any>} */
const surahCache = {};
/** @type {number | null} */
let toastTimer = null;

function buildDefaultLocation(cityId = 'jericho') {
  const { country, city } = findCountryAndCityById(cityId);
  return {
    countryCode: country.code,
    countryName: country.name,
    cityId: city.id,
    cityName: city.name,
    lat: city.lat,
    lon: city.lon,
    timeZone: city.timeZone || country.timeZone,
    method: country.method,
    gl: country.gl,
    ceid: country.ceid,
    source: 'catalog',
    accuracyMeters: null,
  };
}

function loadPreferences() {
  const defaultLoc = buildDefaultLocation('jericho');
  const defaults = {
    cityId: 'jericho',
    location: defaultLoc,
    draftCountryCode: defaultLoc.countryCode,
    locationSearchQuery: '',
    /** @type {any[]} */
    locationSearchResults: [],
    locationSearching: false,
    locationSearchDone: false,
    locationDetecting: false,
    locationStatusText: '',
    wallpaperIdx: 0,
    wallpaperRotateMinutes: 5,
    autoRotateWallpapers: true,
    /** @type {any[]} */
    customWallpapers: [],
    themeColorMode: 'adaptive',
    tickerAdaptiveColor: true,
    colorPullDegree: 1,
    compactBarColorPull: 1,
    screensaverInfoBarColorPull: 1,
    screensaverInfoBarNoBlur: false,
    screensaverTickerColorPull: 1,
    screensaverTickerNoBlur: false,
    customColorHex: '#38bdf8',
    clockNumerals: 'en',
    clockStyle: 'classic',
    clockAdaptiveColor: false,
    clockGradientDirection: 'to-bottom',
    dateFormat: 'both',
    adhkarAlpha: 0.78,
    screensaverDateFormat: 'both',
    screensaverAdhkarAlpha: 0.78,
    pageBgTheme: 'adaptive',
    pageBgCustomHex: '#0e1524',
    activeTabIdx: 0,
    tabOrder: [...TAB_ORDER],
    enabledTabs: [...TAB_ORDER],
    cardRotateSeconds: 10,
    cardScale: 1,
    cardAlpha: 0.78,
    cardNoBlur: false,
    cardFocusGlow: true,
    tvSmoothMode: true,
    ultraSmoothMode: true,
    ultraPerformanceMode: detectDefaultUltraPerf(),
    balancedSmoothMode: false,
    safePackMode: false,
    balancedPackMode: false,
    perfPackMode: false,
    proMode: false,
    customMode: false,
    experimentalMode: false,
    simpleListMode: true,
    gridListMode: false,
    iconMotionHome: true,
    iconMotionCard: true,
    iconMotionSs: true,
    proListMode: false,
    // Experimental mode sub-settings (gated behind experimentalMode)
    expShowAppNames: true,
    expCardScale: 1.08,
    expCardGap: 12,
    expCardRadius: 16,
    expCardAlpha: 0.78,
    expFocusEffect: 'glow',
    expGlowShape: 'breathe',
    expGlowSpread: 18,
    expGlowColorMode: 'dynamic',
    expGlowOpacity: 0.85,
    expAppHidden: [],
    customShadows: true,
    customGlow: true,
    customBlur: true,
    customMotion: true,
    customTickerFast: false,
    customPerf: true,
    // Performance lab: measurement only, off by default.
    perfLabMode: false,
    perfLabHud: true,
    perfLabPrevModes: null,
    labNoBlur: false,
    labNoShadow: false,
    labNoFocusShadowAnim: false,
    labNoFilter: false,
    labNoMotion: false,
    labNoAnim: false,
    cardGlow: 0.6,
    cardLight: 1,
    cardFrame: 1.3,
    showMainCard: true,
    photoCardModeHome: 'off',
    photoCardModeSs: 'off',
    photoCardIntervalSec: 5,
    photoCardShowDots: true,
    photoCardShowProgress: true,
    photoCardFit: 'cover',
    photoCardTransition: 'fade',
    photoCardImages: [
      'https://picsum.photos/seed/wael1/900/600',
      'https://picsum.photos/seed/wael2/900/600',
      'https://picsum.photos/seed/wael3/900/600',
      'https://picsum.photos/seed/wael4/900/600',
    ],
    photoCardIndex: 0,
    uiSoundsEnabled: true,
    uiSoundsMenu: true,
    uiSoundsTopbar: true,
    uiSoundsApps: true,
    swapCenterStage: false,
    notesTasks: structuredClone(DEFAULT_NOTES_TASKS),
    birthdays: structuredClone(DEFAULT_BIRTHDAYS),
    selectedNewsSources: structuredClone(DEFAULT_SELECTED_NEWS_SOURCES),
    showAddNoteForm: false,
    showAddBirthdayForm: false,
    draftNoteText: '',
    draftNoteKind: 'مهمة',
    draftBdName: '',
    draftBdDay: 1,
    draftBdMonth: 1,
    draftBdType: 'birthday',
    draftBdYear: '',
    editingBdId: '',
    newsCategoryIdx: 0,
    newsArticleIdx: 0,
    leagueId: 'laliga',
    favoriteTeam: 'ريال مدريد',
    sacredIdx: 0,
    hadithModalIdx: 0,
    hadithTopicFilter: 'الكل',
    hadithSourceFilter: 'الكل',
    hadithFavoritesOnly: false,
    hadithSearchOpen: false,
    hadithSearchQuery: '',
    selectedHadithId: 'h-niyyah',
    /** @type {string[]} */
    favoriteHadithIds: [],
    activeSurahNum: 1,
    mushafBookmarkSurah: 1,
    mushafBookmarkAyah: 1,
    mushafSidebarMode: 'surahs',
    mushafFullscreen: false,
    mushafSearchOpen: false,
    mushafSearchQuery: '',
    mushafReciterId: QURAN_AUDIO_RECITERS[0].id,
    mushafAutoNext: true,
    fontUi: 'tajawal',
    fontSacred: 'amiri',
    fontClock: 'tajawal',
    fontScale: 1,
    fontWeightMode: 400,
    radioStationId: RADIO_STATIONS[0].id,
    radioPlaying: false,
    radioVolume: 0.8,
    radioPlaybackScope: 'both',
    radioCatalogTab: 'general',
    radioSearchQuery: '',
    favoriteRadioIds: ['quran-cairo', 'quran-makkah', 'rec-maher', 'rec-alafasy'],
    /** @type {any[]} */
    customRadioStations: [],
    draftCustomRadioName: '',
    draftCustomRadioUrl: '',
    adhanEnabled: true,
    adhanScope: 'both',
    adhanAutoPlay: 'auto',
    adhanPlayMode: 'full',
    adhanSnippetSeconds: 25,
    adhanReminderEnabled: true,
    adhanReminderMinutes: 10,
    adhanReminderSound: false,
    adhanDuaEnabled: false,
    adhanVolume: 0.8,
    adhanDuckLevel: 0.1,
    selectedAdhanId: FAMOUS_ADHANS[0].id,
    selectedFajrAdhanId: FAJR_ADHANS[0].id,
    prayerMethod: 'auto',
    prayerOffsets: { fajr: 0, sunrise: 0, dhuhr: 0, asr: 0, maghrib: 0, isha: 0 },
    adhanPrayers: { fajr: true, dhuhr: true, asr: true, maghrib: true, isha: true },
    adhanPrayerModes: { fajr: 'full', dhuhr: 'full', asr: 'full', maghrib: 'full', isha: 'full' },
    /** @type {any[]} */
    adhanHistoryLog: [],
    adhanSubPanel: 'main',
    screenDim: 0,
    use24HourClock: false,
    imsakOffsetMinutes: 10,
    hijriOffsetDays: 0,
    showWifiBadge: true,
    showTopWeather: true,
    topbarAlpha: 0.62,
    topbarScale: 1,
    toolsPinnedOpen: false,
    topbarCircularMode: false,
    topbarSwappedSides: false,
    topBarOrder: [...TOP_BAR_DEFAULT_ORDER],
    toolsOrder: [...TOOLS_DEFAULT_ORDER],
    /** @type {string[]} */
    hiddenTopIds: [],
    modalVeilMode: 'balanced',
    modalAutoRotate: true,
    modalRotateSeconds: 12,
    modalOrder: [...DEFAULT_MODAL_ORDER],
    /** @type {string[]} */
    hiddenModalIds: [],
    showNavHints: true,
    showAppDock: true,
    openAppsGridOnDockDown: true,
    appsGridVisible: 8,
    appsSearchQuery: '',
    /** @type {any[]} */
    customApps: [],
    appOptionsId: '',
    enabledAppIds: [...DEFAULT_DOCK_APP_IDS],
    dockOrder: TV_APPS.map((a) => a.id),
    dockScale: 1,
    dockFocusScale: 1.08,
    dockGlow: 0.45,
    dockGlowColorMode: 'adaptive',
    dockGlowColorHex: '#38bdf8',
    dockBgAlpha: 0,
    dockShape: 'rounded',
    dockRoundness: 25,
    dockSortByUsage: true,
    draftCustomAppName: '',
    draftCustomAppIcon: 'play',
    draftCustomAppColor: 'blue',
    showCompactBar: true,
    compactBarAlpha: 0.78,
    compactBarNoBlur: false,
    compactBarGlass: false,
    compactBarDividers: true,
    compactBarSlots: structuredClone(DEFAULT_COMPACT_SLOTS),
    showCompactPrayer: true,
    showCompactOccasion: true,
    showCompactMatch: true,
    showTickerBar: true,
    tickerSpeed: 45,
    tickerAlpha: 0.76,
    tickerScale: 1,
    tickerColorPull: 1,
    tickerNoBlur: false,
    tickerSections: { ...DEFAULT_TICKER_SECTIONS },
    forexItems: TICKER_MARKETS.map((m) =>
      m.kind === 'forex' ? { ...m, isAutoLocal: true } : { ...m }
    ),
    draftForexBase: 'USD',
    draftForexQuote: 'ILS',
    settingsSectionIdx: 0,
    settingsView: 'list',
    // Third drill-down level: which heading of which section is open (simple/grid).
    settingsGroupIdx: null,
    settingsGroupSec: null,
    settingsLastGroup: null,
    onboardingDone: false,
    onboardingStep: 0,
    notificationsEnabled: true,
    notifTasks: true,
    notifBirthdays: true,
    notifNational: true,
    notifGlobal: true,
    notifIslamic: true,
    notifLeadDays: 1,
    notifLeadHours: 0,
    notifRepeatCount: 2,
    notifRepeatEveryMinutes: 30,
    notifTasksReminderHour: 20,
    notifQuietEnabled: false,
    notifQuietStart: 23,
    notifQuietEnd: 7,
    notifSound: true,
    autoRotate: true,
    tickerMode: 'all',
    modalType: null,
    screensaver: false,
    screensaverEnabled: true,
    screensaverTimeout: 5,
    screensaverSleepTimeout: 0,
    screensaverOledProtection: true,
    screensaverRotateSeconds: 10,
    screensaverFontSize: 1,
    screensaverCardAlpha: 0.8,
    screensaverClockStyle: 'analog-simple',
    screensaverClockScale: 1.1,
    screensaverClockAlpha: 0,
    screensaverClockGradientDirection: 'to-bottom',
    screensaverTickerMode: 'all',
    screensaverShowInfobar: true,
    screensaverSwapLayout: false,
    screensaverTabs: [...TAB_ORDER],
    screensaverInfoSource: 'main',
    screensaverSlots: structuredClone(DEFAULT_COMPACT_SLOTS),
    screensaverShowPrayerLine: true,
    weatherAdaptiveBorder: true,
    weatherBorderThickness: 1.5,
    weatherBgAlpha: 0.62,
    ssWeatherBorderWidth: 1.5,
    ssWeatherBgAlpha: 0.62,
    weatherIconMotion: 'default',
    smartFavoritesEnabled: true,
    appLaunchCounts: {},
    searchOpen: false,
    searchQuery: '',
    searchIndex: 0,
    perfHintShown: false,
    resetArmed: false,
    selfCheckResults: [],
    mushafSelectedAyah: null,
    matchesFilterMode: 'all',
    toolsOpen: false,
    adhkarRemaining: Object.fromEntries(ADHKAR_LIST.map((d) => [d.id, d.count])),
  };
  try {
    const raw = localStorage.getItem(STORAGE_KEY);
    if (!raw) return defaults;
    const saved = JSON.parse(raw);
    const hadNationalTabInOrder =
      Array.isArray(saved.tabOrder) && saved.tabOrder.includes('nationalEvents');
    const savedTabOrder = normalizeOrderList(saved.tabOrder, TAB_ORDER);
    let validTabs = Array.isArray(saved.enabledTabs)
      ? saved.enabledTabs.filter((/** @type {string} */ t) => TAB_ORDER.includes(t))
      : defaults.enabledTabs;
    if (!hadNationalTabInOrder && !validTabs.includes('nationalEvents')) {
      validTabs = [...validTabs, 'nationalEvents'];
    }

    let restoredLoc = defaultLoc;
    if (
      saved.location &&
      typeof saved.location === 'object' &&
      typeof saved.location.lat === 'number' &&
      typeof saved.location.lon === 'number' &&
      saved.location.cityName
    ) {
      const cMeta = getCountryByCode(saved.location.countryCode || 'PS');
      restoredLoc = {
        countryCode: String(saved.location.countryCode || cMeta.code).toUpperCase(),
        countryName: String(saved.location.countryName || cMeta.name),
        cityId: String(saved.location.cityId || 'jericho'),
        cityName: String(saved.location.cityName),
        lat: Number(saved.location.lat),
        lon: Number(saved.location.lon),
        timeZone: String(saved.location.timeZone || cMeta.timeZone || 'Asia/Hebron'),
        method: Number(saved.location.method ?? cMeta.method ?? 3),
        gl: String(saved.location.gl || cMeta.gl || 'PS'),
        ceid: String(saved.location.ceid || cMeta.ceid || 'PS:ar'),
        source: saved.location.source || 'catalog',
        accuracyMeters:
          typeof saved.location.accuracyMeters === 'number' ? saved.location.accuracyMeters : null,
      };
    } else if (saved.cityId) {
      restoredLoc = buildDefaultLocation(saved.cityId);
    }
    const savedCustomApps = Array.isArray(saved.customApps)
      ? saved.customApps.filter(
          (/** @type {any} */ a) =>
            a && typeof a.id === 'string' && typeof a.name === 'string' && typeof a.bg === 'string'
        )
      : [];
    const allAppsCatalog = [...TV_APPS, ...savedCustomApps];
    const validApps = Array.isArray(saved.enabledAppIds)
      ? saved.enabledAppIds.filter((/** @type {string} */ id) =>
          allAppsCatalog.some((a) => a.id === id)
        )
      : defaults.enabledAppIds;
    const isNativeAndroid = Boolean(window.AndroidHome || window.AndroidSettings);
    const savedDockOrder = isNativeAndroid && Array.isArray(saved.dockOrder)
      ? saved.dockOrder.filter((/** @type {any} */ id) => typeof id === 'string' && id.trim().length > 0)
      : normalizeOrderList(
          saved.dockOrder,
          allAppsCatalog.map((a) => a.id)
        );
    const allowedHideIds = ['apps', 'tools', 'wifi', 'weather', ...TOOLS_DEFAULT_ORDER];
    /** @type {string[]} */
    let hiddenTopIds = Array.isArray(saved.hiddenTopIds)
      ? saved.hiddenTopIds.filter((/** @type {string} */ id) => allowedHideIds.includes(id))
      : [];
    if (!Array.isArray(saved.hiddenTopIds)) {
      if (saved.showWifiBadge === false) hiddenTopIds.push('wifi');
      if (saved.showTopWeather === false) hiddenTopIds.push('weather');
    }
    const rawAlpha = typeof saved.topbarAlpha === 'number' ? saved.topbarAlpha : 0.62;
    const rawScale = typeof saved.topbarScale === 'number' ? saved.topbarScale : 1;
    const rawCardScale = typeof saved.cardScale === 'number' ? saved.cardScale : 1;
    const rawCardAlpha = typeof saved.cardAlpha === 'number' ? saved.cardAlpha : 0.78;
    const rawCardGlow = typeof saved.cardGlow === 'number' ? saved.cardGlow : 0.6;
    const rawCardLight = typeof saved.cardLight === 'number' ? saved.cardLight : 1;
    const rawCardFrame = typeof saved.cardFrame === 'number' ? saved.cardFrame : 1.3;
    const toolsPinnedOpen = Boolean(saved.toolsPinnedOpen);

    /** @type {Record<'worldNews' | 'localNews' | 'techNews', string[]>} */
    const selectedNewsSources = {
      worldNews: [...DEFAULT_SELECTED_NEWS_SOURCES.worldNews],
      localNews: [...DEFAULT_SELECTED_NEWS_SOURCES.localNews],
      techNews: [...DEFAULT_SELECTED_NEWS_SOURCES.techNews],
    };
    if (saved.selectedNewsSources && typeof saved.selectedNewsSources === 'object') {
      (['worldNews', 'localNews', 'techNews']).forEach((grp) => {
        const key = /** @type {'worldNews' | 'localNews' | 'techNews'} */ (grp);
        const arr = saved.selectedNewsSources[key];
        if (Array.isArray(arr)) {
          const valid = arr.filter((/** @type {string} */ id) =>
            NEWS_SOURCES_CATALOG[key].some((s) => s.id === id)
          );
          if (valid.length > 0) selectedNewsSources[key] = valid;
        }
      });
    }

    const savedCustomWps = Array.isArray(saved.customWallpapers)
      ? saved.customWallpapers.filter((/** @type {any} */ w) => w && typeof w.url === 'string').slice(0, 84)
      : [];
    const totalWpLen = WALLPAPERS.length + savedCustomWps.length;
    const rawRotateMin = typeof saved.wallpaperRotateMinutes === 'number'
      ? saved.wallpaperRotateMinutes
      : saved.autoRotateWallpapers === false
        ? 0
        : 5;

    const savedModalOrder = normalizeOrderList(saved.modalOrder, DEFAULT_MODAL_ORDER);
    const savedHiddenModals = Array.isArray(saved.hiddenModalIds)
      ? saved.hiddenModalIds.filter((/** @type {string} */ id) => DEFAULT_MODAL_ORDER.includes(id))
      : [];

    /** @type {Array<{ id: string, type: string, visible: boolean }>} */
    let savedCompactSlots = structuredClone(DEFAULT_COMPACT_SLOTS);
    if (Array.isArray(saved.compactBarSlots) && saved.compactBarSlots.length === 3) {
      savedCompactSlots = saved.compactBarSlots.map((/** @type {any} */ s, /** @type {number} */ idx) => ({
        id: String(s?.id || `slot-${idx + 1}`),
        type: ALLOWED_INFO_TYPES.includes(s?.type)
          ? s.type
          : DEFAULT_COMPACT_SLOTS[idx].type,
        visible: typeof s?.visible === 'boolean' ? s.visible : true,
      }));
    } else {
      savedCompactSlots[0].visible = saved.showCompactPrayer !== false;
      savedCompactSlots[1].visible = saved.showCompactOccasion !== false;
      savedCompactSlots[2].visible = saved.showCompactMatch !== false;
    }

    const rawTickerAlpha = typeof saved.tickerAlpha === 'number' ? saved.tickerAlpha : 0.76;
    const rawTickerScale = typeof saved.tickerScale === 'number' ? saved.tickerScale : 1;
    const savedTickerSections = { ...DEFAULT_TICKER_SECTIONS };
    if (saved.tickerSections && typeof saved.tickerSections === 'object') {
      for (const k of Object.keys(DEFAULT_TICKER_SECTIONS)) {
        const key = /** @type {keyof typeof DEFAULT_TICKER_SECTIONS} */ (k);
        if (typeof saved.tickerSections[key] === 'boolean') {
          savedTickerSections[key] = saved.tickerSections[key];
        }
      }
    } else if (saved.tickerMode === 'markets') {
      savedTickerSections.localNews = false;
      savedTickerSections.worldNews = false;
      savedTickerSections.techNews = false;
      savedTickerSections.sportsNews = false;
    } else if (saved.tickerMode === 'news') {
      savedTickerSections.markets = false;
    }

    const restoredCountryMeta = getCountryByCode(restoredLoc.countryCode || 'PS');
    const restoredShortName =
      FOREX_CURRENCIES_AR.find((c) => c.code === restoredCountryMeta.currencyCode)?.shortName ||
      restoredCountryMeta.currencyName;
    const savedForexItems =
      Array.isArray(saved.forexItems) && saved.forexItems.length > 0
        ? saved.forexItems.filter((/** @type {any} */ f) => f && typeof f.id === 'string')
        : restoredCountryMeta.code === 'PS'
          ? TICKER_MARKETS.map((m) =>
              m.kind === 'forex' ? { ...m, isAutoLocal: true } : { ...m }
            )
          : [
              ...buildLocalCurrencyForexPairs(
                restoredCountryMeta.currencyCode || 'USD',
                restoredShortName,
                restoredCountryMeta.currencySymbol,
                ['USD', 'JOD', 'EUR', 'SAR', 'EGP', 'AED', 'KWD', 'QAR', 'TRY']
              ),
              ...FOREX_COMMODITIES_CATALOG.filter((c) =>
                ['cmd-gold', 'cmd-silver', 'cmd-brent'].includes(c.id)
              ),
            ];

    return {
      ...defaults,
      cityId: restoredLoc.cityId,
      location: restoredLoc,
      draftCountryCode: restoredLoc.countryCode,
      customWallpapers: savedCustomWps,
      wallpaperIdx: typeof saved.wallpaperIdx === 'number' ? Math.max(0, saved.wallpaperIdx % Math.max(1, totalWpLen)) : 0,
      wallpaperRotateMinutes: [0, 1, 3, 5, 10, 15, 30].includes(rawRotateMin) ? rawRotateMin : 5,
      autoRotateWallpapers: rawRotateMin > 0,
      themeColorMode: saved.themeColorMode === 'custom' ? 'custom' : 'adaptive',
      tickerAdaptiveColor: saved.tickerAdaptiveColor !== false,
      colorPullDegree: typeof saved.colorPullDegree === 'number' ? Math.max(0, Math.min(2, saved.colorPullDegree)) : 1,
      customColorHex: typeof saved.customColorHex === 'string' ? saved.customColorHex : '#38bdf8',
      clockNumerals: saved.clockNumerals === 'ar' ? 'ar' : 'en',
      clockStyle: ['classic', 'ruqaa', 'kufi', 'amiri', 'diwani', 'arabic-thin', 'digital-bold', 'classic-balanced'].includes(saved.clockStyle)
        ? saved.clockStyle
        : 'classic',
      clockAdaptiveColor: typeof saved.clockAdaptiveColor === 'boolean'
        ? saved.clockAdaptiveColor
        : saved.clockStyle === 'accent',
      clockGradientDirection: ['to-left', 'to-right', 'to-top', 'to-bottom'].includes(saved.clockGradientDirection)
        ? saved.clockGradientDirection
        : 'to-bottom',
      dateFormat: ['both', 'hijri', 'gregorian'].includes(saved.dateFormat) ? saved.dateFormat : 'both',
      adhkarAlpha: typeof saved.adhkarAlpha === 'number' ? Math.max(0, Math.min(1, saved.adhkarAlpha)) : 0.78,
      screensaverDateFormat: ['both', 'hijri', 'gregorian'].includes(saved.screensaverDateFormat) ? saved.screensaverDateFormat : 'both',
      screensaverAdhkarAlpha: typeof saved.screensaverAdhkarAlpha === 'number' ? Math.max(0, Math.min(1, saved.screensaverAdhkarAlpha)) : 0.78,
      pageBgTheme: ['adaptive', 'dark', 'custom'].includes(saved.pageBgTheme) ? saved.pageBgTheme : 'adaptive',
      pageBgCustomHex: typeof saved.pageBgCustomHex === 'string' ? saved.pageBgCustomHex : '#0e1524',
      tabOrder: savedTabOrder,
      enabledTabs: validTabs.length > 0 ? validTabs : defaults.enabledTabs,
      cardRotateSeconds: [5, 8, 10, 15, 20, 30].includes(saved.cardRotateSeconds)
        ? saved.cardRotateSeconds
        : 10,
      cardScale: Math.min(CARD_MAX_SCALE, Math.max(CARD_MIN_SCALE, rawCardScale)),
      cardAlpha: Math.min(CARD_MAX_ALPHA, Math.max(CARD_MIN_ALPHA, rawCardAlpha)),
      cardNoBlur: Boolean(saved.cardNoBlur),
      cardFocusGlow: saved.cardFocusGlow !== false,
      compactBarAlpha: typeof saved.compactBarAlpha === 'number' ? Math.max(0, Math.min(1, saved.compactBarAlpha)) : 0.78,
      compactBarNoBlur: Boolean(saved.compactBarNoBlur),
      compactBarGlass: Boolean(saved.compactBarGlass),
      compactBarDividers: saved.compactBarDividers !== false,
      tvSmoothMode: saved.tvSmoothMode !== false,
      ultraSmoothMode: saved.ultraSmoothMode !== false,
      ultraPerformanceMode:
        typeof saved.ultraPerformanceMode === 'boolean'
          ? saved.ultraPerformanceMode
          : detectDefaultUltraPerf(),
      balancedSmoothMode: saved.balancedSmoothMode === true,
      safePackMode: saved.safePackMode === true,
      balancedPackMode: saved.balancedPackMode === true,
      perfPackMode: saved.perfPackMode === true,
      proMode: saved.proMode === true,
      iconMotionHome: saved.iconMotionHome !== false,
      iconMotionCard: saved.iconMotionCard !== false,
      iconMotionSs: saved.iconMotionSs !== false,
      customMode: saved.customMode === true,
      experimentalMode: saved.experimentalMode === true,
      simpleListMode: saved.simpleListMode !== false && saved.gridListMode !== true && saved.proListMode !== true,
      gridListMode: saved.gridListMode === true,
      proListMode: saved.proListMode === true && saved.simpleListMode !== true && saved.gridListMode !== true,
      expShowAppNames: saved.expShowAppNames !== false,
      expCardScale: Math.min(1.6, Math.max(0.6, typeof saved.expCardScale === 'number' ? saved.expCardScale : 1.08)),
      expCardGap: Math.min(40, Math.max(4, typeof saved.expCardGap === 'number' ? saved.expCardGap : 12)),
      expCardRadius: Math.min(40, Math.max(4, typeof saved.expCardRadius === 'number' ? saved.expCardRadius : 16)),
      expCardAlpha: Math.min(1, Math.max(0.2, typeof saved.expCardAlpha === 'number' ? saved.expCardAlpha : 0.78)),
      expFocusEffect: ['none','shadow','glow'].includes(saved.expFocusEffect) ? saved.expFocusEffect : 'glow',
      expGlowShape: ['static','pulse-fast','breathe','border'].includes(saved.expGlowShape) ? saved.expGlowShape : 'breathe',
      expGlowSpread: Math.min(60, Math.max(0, typeof saved.expGlowSpread === 'number' ? saved.expGlowSpread : 18)),
      expGlowColorMode: ['unified','dynamic'].includes(saved.expGlowColorMode) ? saved.expGlowColorMode : 'dynamic',
      expGlowOpacity: Math.min(1, Math.max(0.1, typeof saved.expGlowOpacity === 'number' ? saved.expGlowOpacity : 0.85)),
      expAppHidden: Array.isArray(saved.expAppHidden) ? saved.expAppHidden : [],
      customShadows: saved.customShadows !== false,
      customGlow: saved.customGlow !== false,
      customBlur: saved.customBlur !== false,
      customMotion: saved.customMotion !== false,
      customTickerFast: saved.customTickerFast === true,
      customPerf: saved.customPerf !== false,
      perfLabMode: saved.perfLabMode === true,
      perfLabHud: saved.perfLabHud !== false,
      labNoBlur: saved.labNoBlur === true,
      labNoShadow: saved.labNoShadow === true,
      labNoFocusShadowAnim: saved.labNoFocusShadowAnim === true,
      labNoFilter: saved.labNoFilter === true,
      labNoMotion: saved.labNoMotion === true,
      labNoAnim: saved.labNoAnim === true,
      cardGlow: Math.min(CARD_MAX_GLOW, Math.max(CARD_MIN_GLOW, rawCardGlow)),
      cardLight: Math.min(CARD_MAX_LIGHT, Math.max(CARD_MIN_LIGHT, rawCardLight)),
      cardFrame: Math.min(CARD_MAX_FRAME, Math.max(CARD_MIN_FRAME, rawCardFrame)),
      showMainCard: typeof saved.showMainCard === 'boolean' ? saved.showMainCard : true,
      photoCardModeHome: saved.photoCardModeHome === 'replace' ? 'replace' : 'off',
      photoCardModeSs: saved.photoCardModeSs === 'replace' ? 'replace' : 'off',
      photoCardIntervalSec: [2,3,5,8,10,15,30,60].includes(Number(saved.photoCardIntervalSec)) ? Number(saved.photoCardIntervalSec) : 5,
      photoCardShowDots: saved.photoCardShowDots !== false,
      photoCardShowProgress: saved.photoCardShowProgress !== false,
      photoCardFit: ['cover','contain'].includes(saved.photoCardFit) ? saved.photoCardFit : 'cover',
      photoCardTransition: ['fade','slide','zoom','none'].includes(saved.photoCardTransition) ? saved.photoCardTransition : 'fade',
      photoCardImages: Array.isArray(saved.photoCardImages) && saved.photoCardImages.length ? saved.photoCardImages : state.photoCardImages,
      photoCardIndex: 0,
      uiSoundsEnabled: saved.uiSoundsEnabled !== false,
      uiSoundsMenu: saved.uiSoundsMenu !== false,
      uiSoundsTopbar: saved.uiSoundsTopbar !== false,
      uiSoundsApps: saved.uiSoundsApps !== false,
      swapCenterStage: Boolean(saved.swapCenterStage),
      notesTasks: Array.isArray(saved.notesTasks) ? saved.notesTasks.filter((/** @type {any} */ n) => n && n.id !== 'note-1' && n.id !== 'note-2') : [],
      birthdays: Array.isArray(saved.birthdays) ? saved.birthdays : defaults.birthdays,
      selectedNewsSources,
      leagueId: saved.leagueId === 'epl' ? 'epl' : 'laliga',
      favoriteTeam: saved.favoriteTeam || defaults.favoriteTeam,
      autoRotate: typeof saved.autoRotate === 'boolean' ? saved.autoRotate : true,
      tickerMode: saved.tickerMode || 'all',
      tickerSpeed: [30, 45, 65].includes(saved.tickerSpeed) ? saved.tickerSpeed : 45,
      tickerAlpha: Math.min(TICKER_MAX_ALPHA, Math.max(TICKER_MIN_ALPHA, rawTickerAlpha)),
      tickerScale: Math.min(TICKER_MAX_SCALE, Math.max(TICKER_MIN_SCALE, rawTickerScale)),
      tickerNoBlur: Boolean(saved.tickerNoBlur),
      tickerColorPull: typeof saved.tickerColorPull === 'number' ? Math.max(0, Math.min(1, saved.tickerColorPull)) : 1,
      tickerSections: savedTickerSections,
      forexItems: savedForexItems,
      draftForexBase: typeof saved.draftForexBase === 'string' ? saved.draftForexBase : 'USD',
      draftForexQuote:
        typeof saved.draftForexQuote === 'string'
          ? saved.draftForexQuote
          : restoredCountryMeta.currencyCode || 'ILS',
      screenDim: typeof saved.screenDim === 'number' ? saved.screenDim : 0,
      use24HourClock: Boolean(saved.use24HourClock),
      imsakOffsetMinutes: Math.min(30, Math.max(5, typeof saved.imsakOffsetMinutes === 'number' ? saved.imsakOffsetMinutes : 10)),
      hijriOffsetDays: Math.min(3, Math.max(-3, typeof saved.hijriOffsetDays === 'number' ? saved.hijriOffsetDays : 0)),
      showWifiBadge: !hiddenTopIds.includes('wifi'),
      showTopWeather: !hiddenTopIds.includes('weather'),
      topbarAlpha: Math.min(TOPBAR_MAX_ALPHA, Math.max(TOPBAR_MIN_ALPHA, rawAlpha)),
      topbarScale: Math.min(TOPBAR_MAX_SCALE, Math.max(TOPBAR_MIN_SCALE, rawScale)),
      toolsPinnedOpen,
      toolsOpen: toolsPinnedOpen,
      topbarCircularMode: Boolean(saved.topbarCircularMode),
      topbarSwappedSides: Boolean(saved.topbarSwappedSides),
      topBarOrder: normalizeOrderList(saved.topBarOrder, TOP_BAR_DEFAULT_ORDER),
      toolsOrder: normalizeOrderList(saved.toolsOrder, TOOLS_DEFAULT_ORDER),
      hiddenTopIds,
      modalVeilMode: ['light', 'balanced', 'deep'].includes(saved.modalVeilMode) ? saved.modalVeilMode : 'balanced',
      modalAutoRotate: typeof saved.modalAutoRotate === 'boolean' ? saved.modalAutoRotate : true,
      modalRotateSeconds: [5, 8, 10, 12, 15, 20, 30].includes(Number(saved.modalRotateSeconds))
        ? Number(saved.modalRotateSeconds)
        : 12,
      modalOrder: savedModalOrder,
      hiddenModalIds: savedHiddenModals,
      showNavHints: typeof saved.showNavHints === 'boolean' ? saved.showNavHints : true,
      showAppDock: typeof saved.showAppDock === 'boolean' ? saved.showAppDock : true,
      openAppsGridOnDockDown: typeof saved.openAppsGridOnDockDown === 'boolean' ? saved.openAppsGridOnDockDown : true,
      onboardingDone: typeof saved.onboardingDone === 'boolean' ? saved.onboardingDone : false,
      onboardingStep: 0,
      notificationsEnabled:
        typeof saved.notificationsEnabled === 'boolean' ? saved.notificationsEnabled : true,
      notifTasks: typeof saved.notifTasks === 'boolean' ? saved.notifTasks : true,
      notifBirthdays: typeof saved.notifBirthdays === 'boolean' ? saved.notifBirthdays : true,
      notifNational: typeof saved.notifNational === 'boolean' ? saved.notifNational : true,
      notifGlobal: typeof saved.notifGlobal === 'boolean' ? saved.notifGlobal : true,
      notifIslamic: typeof saved.notifIslamic === 'boolean' ? saved.notifIslamic : true,
      notifLeadDays: [0, 1, 2, 3, 5, 7, 14].includes(Number(saved.notifLeadDays))
        ? Number(saved.notifLeadDays)
        : 1,
      notifLeadHours: [0, 1, 2, 3, 6, 12].includes(Number(saved.notifLeadHours))
        ? Number(saved.notifLeadHours)
        : 0,
      notifRepeatCount: [1, 2, 3, 4, 5].includes(Number(saved.notifRepeatCount))
        ? Number(saved.notifRepeatCount)
        : 2,
      notifRepeatEveryMinutes: [10, 15, 30, 60, 120].includes(
        Number(saved.notifRepeatEveryMinutes)
      )
        ? Number(saved.notifRepeatEveryMinutes)
        : 30,
      notifTasksReminderHour: Number.isFinite(Number(saved.notifTasksReminderHour))
        ? Math.min(23, Math.max(0, Number(saved.notifTasksReminderHour)))
        : 20,
      notifQuietEnabled: Boolean(saved.notifQuietEnabled),
      notifQuietStart: Number.isFinite(Number(saved.notifQuietStart))
        ? Math.min(23, Math.max(0, Number(saved.notifQuietStart)))
        : 23,
      notifQuietEnd: Number.isFinite(Number(saved.notifQuietEnd))
        ? Math.min(23, Math.max(0, Number(saved.notifQuietEnd)))
        : 7,
      notifSound: typeof saved.notifSound === 'boolean' ? saved.notifSound : true,
      customApps: savedCustomApps,
      enabledAppIds: validApps.length > 0 ? validApps : defaults.enabledAppIds,
      dockOrder: savedDockOrder,
      dockScale:
        typeof saved.dockScale === 'number'
          ? Math.min(DOCK_MAX_SCALE, Math.max(DOCK_MIN_SCALE, saved.dockScale))
          : 1,
      dockFocusScale:
        typeof saved.dockFocusScale === 'number'
          ? Math.min(DOCK_MAX_FOCUS, Math.max(DOCK_MIN_FOCUS, saved.dockFocusScale))
          : 1.08,
      dockGlow:
        typeof saved.dockGlow === 'number'
          ? Math.min(DOCK_MAX_GLOW, Math.max(DOCK_MIN_GLOW, saved.dockGlow))
          : 0.45,
      dockGlowColorMode: ['adaptive', 'app', 'custom'].includes(saved.dockGlowColorMode)
        ? saved.dockGlowColorMode
        : 'adaptive',
      dockGlowColorHex:
        typeof saved.dockGlowColorHex === 'string' && /^#[0-9a-f]{6}$/i.test(saved.dockGlowColorHex)
          ? saved.dockGlowColorHex
          : '#38bdf8',
      dockBgAlpha:
        typeof saved.dockBgAlpha === 'number'
          ? Math.min(1, Math.max(0, saved.dockBgAlpha))
          : 0,
      dockShape: ['custom', 'sharp', 'rounded', 'pill', 'circle', 'chamfer', 'hexagon', 'leaf'].includes(
        saved.dockShape
      )
        ? saved.dockShape
        : 'rounded',
      dockSortByUsage: saved.dockSortByUsage !== false,
      dockRoundness:
        typeof saved.dockRoundness === 'number'
          ? Math.min(100, Math.max(0, saved.dockRoundness))
          : 25,
      showCompactBar: typeof saved.showCompactBar === 'boolean' ? saved.showCompactBar : true,
      compactBarSlots: savedCompactSlots,
      showCompactPrayer: typeof saved.showCompactPrayer === 'boolean' ? saved.showCompactPrayer : true,
      showCompactOccasion: typeof saved.showCompactOccasion === 'boolean' ? saved.showCompactOccasion : true,
      showCompactMatch: typeof saved.showCompactMatch === 'boolean' ? saved.showCompactMatch : true,
      showTickerBar: typeof saved.showTickerBar === 'boolean' ? saved.showTickerBar : true,
      fontUi: FONT_FAMILIES_UI.some((f) => f.id === saved.fontUi) ? saved.fontUi : 'tajawal',
      fontSacred: FONT_FAMILIES_SACRED.some((f) => f.id === saved.fontSacred)
        ? saved.fontSacred
        : 'amiri',
      fontClock: FONT_FAMILIES_CLOCK.some((f) => f.id === saved.fontClock)
        ? saved.fontClock
        : 'tajawal',
      fontScale:
        typeof saved.fontScale === 'number'
          ? Math.min(FONT_MAX_SCALE, Math.max(FONT_MIN_SCALE, saved.fontScale))
          : 1,
      fontWeightMode: [400, 500, 700].includes(Number(saved.fontWeightMode))
        ? Number(saved.fontWeightMode)
        : 400,
      radioStationId:
        typeof saved.radioStationId === 'string' && saved.radioStationId
          ? saved.radioStationId
          : RADIO_STATIONS[0].id,
      radioVolume: typeof saved.radioVolume === 'number' ? saved.radioVolume : 0.8,
      radioPlaybackScope: ['both', 'screensaver', 'main', 'off'].includes(saved.radioPlaybackScope)
        ? saved.radioPlaybackScope
        : 'both',
      radioCatalogTab: ['general', 'local', 'reciters', 'favorites'].includes(saved.radioCatalogTab)
        ? saved.radioCatalogTab
        : 'general',
      favoriteRadioIds: Array.isArray(saved.favoriteRadioIds)
        ? saved.favoriteRadioIds.filter((/** @type {any} */ id) => typeof id === 'string')
        : defaults.favoriteRadioIds,
      customRadioStations: Array.isArray(saved.customRadioStations)
        ? saved.customRadioStations
            .filter(
              (/** @type {any} */ s) =>
                s &&
                typeof s.id === 'string' &&
                typeof s.name === 'string' &&
                typeof s.streamUrl === 'string' &&
                /^https?:\/\//i.test(s.streamUrl)
            )
            .slice(0, 40)
        : [],
      adhanEnabled: typeof saved.adhanEnabled === 'boolean' ? saved.adhanEnabled : true,
      adhanScope: ['both', 'screensaver', 'main', 'off'].includes(saved.adhanScope)
        ? saved.adhanScope
        : 'both',
      adhanAutoPlay: 'auto',
      adhanPlayMode: saved.adhanPlayMode === 'snippet' ? 'snippet' : 'full',
      adhanSnippetSeconds: [15, 25, 40].includes(Number(saved.adhanSnippetSeconds))
        ? Number(saved.adhanSnippetSeconds)
        : 25,
      adhanReminderEnabled:
        typeof saved.adhanReminderEnabled === 'boolean' ? saved.adhanReminderEnabled : true,
      adhanReminderMinutes: [5, 10, 15, 20, 30].includes(Number(saved.adhanReminderMinutes))
        ? Number(saved.adhanReminderMinutes)
        : 10,
      adhanReminderSound: Boolean(saved.adhanReminderSound),
      adhanDuaEnabled: Boolean(saved.adhanDuaEnabled),
      adhanVolume:
        typeof saved.adhanVolume === 'number' && saved.adhanVolume >= 0.1 && saved.adhanVolume <= 1
          ? saved.adhanVolume
          : 0.8,
      adhanDuckLevel:
        typeof saved.adhanDuckLevel === 'number' && saved.adhanDuckLevel >= 0 && saved.adhanDuckLevel <= 0.5
          ? saved.adhanDuckLevel
          : 0.1,
      selectedAdhanId: FAMOUS_ADHANS.some((a) => a.id === saved.selectedAdhanId)
        ? saved.selectedAdhanId
        : FAMOUS_ADHANS[0].id,
      selectedFajrAdhanId: FAJR_ADHANS.some((a) => a.id === saved.selectedFajrAdhanId)
        ? saved.selectedFajrAdhanId
        : FAJR_ADHANS[0].id,
      prayerMethod: PRAYER_CALCULATION_METHODS.some((m) => m.id === String(saved.prayerMethod))
        ? String(saved.prayerMethod)
        : 'auto',
      prayerOffsets:
        saved.prayerOffsets && typeof saved.prayerOffsets === 'object'
          ? {
              fajr: Math.max(-15, Math.min(15, Number(saved.prayerOffsets.fajr) || 0)),
              sunrise: Math.max(-15, Math.min(15, Number(saved.prayerOffsets.sunrise) || 0)),
              dhuhr: Math.max(-15, Math.min(15, Number(saved.prayerOffsets.dhuhr) || 0)),
              asr: Math.max(-15, Math.min(15, Number(saved.prayerOffsets.asr) || 0)),
              maghrib: Math.max(-15, Math.min(15, Number(saved.prayerOffsets.maghrib) || 0)),
              isha: Math.max(-15, Math.min(15, Number(saved.prayerOffsets.isha) || 0)),
            }
          : { fajr: 0, sunrise: 0, dhuhr: 0, asr: 0, maghrib: 0, isha: 0 },
      adhanPrayers:
        saved.adhanPrayers && typeof saved.adhanPrayers === 'object'
          ? {
              fajr: saved.adhanPrayers.fajr !== false,
              dhuhr: saved.adhanPrayers.dhuhr !== false,
              asr: saved.adhanPrayers.asr !== false,
              maghrib: saved.adhanPrayers.maghrib !== false,
              isha: saved.adhanPrayers.isha !== false,
            }
          : { fajr: true, dhuhr: true, asr: true, maghrib: true, isha: true },
      adhanPrayerModes:
        saved.adhanPrayerModes && typeof saved.adhanPrayerModes === 'object'
          ? {
              fajr: ['full', 'snippet', 'silent', 'off'].includes(saved.adhanPrayerModes.fajr)
                ? saved.adhanPrayerModes.fajr
                : 'full',
              dhuhr: ['full', 'snippet', 'silent', 'off'].includes(saved.adhanPrayerModes.dhuhr)
                ? saved.adhanPrayerModes.dhuhr
                : 'full',
              asr: ['full', 'snippet', 'silent', 'off'].includes(saved.adhanPrayerModes.asr)
                ? saved.adhanPrayerModes.asr
                : 'full',
              maghrib: ['full', 'snippet', 'silent', 'off'].includes(saved.adhanPrayerModes.maghrib)
                ? saved.adhanPrayerModes.maghrib
                : 'full',
              isha: ['full', 'snippet', 'silent', 'off'].includes(saved.adhanPrayerModes.isha)
                ? saved.adhanPrayerModes.isha
                : 'full',
            }
          : {
              fajr: saved.adhanPrayers?.fajr === false ? 'off' : 'full',
              dhuhr: saved.adhanPrayers?.dhuhr === false ? 'off' : 'full',
              asr: saved.adhanPrayers?.asr === false ? 'off' : 'full',
              maghrib: saved.adhanPrayers?.maghrib === false ? 'off' : 'full',
              isha: saved.adhanPrayers?.isha === false ? 'off' : 'full',
            },
      adhanHistoryLog: Array.isArray(saved.adhanHistoryLog)
        ? saved.adhanHistoryLog.slice(0, 10)
        : [],
      adhanSubPanel: 'main',
      mushafReciterId: QURAN_AUDIO_RECITERS.some((r) => r.id === saved.mushafReciterId)
        ? saved.mushafReciterId
        : QURAN_AUDIO_RECITERS[0].id,
      mushafAutoNext: typeof saved.mushafAutoNext === 'boolean' ? saved.mushafAutoNext : true,
      mushafBookmarkSurah:
        typeof saved.mushafBookmarkSurah === 'number' &&
        saved.mushafBookmarkSurah >= 1 &&
        saved.mushafBookmarkSurah <= 114
          ? saved.mushafBookmarkSurah
          : 1,
      mushafBookmarkAyah:
        typeof saved.mushafBookmarkAyah === 'number' && saved.mushafBookmarkAyah >= 1
          ? saved.mushafBookmarkAyah
          : 1,
      favoriteHadithIds: Array.isArray(saved.favoriteHadithIds)
        ? saved.favoriteHadithIds.filter((/** @type {any} */ id) => typeof id === 'string')
        : [],
      screensaverEnabled: typeof saved.screensaverEnabled === 'boolean' ? saved.screensaverEnabled : true,
      screensaverTimeout: typeof saved.screensaverTimeout === 'number' ? saved.screensaverTimeout : 5,
      screensaverSleepTimeout: typeof saved.screensaverSleepTimeout === 'number' ? saved.screensaverSleepTimeout : 0,
      screensaverOledProtection: typeof saved.screensaverOledProtection === 'boolean' ? saved.screensaverOledProtection : true,
      screensaverRotateSeconds: typeof saved.screensaverRotateSeconds === 'number' ? saved.screensaverRotateSeconds : 10,
      screensaverFontSize: typeof saved.screensaverFontSize === 'number' ? saved.screensaverFontSize : 1,
      screensaverCardAlpha: typeof saved.screensaverCardAlpha === 'number' ? saved.screensaverCardAlpha : 0.8,
      screensaverClockStyle: (() => {
        const raw = saved.screensaverClockStyle;
        if (raw === 'digital' || raw === 'digital-gradient') return 'digital-modern';
        return ['analog-simple', 'analog-classic', 'ruqaa', 'kufi', 'amiri', 'diwani', 'arabic-thin', 'digital-bold', 'classic-balanced', 'digital-modern', 'digital-wide', 'digital-arabic'].includes(raw)
          ? raw
          : 'analog-simple';
      })(),
      screensaverClockScale: typeof saved.screensaverClockScale === 'number' ? saved.screensaverClockScale : 1.1,
      screensaverClockAlpha: typeof saved.screensaverClockAlpha === 'number' ? saved.screensaverClockAlpha : 0,
      screensaverClockGradientDirection: (() => {
        const rawDir = saved.ssClockGradientDirection ?? saved.screensaverClockGradientDirection;
        return ['to-left', 'to-right', 'to-top', 'to-bottom'].includes(rawDir) ? rawDir : 'to-bottom';
      })(),
      ssClockGradientDirection: (() => {
        const rawDir = saved.ssClockGradientDirection ?? saved.screensaverClockGradientDirection;
        return ['to-left', 'to-right', 'to-top', 'to-bottom'].includes(rawDir) ? rawDir : 'to-bottom';
      })(),
      screensaverTickerMode: saved.screensaverTickerMode || 'all',
      screensaverTickerSpeed: [30, 45, 65].includes(saved.screensaverTickerSpeed) ? saved.screensaverTickerSpeed : 45,
      screensaverTickerAlpha: typeof saved.screensaverTickerAlpha === 'number' ? Math.max(0, Math.min(1, saved.screensaverTickerAlpha)) : 0.8,
      screensaverTickerScale: typeof saved.screensaverTickerScale === 'number' ? Math.max(0.8, Math.min(1.3, saved.screensaverTickerScale)) : 1,
      screensaverShowInfobar: typeof saved.screensaverShowInfobar === 'boolean' ? saved.screensaverShowInfobar : true,
      screensaverInfoBarAlpha: typeof saved.screensaverInfoBarAlpha === 'number' ? Math.max(0, Math.min(1, saved.screensaverInfoBarAlpha)) : 0.78,
      screensaverInfoBarNoBlur: saved.screensaverInfoBarNoBlur === true,
      screensaverInfoBarColorPull: typeof saved.screensaverInfoBarColorPull === 'number' ? Math.max(0, Math.min(1, saved.screensaverInfoBarColorPull)) : 1,
      screensaverTickerNoBlur: saved.screensaverTickerNoBlur === true,
      screensaverTickerColorPull: typeof saved.screensaverTickerColorPull === 'number' ? Math.max(0, Math.min(1, saved.screensaverTickerColorPull)) : 1,
      compactBarColorPull: typeof saved.compactBarColorPull === 'number' ? Math.max(0, Math.min(1, saved.compactBarColorPull)) : 1,
      screensaverInfoBarDividers: saved.screensaverInfoBarDividers !== false,
      screensaverSwapLayout: Boolean(saved.screensaverSwapLayout),
      screensaverInfoSource: saved.screensaverInfoSource === 'custom' ? 'custom' : 'main',
      screensaverSlots: Array.isArray(saved.screensaverSlots) && saved.screensaverSlots.length === 3
        ? saved.screensaverSlots
        : structuredClone(DEFAULT_COMPACT_SLOTS),
      screensaverShowPrayerLine: saved.screensaverShowPrayerLine !== false,
      weatherAdaptiveBorder: saved.weatherAdaptiveBorder !== false,
      weatherBorderThickness: saved.weatherBorderThickness !== undefined && saved.weatherBorderThickness !== null && Number.isFinite(Number(saved.weatherBorderThickness))
        ? Math.max(0, Math.min(3, Number(saved.weatherBorderThickness)))
        : (saved.weatherAdaptiveBorder !== false ? 1.5 : 0),
      weatherBgAlpha: saved.weatherBgAlpha !== undefined && saved.weatherBgAlpha !== null && Number.isFinite(Number(saved.weatherBgAlpha))
        ? Math.max(0, Math.min(1, Number(saved.weatherBgAlpha)))
        : 0.62,
      ssWeatherBorderWidth: saved.ssWeatherBorderWidth !== undefined && saved.ssWeatherBorderWidth !== null && Number.isFinite(Number(saved.ssWeatherBorderWidth))
        ? Math.max(0, Math.min(3, Number(saved.ssWeatherBorderWidth)))
        : 1.5,
      ssWeatherBgAlpha: saved.ssWeatherBgAlpha !== undefined && saved.ssWeatherBgAlpha !== null && Number.isFinite(Number(saved.ssWeatherBgAlpha))
        ? Math.max(0, Math.min(1, Number(saved.ssWeatherBgAlpha)))
        : 0.62,
      weatherIconMotion: ['default', 'static', 'pulse', 'float'].includes(saved.weatherIconMotion) ? saved.weatherIconMotion : 'default',
      smartFavoritesEnabled: saved.smartFavoritesEnabled !== false,
      appLaunchCounts: saved.appLaunchCounts && typeof saved.appLaunchCounts === 'object' ? saved.appLaunchCounts : {},
      perfHintShown: saved.perfHintShown === true,
      screensaverTabs: Array.isArray(saved.screensaverTabs) ? saved.screensaverTabs : [...validTabs],
      matchesFilterMode: saved.matchesFilterMode === 'fav' ? 'fav' : 'all',
    };
  } catch {
    return defaults;
  }
}

function savePreferences() {
  try {
    const allCustom = Array.isArray(state.customWallpapers) ? state.customWallpapers : [];
    const persistableRemote = allCustom
      .filter((/** @type {any} */ w) => w && typeof w.url === 'string' && /^https?:/i.test(w.url))
      .slice(-80);
    const persistableLocal = allCustom
      .filter((/** @type {any} */ w) => w && typeof w.url === 'string' && w.url.startsWith('data:') && w.url.length < 400000)
      .slice(-8);
    const persistableWps = [...persistableLocal, ...persistableRemote];
    localStorage.setItem(
      STORAGE_KEY,
      JSON.stringify({
        cityId: state.cityId,
        location: state.location,
        wallpaperIdx: state.wallpaperIdx,
        wallpaperRotateMinutes: state.wallpaperRotateMinutes,
        autoRotateWallpapers: Number(state.wallpaperRotateMinutes ?? 5) > 0,
        customWallpapers: persistableWps,
        themeColorMode: state.themeColorMode,
        tickerAdaptiveColor: state.tickerAdaptiveColor !== false,
        colorPullDegree: state.colorPullDegree,
        customColorHex: state.customColorHex,
        clockNumerals: state.clockNumerals,
        clockStyle: state.clockStyle,
        clockAdaptiveColor: Boolean(state.clockAdaptiveColor),
        clockGradientDirection: state.clockGradientDirection || 'to-bottom',
        tabOrder: state.tabOrder,
        enabledTabs: state.enabledTabs,
        cardRotateSeconds: state.cardRotateSeconds,
        cardScale: state.cardScale,
        cardAlpha: state.cardAlpha,
        cardNoBlur: state.cardNoBlur,
        cardFocusGlow: state.cardFocusGlow !== false,
        compactBarAlpha: state.compactBarAlpha,
        compactBarNoBlur: state.compactBarNoBlur,
        compactBarGlass: state.compactBarGlass,
        compactBarDividers: state.compactBarDividers !== false,
        tvSmoothMode: state.tvSmoothMode !== false,
        ultraSmoothMode: state.ultraSmoothMode !== false,
        ultraPerformanceMode: state.ultraPerformanceMode === true,
        balancedSmoothMode: state.balancedSmoothMode === true,
        iconMotionHome: state.iconMotionHome !== false,
        iconMotionCard: state.iconMotionCard !== false,
        iconMotionSs: state.iconMotionSs !== false,
        safePackMode: state.safePackMode === true,
        balancedPackMode: state.balancedPackMode === true,
        perfPackMode: state.perfPackMode === true,
        proMode: state.proMode === true,
        customMode: state.customMode === true,
        experimentalMode: state.experimentalMode === true,
        simpleListMode: state.simpleListMode === true,
        gridListMode: state.gridListMode === true,
        proListMode: state.proListMode !== false && state.simpleListMode !== true && state.gridListMode !== true,
        expShowAppNames: state.expShowAppNames !== false,
        expCardScale: state.expCardScale,
        expCardGap: state.expCardGap,
        expCardRadius: state.expCardRadius,
        expCardAlpha: state.expCardAlpha,
        expFocusEffect: state.expFocusEffect,
        expGlowShape: state.expGlowShape,
        expGlowSpread: state.expGlowSpread,
        expGlowColorMode: state.expGlowColorMode,
        expGlowOpacity: state.expGlowOpacity,
        expAppHidden: state.expAppHidden,
        customShadows: state.customShadows !== false,
        customGlow: state.customGlow !== false,
        customBlur: state.customBlur !== false,
        customMotion: state.customMotion !== false,
        customTickerFast: state.customTickerFast === true,
        customPerf: state.customPerf !== false,
        perfLabMode: state.perfLabMode === true,
        perfLabHud: state.perfLabHud !== false,
        labNoBlur: state.labNoBlur === true,
        labNoShadow: state.labNoShadow === true,
        labNoFocusShadowAnim: state.labNoFocusShadowAnim === true,
        labNoFilter: state.labNoFilter === true,
        labNoMotion: state.labNoMotion === true,
        labNoAnim: state.labNoAnim === true,
        cardGlow: state.cardGlow,
        cardLight: state.cardLight,
        cardFrame: state.cardFrame,
        showMainCard: state.showMainCard,
        photoCardModeHome: state.photoCardModeHome,
        photoCardModeSs: state.photoCardModeSs,
        photoCardIntervalSec: state.photoCardIntervalSec,
        photoCardShowDots: state.photoCardShowDots,
        photoCardShowProgress: state.photoCardShowProgress,
        photoCardFit: state.photoCardFit,
        photoCardTransition: state.photoCardTransition,
        photoCardImages: state.photoCardImages,
        uiSoundsEnabled: state.uiSoundsEnabled,
        uiSoundsMenu: state.uiSoundsMenu,
        uiSoundsTopbar: state.uiSoundsTopbar,
        uiSoundsApps: state.uiSoundsApps,
        swapCenterStage: state.swapCenterStage,
        notesTasks: state.notesTasks,
        birthdays: state.birthdays,
        selectedNewsSources: state.selectedNewsSources,
        leagueId: state.leagueId,
        favoriteTeam: state.favoriteTeam,
        autoRotate: state.autoRotate,
        tickerMode: state.tickerMode,
        tickerSpeed: state.tickerSpeed,
        tickerAlpha: state.tickerAlpha,
        tickerScale: state.tickerScale,
        tickerColorPull: state.tickerColorPull,
        tickerNoBlur: state.tickerNoBlur,
        tickerSections: state.tickerSections,
        forexItems: state.forexItems,
        draftForexBase: state.draftForexBase,
        draftForexQuote: state.draftForexQuote,
        screenDim: state.screenDim,
        use24HourClock: state.use24HourClock,
        imsakOffsetMinutes: state.imsakOffsetMinutes,
        hijriOffsetDays: state.hijriOffsetDays,
        showWifiBadge: state.showWifiBadge,
        showTopWeather: state.showTopWeather,
        topbarAlpha: state.topbarAlpha,
        topbarScale: state.topbarScale,
        toolsPinnedOpen: state.toolsPinnedOpen,
        topbarCircularMode: state.topbarCircularMode,
        topbarSwappedSides: state.topbarSwappedSides,
        topBarOrder: state.topBarOrder,
        toolsOrder: state.toolsOrder,
        hiddenTopIds: state.hiddenTopIds,
        modalVeilMode: state.modalVeilMode,
        modalAutoRotate: state.modalAutoRotate,
        modalRotateSeconds: state.modalRotateSeconds,
        modalOrder: state.modalOrder,
        hiddenModalIds: state.hiddenModalIds,
        showNavHints: state.showNavHints,
        showAppDock: state.showAppDock,
        openAppsGridOnDockDown: state.openAppsGridOnDockDown,
        customApps: state.customApps,
        enabledAppIds: state.enabledAppIds,
        dockOrder: state.dockOrder,
        dockScale: state.dockScale,
        dockFocusScale: state.dockFocusScale,
        dockGlow: state.dockGlow,
        dockGlowColorMode: state.dockGlowColorMode,
        dockGlowColorHex: state.dockGlowColorHex,
        dockBgAlpha: state.dockBgAlpha,
        dockShape: state.dockShape,
        dockSortByUsage: state.dockSortByUsage !== false,
        dockRoundness: state.dockRoundness,
        showCompactBar: state.showCompactBar,
        compactBarSlots: state.compactBarSlots,
        showCompactPrayer: state.showCompactPrayer,
        showCompactOccasion: state.showCompactOccasion,
        showCompactMatch: state.showCompactMatch,
        showTickerBar: state.showTickerBar,
        fontUi: state.fontUi,
        fontSacred: state.fontSacred,
        fontClock: state.fontClock,
        fontScale: state.fontScale,
        fontWeightMode: state.fontWeightMode,
        radioStationId: state.radioStationId,
        radioVolume: state.radioVolume,
        radioPlaybackScope: state.radioPlaybackScope,
        radioCatalogTab: state.radioCatalogTab,
        favoriteRadioIds: state.favoriteRadioIds,
        customRadioStations: state.customRadioStations,
        adhanEnabled: state.adhanEnabled,
        adhanScope: state.adhanScope,
        adhanPlayMode: state.adhanPlayMode,
        adhanSnippetSeconds: state.adhanSnippetSeconds,
        adhanReminderEnabled: state.adhanReminderEnabled,
        adhanReminderMinutes: state.adhanReminderMinutes,
        adhanReminderSound: state.adhanReminderSound,
        adhanDuaEnabled: state.adhanDuaEnabled,
        adhanVolume: state.adhanVolume,
        adhanAutoPlay: state.adhanAutoPlay,
        adhanDuckLevel: state.adhanDuckLevel,
        selectedAdhanId: state.selectedAdhanId,
        selectedFajrAdhanId: state.selectedFajrAdhanId,
        prayerMethod: state.prayerMethod,
        prayerOffsets: state.prayerOffsets,
        adhanPrayers: state.adhanPrayers,
        adhanPrayerModes: state.adhanPrayerModes,
        adhanHistoryLog: state.adhanHistoryLog,
        mushafReciterId: state.mushafReciterId,
        mushafAutoNext: state.mushafAutoNext,
        mushafBookmarkSurah: state.mushafBookmarkSurah,
        mushafBookmarkAyah: state.mushafBookmarkAyah,
        favoriteHadithIds: state.favoriteHadithIds,
        screensaverEnabled: state.screensaverEnabled,
        screensaverTimeout: state.screensaverTimeout,
        screensaverSleepTimeout: state.screensaverSleepTimeout,
        screensaverOledProtection: state.screensaverOledProtection,
        screensaverRotateSeconds: state.screensaverRotateSeconds,
        screensaverFontSize: state.screensaverFontSize,
        screensaverCardAlpha: state.screensaverCardAlpha,
        screensaverClockStyle: state.screensaverClockStyle,
        screensaverClockScale: state.screensaverClockScale,
        screensaverClockAlpha: state.screensaverClockAlpha,
        screensaverClockGradientDirection: state.ssClockGradientDirection ?? state.screensaverClockGradientDirection ?? 'to-bottom',
        ssClockGradientDirection: state.ssClockGradientDirection ?? state.screensaverClockGradientDirection ?? 'to-bottom',
        screensaverTickerMode: state.screensaverTickerMode,
        screensaverTickerSpeed: state.screensaverTickerSpeed,
        screensaverTickerAlpha: state.screensaverTickerAlpha,
        screensaverTickerNoBlur: state.screensaverTickerNoBlur === true,
        screensaverTickerColorPull: state.screensaverTickerColorPull ?? 1,
        screensaverTickerScale: state.screensaverTickerScale,
        screensaverShowInfobar: state.screensaverShowInfobar,
        screensaverInfoBarAlpha: state.screensaverInfoBarAlpha,
        screensaverInfoBarNoBlur: state.screensaverInfoBarNoBlur === true,
        screensaverInfoBarColorPull: state.screensaverInfoBarColorPull ?? 1,
        compactBarColorPull: state.compactBarColorPull ?? 1,
        screensaverInfoBarDividers: state.screensaverInfoBarDividers !== false,
        screensaverSwapLayout: state.screensaverSwapLayout,
        screensaverInfoSource: state.screensaverInfoSource === 'custom' ? 'custom' : 'main',
        screensaverSlots: state.screensaverSlots,
        screensaverShowPrayerLine: state.screensaverShowPrayerLine !== false,
        weatherAdaptiveBorder: Number(state.weatherBorderThickness ?? 1.5) > 0,
        weatherBorderThickness: Number.isFinite(Number(state.weatherBorderThickness)) ? Number(state.weatherBorderThickness) : 1.5,
        weatherBgAlpha: Number.isFinite(Number(state.weatherBgAlpha)) ? Number(state.weatherBgAlpha) : 0.62,
        ssWeatherBorderWidth: Number.isFinite(Number(state.ssWeatherBorderWidth)) ? Number(state.ssWeatherBorderWidth) : 1.5,
        ssWeatherBgAlpha: Number.isFinite(Number(state.ssWeatherBgAlpha)) ? Number(state.ssWeatherBgAlpha) : 0.62,
        weatherIconMotion: state.weatherIconMotion ?? 'default',
        smartFavoritesEnabled: state.smartFavoritesEnabled !== false,
        appLaunchCounts: state.appLaunchCounts,
        perfHintShown: state.perfHintShown === true,
        screensaverTabs: state.screensaverTabs,
        matchesFilterMode: state.matchesFilterMode,
        onboardingDone: state.onboardingDone,
        notificationsEnabled: state.notificationsEnabled,
        notifTasks: state.notifTasks,
        notifBirthdays: state.notifBirthdays,
        notifNational: state.notifNational,
        notifGlobal: state.notifGlobal,
        notifIslamic: state.notifIslamic,
        notifLeadDays: state.notifLeadDays,
        notifLeadHours: state.notifLeadHours,
        notifRepeatCount: state.notifRepeatCount,
        notifRepeatEveryMinutes: state.notifRepeatEveryMinutes,
        notifTasksReminderHour: state.notifTasksReminderHour,
        notifQuietEnabled: state.notifQuietEnabled,
        notifQuietStart: state.notifQuietStart,
        notifQuietEnd: state.notifQuietEnd,
        notifSound: state.notifSound,
      })
    );
    try {
      if (
        !IS_DREAM &&
        !window.AndroidHome &&
        window.AndroidSettings &&
        typeof window.AndroidSettings.setPrefs === 'function'
      ) {
        const serialized = localStorage.getItem(STORAGE_KEY) || '';
        if (serialized.trim().startsWith('{')) {
          window.AndroidSettings.setPrefs(serialized);
        }
      }
    } catch (e) { }
  } catch {
    // Ignore storage quota errors
  }
}

function getActiveTabOrder() {
  const ordered = normalizeOrderList(state.tabOrder, TAB_ORDER);
  const enabled = state.screensaver
    ? (Array.isArray(state.screensaverTabs) ? state.screensaverTabs : state.enabledTabs)
    : state.enabledTabs;
  const list = ordered.filter((t) => enabled.includes(t));
  return list.length > 0 ? list : [ordered[0] || 'prayer'];
}

function isRealDevice() {
  const bridge = /** @type {any} */ (window).AndroidTV;
  return Boolean(bridge && typeof bridge.getInstalledApps === 'function');
}

let _cachedApps = null;
let _cachedAppsSig = '';
function getAllAvailableApps() {
  const custom = Array.isArray(state.customApps) ? state.customApps : [];
  const sig = JSON.stringify([isRealDevice(), custom.length, Array.isArray(liveStore.deviceApps) ? liveStore.deviceApps.length : 0]);
  if (_cachedApps && sig === _cachedAppsSig) return _cachedApps;
  _cachedAppsSig = sig;
  // On a real Android device the static TV app catalog (mock/test apps) is
  // excluded entirely; only the user's real installed/favorited apps remain.
  if (isRealDevice()) {
    const deviceApps = Array.isArray(liveStore.deviceApps) ? liveStore.deviceApps : [];
    const mapped = deviceApps.map((/** @type {any} */ a) => ({
      id: 'device:' + a.packageName,
      name: a.name,
      packageName: a.packageName,
      iconUrl: a.icon || '',
      banner: a.banner || '',
      iconType: a.iconType || (a.banner ? 'banner' : 'adaptive'),
      dominantColor: a.dominantColor || '',
      category: 'تطبيق مثبّت',
      bg: (a.dominantColor ? a.dominantColor : '#1e293b'),
      color: '#f8fafc',
      glowRgb: a.dominantColor ? hexToRgbCss(a.dominantColor) : '96, 178, 224',
      badgeText: a.name,
    }));
    _cachedApps = [...custom, ...mapped];
    return _cachedApps;
  }
  _cachedApps = [...TV_APPS, ...custom];
  return _cachedApps;
}

/**
 * Read the TV's installed apps through the Android wrapper bridge. The browser preview
 * has no bridge, so the static app catalog remains the fallback grid.
 * Uses a cache (liveStore.deviceApps) to avoid a synchronous bridge call on every
 * apps-modal open; pass force=true to re-read from the device.
 * @param {boolean} [force]
 * @returns {any[]}
 */
function readDeviceApps(force) {
  if (!force && Array.isArray(liveStore.deviceApps) && liveStore.deviceApps.length > 0) {
    return liveStore.deviceApps;
  }
  const bridge = /** @type {any} */ (window).AndroidTV;
  if (!bridge || typeof bridge.getInstalledApps !== 'function') {
    // Fall back to the cached device app list (icons included) when the bridge
    // is unavailable, so the grid/dock never go empty offline.
    try {
      const cached = JSON.parse(localStorage.getItem('wael_device_apps_cache_v1') || '[]');
      if (Array.isArray(cached) && cached.length > 0) {
        liveStore.deviceApps = cached;
        return cached;
      }
    } catch {
      // ignore cache parse errors
    }
    return Array.isArray(liveStore.deviceApps) ? liveStore.deviceApps : [];
  }
  try {
    const parsed = JSON.parse(bridge.getInstalledApps());
    if (!Array.isArray(parsed)) return [];
    const filtered = parsed.filter(
      (/** @type {any} */ app) =>
        app && typeof app.packageName === 'string' && typeof app.name === 'string'
    );
    if (filtered.length > 0) {
      liveStore.deviceApps = filtered;
      try {
        localStorage.setItem('wael_device_apps_cache_v1', JSON.stringify(filtered));
      } catch {
        // ignore quota errors
      }
    }
    return filtered;
  } catch {
    return Array.isArray(liveStore.deviceApps) ? liveStore.deviceApps : [];
  }
}

/**
 * Resolve an app id used by the long-press menu: catalog/custom entries and installed
 * device packages (`device:<pkg>`) share one lookup.
 * @param {string} id
 * @returns {any | null}
 */
/**
 * On a real device, seed the dock with the first installed apps when no valid
 * favorite exists yet, so the dock is never empty on first run.
 * @param {any[]} deviceApps
 */
function ensureDeviceDockDefaults(deviceApps) {
  if (!isRealDevice()) return;
  const allApps = getAllAvailableApps();
  const idSet = new Set(allApps.map((a) => a.id));
  const enabled = Array.isArray(state.enabledAppIds) ? state.enabledAppIds : [];
  const validEnabled = enabled.filter((id) => idSet.has(id));
  if (validEnabled.length > 0) return;
  const first = (Array.isArray(deviceApps) ? deviceApps : [])
    .slice(0, 4)
    .map((a) => 'device:' + a.packageName);
  if (first.length === 0) return;
  state.enabledAppIds = first;
  if (!window.AndroidHome) {
    state.dockOrder = [...first];
  }
  renderAppDock();
  savePreferences();
}

function getMenuAppById(id) {
  if (!id) return null;
  const known = getAllAvailableApps().find((a) => a.id === id);
  if (known) return known;
  if (id.startsWith('device:')) {
    const pkg = id.slice('device:'.length);
    const dev = (Array.isArray(liveStore.deviceApps) ? liveStore.deviceApps : []).find(
      (/** @type {any} */ a) => a.packageName === pkg
    );
    if (dev) {
      return {
        id,
        name: dev.name,
        packageName: pkg,
        iconUrl: dev.icon || '',
        banner: dev.banner || '',
        iconType: dev.iconType || (dev.banner ? 'banner' : 'adaptive'),
        dominantColor: dev.dominantColor || '',
        category: 'تطبيق مثبّت',
        bg: (dev.dominantColor ? dev.dominantColor : '#1e293b'),
        color: '#f8fafc',
        glowRgb: dev.dominantColor ? hexToRgbCss(dev.dominantColor) : '96, 178, 224',
        badgeText: dev.name,
      };
    }
  }
  return null;
}

/**
 * Launch an app through the Android bridge when it has a package name.
 * @param {string} appId
 * @returns {boolean}
 */
function launchAppById(appId) {
  const app = getMenuAppById(appId);
  if (app) recordAppLaunch(appId);
  const bridge = /** @type {any} */ (window).AndroidTV;
  if (!app?.packageName || !bridge || typeof bridge.launchApp !== 'function') return false;
  try {
    return Boolean(bridge.launchApp(app.packageName));
  } catch {
    return false;
  }
}

function getOrderedActiveDockIds() {
  const allApps = getAllAvailableApps();
  const idSet = new Set(allApps.map((a) => a.id));
  const enabled = (Array.isArray(state.enabledAppIds) ? state.enabledAppIds : DEFAULT_DOCK_APP_IDS).filter(
    (/** @type {string} */ id) => idSet.has(id)
  );
  const ordered = (Array.isArray(state.dockOrder) ? state.dockOrder : []).filter(
    (/** @type {string} */ id) => enabled.includes(id)
  );
  for (const id of enabled) {
    if (!ordered.includes(id)) ordered.push(id);
  }
  // Sort dock by usage when enabled (stable: keep original order on ties).
  if (state.dockSortByUsage !== false) {
    const counts = state.appLaunchCounts || {};
    ordered.sort((/** @type {string} */ a, /** @type {string} */ b) => Number(counts[b] || 0) - Number(counts[a] || 0));
  }
  return ordered;
}

function getVisibleExpandedModals() {
  // Flip expanded windows following the top dots (enabled tab order), independent of the card.
  const hidden = Array.isArray(state.hiddenModalIds) ? state.hiddenModalIds : [];
  return getActiveTabOrder().filter((id) => !hidden.includes(id));
}

function getCardRotateMs() {
  if (state.screensaver) {
    return Number(state.screensaverRotateSeconds || 10) * 1000;
  }
  return Number(state.cardRotateSeconds || 10) * 1000;
}

function getEffectiveTickerSpeed() {
  if (state.customMode === true && state.customTickerFast === true) return 90;
  return Number(state.tickerSpeed || 45);
}

/**
 * Screensaver composition: the analog clock sits on the visual left and the rotating card
 * on the visual right by default; the setting flips the two sides.
 */
let photoCardTimer = null;

function updatePhotoCardView() {
  const imgs = Array.isArray(state.photoCardImages) ? state.photoCardImages : [];
  if (!imgs.length) return;
  if (typeof state.photoCardIndex !== 'number') state.photoCardIndex = 0;
  state.photoCardIndex = Math.max(0, Math.min(imgs.length - 1, state.photoCardIndex));
  const src = imgs[state.photoCardIndex];
  const img = document.getElementById('photo-card-img');
  const stripImg = document.getElementById('photo-strip-img');
  if (img) { img.src = src; img.style.objectFit = state.photoCardFit || 'cover'; }
  if (stripImg) { stripImg.src = src; stripImg.style.objectFit = state.photoCardFit || 'cover'; }
  const dots = document.getElementById('photo-card-dots');
  if (dots) {
    dots.innerHTML = imgs.map((_, i) => `<span class="card-dot ${i === state.photoCardIndex ? 'is-active' : ''}"></span>`).join('');
    dots.style.display = state.photoCardShowDots !== false ? '' : 'none';
  }
  const stripDots = document.getElementById('photo-strip-dots');
  if (stripDots) {
    stripDots.innerHTML = imgs.map((_, i) => `<span class="${i === state.photoCardIndex ? 'is-active' : ''}"></span>`).join('');
  }
  const fillParent = document.getElementById('photo-card-progress')?.parentElement;
  if (fillParent) fillParent.style.display = state.photoCardShowProgress !== false ? '' : 'none';
  resetPhotoProgress();
  // Preload the next image to avoid black flash on transition.
  if (imgs.length > 1) {
    const nextIdx = (state.photoCardIndex + 1) % imgs.length;
    const pre = new Image();
    pre.src = imgs[nextIdx];
  }
}

function resetPhotoProgress() {
  const fill = document.getElementById('photo-card-progress');
  const stripFill = document.getElementById('photo-strip-progress');
  const sec = Number(state.photoCardIntervalSec || 5);
  [fill, stripFill].forEach((el) => {
    if (!el) return;
    el.style.setProperty('transition', 'none', 'important');
    el.style.width = '0%';
    void el.offsetWidth;
    el.style.setProperty('transition', `width ${sec}s linear`, 'important');
    el.style.width = '100%';
  });
}

function advancePhotoCard(done) {
  const imgs = state.photoCardImages || [];
  if (!imgs.length) { if (done) done(); return; }
  const transition = state.photoCardTransition || 'fade';
  const card = document.getElementById('photo-card');
  const strip = document.getElementById('photo-strip');
  const nextIndex = ((state.photoCardIndex || 0) + 1) % imgs.length;
  if (transition !== 'none') {
    if (card) card.classList.add('is-photo-changing');
    if (strip) strip.classList.add('is-photo-changing');
    setTimeout(() => {
      state.photoCardIndex = nextIndex;
      updatePhotoCardView();
      if (card) card.classList.remove('is-photo-changing');
      if (strip) strip.classList.remove('is-photo-changing');
      if (done) done();
    }, 220);
  } else {
    state.photoCardIndex = nextIndex;
    updatePhotoCardView();
    if (done) done();
  }
}

function startPhotoCardTimer() {
  stopPhotoCardTimer();
  const sec = Number(state.photoCardIntervalSec || 5);
  resetPhotoProgress();
  photoCardTimer = setTimeout(function tick() {
    advancePhotoCard(() => {
      const nextSec = Number(state.photoCardIntervalSec || 5);
      photoCardTimer = setTimeout(tick, nextSec * 1000);
    });
  }, sec * 1000);
}

function stopPhotoCardTimer() {
  if (photoCardTimer) { clearTimeout(photoCardTimer); photoCardTimer = null; }
}

function applyScreensaverLayout() {
  const rootEl = document.getElementById('app');
  if (!rootEl) return;
  rootEl.setAttribute('data-screensaver-swap', state.screensaverSwapLayout ? 'true' : 'false');
  // Every screensaver panel setting is written here, so one call is enough after a change
  // and the stylesheet can pick the values up without a rebuild.
  const cardAlpha = Number(state.screensaverCardAlpha ?? 0.8);
  const fontScale = Number(state.screensaverFontSize ?? 1);
  rootEl.style.setProperty('--ss-card-alpha', String(Math.max(0, Math.min(1, cardAlpha))));
  rootEl.style.setProperty('--ss-font-scale', String(fontScale > 0 ? fontScale : 1));
  rootEl.setAttribute('data-ss-card-alpha', cardAlpha <= 0.01 ? '0' : 'on');
  rootEl.setAttribute('data-ss-ticker', state.screensaverTickerMode || 'all');
  rootEl.setAttribute('data-ss-infobar', state.screensaverShowInfobar === false ? 'false' : 'true');
  rootEl.setAttribute('data-oled-protection', state.screensaverOledProtection !== false ? 'true' : 'false');
  if (state.screensaver && state.screensaverOledProtection !== false) startOledDrift();
  else stopOledDrift();
}

/* OLED protection without constant motion: shift the stage/weather by 2px steps
   every 3 minutes, only while the screensaver is active. */
let oledDriftTimer = null;
let oledDriftStep = 0;
const OLED_DRIFT_STEPS = [[2, 0], [2, 2], [0, 2], [-2, 2], [-2, 0], [-2, -2], [0, -2], [2, -2]];
function stopOledDrift() {
  if (oledDriftTimer) { clearInterval(oledDriftTimer); oledDriftTimer = null; }
  oledDriftStep = 0;
  const rootEl = document.getElementById('app');
  if (rootEl) {
    rootEl.style.setProperty('--oled-drift-x', '0px');
    rootEl.style.setProperty('--oled-drift-y', '0px');
  }
}
function startOledDrift() {
  if (oledDriftTimer) return;
  oledDriftTimer = window.setInterval(() => {
    const rootEl = document.getElementById('app');
    if (!rootEl || !state.screensaver || state.screensaverOledProtection === false) return;
    const [dx, dy] = OLED_DRIFT_STEPS[oledDriftStep % OLED_DRIFT_STEPS.length];
    oledDriftStep += 1;
    rootEl.style.setProperty('--oled-drift-x', `${dx}px`);
    rootEl.style.setProperty('--oled-drift-y', `${dy}px`);
  }, 180000);
}

/**
 * Speed packages are independent layers, not modes: each one can be on alone or
 * together with "السلاسة الفائقة", and the stronger layer always wins.
 * The balanced package always contains the safe one (its zero-loss base).
 */
function isSafePackActive() {
  return state.safePackMode === true || state.balancedPackMode === true;
}

function isPerfPackActive() {
  return state.perfPackMode === true;
}

/* ---------------------------------------------------------------------------
   Performance lab: frame-time readout.
   It answers one question on the real TV: which effect costs the most frames.
   It changes nothing by itself; the switches next to it do.
   --------------------------------------------------------------------------- */
const PERF_LAB_SWITCH_KEYS = {
  'toggle-lab-blur': 'labNoBlur',
  'toggle-lab-shadow': 'labNoShadow',
  'toggle-lab-focus-shadow-anim': 'labNoFocusShadowAnim',
  'toggle-lab-filter': 'labNoFilter',
  'toggle-lab-motion': 'labNoMotion',
  'toggle-lab-anim': 'labNoAnim',
};
const perfLabStats = { settingsRebuilds: 0 };
let perfLabHudEl = null;
let perfLabRafId = 0;

function perfLabRecordSettingsRebuild() {
  perfLabStats.settingsRebuilds += 1;
}

function perfLabHudElement() {
  if (perfLabHudEl && perfLabHudEl.isConnected) return perfLabHudEl;
  if (!document.body) return null;
  const el = document.createElement('div');
  el.id = 'perf-lab-hud';
  el.setAttribute('aria-hidden', 'true');
  document.body.appendChild(el);
  perfLabHudEl = el;
  return el;
}

function stopPerfLabHud() {
  if (perfLabRafId) cancelAnimationFrame(perfLabRafId);
  perfLabRafId = 0;
  if (perfLabHudEl) perfLabHudEl.style.display = 'none';
}

function startPerfLabHud() {
  if (perfLabRafId) return;
  const el = perfLabHudElement();
  if (!el) return;
  el.style.display = 'block';
  let prev = performance.now();
  let winStart = prev;
  let worst = 0;
  let slow = 0;
  let painted = 0;

  const loop = (now) => {
    if (state.perfLabMode !== true || state.perfLabHud === false) {
      stopPerfLabHud();
      return;
    }
    const dt = now - prev;
    prev = now;
    if (dt > 0 && dt < 400) {
      if (now - winStart >= 10000) {
        winStart = now;
        worst = 0;
        slow = 0;
      }
      if (dt > worst) worst = dt;
      if (dt > 32) slow += 1;
    }
    if (now - painted > 250) {
      painted = now;
      el.textContent =
        `الإطار ${Math.round(dt)}ms · أسوأ ${Math.round(worst)}ms · بطيء ${slow} · إعادة إعدادات ${perfLabStats.settingsRebuilds}`;
    }
    perfLabRafId = requestAnimationFrame(loop);
  };
  perfLabRafId = requestAnimationFrame(loop);
}

function applyPerfLabClasses() {
  const root = document.documentElement;
  const lab = state.perfLabMode === true;
  root.classList.toggle('is-perf-lab', lab);
  root.classList.toggle('lab-on', lab);
  root.classList.toggle('lab-no-blur', lab && state.labNoBlur === true);
  root.classList.toggle('lab-no-shadow', lab && state.labNoShadow === true);
  root.classList.toggle('lab-no-focus-shadow-anim', lab && state.labNoFocusShadowAnim === true);
  root.classList.toggle('lab-no-filter', lab && state.labNoFilter === true);
  root.classList.toggle('lab-no-motion', lab && state.labNoMotion === true);
  root.classList.toggle('lab-no-anim', lab && state.labNoAnim === true);
  if (lab && state.perfLabHud !== false) startPerfLabHud();
  else stopPerfLabHud();
}

/**
 * Push the experimental card values to CSS variables. Cheap: no DOM rebuild, no
 * layout read, so it can run on every key press in the settings list.
 */
function applyExperimentalCardVars() {
  const root = document.documentElement;
  const active = state.experimentalMode === true;
  root.classList.toggle('is-experimental', active);
  if (!active) {
    root.removeAttribute('data-exp-focus');
    root.removeAttribute('data-exp-glow-shape');
    return;
  }
  root.dataset.expFocus = state.expFocusEffect || 'glow';
  root.dataset.expGlowShape = state.expGlowShape || 'breathe';
  root.style.setProperty('--exp-card-gap', (state.expCardGap ?? 12) + 'px');
  root.style.setProperty('--exp-card-radius', (state.expCardRadius ?? 16) + 'px');
  root.style.setProperty('--exp-focus-scale', String(state.expCardScale || 1.08));
  root.style.setProperty('--exp-glow-spread', (state.expGlowSpread ?? 18) + 'px');
  root.style.setProperty('--exp-glow-opacity', String(state.expGlowOpacity ?? 0.85));
}

/**
 * Rewrite only the labels of the open experimental options. The old path rebuilt the
 * whole settings modal on every press, which is what made that list feel slow.
 */
function refreshExpSettingLabels() {
  const setLabel = (action, text, active) => {
    document.querySelectorAll(`[data-modal-action="${action}"]`).forEach((node) => {
      const btn = /** @type {HTMLElement} */ (node);
      if (btn.textContent !== text) btn.textContent = text;
      if (active !== null) btn.classList.toggle('is-active', active);
    });
  };
  const focusLabels = { none: 'بدون تأثير', shadow: 'ظل ساقط', glow: 'وهج مضيء' };
  const glowLabels = { static: 'ثابت', 'pulse-fast': 'نبض سريع', breathe: 'تنفس هادئ', border: 'إطار متحرك' };
  setLabel('toggle-exp-show-names', `اسم التطبيق: ${state.expShowAppNames !== false ? 'ظاهر' : 'مخفي'}`, state.expShowAppNames !== false);
  setLabel('cycle-exp-focus-effect', `تأثير التركيز: ${focusLabels[state.expFocusEffect] || 'وهج مضيء'}`, null);
  setLabel('cycle-exp-glow-shape', `شكل الوهج: ${glowLabels[state.expGlowShape] || 'تنفس هادئ'}`, null);
  setLabel('exp-card-scale-up', `حجم + (${Math.round((state.expCardScale || 1.08) * 100)}%)`, null);
  setLabel('exp-card-gap-up', `مسافة + (${state.expCardGap ?? 12}px)`, null);
  setLabel('exp-card-radius-up', `استدارة + (${state.expCardRadius ?? 16}px)`, null);
  setLabel('exp-glow-spread-up', `انتشار وهج + (${state.expGlowSpread ?? 18}px)`, null);
  setLabel('exp-glow-opacity-up', `قوة الوهج + (${Math.round((state.expGlowOpacity ?? 0.85) * 100)}%)`, null);
  setLabel('exp-glow-opacity-down', 'قوة الوهج -', null);
  setLabel('cycle-exp-glow-color', `لون الوهج: ${state.expGlowColorMode === 'unified' ? 'موحد' : 'ديناميكي'}`, null);
}

function applyLayoutVisibilityPrefs() {
  // Performance lab needs the heavy baseline: with "السلاسة الفائقة" on, every
  // shadow and blur is already removed, so a switch would change nothing.
  if (state.perfLabMode === true) {
    state.ultraSmoothMode = false;
    state.balancedSmoothMode = false;
    state.proMode = false;
    state.customMode = false;
    state.tvSmoothMode = false;
    state.safePackMode = false;
    state.balancedPackMode = false;
    state.perfPackMode = false;
  }
  // Normalize mutually exclusive modes BEFORE touching the DOM, so the class toggles
  // below reflect the final state (previously the normalization ran after toggling,
  // leaving stale classes such as is-ultra-smooth on while Pro mode was active).
  if (state.ultraSmoothMode !== false) { state.balancedSmoothMode = false; state.proMode = false; state.customMode = false; state.tvSmoothMode = true; }
  if (state.balancedSmoothMode === true) { state.ultraSmoothMode = false; state.proMode = false; state.customMode = false; state.tvSmoothMode = true; }
  if (state.proMode === true) { state.ultraSmoothMode = false; state.balancedSmoothMode = false; state.customMode = false; state.tvSmoothMode = false; }
  const cm = state.customMode === true;
  if (cm) { state.ultraSmoothMode = false; state.balancedSmoothMode = false; state.proMode = false; state.tvSmoothMode = false; }
  // "TV smooth mode": keeps every colour, gradient and transparency value, but drops the
  // expensive per-frame backdrop blur and the heavy focus shadows that stall a TV GPU.
  document.documentElement.classList.toggle('is-tv-smooth', state.tvSmoothMode !== false);
  document.documentElement.classList.toggle('is-ultra-smooth', state.ultraSmoothMode !== false);
  document.documentElement.classList.toggle('is-ultra-perf', state.ultraPerformanceMode === true);
  document.documentElement.classList.toggle('is-balanced-smooth', state.balancedSmoothMode === true);
  document.documentElement.classList.toggle('is-safe-pack', isSafePackActive());
  document.documentElement.classList.toggle('is-balanced-pack', state.balancedPackMode === true);
  document.documentElement.classList.toggle('is-perf-pack', isPerfPackActive());
  document.documentElement.classList.toggle('is-pro-mode', state.proMode === true);
  document.documentElement.classList.toggle('is-custom-mode', cm);
  document.documentElement.classList.toggle('is-experimental', state.experimentalMode === true);
  applyExperimentalCardVars();
  document.documentElement.classList.toggle('custom-no-shadows', cm && state.customShadows !== true);
  document.documentElement.classList.toggle('custom-no-glow', cm && state.customGlow !== true);
  document.documentElement.classList.toggle('custom-no-blur', cm && state.customBlur !== true);
  document.documentElement.classList.toggle('custom-no-motion', cm && state.customMotion !== true);
  document.documentElement.classList.toggle('custom-ticker-fast', cm && state.customTickerFast === true);
  document.documentElement.classList.toggle('custom-perf', cm && state.customPerf !== false);
  applyPerfLabClasses();
  document.documentElement.classList.toggle('no-icon-motion-home', state.iconMotionHome === false);
  document.documentElement.classList.toggle('no-icon-motion-card', state.iconMotionCard === false);
  document.documentElement.classList.toggle('no-icon-motion-ss', state.iconMotionSs === false);
  const wMotion = ['default', 'static', 'pulse', 'float'].includes(state.weatherIconMotion) ? state.weatherIconMotion : 'default';
  document.documentElement.setAttribute('data-weather-motion', wMotion);
  const isSs = Boolean(state.screensaver);
  const clampAlpha = (raw, def = 0.62) =>
    Math.max(0, Math.min(1, raw !== undefined && raw !== null && Number.isFinite(Number(raw)) ? Number(raw) : def));
  const clampThick = (raw, def = 1.5) =>
    Math.max(0, Math.min(3, raw !== undefined && raw !== null && Number.isFinite(Number(raw)) ? Number(raw) : def));

  const homeWAlpha = clampAlpha(state.weatherBgAlpha);
  const homeWThickness = clampThick(state.weatherBorderThickness);
  const ssWAlpha = clampAlpha(state.ssWeatherBgAlpha);
  const ssWThickness = clampThick(state.ssWeatherBorderWidth);

  const wAlpha = isSs ? ssWAlpha : homeWAlpha;
  const wThickness = isSs ? ssWThickness : homeWThickness;
  const wBorder = wThickness > 0.01 && wAlpha > 0.01;

  const clockGradDirMap = { 'to-left': '270deg', 'to-right': '90deg', 'to-top': '0deg', 'to-bottom': '180deg' };
  const activeClockGradDir = isSs
    ? (state.ssClockGradientDirection ?? state.screensaverClockGradientDirection ?? 'to-bottom')
    : (state.clockGradientDirection ?? 'to-bottom');
  document.documentElement.style.setProperty(
    '--clock-gradient-dir',
    clockGradDirMap[activeClockGradDir] || '180deg'
  );
  document.documentElement.style.setProperty('--weather-bg-alpha', String(wAlpha));
  document.documentElement.style.setProperty('--weather-border-thickness', wBorder ? (wThickness + 'px') : '0px');

  const wEl = document.getElementById('btn-weather');
  const ssWEl = document.querySelector('#screensaver-overlay .ss-weather');
  const applyCapsuleStyle = (el, alpha, thick) => {
    if (!el) return;
    const isTransparent = alpha <= 0.005;
    const showBorder = thick > 0.01 && !isTransparent;
    el.style.setProperty('--weather-bg-alpha', alpha.toFixed(3));
    el.style.setProperty('--weather-border-thickness', showBorder ? (thick + 'px') : '0px');
    el.classList.toggle('has-adaptive-border', showBorder);
    el.classList.toggle('no-adaptive-border', !showBorder);
    el.classList.toggle('is-weather-transparent', isTransparent);
    if (!showBorder) {
      el.style.border = 'none';
      el.style.boxShadow = 'none';
      el.style.outline = 'none';
    } else {
      el.style.border = '';
      el.style.boxShadow = '';
      el.style.outline = '';
    }
    el.style.background = isTransparent ? 'transparent' : '';
  };
  applyCapsuleStyle(wEl, homeWAlpha, homeWThickness);
  applyCapsuleStyle(ssWEl, ssWAlpha, ssWThickness);
  applyScreensaverLayout();
  const topBar = document.getElementById('top-bar');
  const topActions = document.getElementById('top-actions');
  const inlineBar = document.getElementById('tools-inline-bar');
  const hiddenIds = Array.isArray(state.hiddenTopIds) ? state.hiddenTopIds : [];

  state.showWifiBadge = !hiddenIds.includes('wifi');
  state.showTopWeather = !hiddenIds.includes('weather');

  if (topBar) {
    topBar.style.setProperty('--topbar-bg-alpha', String(state.topbarAlpha ?? 0.62));
    topBar.style.setProperty('--topbar-scale', String(Math.min(1.08, Math.max(0.8, Number(state.topbarScale ?? 1)))));
    topBar.classList.toggle('is-circular-mode', Boolean(state.topbarCircularMode));
    topBar.classList.remove('is-swapped');
  }

  /** @type {Record<string, HTMLElement | null>} */
  const topNodes = {
    search: document.getElementById('btn-search'),
    settings: document.getElementById('btn-settings'),
    apps: document.getElementById('btn-apps'),
    tools: document.getElementById('btn-tools'),
    wifi: document.getElementById('wifi-badge'),
  };
  const weather = document.getElementById('btn-weather');

  if (topActions) {
    const order = normalizeOrderList(state.topBarOrder, TOP_BAR_DEFAULT_ORDER);
    for (const id of order) {
      const node = topNodes[id];
      if (node) topActions.appendChild(node);
      if (id === 'tools' && inlineBar) {
        topActions.appendChild(inlineBar);
      }
    }
  }

  /** @type {Record<string, HTMLElement | null>} */
  const toolNodes = {
    mushaf: document.getElementById('tool-btn-mushaf'),
    hadith: document.getElementById('tool-btn-hadith'),
    radio: document.getElementById('tool-btn-radio'),
    device: document.getElementById('tool-btn-device'),
  };

  if (inlineBar) {
    const tOrder = normalizeOrderList(state.toolsOrder, TOOLS_DEFAULT_ORDER);
    for (const id of tOrder) {
      const node = toolNodes[id];
      if (node) inlineBar.appendChild(node);
    }
  }

  if (topNodes.search) topNodes.search.hidden = hiddenIds.includes('search');
  if (topNodes.settings) topNodes.settings.hidden = false;
  if (topNodes.apps) topNodes.apps.hidden = hiddenIds.includes('apps');
  if (topNodes.tools) topNodes.tools.hidden = hiddenIds.includes('tools');
  if (topNodes.wifi) topNodes.wifi.hidden = hiddenIds.includes('wifi');
  if (weather) weather.hidden = hiddenIds.includes('weather');

  for (const [id, node] of Object.entries(toolNodes)) {
    if (node) node.hidden = hiddenIds.includes(id);
  }

  if (state.toolsPinnedOpen) {
    state.toolsOpen = true;
  }
  renderToolsInlineBar(false);

  const centerStage = document.getElementById('center-stage');
  const cardColumn = document.getElementById('card-column');
  const mainCard = document.getElementById('main-info-card');
  const dockWrap = document.getElementById('dock-wrapper');
  const compactBar = document.getElementById('compact-info-bar');
  const tickerBar = document.getElementById('ticker-bar');

  const inSs = Boolean(state.screensaver);
  const photoMode = inSs ? (state.photoCardModeSs || 'off') : (state.photoCardModeHome || 'off');
  const isCardVisible = (state.showMainCard !== false) || photoMode !== 'off';
  if (cardColumn) cardColumn.hidden = !isCardVisible;
  if (centerStage) {
    centerStage.classList.toggle('is-card-hidden', !isCardVisible);
    centerStage.classList.toggle('is-swapped', Boolean(state.swapCenterStage));
  }
  if (mainCard) {
    mainCard.classList.toggle('is-no-blur', Boolean(state.cardNoBlur));
    document.documentElement.classList.toggle('no-card-focus-glow', state.cardFocusGlow === false);
    mainCard.hidden = !(state.showMainCard !== false) || photoMode === 'replace';
  }
  const photoCardEl = document.getElementById('photo-card');
  if (photoCardEl) photoCardEl.classList.toggle('is-no-blur', Boolean(state.cardNoBlur));
  const photoCard = document.getElementById('photo-card');
  const photoStrip = document.getElementById('photo-strip');
  if (photoCard) photoCard.hidden = !(photoMode === 'replace');
  if (photoStrip) photoStrip.hidden = true;
  const transition = state.photoCardTransition || 'fade';
  ['fade','slide','zoom','none'].forEach((t) => {
    if (photoCard) photoCard.classList.toggle('photo-transition-' + t, t === transition);
    if (photoStrip) photoStrip.classList.toggle('photo-transition-' + t, t === transition);
  });
  if (photoMode !== 'off') startPhotoCardTimer(); else stopPhotoCardTimer();
  updatePhotoCardView();

  if (dockWrap) dockWrap.hidden = state.showAppDock === false;
  const rawBarAlpha = inSs ? Number(state.screensaverInfoBarAlpha ?? 0.78) : Number(state.compactBarAlpha ?? 0.78);
  const barAlphaClamped = Math.max(0, Math.min(1, Number.isFinite(rawBarAlpha) ? rawBarAlpha : 0.78));
  const barNoBlur = inSs ? Boolean(state.screensaverInfoBarNoBlur) : Boolean(state.compactBarNoBlur);
  if (compactBar) {
    compactBar.hidden = state.showCompactBar === false;
    compactBar.classList.toggle('is-no-blur', barNoBlur);
    compactBar.classList.toggle('is-glass', Boolean(state.compactBarGlass));
    const dividersOn = inSs ? state.screensaverInfoBarDividers !== false : state.compactBarDividers !== false;
    compactBar.classList.toggle('no-dividers', !dividersOn);
    compactBar.classList.toggle('is-alpha-zero', barNoBlur || !(barAlphaClamped > 0.004));
  }
  document.documentElement.style.setProperty(
    '--compact-bar-bg-alpha',
    barNoBlur || barAlphaClamped <= 0.004 ? '0' : String(barAlphaClamped)
  );
  applyCompactBarGlassVar(lastExtractedColors.accentRgb);
  const rawTickerAlpha = inSs ? Number(state.screensaverTickerAlpha ?? 0.80) : Number(state.tickerAlpha ?? 0.76);
  const tickerAlphaClamped = Math.max(0, Math.min(1, Number.isFinite(rawTickerAlpha) ? rawTickerAlpha : 0.76));
  const tickerNoBlur = inSs ? Boolean(state.screensaverTickerNoBlur) : Boolean(state.tickerNoBlur);
  document.documentElement.style.setProperty(
    '--ticker-bg-alpha',
    tickerNoBlur || tickerAlphaClamped <= 0.004 ? '0' : String(tickerAlphaClamped)
  );
  if (tickerBar) {
    tickerBar.hidden = state.showTickerBar === false;
    tickerBar.classList.toggle('is-no-blur', tickerNoBlur);
    tickerBar.classList.toggle('is-alpha-zero', tickerNoBlur || !(tickerAlphaClamped > 0.004));
  }

  // Sub-menus (settings, hadith, mushaf…) need an isolated dark backdrop so wallpaper
  // colours and brightness never bleed through their text.
  const veilMap = /** @type {Record<string, string>} */ ({
    light: '0.94',
    balanced: '0.97',
    deep: '0.99',
  });
  document.documentElement.style.setProperty(
    '--modal-veil-alpha',
    veilMap[state.modalVeilMode] || '0.68'
  );
  document.documentElement.style.setProperty('--screen-dim', String(state.screenDim || 0));
  document.documentElement.style.setProperty('--card-scale', String(state.cardScale ?? 1));
  document.documentElement.style.setProperty(
    '--card-bg-alpha',
    state.cardNoBlur ? '0' : String(state.cardAlpha ?? 0.78)
  );
  const rawAdhkarAlpha = inSs
    ? Number(state.screensaverAdhkarAlpha ?? state.adhkarAlpha ?? 0.78)
    : Number(state.adhkarAlpha ?? 0.78);
  const adhkarOp = Number.isFinite(rawAdhkarAlpha) ? Math.max(0, Math.min(1, rawAdhkarAlpha)) : 0.78;
  document.documentElement.style.setProperty('--adhkar-alpha', adhkarOp.toFixed(3));
  const adhkarPillEl = document.getElementById('btn-adhkar');
  if (adhkarPillEl) {
    adhkarPillEl.classList.toggle('is-adhkar-transparent', adhkarOp <= 0.01);
  }

  // Card frame, rim glow and glass brightness. The frame is always visible and
  // both the rim and the inner surface scale with the user's glow/brightness choice.
  const cardGlow = Math.min(CARD_MAX_GLOW, Math.max(CARD_MIN_GLOW, Number(state.cardGlow ?? 0.6)));
  const cardLight = Math.min(CARD_MAX_LIGHT, Math.max(CARD_MIN_LIGHT, Number(state.cardLight ?? 1)));
  const cardFrame = Math.min(CARD_MAX_FRAME, Math.max(CARD_MIN_FRAME, Number(state.cardFrame ?? 1.3)));
  const cardBorderAlpha = Math.min(0.9, 0.18 + cardGlow * 0.32);
  const cardBorderStrongAlpha = Math.min(0.95, 0.36 + cardGlow * 0.32);
  const cardBorderPx = Math.max(1, Math.round(cardFrame));
  const cardGlowSpread = Math.round(cardGlow * 20);
  const cardGlowAlpha = Math.min(0.55, cardGlow * 0.26);
  const cardInsetAlpha = Math.min(0.2, cardGlow * 0.08);
  const cardLightShift = cardLight - 1;
  document.documentElement.style.setProperty('--card-border-px', `${cardBorderPx}px`);
  document.documentElement.style.setProperty('--card-border-alpha', cardBorderAlpha.toFixed(2));
  document.documentElement.style.setProperty('--card-border-strong-alpha', cardBorderStrongAlpha.toFixed(2));
  document.documentElement.style.setProperty('--card-glow-spread', `${cardGlowSpread}px`);
  document.documentElement.style.setProperty('--card-glow-alpha', cardGlowAlpha.toFixed(2));
  document.documentElement.style.setProperty('--card-inset-alpha', cardInsetAlpha.toFixed(2));
  document.documentElement.style.setProperty(
    '--card-light-rgb',
    cardLightShift >= 0 ? '255, 255, 255' : '0, 0, 0'
  );
  document.documentElement.style.setProperty(
    '--card-light-alpha',
    Math.min(0.4, Math.abs(cardLightShift) * (cardLightShift >= 0 ? 0.18 : 0.34)).toFixed(3)
  );
  document.documentElement.style.setProperty('--ticker-scale', String(state.tickerScale ?? 1));
  document.documentElement.style.setProperty(
    '--ticker-bg-alpha',
    state.tickerNoBlur ? '0' : String(state.tickerAlpha ?? 0.76)
  );

  // Favorite Apps Dock Scale, Focus Scale, Adaptive Glow & Geometric / Gradual Shape
  const dockScale = Math.min(DOCK_MAX_SCALE, Math.max(DOCK_MIN_SCALE, Number(state.dockScale ?? 1)));
  const dockFocusScale = Math.min(
    DOCK_MAX_FOCUS,
    Math.max(DOCK_MIN_FOCUS, Number(state.dockFocusScale ?? 1.08))
  );
  const dockGlow = Math.min(DOCK_MAX_GLOW, Math.max(DOCK_MIN_GLOW, Number(state.dockGlow ?? 0.45)));
  const dockShape = state.dockShape || 'rounded';
  const dockRoundness = Math.min(100, Math.max(0, Number(state.dockRoundness ?? 25)));

  // Keep the adaptive glow as a thin rim: wide halos blur into the wallpaper and
  // make the focus ring look heavy (and costly to repaint) on TV panels.
  const borderAlpha = dockGlow === 0 ? 0.12 : Math.min(0.7, 0.1 + dockGlow * 0.3);
  const glowPx = Math.round(dockGlow * 8);
  const glowAlpha = Math.min(0.5, dockGlow * 0.26);
  const insetPx = Number((dockGlow * 5).toFixed(1));
  const insetAlpha = Math.min(0.24, dockGlow * 0.08);
  const focusBorderAlpha = Math.min(0.8, 0.35 + dockGlow * 0.45);
  const focusRingAlpha = Math.min(0.8, 0.2 + dockGlow * 0.35);
  const focusGlowPx = Math.round(6 + dockGlow * 12);
  const focusGlowAlpha = Math.min(0.6, 0.12 + dockGlow * 0.28);
  const dropPx = Number((dockGlow * 8).toFixed(1));

  let dockRadius = `calc(12px * ${dockScale})`;
  let dockCircleMix = 0;
  if (dockShape === 'sharp') {
    dockRadius = '2px';
  } else if (dockShape === 'rounded') {
    dockRadius = `calc(12px * ${dockScale})`;
  } else if (dockShape === 'pill') {
    dockRadius = '999px';
  } else if (dockShape === 'circle') {
    dockRadius = '50%';
    dockCircleMix = 1;
  } else if (dockShape === 'custom') {
    if (dockRoundness <= 60) {
      dockRadius = `${(2 + (dockRoundness / 60) * 40).toFixed(1)}px`;
      dockCircleMix = 0;
    } else {
      dockRadius = dockRoundness >= 98 ? '50%' : '999px';
      dockCircleMix = Number(((dockRoundness - 60) / 40).toFixed(3));
    }
  }

  const dockGlowColorMode = ['app', 'custom'].includes(state.dockGlowColorMode)
    ? state.dockGlowColorMode
    : 'adaptive';
  const dockBgAlpha = Math.min(1, Math.max(0, Number(state.dockBgAlpha ?? 0)));

  const rootStyle = document.documentElement.style;
  rootStyle.setProperty('--dock-scale', String(dockScale));
  rootStyle.setProperty('--dock-focus-scale', String(dockFocusScale));
  rootStyle.setProperty('--dock-glow', String(dockGlow));
  rootStyle.setProperty('--dock-border-alpha', borderAlpha.toFixed(2));
  rootStyle.setProperty('--dock-glow-px', `${glowPx}px`);
  rootStyle.setProperty('--dock-glow-alpha', glowAlpha.toFixed(2));
  rootStyle.setProperty('--dock-inset-px', `${insetPx}px`);
  rootStyle.setProperty('--dock-inset-alpha', insetAlpha.toFixed(2));
  rootStyle.setProperty('--dock-focus-border-alpha', focusBorderAlpha.toFixed(2));
  rootStyle.setProperty('--dock-focus-ring-alpha', focusRingAlpha.toFixed(2));
  rootStyle.setProperty('--dock-focus-glow-px', `${focusGlowPx}px`);
  rootStyle.setProperty('--dock-focus-glow-alpha', focusGlowAlpha.toFixed(2));
  rootStyle.setProperty('--dock-drop-px', `${dropPx}px`);
  rootStyle.setProperty('--dock-radius', dockRadius);
  rootStyle.setProperty('--dock-circle-mix', String(dockCircleMix));
  rootStyle.setProperty('--dock-bg-alpha', dockBgAlpha.toFixed(2));
  rootStyle.setProperty('--dock-bg-blur', dockBgAlpha > 0.01 ? '16px' : '0px');
  rootStyle.setProperty(
    '--dock-bg-border-alpha',
    dockBgAlpha > 0.01 ? Math.min(0.24, dockBgAlpha * 0.28).toFixed(2) : '0'
  );
  if (dockGlowColorMode === 'custom') {
    const [gr, gg, gb] = hexToRgb(state.dockGlowColorHex || '#38bdf8');
    rootStyle.setProperty('--dock-glow-rgb', `${gr}, ${gg}, ${gb}`);
  } else {
    rootStyle.removeProperty('--dock-glow-rgb');
  }

  const dockEl = document.getElementById('app-dock');
  if (dockEl) {
    dockEl.classList.toggle('is-dynamic-app-glow', dockGlowColorMode === 'app');
    dockEl.classList.toggle('is-bg-transparent', dockBgAlpha <= 0.01);
  }

  const modalOverlay = document.getElementById('modal-overlay');
  if (modalOverlay) {
    modalOverlay.classList.toggle('hide-modal-hints', state.showNavHints === false);
  }

  // Apply customized Fonts (UI, Sacred Texts, Clock), Scale & Weight
  const uiFontObj = FONT_FAMILIES_UI.find((f) => f.id === (state.fontUi || 'tajawal')) || FONT_FAMILIES_UI[0];
  const sacredFontObj =
    FONT_FAMILIES_SACRED.find((f) => f.id === (state.fontSacred || 'amiri')) || FONT_FAMILIES_SACRED[0];
  const clockFontObj =
    FONT_FAMILIES_CLOCK.find((f) => f.id === (state.fontClock || 'tajawal')) || FONT_FAMILIES_CLOCK[0];
  const fontScaleVal = Math.min(FONT_MAX_SCALE, Math.max(FONT_MIN_SCALE, Number(state.fontScale ?? 1)));
  const fontWeightVal = [400, 500, 700].includes(Number(state.fontWeightMode))
    ? Number(state.fontWeightMode)
    : 400;

  rootStyle.setProperty('--font-ui', uiFontObj.css);
  rootStyle.setProperty('--font-sacred', sacredFontObj.css);
  rootStyle.setProperty('--font-clock', clockFontObj.css);
  rootStyle.setProperty('--font-scale', fontScaleVal.toFixed(2));
  rootStyle.setProperty('--font-weight-base', String(fontWeightVal));
  // Top bar / dock focusables may have been reordered or hidden above; drop stale cache.
  invalidateFocusZoneCache();
}

/** @param {string} elementId */
function highlightMainSection(elementId) {
  const el = document.getElementById(elementId);
  if (!el) return;
  el.classList.add('is-section-highlighted');
  window.setTimeout(() => {
    el.classList.remove('is-section-highlighted');
  }, 2000);
}

/** Live data store initialized with realistic sample defaults, updated asynchronously by live APIs */
const liveStore = {
  /** @type {Record<string, any>} */
  cities: structuredClone(CITIES),
  /** @type {Record<string, any>} */
  locationCache: {},
  /** @type {string} */
  hijriDate: '',
  /** @type {any[]} */
  markets: [...TICKER_MARKETS],
  /** @type {string[]} */
  headlines: [...TICKER_HEADLINES],
  /** @type {any[]} */
  newsCategories: structuredClone(NEWS_CATEGORIES),
  /** @type {Record<'worldNews' | 'localNews' | 'techNews', any[]>} */
  sourceNews: {
    worldNews: [],
    localNews: [],
    techNews: [],
  },
  /** @type {Record<string, any>} */
  leagues: structuredClone(LEAGUES),
  /** @type {any[]} */
  matches: [...MATCHES],
  /** @type {any[]} */
  sacredItems: structuredClone(VERSES_AND_HADITHS),
  /** @type {any[]} */
  sessionWallpapers: [],
  wallpaperLoading: false,
  /** @type {Record<string, any[]>} */
  liveLocalRadiosByCountry: {},
  /** @type {any[]} */
  liveReciters: [],
  /** @type {any[]} */
  deviceApps: [],
  adhanPlaying: false,
  adhanStatus: 'جاهز',
  adhanBannerVisible: false,
  lastTriggeredAdhanKey: '',
  lastTriggeredReminderKey: '',
  /** @type {number | null} */
  activeAdhanTimerId: null,
  /** @type {number | null} */
  activeAdhanBannerTimerId: null,
  /** @type {Record<string, { count: number, lastAt: number }>} */
  notifRuns: {},
  notifLastDailyKey: '',
};

function getActiveLocation() {
  if (state.location && typeof state.location.lat === 'number') {
    return state.location;
  }
  return buildDefaultLocation(state.cityId || 'jericho');
}

function getAdhanVoiceForPrayer(prayerId) {
  if (prayerId === 'fajr') {
    const v = FAJR_ADHANS.find((f) => f.id === state.selectedFajrAdhanId);
    if (v && v.audioUrl) return v;
  }
  return FAMOUS_ADHANS.find((a) => a.id === state.selectedAdhanId) || FAMOUS_ADHANS[0];
}

function scheduleNativeAdhanAlarms(prayers) {
  const bridge = /** @type {any} */ (window).AdhanTV;
  if (!bridge || typeof bridge.scheduleAdhan !== 'function') return;
  if (state.adhanEnabled === false) return;
  const allowedIds = ['fajr', 'dhuhr', 'asr', 'maghrib', 'isha'];
  const prayerModes =
    state.adhanPrayerModes && typeof state.adhanPrayerModes === 'object'
      ? state.adhanPrayerModes
      : {};
  const prayerConf =
    state.adhanPrayers && typeof state.adhanPrayers === 'object' ? state.adhanPrayers : {};
  const tz =
    state.location?.timeZone && state.location.timeZone !== 'auto'
      ? state.location.timeZone
      : 'Asia/Hebron';
  const { nowMinutes } = getNowPartsInTimeZone(tz);
  const list = Array.isArray(prayers) ? prayers : [];
  for (const p of list) {
    if (!p || !allowedIds.includes(p.id)) continue;
    const pMode = prayerModes[p.id] || (prayerConf[p.id] === false ? 'off' : 'full');
    if (pMode === 'off') continue;
    const voice = getAdhanVoiceForPrayer(p.id);
    const url = String(voice?.audioUrl || '').trim();
    const minutes = Number(p.minutes);
    if (!Number.isFinite(minutes)) continue;
    let delta = minutes - nowMinutes;
    if (delta < 0) delta += 1440;
    const triggerAt = Date.now() + delta * 60000;
    try {
      bridge.scheduleAdhan(triggerAt, p.id, url);
    } catch {
      // ignore
    }
  }
}

/** @param {any} loc */
function getLocationCacheKey(loc) {
  return `${loc.cityId || 'custom'}:${Number(loc.lat).toFixed(2)},${Number(loc.lon).toFixed(2)}`;
}

/**
 * Resolve clock hour (0-23), minute (0-59), and YYYY-MM-DD local date in the selected location's IANA timeZone.
 * @param {string} [timeZone]
 */
function getNowPartsInTimeZone(timeZone) {
  const now = new Date();
  const deviceZone = (typeof Intl !== 'undefined' && Intl.DateTimeFormat)
    ? (Intl.DateTimeFormat().resolvedOptions().timeZone || '')
    : '';
  const fallbackYmd = `${now.getFullYear()}-${String(now.getMonth() + 1).padStart(2, '0')}-${String(
    now.getDate()
  ).padStart(2, '0')}`;
  // Prefer the device's own clock when the saved zone matches the device zone (or is auto),
  // so the launcher never drifts from the TV's real local time (DST-safe).
  const palestinianZones = ['Asia/Hebron', 'Asia/Jerusalem', 'Asia/Gaza', 'Asia/Tel_Aviv'];
  if (!timeZone || timeZone === 'auto' || (deviceZone && timeZone === deviceZone) || palestinianZones.includes(timeZone)) {
    return { hour24: now.getHours(), minute: now.getMinutes(), ymd: fallbackYmd, now };
  }
  try {
    const parts = new Intl.DateTimeFormat('en-GB', {
      timeZone,
      hour: '2-digit',
      minute: '2-digit',
      hour12: false,
    }).formatToParts(now);
    const rawH = Number(parts.find((p) => p.type === 'hour')?.value ?? now.getHours());
    const rawM = Number(parts.find((p) => p.type === 'minute')?.value ?? now.getMinutes());
    const ymd = new Intl.DateTimeFormat('en-CA', {
      timeZone,
      year: 'numeric',
      month: '2-digit',
      day: '2-digit',
    }).format(now);
    return { hour24: rawH === 24 ? 0 : rawH, minute: rawM, ymd, now };
  } catch {
    return { hour24: now.getHours(), minute: now.getMinutes(), ymd: fallbackYmd, now };
  }
}

/**
 * Format short local time string (e.g. "12:45 م" or "14:20") for modal summaries.
 * @param {string} [timeZone]
 */
function getFormattedLocalTimeLabel(timeZone) {
  const { hour24, minute } = getNowPartsInTimeZone(timeZone);
  const mm = String(minute).padStart(2, '0');
  if (state.use24HourClock) {
    return formatClockDigits(`${String(hour24).padStart(2, '0')}:${mm}`);
  }
  const period = hour24 >= 12 ? 'م' : 'ص';
  const h12 = hour24 % 12 || 12;
  return `${formatClockDigits(`${h12}:${mm}`)} ${period}`;
}

/**
 * Apply a newly chosen location (country/city dropdown, GPS auto-detection, or manual search)
 * and synchronize Clock, Dates, Prayer Times, Weather, Local News, and National Occasions.
 * @param {any} nextLoc
 * @param {boolean} [showNotice]
 */
function applySelectedLocation(nextLoc, showNotice = true) {
  const prevCountryCode = state.location?.countryCode || 'PS';
  const cMeta = getCountryByCode(nextLoc.countryCode || 'PS');
  const resolved = {
    countryCode: String(nextLoc.countryCode || cMeta.code).toUpperCase(),
    countryName: String(nextLoc.countryName || cMeta.name),
    cityId: String(nextLoc.cityId || nextLoc.id || 'custom'),
    cityName: String(nextLoc.cityName || nextLoc.name || cMeta.cities[0]?.name || 'أريحا'),
    lat: Number(nextLoc.lat ?? 31.8611),
    lon: Number(nextLoc.lon ?? 35.4618),
    timeZone:
      nextLoc.timeZone && String(nextLoc.timeZone) !== 'auto'
        ? String(nextLoc.timeZone)
        : String(cMeta.timeZone || 'auto'),
    method: Number(nextLoc.method ?? cMeta.method ?? 3),
    gl: String(nextLoc.gl || cMeta.gl || 'PS'),
    ceid: String(nextLoc.ceid || cMeta.ceid || 'PS:ar'),
    source: nextLoc.source || 'catalog',
    accuracyMeters:
      typeof nextLoc.accuracyMeters === 'number' ? nextLoc.accuracyMeters : null,
  };

  state.location = resolved;
  state.cityId = resolved.cityId;
  state.draftCountryCode = resolved.countryCode;
  liveStore.sourceNews.localNews = [];
  liveStore.hijriDate = '';

  if (prevCountryCode !== resolved.countryCode) {
    state.draftForexQuote = cMeta.currencyCode || 'USD';
    const currentForex = Array.isArray(state.forexItems) ? state.forexItems : [];
    const customOnly = currentForex.filter((/** @type {any} */ x) => !x.isAutoLocal);
    if (currentForex.some((/** @type {any} */ x) => x.isAutoLocal)) {
      const nextShort =
        FOREX_CURRENCIES_AR.find((c) => c.code === cMeta.currencyCode)?.shortName ||
        cMeta.currencyName;
      const nextAutoPairs = buildLocalCurrencyForexPairs(
        cMeta.currencyCode || 'USD',
        nextShort,
        cMeta.currencySymbol,
        ['USD', 'JOD', 'EUR', 'SAR', 'EGP', 'AED', 'KWD', 'QAR', 'TRY']
      );
      state.forexItems = [...nextAutoPairs, ...customOnly];
      liveStore.markets = structuredClone(state.forexItems);
      refreshMarketsLive();
    }
  }

  savePreferences();
  updateTopWeatherBadge();
  updateClockAndDates();
  renderMarqueeTicker();
  switchCardTab(state.activeTabIdx, false);
  if (state.modalType) {
    openModal(state.modalType);
  }
  refreshCityLiveFeeds(resolved);
  refreshLocalCountryRadios(resolved.countryCode, false);
  if (showNotice) {
    showToast(`تم اعتماد الموقع: ${resolved.cityName} · ${resolved.countryName}`);
  }
}

/**
 * Resolve displayed headlines for worldNews / localNews / techNews strictly from selected sources.
 * @param {'worldNews' | 'localNews' | 'techNews'} group
 */
function getActiveNewsByGroup(group) {
  const loc = getActiveLocation();
  const selectedIds = Array.isArray(state.selectedNewsSources?.[group])
    ? state.selectedNewsSources[group]
    : DEFAULT_SELECTED_NEWS_SOURCES[group];
  const liveItems = (liveStore.sourceNews[group] || []).filter((item) =>
    selectedIds.includes(item.sourceId)
  );
  if (liveItems.length > 0) return liveItems;

  const isPalestine = loc.countryCode === 'PS';
  const fallback = (NEWS_SOURCE_FALLBACK_ITEMS[group] || [])
    .filter((item) => selectedIds.includes(item.sourceId))
    .map((item) => {
      if (group !== 'localNews') return item;
      if (item.sourceId === 'city_local') {
        return {
          ...item,
          source: `أخبار ${loc.cityName}`,
          headline: isPalestine
            ? item.headline
            : `متابعة المستجدات الخدمية والبلدية اليوم في ${loc.cityName} (${loc.countryName})`,
          summary: isPalestine
            ? item.summary
            : `ملخص الأخبار المحلية والفعاليات اليومية في ${loc.cityName} — اضغط تحديث البيانات الآن لجلب أحدث العناوين المباشرة.`,
        };
      }
      if (!isPalestine) {
        return {
          ...item,
          source: `أخبار ${loc.countryName}`,
          headline: `أبرز العناوين والأخبار المحلية في ${loc.countryName} ومدينة ${loc.cityName}`,
          summary: `تغطية إخبارية مخصصة لـ ${loc.countryName} تُحدّث مباشرة عبر خلاصات الأخبار المحلية.`,
        };
      }
      return item;
    });
  return fallback;
}

/**
 * Format 24-hour total minutes into Arabic 12h display string (e.g. "11:36 ص").
 * @param {number} totalMins
 */
function formatMinutesToArabic12h(totalMins) {
  const norm = ((Math.round(totalMins) % 1440) + 1440) % 1440;
  const hh = Math.floor(norm / 60);
  const mm = norm % 60;
  const period = hh >= 12 ? 'م' : 'ص';
  const h12 = hh % 12 || 12;
  return `${h12}:${String(mm).padStart(2, '0')} ${period}`;
}

/**
 * Recompute each prayer's active `minutes`, `adhan`, and `iqama` using stored `baseMinutes` + user `prayerOffsets`.
 * @param {any} entry
 */
function applyPrayerOffsetsToEntry(entry) {
  if (!entry || !Array.isArray(entry.prayers)) return entry;
  const offsets =
    state.prayerOffsets && typeof state.prayerOffsets === 'object' ? state.prayerOffsets : {};
  entry.prayers = entry.prayers.map((/** @type {any} */ p) => {
    const base = typeof p.baseMinutes === 'number' ? p.baseMinutes : Number(p.minutes || 0);
    const delta = Number(offsets[p.id] || 0);
    const adjusted = ((base + delta) % 1440 + 1440) % 1440;
    const adhan = formatMinutesToArabic12h(adjusted);
    const iqama = p.iqamaDelay > 0 ? formatMinutesToArabic12h(adjusted + Number(p.iqamaDelay)) : '—';
    return {
      ...p,
      baseMinutes: base,
      minutes: adjusted,
      adhan,
      iqama,
    };
  });
  return entry;
}

function getCityData() {
  const loc = getActiveLocation();
  const key = getLocationCacheKey(loc);
  if (!liveStore.locationCache[key]) {
    const base =
      /** @type {Record<string, any>} */ (liveStore.cities)[loc.cityId] ||
      liveStore.cities.jericho;
    liveStore.locationCache[key] = structuredClone(base);
  }
  const entry = liveStore.locationCache[key];
  entry.id = loc.cityId;
  entry.name = loc.cityName;
  applyPrayerOffsetsToEntry(entry);
  return entry;
}

/**
 * Compute upcoming prayer & remaining time relative to the active location's local wall-clock time.
 */
function getNextPrayerInfo() {
  const loc = getActiveLocation();
  const city = getCityData();
  const { hour24, minute } = getNowPartsInTimeZone(loc.timeZone);
  const nowMinutes = hour24 * 60 + minute;

  for (const p of city.prayers) {
    if (p.minutes >= nowMinutes) {
      const diffMin = p.minutes - nowMinutes;
      const isIqamaPhase = diffMin === 0 && p.iqamaDelay > 0;
      const remainingLabel =
        diffMin >= 60
          ? `${Math.floor(diffMin / 60)} س ${diffMin % 60} د`
          : `${diffMin} د`;
      return {
        prayer: p,
        nowMinutes,
        isIqamaPhase,
        remainingLabel,
        countdownSummary: isIqamaPhase
          ? `${p.name} ${p.adhan} · الإقامة بعد ${p.iqamaDelay} د`
          : `${p.name} ${p.adhan} · بعد ${remainingLabel}`,
      };
    }
  }

  const fajr = city.prayers[0];
  const minsUntilMidnight = 24 * 60 - nowMinutes;
  const diffMin = minsUntilMidnight + fajr.minutes;
  const hrs = Math.floor(diffMin / 60);
  const mins = diffMin % 60;
  return {
    prayer: fajr,
    nowMinutes,
    isIqamaPhase: false,
    remainingLabel: `${hrs} س ${mins} د`,
    countdownSummary: `${fajr.name} ${fajr.adhan} · بعد ${hrs} س ${mins} د`,
  };
}

/* ==========================================================================
   Wallpaper Crossfade, Canvas Color Extraction & Adaptive/Custom Theme
   ========================================================================== */

function getWallpaperList() {
  const custom = Array.isArray(state.customWallpapers) ? state.customWallpapers : [];
  const session = Array.isArray(liveStore.sessionWallpapers) ? liveStore.sessionWallpapers : [];
  return [...WALLPAPERS, ...custom, ...session];
}

function setClockGradientVars(accentRgb) {
  const r = accentRgb[0] ?? 56, g = accentRgb[1] ?? 189, b = accentRgb[2] ?? 248;
  const lr = Math.min(255, Math.round(r + (255 - r) * 0.48));
  const lg = Math.min(255, Math.round(g + (255 - g) * 0.48));
  const lb = Math.min(255, Math.round(b + (255 - b) * 0.48));
  const dr = Math.max(8, Math.round(r * 0.56));
  const dg = Math.max(12, Math.round(g * 0.56));
  const db = Math.max(24, Math.round(b * 0.56));
  const ds = document.documentElement.style;
  ds.setProperty('--accent-light', `rgb(${lr}, ${lg}, ${lb})`);
  ds.setProperty('--accent-deep', `rgb(${dr}, ${dg}, ${db})`);
}

function applyActiveThemeColors() {
  if (state.themeColorMode === 'custom') {
    const rgb = hexToRgb(state.customColorHex || '#38bdf8');
    const accent = normalizeAccentForDarkGlass(rgb);
    applyAdaptiveTheme(rgb, accent, state.colorPullDegree);
    setClockGradientVars(accent);
    try { window.AndroidHome && window.AndroidHome.onAccentColor && window.AndroidHome.onAccentColor(accent.join(',')); } catch (e) {}
    try { window.AndroidNativeHome && window.AndroidNativeHome.updateAccent && window.AndroidNativeHome.updateAccent(accent[0], accent[1], accent[2]); } catch (e) {}
    try { window.AndroidNativeSS && window.AndroidNativeSS.updateAccent && window.AndroidNativeSS.updateAccent(accent[0], accent[1], accent[2]); } catch (e) {}
    applyTickerGlassVar(accent);
    applyCompactBarGlassVar(accent);
    return;
  }
  applyAdaptiveTheme(lastExtractedColors.dominantRgb, lastExtractedColors.accentRgb, state.colorPullDegree);
  setClockGradientVars(lastExtractedColors.accentRgb);
  try { window.AndroidHome && window.AndroidHome.onAccentColor && window.AndroidHome.onAccentColor(lastExtractedColors.accentRgb.join(',')); } catch (e) {}
  try { window.AndroidNativeHome && window.AndroidNativeHome.updateAccent && window.AndroidNativeHome.updateAccent(lastExtractedColors.accentRgb[0], lastExtractedColors.accentRgb[1], lastExtractedColors.accentRgb[2]); } catch (e) {}
  try { window.AndroidNativeSS && window.AndroidNativeSS.updateAccent && window.AndroidNativeSS.updateAccent(lastExtractedColors.accentRgb[0], lastExtractedColors.accentRgb[1], lastExtractedColors.accentRgb[2]); } catch (e) {}
  applyTickerGlassVar(lastExtractedColors.accentRgb);
  applyCompactBarGlassVar(lastExtractedColors.accentRgb);
}

/** Ticker adaptive glass RGB driven by its own color-pull percentage (0-100%). Pure black base. */
function applyTickerGlassVar(accentRgb) {
  try {
    const raw = Number(state.tickerColorPull);
    const pull = Number.isFinite(raw) ? Math.max(0, Math.min(1, raw)) : 1;
    const ratio = 0.24 * pull;
    const base = [0, 0, 0];
    const ar = accentRgb && accentRgb[0] != null ? accentRgb[0] : 56;
    const ag = accentRgb && accentRgb[1] != null ? accentRgb[1] : 189;
    const ab = accentRgb && accentRgb[2] != null ? accentRgb[2] : 248;
    const r = state.tickerAdaptiveColor === false ? 0 : Math.round(base[0] * (1 - ratio) + ar * ratio);
    const g = state.tickerAdaptiveColor === false ? 0 : Math.round(base[1] * (1 - ratio) + ag * ratio);
    const b = state.tickerAdaptiveColor === false ? 0 : Math.round(base[2] * (1 - ratio) + ab * ratio);
    document.documentElement.style.setProperty('--ticker-glass-rgb', `${r}, ${g}, ${b}`);
  } catch (e) {}
}

/** Info bar adaptive glass RGB driven by its own color-pull percentage (0-100%). Pure black base. */
function applyCompactBarGlassVar(accentRgb) {
  try {
    const inSs = Boolean(state.screensaver);
    const raw = Number(inSs ? state.screensaverInfoBarColorPull : state.compactBarColorPull);
    const pull = Number.isFinite(raw) ? Math.max(0, Math.min(1, raw)) : 1;
    const ratio = (state.compactBarGlass ? 0.24 : 0.16) * pull;
    const ar = accentRgb && accentRgb[0] != null ? accentRgb[0] : 56;
    const ag = accentRgb && accentRgb[1] != null ? accentRgb[1] : 189;
    const ab = accentRgb && accentRgb[2] != null ? accentRgb[2] : 248;
    const r = Math.round(ar * ratio);
    const g = Math.round(ag * ratio);
    const b = Math.round(ab * ratio);
    document.documentElement.style.setProperty('--compact-bar-tint-rgb', `${r}, ${g}, ${b}`);
  } catch (e) {}
}

function resetWallpaperTimer() {
  if (wallpaperRotateTimerId !== null) {
    window.clearInterval(wallpaperRotateTimerId);
    wallpaperRotateTimerId = null;
  }
  const mins = Number(state.wallpaperRotateMinutes ?? 5);
  if (mins <= 0) return;
  wallpaperRotateTimerId = window.setInterval(() => {
    if (!homePaused && !state.modalType && !state.screensaver) {
      loadWallpaper(state.wallpaperIdx + 1);
    }
  }, mins * 60 * 1000);
}

/**
 * @param {number} index
 * @param {boolean} [instant]
 */
let wallpaperLoadToken = 0;

function loadWallpaper(index, instant = false) {
  const wpList = getWallpaperList();
  if (wpList.length === 0) return;
  state.wallpaperIdx = ((index % wpList.length) + wpList.length) % wpList.length;
  const wp = wpList[state.wallpaperIdx];
  const fallbackRgb = /** @type {[number, number, number]} */ (wp.fallbackAccent || [68, 152, 210]);
  const imgA = /** @type {HTMLImageElement} */ (document.getElementById('wallpaper-a'));
  const imgB = /** @type {HTMLImageElement} */ (document.getElementById('wallpaper-b'));
  const incoming = activeWallpaperLayer === 'a' ? imgB : imgA;
  const outgoing = activeWallpaperLayer === 'a' ? imgA : imgB;
  const token = ++wallpaperLoadToken;

  /** @param {HTMLImageElement} imgEl */
  const applyFromImage = (imgEl) => {
    lastExtractedColors = extractDominantColors(imgEl, fallbackRgb);
    applyActiveThemeColors();
  };

  // Always load into the hidden incoming buffer so the visible active wallpaper never clears/flashes black.
  let retriedNoCors = false;
  incoming.referrerPolicy = 'no-referrer';
  const isLocalHostedWp = /\/local-wp\//i.test(wp.url);
  if (/^https?:/i.test(wp.url) && !isLocalHostedWp) {
    incoming.crossOrigin = 'anonymous';
  } else {
    incoming.removeAttribute('crossorigin');
  }

  // Hide any stale third layer left over from an interrupted fade.
  for (const el of [imgA, imgB]) {
    if (el !== incoming && el !== outgoing && (el.classList.contains('is-active') || el.classList.contains('is-fading-in'))) {
      el.classList.add('is-loading');
      el.classList.remove('is-active', 'is-fading-in');
      void el.offsetWidth;
      el.classList.remove('is-loading');
    }
  }

  const commitSwap = () => {
    if (token !== wallpaperLoadToken) return;
    // Defer heavy color extraction so the crossfade starts without jank.
    requestAnimationFrame(() => {
      if (token !== wallpaperLoadToken) return;
      applyFromImage(incoming);
    });
    const nextLayer = activeWallpaperLayer === 'a' ? 'b' : 'a';
    activeWallpaperLayer = nextLayer;
    if (instant) {
      incoming.classList.add('is-loading');
      outgoing.classList.add('is-loading');
      incoming.classList.remove('is-fading-in');
      incoming.classList.add('is-active');
      outgoing.classList.remove('is-active', 'is-fading-in');
      void incoming.offsetWidth;
      incoming.classList.remove('is-loading');
      outgoing.classList.remove('is-loading');
      return;
    }
    // Crossfade without a black frame: the old wallpaper stays fully opaque
    // underneath (z-index 2) while the new one fades in above it (z-index 3).
    // The old layer is hidden only after the fade completes.
    incoming.classList.add('is-loading');
    incoming.classList.remove('is-active');
    incoming.classList.add('is-fading-in');
    void incoming.offsetWidth;
    incoming.classList.remove('is-loading');
    incoming.classList.add('is-active');
    let finished = false;
    const onEnd = (e) => {
      if (e.target === incoming && e.propertyName === 'opacity') finishSwap();
    };
    const finishSwap = () => {
      if (finished) return;
      finished = true;
      incoming.removeEventListener('transitionend', onEnd);
      if (token !== wallpaperLoadToken) return;
      outgoing.classList.add('is-loading');
      outgoing.classList.remove('is-active', 'is-fading-in');
      void outgoing.offsetWidth;
      outgoing.classList.remove('is-loading');
      incoming.classList.remove('is-fading-in');
    };
    incoming.addEventListener('transitionend', onEnd);
    window.setTimeout(finishSwap, 780);
  };

  incoming.onload = () => {
    if (token !== wallpaperLoadToken) return;
    if (
      /^https?:/i.test(wp.url) &&
      !isLocalHostedWp &&
      incoming.naturalWidth > 0 &&
      (incoming.naturalWidth < 1000 || incoming.naturalHeight < 560)
    ) {
      if (Array.isArray(state.customWallpapers)) {
        state.customWallpapers = state.customWallpapers.filter((/** @type {any} */ c) => c.url !== wp.url);
        savePreferences();
      }
      window.setTimeout(() => loadWallpaper(index + 1, instant), 0);
      return;
    }
    if (typeof incoming.decode === 'function') {
      incoming.decode().then(commitSwap).catch(commitSwap);
    } else {
      commitSwap();
    }
  };
  incoming.onerror = () => {
    if (token !== wallpaperLoadToken) return;
    if (!retriedNoCors && /^https?:/i.test(wp.url) && !isLocalHostedWp) {
      retriedNoCors = true;
      incoming.removeAttribute('crossorigin');
      incoming.referrerPolicy = 'no-referrer';
      incoming.src = wp.url;
      return;
    }
    if (/^https?:/i.test(wp.url) && !isLocalHostedWp && Array.isArray(state.customWallpapers)) {
      const beforeLen = state.customWallpapers.length;
      state.customWallpapers = state.customWallpapers.filter((/** @type {any} */ c) => c.url !== wp.url);
      if (state.customWallpapers.length !== beforeLen) {
        savePreferences();
        window.setTimeout(() => loadWallpaper(index, instant), 0);
        return;
      }
    }
    lastExtractedColors = {
      dominantRgb: fallbackRgb,
      accentRgb: normalizeAccentForDarkGlass(fallbackRgb),
    };
    applyActiveThemeColors();
  };
  incoming.src = wp.url;
  savePreferences();
}

/** @param {string} val */
function toArabicDigits(val) {
  const arNums = ['٠', '١', '٢', '٣', '٤', '٥', '٦', '٧', '٨', '٩'];
  return String(val).replace(/[0-9]/g, (d) => arNums[Number(d)] || d);
}

/** @param {string} val */
function formatClockDigits(val) {
  if (state.clockNumerals !== 'ar') return val;
  return toArabicDigits(val);
}

/**
 * Render SVG Analog Clock Dial matching the TV screensaver photo reference.
 * @param {number} hours
 * @param {number} minutes
 * @param {number} seconds
 * @param {boolean} isClassic
 * @param {number} [scale]
 * @param {number} [alpha]
 * @returns {string}
 */
function getAnalogClockSvg(hours, minutes, seconds, isClassic, scale = 1, alpha = 0) {
  const hAngle = ((hours % 12) + minutes / 60) * 30;
  const mAngle = (minutes + seconds / 60) * 6;
  const sAngle = seconds * 6;

  let ticksHtml = '';
  for (let i = 0; i < 12; i++) {
    const angleRad = (i * 30 * Math.PI) / 180;
    const x1 = Math.round(100 + 74 * Math.sin(angleRad));
    const y1 = Math.round(100 - 74 * Math.cos(angleRad));
    const x2 = Math.round(100 + 86 * Math.sin(angleRad));
    const y2 = Math.round(100 - 86 * Math.cos(angleRad));
    ticksHtml += `<line x1="${x1}" y1="${y1}" x2="${x2}" y2="${y2}" class="analog-tick-hour" />`;
  }
  for (let m = 0; m < 60; m++) {
    if (m % 5 === 0) continue;
    const angleRad = (m * 6 * Math.PI) / 180;
    const x1 = Math.round(100 + 80 * Math.sin(angleRad));
    const y1 = Math.round(100 - 80 * Math.cos(angleRad));
    const x2 = Math.round(100 + 86 * Math.sin(angleRad));
    const y2 = Math.round(100 - 86 * Math.cos(angleRad));
    ticksHtml += `<line x1="${x1}" y1="${y1}" x2="${x2}" y2="${y2}" class="analog-tick-min" />`;
  }

  let numbersHtml = '';
  if (isClassic) {
    const numLabels = ['١٢', '٣', '٦', '٩'];
    const positions = [
      { x: 100, y: 38 },
      { x: 166, y: 105 },
      { x: 100, y: 172 },
      { x: 34, y: 105 },
    ];
    numbersHtml = numLabels
      .map(
        (lbl, idx) =>
          `<text x="${positions[idx].x}" y="${positions[idx].y}" font-family="var(--font-ui)" font-size="14" font-weight="700" fill="rgba(255,255,255,0.85)" text-anchor="middle" dominant-baseline="middle">${lbl}</text>`
      )
      .join('');
  }

  const _gradBase = (typeof state !== 'undefined' && state.themeColorMode === 'custom')
    ? normalizeAccentForDarkGlass(hexToRgb(state.customColorHex || '#38bdf8'))
    : (lastExtractedColors?.accentRgb || [56, 189, 248]);
  const _gr = _gradBase[0] ?? 56, _gg = _gradBase[1] ?? 189, _gb = _gradBase[2] ?? 248;
  const _gLight = `rgb(${Math.min(255, Math.round(_gr + (255 - _gr) * 0.48))},${Math.min(255, Math.round(_gg + (255 - _gg) * 0.48))},${Math.min(255, Math.round(_gb + (255 - _gb) * 0.48))})`;
  const _gMid = `rgb(${_gr},${_gg},${_gb})`;
  const _gDeep = `rgb(${Math.max(8, Math.round(_gr * 0.56))},${Math.max(12, Math.round(_gg * 0.56))},${Math.max(24, Math.round(_gb * 0.56))})`;

  const _gradDirKey = (typeof state !== 'undefined' && state.screensaver)
    ? (state.ssClockGradientDirection ?? state.screensaverClockGradientDirection ?? 'to-bottom')
    : ((typeof state !== 'undefined' ? state.clockGradientDirection : null) ?? 'to-bottom');
  const _gradCoords = _gradDirKey === 'to-left'
    ? 'x1="100%" y1="0%" x2="0%" y2="0%"'
    : _gradDirKey === 'to-right'
      ? 'x1="0%" y1="0%" x2="100%" y2="0%"'
      : _gradDirKey === 'to-top'
        ? 'x1="0%" y1="100%" x2="0%" y2="0%"'
        : 'x1="0%" y1="0%" x2="0%" y2="100%"';

  return `
    <div class="analog-clock-container" style="transform:scale(${scale}); opacity:${1 - alpha};">
      <svg class="analog-clock-svg" width="160" height="160" viewBox="0 0 200 200" aria-label="ساعة عقارب">
        <defs>
          <linearGradient id="adaptiveClockGrad" ${_gradCoords}>
            <stop offset="0%" stop-color="#ffffff" />
            <stop offset="30%" stop-color="#ffffff" />
            <stop offset="46%" stop-color="${_gLight}" />
            <stop offset="72%" stop-color="${_gMid}" />
            <stop offset="100%" stop-color="${_gMid}" />
          </linearGradient>
        </defs>
        <circle cx="100" cy="100" r="92" class="analog-clock-dial" />
        ${ticksHtml}
        ${numbersHtml}
        <line x1="100" y1="100" x2="100" y2="48" class="analog-hand-hour" style="transform:rotate(${hAngle}deg);" />
        <line x1="100" y1="100" x2="100" y2="30" class="analog-hand-min" style="transform:rotate(${mAngle}deg);" />
        <line x1="100" y1="116" x2="100" y2="24" class="analog-hand-sec" style="transform:rotate(${sAngle}deg);" />
        <circle cx="100" cy="100" r="4.5" class="analog-center-cap" />
      </svg>
    </div>
  `;
}

/* ==========================================================================
   Clock, Hijri & Gregorian Date, Weather Badge & Compact Info Bar
   ========================================================================== */

/**
 * Only touch the DOM when the value really changed. The clock and the compact bar used
 * to be rebuilt on every five-second tick; on a TV that reflow stalled every running
 * animation (the card rotate bar and the ticker froze for a beat each time).
 * @param {HTMLElement | null} el
 * @param {string} html
 */
function setHtmlIfChanged(el, html) {
  if (!el) return;
  if (lastHtmlCache.get(el) === html) return;
  lastHtmlCache.set(el, html);
  el.innerHTML = html;
}

/** @param {HTMLElement | null} el @param {string} className */
function setClassIfChanged(el, className) {
  if (!el || el.className === className) return;
  el.className = className;
}

/** @param {HTMLElement | null} el @param {string} value */
function setTextIfChanged(el, value) {
  if (!el) return;
  const next = String(value);
  if (el.textContent !== next) el.textContent = next;
}

let lastClockMinuteKey = '';
let lastCardCountdownKey = '';
function updateClockAndDates() {
  // The clock and the Ramadan countdown stay visible behind the settings panel, so they
  // keep ticking. The hidden parts of the home screen are skipped below instead.
  const settingsOpen = state.modalType === 'settings';
  const loc = getActiveLocation();
  const tzOpt = loc.timeZone && loc.timeZone !== 'auto' ? loc.timeZone : undefined;
  const { hour24: rawHours, minute: rawMinutes, now } = getNowPartsInTimeZone(loc.timeZone);
  const minutes = String(rawMinutes).padStart(2, '0');
  const period = state.use24HourClock ? '' : rawHours >= 12 ? 'م' : 'ص';
  const displayHours = state.use24HourClock
    ? String(rawHours).padStart(2, '0')
    : String(rawHours % 12 || 12);

  const formattedClock = formatClockDigits(`${displayHours}:${minutes}`);

  const clockWrap = document.getElementById('digital-clock');
  const clockAdaptiveCls = state.clockAdaptiveColor ? ' is-clock-adaptive' : '';
  const rawActiveClockStyle = state.screensaver
    ? state.screensaverClockStyle || 'analog-simple'
    : state.clockStyle || 'classic';
  const activeClockStyle = ['amiri-royal', 'kufi-arch', 'gradient', 'accent'].includes(rawActiveClockStyle)
    ? 'classic'
    : rawActiveClockStyle === 'digital-gradient'
      ? 'digital-modern'
      : rawActiveClockStyle;
  const arabicDigitClockStyles = ['ruqaa', 'kufi', 'amiri', 'diwani', 'arabic-thin', 'digital-arabic'];

  if (activeClockStyle === 'analog-simple' || activeClockStyle === 'analog-classic') {
    if (clockWrap) {
      const scale = state.screensaver ? Number(state.screensaverClockScale ?? 1.1) : 1;
      const alpha = state.screensaver ? Number(state.screensaverClockAlpha ?? 0) : 0;
      const secVal = now.getSeconds ? now.getSeconds() : 0;
      setHtmlIfChanged(
        clockWrap,
        getAnalogClockSvg(
          rawHours,
          rawMinutes,
          secVal,
          activeClockStyle === 'analog-classic',
          scale,
          alpha
        )
      );
      setClassIfChanged(clockWrap, `digital-clock is-analog-mode${clockAdaptiveCls}`);
    }
  } else {
    if (clockWrap) {
      const scale = state.screensaver ? Number(state.screensaverClockScale ?? 1.1) : 1;
      const alpha = state.screensaver ? Number(state.screensaverClockAlpha ?? 0) : 0;
      const clockTextVal = arabicDigitClockStyles.includes(activeClockStyle)
        ? toArabicDigits(`${displayHours}:${minutes}`)
        : formattedClock;
      setHtmlIfChanged(
        clockWrap,
        `<span class="clock-time" id="clock-time">${clockTextVal}</span><span class="clock-period" id="clock-period" ${state.use24HourClock ? 'hidden' : ''}>${period}</span>`
      );
      const nextTransform = scale !== 1 ? `scale(${scale})` : '';
      if (clockWrap.style.transform !== nextTransform) clockWrap.style.transform = nextTransform;
      const nextOpacity = alpha > 0 ? String(1 - alpha) : '';
      if (clockWrap.style.opacity !== nextOpacity) clockWrap.style.opacity = nextOpacity;
      setClassIfChanged(clockWrap, `digital-clock clock-style-${activeClockStyle || 'classic'}${clockAdaptiveCls}`);
      if (lastClockMinuteKey && lastClockMinuteKey !== clockTextVal && clockWrap) {
        clockWrap.classList.remove('is-minute-pulse');
        void clockWrap.offsetWidth;
        clockWrap.classList.add('is-minute-pulse');
      }
      lastClockMinuteKey = clockTextVal;
    }
  }

  let hijriText = liveStore.hijriDate;
  if (!hijriText) {
    try {
      hijriText = new Intl.DateTimeFormat('ar-SA-u-ca-islamic-umalqura', {
        timeZone: tzOpt,
        weekday: 'long',
        day: 'numeric',
        month: 'long',
        year: 'numeric',
      }).format(now);
    } catch {
      hijriText = 'الجمعة · جمادى الآخرة 1448 هـ';
    }
  }

  let gregText = '';
  try {
    gregText = new Intl.DateTimeFormat('ar-EG', {
      timeZone: tzOpt,
      day: 'numeric',
      month: 'long',
      year: 'numeric',
    }).format(now);
  } catch {
    gregText = '5 ديسمبر 2026';
  }

  const dateFmt = state.screensaver
    ? (state.screensaverDateFormat || 'both')
    : (state.dateFormat || 'both');
  const hijriEl = document.getElementById('date-hijri');
  const gregEl = document.getElementById('date-gregorian');
  const ssHijri = document.getElementById('ss-date-hijri');
  const ssGreg = document.getElementById('ss-date-greg');
  if (hijriEl) {
    hijriEl.hidden = dateFmt === 'gregorian';
    setTextIfChanged(hijriEl, hijriText);
  }
  if (gregEl) {
    gregEl.hidden = dateFmt === 'hijri';
    setTextIfChanged(gregEl, gregText);
  }
  if (ssHijri) {
    ssHijri.hidden = dateFmt === 'gregorian';
    setTextIfChanged(ssHijri, hijriText);
  }
  if (ssGreg) {
    ssGreg.hidden = dateFmt === 'hijri';
    setTextIfChanged(ssGreg, gregText);
  }

  // Update Adhkar morning/evening label & remaining count synced to location hour
  const isEvening = rawHours >= 15 || rawHours < 4;
  const adhkarLabel = document.getElementById('adhkar-label');
  const adhkarMeta = document.getElementById('adhkar-meta');
  const totalRem = Object.values(state.adhkarRemaining).reduce((acc, n) => acc + Number(n), 0);
  if (adhkarLabel) adhkarLabel.textContent = isEvening ? 'أذكار المساء' : 'أذكار الصباح';
  if (adhkarMeta) adhkarMeta.textContent = `${totalRem} ذكراً · اضغط موافق`;

  updateScreensaverWorshipStatus();
  // Prayer line on screensaver
  const ssPrayerLine = document.getElementById('ss-prayer-line');
  if (ssPrayerLine) {
    const showLine = state.screensaver && state.screensaverShowPrayerLine !== false;
    ssPrayerLine.hidden = !showLine;
    if (showLine) {
      try {
        const n = getNextPrayerInfo();
        ssPrayerLine.textContent = `${n.prayer.name} ${n.prayer.adhan} · بعد ${n.remainingLabel}`;
      } catch {}
    }
  }
  // Keep the Ramadan tab countdown fresh once per minute while it is the active card tab.
  const countdownKey = `${rawHours}:${rawMinutes}`;
  if (countdownKey !== lastCardCountdownKey) {
    lastCardCountdownKey = countdownKey;
    if (!settingsOpen && !state.screensaver && getActiveTabOrder()[state.activeTabIdx] === 'imsakiyyah') {
      switchCardTab(state.activeTabIdx, false);
    }
  }
  // Everything below writes to home elements that are hidden behind the panel.
  if (settingsOpen) return;
  renderCompactInfoBar();
  checkAdhanSchedule();
}

/**
 * Render the 3 customizable Compact Info Bar slots with live data & matching icons.
 */
function renderCompactInfoBar() {
  const barEl = document.getElementById('compact-info-bar');
  if (!barEl) return;

  const loc = getActiveLocation();
  const city = getCityData();
  const useCustomScreensaverSlots =
    state.screensaver && state.screensaverInfoSource === 'custom';
  const slots =
    useCustomScreensaverSlots &&
    Array.isArray(state.screensaverSlots) &&
    state.screensaverSlots.length === 3
      ? state.screensaverSlots
      : Array.isArray(state.compactBarSlots) && state.compactBarSlots.length === 3
      ? state.compactBarSlots
      : DEFAULT_COMPACT_SLOTS;

  /** @param {string} type */
  const resolveSlot = (type) => {
    if (type === 'prayer') {
      const nextInfo = getNextPrayerInfo();
      return {
        icon: '<svg class="compact-icon" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true"><path d="M12 2v2"/><path d="M12 14l4-4"/><circle cx="12" cy="14" r="8"/></svg>',
        text: nextInfo.countdownSummary,
        label: 'الصلاة القادمة',
        value: `${nextInfo.prayer.name} ${nextInfo.prayer.adhan}`,
        sub: `بعد ${nextInfo.remainingLabel}`,
      };
    }
    if (type === 'islamicEvents') {
      const nextEv = getUpcomingIslamicEvents(loc.timeZone)[0];
      return {
        icon: '<svg class="compact-icon" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true"><path d="M12 3a6 6 0 0 0 9 9 9 9 0 1 1-9-9Z"/></svg>',
        text: nextEv ? `${nextEv.name} · ${nextEv.countdownLabel}` : 'المناسبات الدينية',
        label: nextEv ? nextEv.name : 'المناسبات الدينية',
        value: nextEv ? nextEv.countdownLabel : '—',
        sub: nextEv ? `يبدأ ${nextEv.gregDateLabel}` : 'أضف المناسبات من الإعدادات',
      };
    }
    if (type === 'match') {
      const leadMatch = liveStore.matches[0];
      return {
        icon: '<svg class="compact-icon" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true"><circle cx="12" cy="12" r="10"/><polygon points="12 7 16 10 14.5 15 9.5 15 8 10"/></svg>',
        text: leadMatch
          ? `${leadMatch.home} × ${leadMatch.away} · ${leadMatch.scoreOrTime}`
          : 'لا توجد مباريات حالياً',
        label: 'المباريات',
        value: leadMatch ? `${leadMatch.home} × ${leadMatch.away}` : 'لا توجد مباريات',
        sub: leadMatch ? leadMatch.scoreOrTime : 'سيظهر الجدول عند توفره',
      };
    }
    if (type === 'notes') {
      const notes = Array.isArray(state.notesTasks) ? state.notesTasks : [];
      const pending = notes.filter((/** @type {any} */ n) => !n.done);
      return {
        icon: '<svg class="compact-icon" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true"><path d="M9 6h11"/><path d="M9 12h11"/><path d="M9 18h11"/><path d="M5 6h.01"/><path d="M5 12h.01"/><path d="M5 18h.01"/></svg>',
        text:
          pending.length > 0
            ? `المهام (${pending.length}): ${pending[0].text}`
            : 'المذكرة: لا توجد مهام معلقة',
        label: 'المهام',
        value: pending.length > 0 ? `${pending.length} مهمة` : 'لا مهام',
        sub: pending.length > 0 ? pending[0].text : 'المذكرة فارغة',
      };
    }
    if (type === 'birthdays') {
      const bds = getUpcomingBirthdays(state.birthdays || [], loc.timeZone);
      const nearest = bds[0];
      const isMemorial = nearest?.type === 'memorial';
      const candleSvg =
        '<svg class="compact-icon" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true"><path d="M12 2.5c2.5 3 2.5 5.7 0 6.7-2.5-1-2.5-3.7 0-6.7z"/><rect x="8.5" y="10.5" width="7" height="10" rx="1.5"/><line x1="6" y1="21" x2="18" y2="21"/></svg>';
      const giftSvg =
        '<svg class="compact-icon" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true"><rect x="3" y="8" width="18" height="13" rx="2"/><path d="M12 8v13"/><path d="M3 12h18"/><path d="M7.5 8a2.5 2.5 0 0 1 0-5C9 3 12 8 12 8s3-5 4.5-5a2.5 2.5 0 0 1 0 5"/></svg>';
      return {
        iconType: isMemorial ? 'memorial' : 'birthdays',
        icon: isMemorial ? candleSvg : giftSvg,
        text: nearest
          ? isMemorial
            ? `ذكرى وفاة ${nearest.name} — ${nearest.countdownLabel}`
            : `عيد ميلاد ${nearest.name} · ${nearest.countdownLabel}`
          : 'المناسبات العائلية: أضف مناسبة',
        label: nearest ? (isMemorial ? 'ذكرى رحيل' : 'أعياد الميلاد') : 'مناسبات عائلية',
        value: nearest ? (isMemorial ? nearest.displayTitle : nearest.countdownLabel) : '—',
        sub: nearest
          ? isMemorial
            ? nearest.yearsLabel
              ? `${nearest.yearsLabel} / ${nearest.countdownShort}`
              : `${nearest.dateLabel} · ${nearest.countdownShort}`
            : `${nearest.name} · ${nearest.dateLabel}`
          : 'أضف مناسبة',
      };
    }
    if (type === 'nationalEvents') {
      const ev = getUpcomingNationalEvents(loc.countryCode, loc.countryName, loc.timeZone)[0];
      return {
        icon: '<svg class="compact-icon" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true"><path d="M4 15s1-1 4-1 5 2 8 2 4-1 4-1V3s-1 1-4 1-5-2-8-2-4 1-4 1z"/><line x1="4" y1="22" x2="4" y2="15"/></svg>',
        text: ev ? `${ev.name} · ${ev.countdownLabel}` : `مناسبات ${loc.countryName}`,
        label: ev ? ev.name : `مناسبات ${loc.countryName}`,
        value: ev ? ev.countdownLabel : '—',
        sub: ev ? ev.gregDateLabel : '',
      };
    }
    if (type === 'globalEvents') {
      const ev = getUpcomingGlobalEvents(loc.timeZone)[0];
      return {
        icon: '<svg class="compact-icon" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true"><circle cx="12" cy="12" r="10"/><line x1="2" y1="12" x2="22" y2="12"/><path d="M12 2a15.3 15.3 0 0 1 4 10 15.3 15.3 0 0 1-4 10 15.3 15.3 0 0 1-4-10 15.3 15.3 0 0 1 4-10z"/></svg>',
        text: ev ? `${ev.name} · ${ev.countdownLabel}` : 'المناسبات العالمية',
        label: ev ? ev.name : 'المناسبات العالمية',
        value: ev ? ev.countdownLabel : '—',
        sub: ev ? ev.gregDateLabel : '',
      };
    }
    return {
      icon: '<svg class="compact-icon" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true"><circle cx="12" cy="12" r="4"/><path d="M12 2v2"/><path d="M12 20v2"/><path d="m4.93 4.93 1.41 1.41"/><path d="m17.66 17.66 1.41 1.41"/><path d="M2 12h2"/><path d="M20 12h2"/><path d="m6.34 17.66-1.41 1.41"/><path d="m19.07 4.93-1.41 1.41"/></svg>',
      text: `${loc.cityName}: ${city.weather.currentTemp}° · ${city.weather.condition}`,
      label: loc.cityName,
      value: `${city.weather.currentTemp}° ${city.weather.condition}`,
      sub: `${city.weather.high}° / ${city.weather.low}°`,
    };
  };

  const visibleSlots = slots.filter((/** @type {any} */ s) => s.visible !== false);
  const isScreensaver = Boolean(state.screensaver);
  setHtmlIfChanged(
    barEl,
    visibleSlots
      .map((/** @type {any} */ slot) => {
        const data = resolveSlot(slot.type);
        const safeType = escapePlain(data.iconType || slot.type);
        const safeLabel = escapePlain(data.label);
        const safeValue = escapePlain(data.value);
        const safeSub = escapePlain(data.sub);
        if (isScreensaver) {
          return `<div class="compact-info-item ss-info-card" data-slot-type="${safeType}" data-slot-label="${safeLabel}" data-slot-value="${safeValue}" data-slot-sub="${safeSub}">${data.icon}<div class="ss-info-text"><span class="ss-info-label">${safeLabel}</span><span class="ss-info-value">${safeValue}</span><span class="ss-info-sub">${safeSub}</span></div></div>`;
        }
        return `<div class="compact-info-item" data-slot-type="${safeType}" data-slot-label="${safeLabel}" data-slot-value="${safeValue}" data-slot-sub="${safeSub}">${data.icon}<span>${escapePlain(data.text)}</span></div>`;
      })
      .join('')
  );
}

function updateTopWeatherBadge() {
  const loc = getActiveLocation();
  const city = getCityData();
  const w = city.weather;
  const tempEl = document.getElementById('top-weather-temp');
  const condEl = document.getElementById('top-weather-cond');
  const subEl = document.getElementById('top-weather-sub');
  if (tempEl) tempEl.textContent = `${w.currentTemp}°`;
  if (condEl) condEl.textContent = w.condition;
  if (subEl) subEl.textContent = `${loc.cityName} · ${w.high}° / ${w.low}°`;

  const topIconHost = document.getElementById('top-weather-icon');
  if (topIconHost) topIconHost.innerHTML = renderWeatherIcon(w.icon || 'cloudy', 'weather-badge-icon');
  const ssIconHost = document.getElementById('ss-weather-icon');
  if (ssIconHost) ssIconHost.innerHTML = renderWeatherIcon(w.icon || 'cloudy', 'ss-weather-icon');

  const ssTemp = document.getElementById('ss-weather-temp');
  const ssCond = document.getElementById('ss-weather-cond');
  const ssSub = document.getElementById('ss-weather-sub');
  if (ssTemp) ssTemp.textContent = `${w.currentTemp}°`;
  if (ssCond) ssCond.textContent = w.condition;
  if (ssSub) ssSub.textContent = `${loc.cityName} · ${w.high}° / ${w.low}°`;
}

/* ==========================================================================
   Adaptive Main Info Card (6 Auto-Rotating Tabs + Smooth Height Transition)
   ========================================================================== */

/**
 * Read today's Hijri date (Umm al-Qura) in the active location's time zone, applying
 * the user's Hijri day offset. Also returns the days left until Ramadan 1 when outside Ramadan.
 * @param {string} [timeZone]
 */
function getRamadanHijriInfo(timeZone) {
  const loc = getActiveLocation();
  const tz = timeZone || loc.timeZone;
  const offset = Math.max(-3, Math.min(3, Number(state.hijriOffsetDays || 0)));
  /** @param {Date} d */
  const readDate = (d) => {
    try {
      const parts = new Intl.DateTimeFormat('en-u-ca-islamic-umalqura', {
        timeZone: tz && tz !== 'auto' ? tz : undefined,
        day: 'numeric',
        month: 'numeric',
        year: 'numeric',
      }).formatToParts(d);
      const day = Number(parts.find((p) => p.type === 'day')?.value || 0);
      const month = Number(parts.find((p) => p.type === 'month')?.value || 0);
      const year = Number(parts.find((p) => p.type === 'year')?.value || 0);
      return { day, month, year };
    } catch {
      return { day: 0, month: 0, year: 0 };
    }
  };
  const nowTs = Date.now();
  const today = readDate(new Date(nowTs + offset * 86400000));
  const inRamadan = today.month === 9;
  let daysToRamadan = null;
  if (!inRamadan) {
    for (let i = 1; i <= 420; i += 1) {
      const probe = readDate(new Date(nowTs + (i + offset) * 86400000));
      if (probe.month === 9 && probe.day === 1) {
        daysToRamadan = i;
        break;
      }
    }
  }
  return { day: today.day, month: today.month, year: today.year, inRamadan, daysToRamadan };
}

/** @param {number} diffMinutes */
function formatImsakCountdown(diffMinutes) {
  const total = Math.max(0, Math.round(diffMinutes));
  const h = Math.floor(total / 60);
  const m = total % 60;
  if (h <= 0) return `${m} د`;
  return `${h} س ${m} د`;
}

/** @param {number} totalMins */
function formatImsakTime(totalMins) {
  const norm = ((Math.round(totalMins) % 1440) + 1440) % 1440;
  const h = Math.floor(norm / 60);
  const m = norm % 60;
  if (state.use24HourClock) {
    return formatClockDigits(`${String(h).padStart(2, '0')}:${String(m).padStart(2, '0')}`);
  }
  const period = h >= 12 ? 'م' : 'ص';
  const h12 = h % 12 || 12;
  return `${formatClockDigits(`${h12}:${String(m).padStart(2, '0')}`)} ${period}`;
}

/** @param {string} tabKey */
function renderCardTabMarkup(tabKey) {
  const city = getCityData();
  const nextInfo = getNextPrayerInfo();

  if (tabKey === 'prayer') {
    const rows = city.prayers
      .map((/** @type {any} */ p) => {
        const isNext = p.id === nextInfo.prayer.id;
        return `
          <div class="card-row ${isNext ? 'is-accented' : ''}">
            <span class="card-row-label">${p.name}</span>
            <span class="card-row-value">${p.adhan}</span>
          </div>
        `;
      })
      .join('');
    return {
      title: TAB_TITLES.prayer,
      subtitle: `${city.name} · ${nextInfo.prayer.name} القادمة`,
      html: `<div class="card-rows">${rows}</div>`,
    };
  }

  if (tabKey === 'imsakiyyah') {
    const loc = getActiveLocation();
    const tz = loc.timeZone;
    const hijri = getRamadanHijriInfo(tz);
    const fajr = city.prayers.find((/** @type {any} */ p) => p.id === 'fajr');
    const maghrib = city.prayers.find((/** @type {any} */ p) => p.id === 'maghrib');
    const fajrMin = Number(fajr?.minutes ?? 300);
    const imsakOffset = Math.max(5, Math.min(30, Number(state.imsakOffsetMinutes ?? 10)));
    const imsakMin = ((fajrMin - imsakOffset) % 1440 + 1440) % 1440;
    const maghribMin = Number(maghrib?.minutes ?? 1080);
    const nowParts = getNowPartsInTimeZone(tz);
    const nowMinutes = nowParts.hour24 * 60 + nowParts.minute;

    let countLabel = 'العد التنازلي لرمضان';
    let countValue = 'قريباً';
    if (hijri.inRamadan) {
      if (nowMinutes < imsakMin) {
        countLabel = 'العد التنازلي للإمساك';
        countValue = formatImsakCountdown(imsakMin - nowMinutes);
      } else if (nowMinutes < maghribMin) {
        countLabel = 'العد التنازلي للإفطار';
        countValue = formatImsakCountdown(maghribMin - nowMinutes);
      } else {
        const tomorrowFajr = Number(
          city.prayerDays?.[1]?.prayers?.find((/** @type {any} */ p) => p.id === 'fajr')?.minutes ?? fajrMin
        );
        const nextImsak = ((tomorrowFajr - imsakOffset) % 1440 + 1440) % 1440;
        countLabel = 'العد التنازلي لإمساك الغد';
        countValue = formatImsakCountdown(1440 - nowMinutes + nextImsak);
      }
    } else if (hijri.daysToRamadan !== null) {
      countValue =
        hijri.daysToRamadan === 0 ? 'اليوم' : `${hijri.daysToRamadan} يوم`;
    }

    const dayLabel = hijri.inRamadan
      ? `رمضان ${hijri.day}`
      : hijri.daysToRamadan === null
        ? '—'
        : hijri.daysToRamadan === 0
          ? 'رمضان كريم'
          : `بعد ${hijri.daysToRamadan} يوم`;
    const rows = `
      <div class="card-row is-accented">
        <span class="card-row-label">اليوم الرمضاني</span>
        <span class="card-row-value">${escapePlain(dayLabel)}</span>
      </div>
      <div class="card-row">
        <span class="card-row-label">وقت الإمساك</span>
        <span class="card-row-value">${escapePlain(formatImsakTime(imsakMin))}</span>
      </div>
      <div class="card-row">
        <span class="card-row-label">وقت الفجر</span>
        <span class="card-row-value">${escapePlain(fajr?.adhan || formatImsakTime(fajrMin))}</span>
      </div>
      <div class="card-row">
        <span class="card-row-label">وقت الإفطار (المغرب)</span>
        <span class="card-row-value">${escapePlain(maghrib?.adhan || formatImsakTime(maghribMin))}</span>
      </div>
      <div class="card-row is-accented">
        <span class="card-row-label">${escapePlain(countLabel)}</span>
        <span class="card-row-value">${escapePlain(countValue)}</span>
      </div>
    `;
    return {
      title: TAB_TITLES.imsakiyyah,
      subtitle: hijri.inRamadan
        ? `رمضان ${hijri.day} · اضغط OK لجدول 30 يوماً`
        : 'اضغط OK لجدول 30 يوماً كاملاً',
      html: `<div class="card-rows">${rows}</div>`,
    };
  }

  if (tabKey === 'weather') {
    const rows = city.weather.fiveDay
      .map(
        (/** @type {any} */ d) => `
        <div class="card-row">
          <span class="card-row-label">
            ${renderWeatherIcon(d.icon, 'row-icon')}
            <span>${d.day}</span>
            <span class="row-muted-note">${d.condition}</span>
          </span>
          <span class="card-row-value">${d.high}° / ${d.low}°</span>
        </div>
      `
      )
      .join('');
    return {
      title: TAB_TITLES.weather,
      subtitle: `طقس ${city.name} · 5 أيام`,
      html: `<div class="card-rows">${rows}</div>`,
    };
  }

  if (tabKey === 'news') {
    const cat = liveStore.newsCategories[state.newsCategoryIdx] || liveStore.newsCategories[0];
    const items = cat.items
      .slice(0, 3)
      .map(
        (/** @type {any} */ item) => `
        <div class="news-row">
          <div class="news-headline">${item.headline}</div>
          <div class="news-meta">${item.source} · ${item.time}</div>
        </div>
      `
      )
      .join('');
    return {
      title: cat.label,
      subtitle: 'اضغط OK لقراءة التفاصيل',
      html: `<div class="card-rows">${items}</div>`,
    };
  }

  if (tabKey === 'standings') {
    const league = liveStore.leagues[state.leagueId] || liveStore.leagues.laliga;
    const rows = league.standings
      .slice(0, 5)
      .map((/** @type {any} */ r) => {
        const isFav = r.team === state.favoriteTeam;
        return `
          <div class="card-row ${isFav ? 'is-accented' : ''}">
            <span class="card-row-label">
              <span class="row-rank">${r.rank}.</span>
              <span>${r.team}</span>
              <span class="row-muted-note">${r.played} مباراة</span>
            </span>
            <span class="card-row-value">${r.points} نقطة</span>
          </div>
        `;
      })
      .join('');
    return {
      title: league.name,
      subtitle: `الفريق المفضل: ${state.favoriteTeam}`,
      html: `<div class="card-rows">${rows}</div>`,
    };
  }

  if (tabKey === 'matches') {
    const rows = liveStore.matches.slice(0, 4)
      .map(
        (m) => `
        <div class="card-row">
          <div style="display:flex;flex-direction:column;gap:2px;min-width:0;">
            <span class="match-row-title">${m.home} × ${m.away}</span>
            <span class="match-row-sub">${m.channel} · ${m.commentator}</span>
          </div>
          <span class="card-row-value ${m.status === 'مباشر' ? 'match-live-tag' : ''}">${m.scoreOrTime}</span>
        </div>
      `
      )
      .join('');
    return {
      title: TAB_TITLES.matches,
      subtitle: 'بث مباشر وجدول اليوم',
      html: `<div class="card-rows">${rows}</div>`,
    };
  }

  if (tabKey === 'notes') {
    const notes = Array.isArray(state.notesTasks) ? state.notesTasks : [];
    const sortedNotes = [...notes].sort((a, b) => Number(Boolean(a.done)) - Number(Boolean(b.done)));
    const pendingCount = notes.filter((/** @type {any} */ n) => !n.done).length;
    const rows =
      sortedNotes.length === 0
        ? `<div class="card-row"><span class="card-row-label" style="color:var(--text-muted);">لا توجد مذكرات أو مهام مضافة بعد</span><span class="card-row-value">اضغط OK للإضافة</span></div>`
        : sortedNotes
            .slice(0, 5)
            .map(
              (/** @type {any} */ n, /** @type {number} */ idx) => `
              <div class="card-row ${!n.done && idx === 0 ? 'is-accented' : ''}">
                <span class="card-row-label ${n.done ? 'note-done-text' : ''}">
                  <span class="row-muted-note" style="margin-inline-start:0;">${escapePlain(n.kind || 'مهمة')} ·</span>
                  <span>${escapePlain(n.text)}</span>
                </span>
                <span class="card-row-value">${n.done ? 'تم ✓' : 'قيد الانتظار'}</span>
              </div>
            `
            )
            .join('');
    return {
      title: TAB_TITLES.notes,
      subtitle: `${pendingCount} قيد الانتظار · اضغط OK للإضافة والإدارة`,
      html: `<div class="card-rows">${rows}</div>`,
    };
  }

  if (tabKey === 'birthdays') {
    const loc = getActiveLocation();
    const sorted = getUpcomingBirthdays(state.birthdays || [], loc.timeZone);
    const rows =
      sorted.length === 0
        ? `<div class="card-row"><span class="card-row-label" style="color:var(--text-muted);">لا توجد مناسبات مسجّلة</span><span class="card-row-value">اضغط OK للإضافة</span></div>`
        : sorted
            .slice(0, 5)
            .map((b, idx) => {
              const isMemorial = b.type === 'memorial';
              const icon = isMemorial ? '🕯️' : '🎂';
              const labelTxt = isMemorial ? `ذكرى وفاة ${escapePlain(b.name)}` : escapePlain(b.name);
              const valTxt = isMemorial
                ? b.yearsLabel
                  ? `${b.yearsLabel} / ${b.countdownShort}`
                  : b.countdownShort
                : b.countdownLabel;
              return `
              <div class="card-row ${idx === 0 ? 'is-accented' : ''} ${isMemorial ? 'is-memorial-row' : ''}">
                <span class="card-row-label">
                  <span>${icon} ${labelTxt}</span>
                  <span class="row-muted-note">${b.dateLabel}</span>
                </span>
                <span class="card-row-value">${valTxt}</span>
              </div>
            `;
            })
            .join('');
    const nearest = sorted[0];
    const subTxt = nearest
      ? nearest.type === 'memorial'
        ? `الأقرب: ذكرى وفاة ${nearest.name} (${nearest.countdownLabel})`
        : `الأقرب: ${nearest.name} (${nearest.countdownLabel})`
      : 'اضغط OK لإضافة عيد ميلاد أو ذكرى رحيل';
    return {
      title: TAB_TITLES.birthdays,
      subtitle: subTxt,
      html: `<div class="card-rows">${rows}</div>`,
    };
  }

  if (tabKey === 'islamicEvents') {
    const loc = getActiveLocation();
    const events = getUpcomingIslamicEvents(loc.timeZone);
    const rows = events
      .slice(0, 5)
      .map(
        (ev, idx) => `
        <div class="card-row ${idx === 0 ? 'is-accented' : ''}">
          <span class="card-row-label">
            <span>${ev.name}</span>
            <span class="row-muted-note">${ev.hijriDateLabel}</span>
          </span>
          <span class="card-row-value">${ev.countdownLabel}</span>
        </div>
      `
      )
      .join('');
    return {
      title: TAB_TITLES.islamicEvents,
      subtitle: 'مربوط بالتقويم الهجري · اضغط OK للجدول الكامل',
      html: `<div class="card-rows">${rows}</div>`,
    };
  }

  if (tabKey === 'nationalEvents') {
    const loc = getActiveLocation();
    const events = getUpcomingNationalEvents(loc.countryCode, loc.countryName, loc.timeZone);
    const rows = events
      .slice(0, 5)
      .map(
        (ev, idx) => `
        <div class="card-row ${idx === 0 ? 'is-accented' : ''}">
          <span class="card-row-label">
            <span>${escapePlain(ev.name)}</span>
            <span class="row-muted-note">${escapePlain(ev.gregDateLabel)}</span>
          </span>
          <span class="card-row-value">${escapePlain(ev.countdownLabel)}</span>
        </div>
      `
      )
      .join('');
    return {
      title: `${TAB_TITLES.nationalEvents} · ${loc.countryName}`,
      subtitle: 'مرتبطة بالبلد المختار · اضغط OK للجدول الكامل',
      html: `<div class="card-rows">${rows}</div>`,
    };
  }

  if (tabKey === 'globalEvents') {
    const loc = getActiveLocation();
    const events = getUpcomingGlobalEvents(loc.timeZone);
    const rows = events
      .slice(0, 5)
      .map(
        (ev, idx) => `
        <div class="card-row ${idx === 0 ? 'is-accented' : ''}">
          <span class="card-row-label">
            <span>${ev.name}</span>
            <span class="row-muted-note">${ev.gregDateLabel}</span>
          </span>
          <span class="card-row-value">${ev.countdownLabel}</span>
        </div>
      `
      )
      .join('');
    return {
      title: TAB_TITLES.globalEvents,
      subtitle: 'مربوط بالتقويم الميلادي · اضغط OK للجدول الكامل',
      html: `<div class="card-rows">${rows}</div>`,
    };
  }

  if (tabKey === 'worldNews' || tabKey === 'localNews' || tabKey === 'techNews') {
    const loc = getActiveLocation();
    const items = getActiveNewsByGroup(/** @type {any} */ (tabKey));
    const activeIds = state.selectedNewsSources?.[tabKey] || [];
    const subtitleLabel =
      tabKey === 'localNews'
        ? `${loc.cityName} · ${loc.countryName} (${activeIds.length} مصادر)`
        : `${activeIds.length} مصادر مختارة · اضغط OK للتفاصيل`;
    const rows =
      items.length === 0
        ? `<div class="news-row"><div class="news-headline">اختر مصدراً واحداً على الأقل من الإعدادات</div></div>`
        : items
            .slice(0, 3)
            .map(
              (/** @type {any} */ item) => `
              <div class="news-row">
                <div class="news-headline">${escapePlain(item.headline)}</div>
                <div class="news-meta">${escapePlain(item.source)} · ${escapePlain(item.time)}</div>
              </div>
            `
            )
            .join('');
    return {
      title: TAB_TITLES[tabKey],
      subtitle: subtitleLabel,
      html: `<div class="card-rows">${rows}</div>`,
    };
  }

  // sacred
  const item = liveStore.sacredItems[state.sacredIdx % liveStore.sacredItems.length];
  return {
    title: TAB_TITLES.sacred,
    subtitle: 'اضغط OK للتفسير والشرح',
    html: `
      <div class="verse-hadith-wrap">
        <div class="sacred-block">
          <div class="quran-text">${formatQuranVerseHtml(item.verse)}</div>
          <div class="sacred-ref">${escapePlain(item.surah)}</div>
        </div>
        <div class="sacred-block">
          <div class="hadith-text">${escapePlain(item.hadith)}</div>
          <div class="sacred-ref">${escapePlain(item.hadithSource)}</div>
        </div>
      </div>
    `,
  };
}

function renderCardDots() {
  const dotsEl = document.getElementById('card-dots');
  if (!dotsEl) return;
  const activeOrder = getActiveTabOrder();
  dotsEl.innerHTML = activeOrder.map(
    (key, idx) => `
      <button
        type="button"
        class="card-dot ${idx === state.activeTabIdx ? 'is-active' : ''}"
        aria-label="${TAB_TITLES[key]}"
        aria-selected="${idx === state.activeTabIdx ? 'true' : 'false'}"
        data-tab-idx="${idx}"
      ></button>
    `
  ).join('');
}

/**
 * @param {number} nextIdx
 * @param {boolean} [resetTimer]
 */
function switchCardTab(nextIdx, resetTimer = true) {
  invalidateFocusZoneCache();
  const activeOrder = getActiveTabOrder();
  const normalized = (nextIdx + activeOrder.length) % activeOrder.length;
  // Cycle news category gently each time we arrive at the news tab via rotation
  if (normalized === activeOrder.indexOf('news') && normalized !== state.activeTabIdx) {
    state.newsCategoryIdx = (state.newsCategoryIdx + 1) % liveStore.newsCategories.length;
  }
  state.activeTabIdx = normalized;

  const viewport = document.getElementById('card-body-viewport');
  const contentEl = document.getElementById('card-body-content');
  const titleEl = document.getElementById('card-tab-title');
  const subtitleEl = document.getElementById('card-tab-subtitle');
  if (!viewport || !contentEl || !titleEl || !subtitleEl) return;

  const prevHeight = viewport.getBoundingClientRect().height;
  const tabKey = activeOrder[state.activeTabIdx];
  const { title, subtitle, html } = renderCardTabMarkup(tabKey);

  titleEl.textContent = title;
  subtitleEl.textContent = subtitle;

  // Measure target height cleanly for smooth expansion/contraction
  viewport.style.height = prevHeight ? `${prevHeight}px` : 'auto';
  contentEl.classList.remove('is-sliding-in');
  contentEl.innerHTML = html;
  viewport.scrollTop = 0;
  void contentEl.offsetWidth;
  const nextHeight = contentEl.scrollHeight;
  // Cap the card viewport so long content scrolls instead of stretching
  // the card over the top bar / weather badge.
  const cardEl = viewport.parentElement;
  const headerEl = cardEl ? cardEl.querySelector('.card-header') : null;
  const footerEl = cardEl ? cardEl.querySelector('.card-footer') : null;
  const chromeH = (headerEl ? headerEl.offsetHeight : 0) + (footerEl ? footerEl.offsetHeight : 0) + 24;
  const maxVh = cardEl ? Math.max(80, cardEl.clientHeight - chromeH) : nextHeight;
  const cappedHeight = Math.min(nextHeight, maxVh);
  viewport.style.height = `${cappedHeight}px`;
  contentEl.classList.add('is-sliding-in');

  window.setTimeout(() => {
    if (viewport) viewport.style.height = 'auto';
  }, 330);

  renderCardDots();
  if (resetTimer) {
    resetCardProgress();
  }
}

/* ==========================================================================
   Bottom App Dock & Continuous Marquee Ticker
   ========================================================================== */

let _lastDockSignature = '';
function renderAppDock() {
  const dockEl = document.getElementById('app-dock');
  if (!dockEl) return;
  // Skip re-rendering the whole dock when nothing that affects its markup changed.
  const _sig = JSON.stringify([
    getOrderedActiveDockIds(),
    state.experimentalMode === true,
    Array.isArray(state.expAppHidden) ? state.expAppHidden : [],
    state.dockShape,
    Number(state.dockRoundness ?? 25),
    state.dockGlowColorMode,
    Number(state.dockBgAlpha ?? 0),
    state.dockSortByUsage !== false,
    state.appLaunchCounts || {},
  ]);
  if (_sig === _lastDockSignature) return;
  _lastDockSignature = _sig;
  const allApps = getAllAvailableApps();
  const appMap = new Map(allApps.map((a) => [a.id, a]));
  const orderedIds = getOrderedActiveDockIds();
  const visibleApps = orderedIds
    .map((/** @type {string} */ id) => appMap.get(id))
    .filter(Boolean);

  const dockShape = state.dockShape || 'rounded';
  const dockRoundness = Number(state.dockRoundness ?? 25);
  const isCompactShape =
    dockShape === 'circle' || (dockShape === 'custom' && dockRoundness >= 82);
  const shapeClass =
    dockShape === 'leaf' || dockShape === 'chamfer' || dockShape === 'hexagon'
      ? `shape-${dockShape}`
      : '';

  dockEl.classList.toggle('is-dynamic-app-glow', state.dockGlowColorMode === 'app');
  dockEl.classList.toggle('is-bg-transparent', Number(state.dockBgAlpha ?? 0) <= 0.01);

  const exp = state.experimentalMode === true;
  const hiddenSet = new Set(Array.isArray(state.expAppHidden) ? state.expAppHidden : []);
  const filteredApps = exp
    ? visibleApps.filter((/** @type {any} */ a) => !hiddenSet.has(a.id) && !(a.packageName && hiddenSet.has('device:' + a.packageName)))
    : visibleApps;

  dockEl.innerHTML = filteredApps
    .map(
      (/** @type {any} */ app) => {
        const banner = app.banner || '';
        const icon = app.iconUrl || app.icon || '';
        const isPhone = !banner && !!app.packageName;
        const dominant = app.dominantColor || app.glowRgb || '96, 178, 224';
        const baseGlow = String(dominant).includes(',') ? dominant : hexToRgbCss(dominant);
        const glowRgb = (state.expGlowColorMode === 'unified') ? '56, 189, 248' : baseGlow;
        const showName = exp ? state.expShowAppNames !== false : true;
        if (!exp) {
          const banner = app.banner || '';
          const bgStyle = banner
            ? `background-image:url('${escapePlain(banner)}');background-size:cover;background-repeat:no-repeat;background-position:center;background-color:#0f172a;`
            : `background:${escapePlain(app.bg)};`;
          return `
      <button
        type="button"
        class="app-card focusable ${shapeClass} ${isCompactShape ? 'is-compact-shape' : ''}"
        data-zone="dock"
        data-action="launch-app"
        data-app-id="${escapePlain(app.id)}"
        data-app-name="${escapePlain(app.name)}"
        style="${bgStyle}color:${escapePlain(app.color)};--card-glow-rgb:${escapePlain(app.glowRgb || '96, 178, 224')};"
        role="listitem"
      >
        ${banner ? '' : (app.iconUrl ? `<img class="app-card-icon${app.packageName ? ' app-card-icon--fill' : ''}" src="${escapePlain(app.iconUrl)}" alt="" loading="lazy" decoding="async" />` : renderAppIcon(app.iconType))}
        ${banner ? '' : `<span class="app-card-label">${escapePlain(app.badgeText)}</span>`}
      </button>
    `;
        }
        // Experimental full-bleed card
        const bgStyle = banner
          ? `background-image:url('${escapePlain(banner)}');background-size:cover;background-position:center;`
          : isPhone
          ? `background:linear-gradient(135deg, ${escapePlain(dominant)}, rgba(0,0,0,0.6));`
          : `background:${escapePlain(app.bg)};`;
        return `
      <button
        type="button"
        class="app-card focusable app-card--exp ${shapeClass} ${isCompactShape ? 'is-compact-shape' : ''} ${isPhone ? 'is-phone-app' : ''}"
        data-zone="dock"
        data-action="launch-app"
        data-app-id="${escapePlain(app.id)}"
        data-app-name="${escapePlain(app.name)}"
        style="${bgStyle} color:${escapePlain(app.color)}; --card-glow-rgb:${escapePlain(glowRgb)}; --exp-dominant:${escapePlain(dominant)};"
        role="listitem"
      >
        <div class="app-card-media">
          ${banner ? '' : (isPhone ? (icon ? `<img class="app-card-icon app-card-icon--center" src="${escapePlain(icon)}" alt="" loading="lazy" decoding="async" />` : renderAppIcon(app.iconType)) : (app.iconUrl ? `<img class="app-card-icon" src="${escapePlain(app.iconUrl)}" alt="" loading="lazy" decoding="async" />` : renderAppIcon(app.iconType)))}
        </div>
        ${showName && !banner ? `<span class="app-card-label app-card-label--external">${escapePlain(app.badgeText || app.name)}</span>` : ''}
      </button>
    `;
      }
    )
    .join('');
  // The dock markup changed: the cached focusable list for the dock is stale now.
  invalidateFocusZoneCache();
  applyExperimentalCardVars();
}

let lastCardProgressTransform = '';
let lastModalProgressTransform = '';

let tickerDurationSec = 0;
/** @type {ResizeObserver | null} */
let tickerSizeObserver = null;

/**
 * Pure GPU-composited CSS keyframe marquee: only update --ticker-duration when
 * group width changes materially, avoiding WAAPI currentTime jumps on TV WebViews.
 * @param {HTMLElement} track
 * @param {number} durationMs
 */
function applyTickerDuration(track, durationMs) {
  const nextSec = Math.max(8, durationMs / 1000);
  if (tickerDurationSec > 0 && Math.abs(nextSec - tickerDurationSec) <= Math.max(0.4, tickerDurationSec * 0.04)) {
    return;
  }
  tickerDurationSec = nextSec;
  track.style.setProperty('--ticker-duration', `${nextSec.toFixed(2)}s`);
}

/** @param {HTMLElement} track */
function observeTickerSize(track) {
  if (tickerSizeObserver || typeof ResizeObserver !== 'function') return;
  tickerSizeObserver = new ResizeObserver(() => {
    const group = /** @type {HTMLElement | null} */ (track.querySelector('.ticker-group'));
    if (!group) return;
    const width = group.getBoundingClientRect().width;
    if (width < 40) return;
    const speedPxPerSec = Math.max(10, Number(getEffectiveTickerSpeed()));
    const smoothFactor = state.tvSmoothMode !== false ? 2 : 1;
    applyTickerDuration(track, (width / speedPxPerSec) * 1000 * smoothFactor);
  });
  tickerSizeObserver.observe(track);
}

/**
 * @typedef {object} TickerCell
 * @property {'market' | 'news' | 'text'} kind
 * @property {string} [label]
 * @property {string} [value]
 * @property {string} [delta]
 * @property {string} [trend]
 * @property {string} [badge]
 * @property {string} [text]
 */

/** @param {string} kind @returns {HTMLElement} */
function createTickerItem(kind) {
  const item = document.createElement('span');
  item.className = 'ticker-item';
  item.dataset.kind = kind;
  if (kind === 'market') {
    const label = document.createElement('span');
    const value = document.createElement('span');
    value.className = 'ticker-val';
    const delta = document.createElement('span');
    delta.className = 'ticker-delta';
    delta.hidden = true;
    item.appendChild(label);
    item.appendChild(value);
    item.appendChild(delta);
  } else if (kind === 'news') {
    const badge = document.createElement('span');
    badge.className = 'ticker-badge';
    const text = document.createElement('span');
    item.appendChild(badge);
    item.appendChild(text);
  } else {
    item.appendChild(document.createElement('span'));
  }
  return item;
}

/**
 * @param {HTMLElement} item
 * @param {TickerCell} cell
 */
function applyTickerCell(item, cell) {
  const parts = item.children;
  if (cell.kind === 'market') {
    setTextIfChanged(/** @type {HTMLElement} */ (parts[0]), cell.label || '');
    setTextIfChanged(/** @type {HTMLElement} */ (parts[1]), cell.value || 'مباشر');
    const deltaEl = /** @type {HTMLElement} */ (parts[2]);
    const nextDelta = cell.delta ? `${cell.trend === 'down' ? '▼' : '▲'} ${cell.delta}` : '';
    setTextIfChanged(deltaEl, nextDelta);
    deltaEl.hidden = !nextDelta;
    const nextClass = `ticker-delta ${cell.trend === 'down' ? 'is-down' : 'is-up'}`;
    if (deltaEl.className !== nextClass) deltaEl.className = nextClass;
    return;
  }
  if (cell.kind === 'news') {
    setTextIfChanged(/** @type {HTMLElement} */ (parts[0]), `[${cell.badge || ''}]`);
    setTextIfChanged(/** @type {HTMLElement} */ (parts[1]), cell.text || '');
    return;
  }
  setTextIfChanged(/** @type {HTMLElement} */ (parts[0]), cell.text || '');
}

/**
 * Update one marquee group **in place**. Replacing the group's innerHTML on every market
 * or news poll destroyed and re-rasterised the animated subtree, which is what made the
 * ticker look like it stopped for a moment and jumped. Only the changed text nodes are
 * written now, so the running animation is never interrupted.
 * @param {HTMLElement} group
 * @param {TickerCell[]} cells
 */
function syncTickerGroup(group, cells) {
  const signature = cells.map((cell) => cell.kind).join('|');
  if (group.dataset.tickerSignature !== signature) {
    group.dataset.tickerSignature = signature;
    // Plain appendChild/innerHTML: `replaceChildren`/`append` need a much newer WebView
    // than several TV sticks ship, and a broken ticker would take the whole bar down.
    group.innerHTML = '';
    for (const cell of cells) {
      group.appendChild(createTickerItem(cell.kind));
      const dot = document.createElement('span');
      dot.className = 'ticker-dot';
      dot.setAttribute('aria-hidden', 'true');
      group.appendChild(dot);
    }
  }
  const items = group.querySelectorAll('.ticker-item');
  for (let i = 0; i < cells.length; i += 1) {
    applyTickerCell(/** @type {HTMLElement} */ (items[i]), cells[i]);
  }
}

function renderMarqueeTicker() {
  const track = document.getElementById('ticker-track');
  if (!track) return;
  if (track.style.animation === 'none') track.style.animation = '';

  const sections = state.tickerSections || DEFAULT_TICKER_SECTIONS;
  /** @type {TickerCell[]} */
  const cells = [];

  if (sections.markets) {
    const marketSource =
      Array.isArray(liveStore.markets) && liveStore.markets.length > 0
        ? liveStore.markets
        : Array.isArray(state.forexItems)
          ? state.forexItems
          : [];
    for (const m of marketSource) {
      cells.push({ kind: 'market', label: m.label, value: m.value, delta: m.delta, trend: m.trend });
    }
  }

  /**
   * @param {string} badge
   * @param {string[]} lines
   */
  const appendNewsSection = (badge, lines) => {
    for (const line of lines.filter(Boolean).slice(0, 5)) {
      cells.push({ kind: 'news', badge, text: line });
    }
  };

  if (sections.localNews) {
    const localItems = getActiveNewsByGroup('localNews').map((/** @type {any} */ i) => i.headline);
    appendNewsSection('محلي', localItems);
  }
  if (sections.worldNews) {
    const worldItems = getActiveNewsByGroup('worldNews').map((/** @type {any} */ i) => i.headline);
    appendNewsSection('عالمي', worldItems);
  }
  if (sections.techNews) {
    const techItems = getActiveNewsByGroup('techNews').map((/** @type {any} */ i) => i.headline);
    appendNewsSection('تقنية', techItems);
  }
  if (sections.sportsNews) {
    const sportsCat = liveStore.newsCategories.find((c) => c.id === 'sports');
    const sportsItems = (sportsCat?.items || []).map((/** @type {any} */ i) => i.headline);
    if (sportsItems.length > 0) appendNewsSection('رياضة', sportsItems);
  }

  if (cells.length === 0) {
    cells.push({
      kind: 'text',
      text: 'اختر قسم محتوى من إعدادات الشريط المتحرك لعرض الأخبار والأسعار المباشرة',
    });
  }

  // Two identical groups make the -50% keyframe loop seamless.
  if (track.querySelectorAll('.ticker-group').length !== 2) {
    track.innerHTML = '';
    for (let i = 0; i < 2; i += 1) {
      const group = document.createElement('div');
      group.className = 'ticker-group';
      if (i === 1) group.setAttribute('aria-hidden', 'true');
      track.appendChild(group);
    }
    observeTickerSize(track);
  }
  track.querySelectorAll('.ticker-group').forEach((group) => {
    syncTickerGroup(/** @type {HTMLElement} */ (group), cells);
  });

  // Continuous scroll with customizable pixels/sec speed using CSS @keyframes tickerScroll.
  const speedPxPerSec = Math.max(10, Number(getEffectiveTickerSpeed()));
  requestAnimationFrame(() => {
    const firstGroup = /** @type {HTMLElement | null} */ (track.querySelector('.ticker-group'));
    if (!firstGroup) return;
    const width = firstGroup.getBoundingClientRect().width;
    if (width < 40) return;
    const smoothFactor = state.tvSmoothMode !== false ? 2 : 1;
    const durationMs = Math.max(8000, (width / speedPxPerSec) * 1000 * smoothFactor);
    applyTickerDuration(track, durationMs);
  });
}

/* ==========================================================================
   Horizontal Inline Tools Strip, Radio Audio, Modals, Screensaver & Toast
   ========================================================================== */

/** @param {string} message */
function showToast(message) {
  const toast = document.getElementById('launch-toast');
  if (!toast) return;
  toast.textContent = message;
  toast.hidden = false;
  if (toastTimer) window.clearTimeout(toastTimer);
  toastTimer = window.setTimeout(() => {
    toast.hidden = true;
  }, 2600);
}

function getAllRadioStations() {
  const loc = getActiveLocation();
  const code = String(loc.countryCode || 'PS').toUpperCase();
  const curatedLocal = LOCAL_RADIO_BY_COUNTRY[code] || [];
  const liveLocal = liveStore.liveLocalRadiosByCountry[code] || [];
  const liveReciters = Array.isArray(liveStore.liveReciters) ? liveStore.liveReciters : [];
  const custom = Array.isArray(state.customRadioStations) ? state.customRadioStations : [];

  const merged = [
    ...RADIO_STATIONS,
    ...curatedLocal,
    ...liveLocal,
    ...QURAN_RECITERS_CATALOG,
    ...liveReciters,
    ...custom,
  ];

  const seenIds = new Set();
  const seenUrls = new Set();
  /** @type {any[]} */
  const out = [];
  for (const st of merged) {
    if (!st || !st.id || !st.streamUrl) continue;
    if (seenIds.has(st.id) || seenUrls.has(st.streamUrl)) continue;
    seenIds.add(st.id);
    seenUrls.add(st.streamUrl);
    out.push(st);
  }
  return out;
}

/**
 * @param {string} countryCode
 * @param {boolean} [openTabAfter]
 */
async function refreshLocalCountryRadios(countryCode, openTabAfter = false) {
  const code = String(countryCode || 'PS').trim().toUpperCase();
  try {
    const stations = await fetchLiveLocalRadios(code);
    if (Array.isArray(stations) && stations.length > 0) {
      liveStore.liveLocalRadiosByCountry[code] = stations;
      if (openTabAfter) {
        state.radioCatalogTab = 'local';
        state.radioSearchQuery = '';
        showToast(`تم جلب ${stations.length} إذاعة محلية مباشرة لـ ${getActiveLocation().countryName}`);
      }
      if (state.modalType === 'settings') openModal('settings');
    } else if (openTabAfter) {
      showToast('الإذاعات المحلية الأساسية جاهزة في القائمة');
    }
  } catch {
    if (openTabAfter) showToast('تعذّر جلب محطات إضافية حالياً');
  }
}

async function loadExpandedQuranReciters() {
  showToast('جاري تحميل قائمة قراء القرآن الكريم المشهورين...');
  try {
    const list = await fetchLiveQuranReciters();
    if (Array.isArray(list) && list.length > 0) {
      liveStore.liveReciters = list;
      state.radioCatalogTab = 'reciters';
      state.radioSearchQuery = '';
      showToast(`تمت إضافة ${list.length} قارئ قرآن مباشر`);
      if (state.modalType === 'settings') openModal('settings');
    } else {
      showToast('تعذّر توسيع القائمة الآن — المحطات المختارة متوفرة');
    }
  } catch {
    showToast('تعذّر الاتصال بخدمة القراء حالياً');
  }
}

function getDaysUntilRamadan() {
  const tz = state.timeZone || Intl.DateTimeFormat().resolvedOptions().timeZone;
  const now = new Date();
  for (let i = 0; i < 420; i += 1) {
    const d = new Date(now.getTime() + i * 86400000);
    const parts = new Intl.DateTimeFormat('en-US', {
      calendar: 'islamic-umalqura',
      timeZone: tz,
      month: 'numeric',
      day: 'numeric',
    }).formatToParts(d);
    const month = Number(parts.find((p) => p.type === 'month')?.value || 0);
    const day = Number(parts.find((p) => p.type === 'day')?.value || 0);
    if (month === 9 && day === 1) return i;
  }
  return null;
}

function updateScreensaverWorshipStatus() {
  const el = document.getElementById('screensaver-worship-status');
  if (!el) return;
  const days = getDaysUntilRamadan();
  if (days === null) {
    el.hidden = true;
    return;
  }
  const label =
    days === 0
      ? 'رمضان كريم'
      : `العد التنازلي لرمضان: ${days} يوم`;
  el.innerHTML = `<span class="ramadan-countdown">${escapePlain(label)}</span>`;
  el.hidden = false;
}

const SILENT_UNLOCK_WAV =
  'data:audio/wav;base64,UklGRigAAABXQVZFZm10IBIAAAABAAEARKwAAIhYAQACABAAAABkYXRhAgAAAAEA';

function getSharedAudioContext() {
  const AudioCtx = window.AudioContext || /** @type {any} */ (window).webkitAudioContext;
  if (!AudioCtx) return null;
  if (!sharedAudioCtx) {
    sharedAudioCtx = new AudioCtx();
  }
  return sharedAudioCtx;
}

let lastUiSoundAt = 0;
let uiSoundAudioEl = null;
function buildUiBeepDataUri() {
  const rate = 22050;
  const seconds = 0.055;
  const total = Math.floor(rate * seconds);
  const bytes = new Uint8Array(44 + total * 2);
  const view = new DataView(bytes.buffer);
  const ascii = (offset, text) => { for (let i = 0; i < text.length; i += 1) bytes[offset + i] = text.charCodeAt(i); };
  ascii(0, 'RIFF'); view.setUint32(4, 36 + total * 2, true);
  ascii(8, 'WAVE'); ascii(12, 'fmt '); view.setUint32(16, 16, true);
  view.setUint16(20, 1, true); view.setUint16(22, 1, true);
  view.setUint32(24, rate, true); view.setUint32(28, rate * 2, true);
  view.setUint16(32, 2, true); view.setUint16(34, 16, true);
  ascii(36, 'data'); view.setUint32(40, total * 2, true);
  for (let i = 0; i < total; i += 1) {
    const t = i / rate;
    // Short soft tick used by TV launchers: a high click over a quiet low body.
    const fadeIn = Math.min(1, t / 0.003);
    const env = fadeIn * Math.exp(-48 * t);
    const tone =
      Math.sin(2 * Math.PI * 1320 * t) * 0.5 +
      Math.sin(2 * Math.PI * 880 * t) * 0.22 +
      Math.sin(2 * Math.PI * 440 * t) * 0.08;
    const sample = Math.max(-1, Math.min(1, tone * env));
    view.setInt16(44 + i * 2, Math.round(sample * 32767), true);
  }
  return `data:audio/wav;base64,${btoa(String.fromCharCode(...bytes))}`;
}
function playUiSound(scope) {
  try {
    if (window.AndroidTV) return;
    if (window.AndroidHome && !IS_MODAL_ACTIVITY) return;
    if (state.uiSoundsEnabled === false) return;
    if (scope === 'menu' && state.uiSoundsMenu === false) return;
    if (scope === 'topbar' && state.uiSoundsTopbar === false) return;
    if (scope === 'apps' && state.uiSoundsApps === false) return;
    const now = Date.now();
    if (now - lastUiSoundAt < 70) return;
    lastUiSoundAt = now;
    if (!uiSoundAudioEl) {
      uiSoundAudioEl = new Audio(buildUiBeepDataUri());
      uiSoundAudioEl.preload = 'auto';
    }
    uiSoundAudioEl.volume = 0.55;
    uiSoundAudioEl.currentTime = 0;
    const p = uiSoundAudioEl.play();
    if (p && typeof p.catch === 'function') p.catch(() => {});
  } catch {
    // ignore
  }
}

/**
 * Unlock HTML5 Audio + WebAudio on the earliest user interaction so scheduled Adhan plays reliably later.
 */
function unlockAudioPlaybackOnce() {
  try {
    const ctx = getSharedAudioContext();
    if (ctx && ctx.state === 'suspended') {
      ctx.resume().catch(() => {});
    }
  } catch {
    // ignore AudioContext resume error
  }

  if (audioAutoplayUnlocked) {
    if (pendingAutoplayPrayer) {
      const pending = pendingAutoplayPrayer;
      pendingAutoplayPrayer = null;
      playAdhanForPrayer(pending.prayerObj, pending.opts || {});
    }
    return;
  }

  const audio = ensureAdhanAudio();
  const dua = ensureAdhanDuaAudio();
  const finishUnlock = () => {
    if (audioAutoplayUnlocked) return;
    audioAutoplayUnlocked = true;
    if (pendingAutoplayPrayer) {
      const pending = pendingAutoplayPrayer;
      pendingAutoplayPrayer = null;
      playAdhanForPrayer(pending.prayerObj, pending.opts || {});
    } else if (state.modalType === 'settings' && state.settingsSection === 'worship') {
      openModal('settings');
    }
  };

  try {
    if (!audio.src && !liveStore.adhanPlaying) {
      audio.muted = true;
      audio.src = SILENT_UNLOCK_WAV;
      const p = audio.play();
      if (p && typeof p.then === 'function') {
        p.then(() => {
          audio.pause();
          audio.currentTime = 0;
          audio.muted = false;
          finishUnlock();
        }).catch(() => {
          audio.muted = false;
        });
      }
    }
    if (!dua.src) {
      dua.muted = true;
      dua.src = SILENT_UNLOCK_WAV;
      const pd = dua.play();
      if (pd && typeof pd.then === 'function') {
        pd.then(() => {
          dua.pause();
          dua.currentTime = 0;
          dua.muted = false;
          finishUnlock();
        }).catch(() => {
          dua.muted = false;
        });
      }
    }
  } catch {
    audio.muted = false;
    dua.muted = false;
  }
}

let chimeAudioEl = null;
let chimeDataUri = '';

/**
 * Short two-tone bell as a WAV data URI. It plays through an <audio> element, which
 * the TV WebView allows without a real touch gesture; WebAudio stays suspended there.
 * @returns {string}
 */
function buildChimeDataUri() {
  if (chimeDataUri) return chimeDataUri;
  const rate = 22050;
  const seconds = 1.2;
  const total = Math.floor(rate * seconds);
  const bytes = new Uint8Array(44 + total * 2);
  const view = new DataView(bytes.buffer);
  const ascii = (offset, text) => {
    for (let i = 0; i < text.length; i += 1) bytes[offset + i] = text.charCodeAt(i);
  };
  ascii(0, 'RIFF');
  view.setUint32(4, 36 + total * 2, true);
  ascii(8, 'WAVE');
  ascii(12, 'fmt ');
  view.setUint32(16, 16, true);
  view.setUint16(20, 1, true);
  view.setUint16(22, 1, true);
  view.setUint32(24, rate, true);
  view.setUint32(28, rate * 2, true);
  view.setUint16(32, 2, true);
  view.setUint16(34, 16, true);
  ascii(36, 'data');
  view.setUint32(40, total * 2, true);
  for (let i = 0; i < total; i += 1) {
    const t = i / rate;
    // Two notes: E6 then A6, each with a soft decay.
    const first = Math.sin(2 * Math.PI * 1318.5 * t) * Math.exp(-6 * t);
    const local = Math.max(0, t - 0.28);
    const second = t < 0.28 ? 0 : Math.sin(2 * Math.PI * 1760 * local) * Math.exp(-6 * local);
    const sample = Math.max(-1, Math.min(1, (first + second) * 0.42));
    view.setInt16(44 + i * 2, Math.round(sample * 32767), true);
  }
  chimeDataUri = `data:audio/wav;base64,${btoa(String.fromCharCode(...bytes))}`;
  return chimeDataUri;
}

function playNotificationChime() {
  try {
    if (!chimeAudioEl) {
      chimeAudioEl = new Audio(buildChimeDataUri());
      chimeAudioEl.preload = 'auto';
    }
    chimeAudioEl.volume = 0.65;
    chimeAudioEl.currentTime = 0;
    const played = chimeAudioEl.play();
    if (played && typeof played.catch === 'function') {
      played.catch(() => playChimeWithWebAudio());
    }
    return;
  } catch {
    // Fall back to the oscillator path below.
  }
  playChimeWithWebAudio();
}

function playChimeWithWebAudio() {
  try {
    const ctx = getSharedAudioContext();
    if (!ctx) return;
    if (ctx.state === 'suspended') {
      ctx.resume().catch(() => {});
    }
    const now = ctx.currentTime;
    const notes = [523.25, 659.25, 783.99];
    notes.forEach((freq, i) => {
      const osc = ctx.createOscillator();
      const gain = ctx.createGain();
      osc.type = 'sine';
      osc.frequency.setValueAtTime(freq, now + i * 0.16);
      gain.gain.setValueAtTime(0.001, now + i * 0.16);
      gain.gain.exponentialRampToValueAtTime(0.14, now + i * 0.16 + 0.04);
      gain.gain.exponentialRampToValueAtTime(0.0001, now + i * 0.16 + 0.55);
      osc.connect(gain);
      gain.connect(ctx.destination);
      osc.start(now + i * 0.16);
      osc.stop(now + i * 0.16 + 0.6);
    });
  } catch {
    // Ignore autoplay restriction before user interaction
  }
}

/**
 * Append an entry to the 10-item persisted Adhan log.
 * @param {{ prayerName: string, scheduledTime: string, cityName: string, modeLabel: string, voiceName: string, statusText: string }} entry
 */
function recordAdhanLog(entry) {
  const loc = getActiveLocation();
  const timeLabel = getFormattedLocalTimeLabel(loc.timeZone);
  const existing = Array.isArray(state.adhanHistoryLog) ? state.adhanHistoryLog : [];
  state.adhanHistoryLog = [
    {
      timeLabel,
      prayerName: entry.prayerName,
      scheduledTime: entry.scheduledTime,
      cityName: entry.cityName,
      modeLabel: entry.modeLabel,
      voiceName: entry.voiceName,
      statusText: entry.statusText,
    },
    ...existing,
  ].slice(0, 10);
  savePreferences();
}

function applyAdhanAudioDucking() {
  if (adhanDuckedActive) return;
  adhanDuckedActive = true;
  const duckLevel = Math.max(0, Math.min(0.5, Number(state.adhanDuckLevel ?? 0.1)));

  if (radioAudio && !radioAudio.paused) {
    savedRadioVolBeforeAdhan = radioAudio.volume;
    if (duckLevel === 0) {
      wasRadioPlayingBeforeAdhan = true;
      radioAudio.pause();
    } else {
      wasRadioPlayingBeforeAdhan = false;
      radioAudio.volume = Math.min(savedRadioVolBeforeAdhan, duckLevel);
    }
  } else {
    wasRadioPlayingBeforeAdhan = false;
  }

  if (mushafAudio && !mushafAudio.paused) {
    savedMushafVolBeforeAdhan = mushafAudio.volume;
    if (duckLevel === 0) {
      wasMushafPlayingBeforeAdhan = true;
      mushafAudio.pause();
    } else {
      wasMushafPlayingBeforeAdhan = false;
      mushafAudio.volume = Math.min(savedMushafVolBeforeAdhan, duckLevel);
    }
  } else {
    wasMushafPlayingBeforeAdhan = false;
  }
}

function restoreAdhanAudioDucking() {
  if (!adhanDuckedActive) return;
  adhanDuckedActive = false;

  if (radioAudio) {
    radioAudio.volume = savedRadioVolBeforeAdhan || Number(state.radioVolume ?? 0.8);
    if (wasRadioPlayingBeforeAdhan) {
      wasRadioPlayingBeforeAdhan = false;
      playRadioStation(state.radioStationId);
    }
  }
  if (mushafAudio) {
    mushafAudio.volume = savedMushafVolBeforeAdhan || 0.85;
    if (wasMushafPlayingBeforeAdhan) {
      wasMushafPlayingBeforeAdhan = false;
      mushafAudio.play().catch(() => {});
    }
  }
}

function hideAdhanBanner() {
  liveStore.adhanBannerVisible = false;
  if (liveStore.activeAdhanBannerTimerId !== null) {
    window.clearTimeout(liveStore.activeAdhanBannerTimerId);
    liveStore.activeAdhanBannerTimerId = null;
  }
  const banner = document.getElementById('adhan-banner');
  if (banner) {
    banner.hidden = true;
    banner.innerHTML = '';
  }
}

/**
 * @param {{ title: string, sub: string, showStopButton?: boolean, showRetryPlayButton?: boolean, autoHideMs?: number }} opts
 */
function showAdhanBanner({
  title,
  sub,
  autoHideMs = 15000,
}) {
  const banner = document.getElementById('adhan-banner');
  if (!banner) return;
  if (liveStore.activeAdhanBannerTimerId !== null) {
    window.clearTimeout(liveStore.activeAdhanBannerTimerId);
    liveStore.activeAdhanBannerTimerId = null;
  }

  liveStore.adhanBannerVisible = true;
  banner.innerHTML = `
    <div class="adhan-banner-body">
      <div class="adhan-banner-title">${escapePlain(title)}</div>
      <div class="adhan-banner-sub">${escapePlain(sub)}</div>
    </div>
  `;
  banner.hidden = false;

  if (autoHideMs > 0) {
    liveStore.activeAdhanBannerTimerId = window.setTimeout(() => {
      hideAdhanBanner();
    }, autoHideMs);
  }
}

function playDuaAfterAdhanIfEnabled() {
  if (!state.adhanDuaEnabled) {
    stopAdhanPlayback(false);
    return;
  }

  const duaAudio = ensureAdhanDuaAudio();
  duaAudio.volume = Math.max(0.1, Math.min(1, Number(state.adhanVolume ?? 0.8)));
  if (duaAudio.src !== ADHAN_DUA_AUDIO_URL) {
    duaAudio.src = ADHAN_DUA_AUDIO_URL;
  }
  duaAudio.currentTime = 0;

  liveStore.adhanPlaying = true;
  liveStore.adhanStatus = 'دعاء بعد الأذان';
  showAdhanBanner({
    title: 'دعاء بعد الأذان',
    sub: ADHAN_DUA_TEXT,
    showStopButton: true,
    autoHideMs: 45000,
  });
  if (state.modalType === 'settings') openModal('settings');

  duaAudio.play().catch(() => {
    stopAdhanPlayback(false);
  });
}

function ensureAdhanDuaAudio() {
  if (adhanDuaAudio) return adhanDuaAudio;
  adhanDuaAudio = new Audio();
  adhanDuaAudio.preload = 'none';
  adhanDuaAudio.addEventListener('ended', () => {
    stopAdhanPlayback(true);
  });
  adhanDuaAudio.addEventListener('error', () => {
    stopAdhanPlayback(false);
  });
  return adhanDuaAudio;
}

function ensureAdhanAudio() {
  if (adhanAudio) return adhanAudio;
  adhanAudio = new Audio();
  adhanAudio.preload = 'auto';

  adhanAudio.addEventListener('playing', () => {
    audioAutoplayUnlocked = true;
    liveStore.adhanPlaying = true;
    liveStore.adhanStatus = activeAdhanUsedFallback
      ? 'يُرفع الأذان (المصدر البديل)'
      : 'يُرفع الأذان الآن';
    if (activeAdhanSessionMeta && !activeAdhanSessionMeta.loggedSuccess) {
      activeAdhanSessionMeta.loggedSuccess = true;
      recordAdhanLog({
        prayerName: activeAdhanSessionMeta.prayerName,
        scheduledTime: activeAdhanSessionMeta.scheduledTime,
        cityName: activeAdhanSessionMeta.cityName,
        modeLabel: activeAdhanSessionMeta.modeLabel,
        voiceName: activeAdhanSessionMeta.voiceName,
        statusText: activeAdhanUsedFallback ? 'تم التشغيل (مصدر بديل)' : 'تم التشغيل بنجاح',
      });
    }
    if (state.modalType === 'settings') openModal('settings');
  });

  adhanAudio.addEventListener('ended', () => {
    if (!liveStore.adhanPlaying) return;
    playDuaAfterAdhanIfEnabled();
  });

  adhanAudio.addEventListener('error', () => {
    if (adhanAudio && adhanAudio.muted) return;
    if (activeAdhanFallbackUrl && !activeAdhanUsedFallback && adhanAudio) {
      activeAdhanUsedFallback = true;
      adhanAudio.src = activeAdhanFallbackUrl;
      adhanAudio.currentTime = 0;
      adhanAudio.play().catch(() => {
        if (activeAdhanSessionMeta) {
          recordAdhanLog({
            prayerName: activeAdhanSessionMeta.prayerName,
            scheduledTime: activeAdhanSessionMeta.scheduledTime,
            cityName: activeAdhanSessionMeta.cityName,
            modeLabel: activeAdhanSessionMeta.modeLabel,
            voiceName: activeAdhanSessionMeta.voiceName,
            statusText: 'تعذّر تحميل الصوت',
          });
        }
        stopAdhanPlayback(false);
      });
      return;
    }

    liveStore.adhanPlaying = false;
    liveStore.adhanStatus = 'تعذّر التشغيل';
    if (liveStore.activeAdhanTimerId !== null) {
      window.clearTimeout(liveStore.activeAdhanTimerId);
      liveStore.activeAdhanTimerId = null;
    }
    restoreAdhanAudioDucking();
    if (activeAdhanSessionMeta && !activeAdhanSessionMeta.loggedError) {
      activeAdhanSessionMeta.loggedError = true;
      recordAdhanLog({
        prayerName: activeAdhanSessionMeta.prayerName,
        scheduledTime: activeAdhanSessionMeta.scheduledTime,
        cityName: activeAdhanSessionMeta.cityName,
        modeLabel: activeAdhanSessionMeta.modeLabel,
        voiceName: activeAdhanSessionMeta.voiceName,
        statusText: 'فشل تحميل الصوت',
      });
    }
    showToast('تعذّر تحميل ملف الأذان — جرّب صوت مؤذن آخر');
    if (state.modalType === 'settings') openModal('settings');
  });

  return adhanAudio;
}

/** @param {boolean} [hideBannerFlag] */
function stopAdhanPlayback(hideBannerFlag = true) {
  liveStore.adhanBannerVisible = false;
  if (liveStore.activeAdhanTimerId !== null) {
    window.clearTimeout(liveStore.activeAdhanTimerId);
    liveStore.activeAdhanTimerId = null;
  }
  if (adhanAudio && !adhanAudio.paused) {
    adhanAudio.pause();
    adhanAudio.currentTime = 0;
  }
  if (adhanDuaAudio && !adhanDuaAudio.paused) {
    adhanDuaAudio.pause();
    adhanDuaAudio.currentTime = 0;
  }
  pendingAutoplayPrayer = null;
  activeAdhanSessionMeta = null;
  liveStore.adhanPlaying = false;
  liveStore.adhanStatus = 'جاهز';
  if (hideBannerFlag) hideAdhanBanner();
  restoreAdhanAudioDucking();
  if (state.modalType === 'settings') openModal('settings');
}

/**
 * Pick primary vs fallback audio URL taking browser OGG Vorbis support into account.
 * @param {{ audioUrl: string, fallbackAudioUrl?: string }} voice
 * @param {HTMLAudioElement} audioEl
 */
function resolveAdhanUrls(voice, audioEl) {
  const primary = String(voice.audioUrl || '').trim();
  const fallback = String(
    voice.fallbackAudioUrl || 'https://archive.org/download/Islamic_Tape-34_uP_bY_mUSLEm/136_uP_bY_mUSLEm.Ettounssi.mp3'
  ).trim();
  const isOgg = /\.(ogg|oga)(\?|$)/i.test(primary);
  if (isOgg && audioEl.canPlayType('audio/ogg; codecs="vorbis"') === '' && fallback) {
    return { primaryUrl: fallback, fallbackUrl: FAMOUS_ADHANS[2]?.audioUrl || fallback };
  }
  return { primaryUrl: primary, fallbackUrl: fallback };
}

/**
 * Warm the adhan audio element a few minutes before the prayer so playback starts
 * the moment the time enters instead of waiting for the remote file to buffer.
 * @param {{ id: string, adhan?: string }} prayerObj
 */
function preloadAdhanAudioForPrayer(prayerObj) {
  if (!prayerObj || liveStore.adhanPlaying) return;
  const key = `${prayerObj.id}:${prayerObj.adhan || ''}`;
  if (preloadedAdhanKey === key) return;
  let voice = FAMOUS_ADHANS.find((a) => a.id === state.selectedAdhanId) || FAMOUS_ADHANS[0];
  if (prayerObj.id === 'fajr') {
    const fajrVoice = FAJR_ADHANS.find((f) => f.id === state.selectedFajrAdhanId);
    if (fajrVoice && fajrVoice.audioUrl) voice = fajrVoice;
  }
  const audio = ensureAdhanAudio();
  const { primaryUrl } = resolveAdhanUrls(voice, audio);
  if (!primaryUrl) return;
  preloadedAdhanKey = key;
  try {
    if (audio.src !== primaryUrl) {
      audio.preload = 'auto';
      audio.src = primaryUrl;
      audio.load();
    }
  } catch {
    // ignore preload errors — playback path still retries normally
  }
}

/**
 * Start the native floating adhan card. It never blocks the test: the web audio
 * and the in-page banner run even when the overlay cannot be drawn.
 * @param {{ id?: string, name?: string, adhan?: string } | null} prayerObj
 * @param {{ shortMode?: boolean, testMode?: boolean }} [opts]
 * @returns {boolean}
 */
function startNativeAthanOverlay(prayerObj, opts = {}) {
  const bridge = /** @type {any} */ (window).AdhanTV;
  if (!bridge) return false;
  const name = prayerObj?.name || prayerObj?.id || '';
  const time = prayerObj?.adhan || '';
  const city = getActiveLocation().cityName || '';
  try {
    if (typeof bridge.startAthanOverlayInfo === 'function') {
      return Boolean(
        bridge.startAthanOverlayInfo(name, time, city, Boolean(opts.shortMode), Boolean(opts.testMode))
      );
    }
    if (typeof bridge.startAthanOverlay === 'function') {
      return Boolean(bridge.startAthanOverlay(name, Boolean(opts.shortMode)));
    }
  } catch {
    // The in-page banner still reports the test.
  }
  return false;
}

/** Open the system page for the "display over other apps" permission. */
function requestAthanOverlayPermission() {
  const bridge = /** @type {any} */ (window).AdhanTV;
  if (!bridge || typeof bridge.requestOverlayPermission !== 'function') {
    showToast('هذه الميزة تحتاج نسخة APK الجديدة.');
    return;
  }
  try {
    const opened = bridge.requestOverlayPermission();
    showToast(
      opened
        ? 'افتح «العرض فوق التطبيقات» وامنحه ثم عُد. إن ظهرت معلومات التطبيق فابحث عن الإذن هناك.'
        : 'لم تتوفر صفحة الإذن على هذا الجهاز. افتح معلومات التطبيق وامنح الإذن.'
    );
  } catch {
    showToast('تعذّر فتح صفحة الإذن.');
  }
}

/**
 * @param {{ id: string, name: string, adhan: string }} prayerObj
 * @param {{ isTest?: boolean, forceFajrVoice?: boolean, modeOverride?: string, forcePlay?: boolean }} [opts]
 */
function playAdhanForPrayer(prayerObj, opts = {}) {
  const isTest = Boolean(opts.isTest);
  const loc = getActiveLocation();

  const generalVoice =
    FAMOUS_ADHANS.find((a) => a.id === state.selectedAdhanId) || FAMOUS_ADHANS[0];
  let voice = generalVoice;
  if (opts.forceFajrVoice || prayerObj.id === 'fajr') {
    const fajrVoice = FAJR_ADHANS.find((f) => f.id === state.selectedFajrAdhanId);
    if (fajrVoice && fajrVoice.audioUrl) {
      voice = fajrVoice;
    }
  }

  const prayerMode =
    opts.modeOverride ||
    (!isTest && state.adhanPrayerModes?.[prayerObj.id]) ||
    (state.adhanPlayMode === 'snippet' ? 'snippet' : 'full');

  const isSnippet = prayerMode === 'snippet' || (prayerMode !== 'full' && state.adhanPlayMode === 'snippet');
  const snippetSec = Number(state.adhanSnippetSeconds ?? 25);
  const modeLabel =
    prayerMode === 'silent'
      ? 'تنبيه صامت'
      : isSnippet
        ? `مقطع (${snippetSec} ث)`
        : 'الأذان كاملاً';

  if (prayerMode === 'silent' && !isTest) {
    showAdhanBanner({
      title: `حان الآن موعد صلاة ${prayerObj.name} · ${loc.cityName}`,
      sub: `تنبيه صامت · ${prayerObj.adhan}`,
      showStopButton: false,
      autoHideMs: 30000,
    });
    recordAdhanLog({
      prayerName: prayerObj.name,
      scheduledTime: prayerObj.adhan,
      cityName: loc.cityName,
      modeLabel: 'تنبيه صامت',
      voiceName: voice.name,
      statusText: 'تنبيه صامت',
    });
    return;
  }

  // Auto-play is now the only mode: the adhan starts by itself at prayer time.
  // The play button only appears if the browser blocked autoplay below.

  if (liveStore.activeAdhanTimerId !== null) {
    window.clearTimeout(liveStore.activeAdhanTimerId);
    liveStore.activeAdhanTimerId = null;
  }

  applyAdhanAudioDucking();

  const audio = ensureAdhanAudio();
  if (adhanDuaAudio && !adhanDuaAudio.paused) {
    adhanDuaAudio.pause();
    adhanDuaAudio.currentTime = 0;
  }

  const { primaryUrl, fallbackUrl } = resolveAdhanUrls(voice, audio);
  activeAdhanFallbackUrl = fallbackUrl;
  activeAdhanUsedFallback = false;
  activeAdhanSessionMeta = {
    prayerName: isTest ? `تجربة · ${prayerObj.name}` : prayerObj.name,
    scheduledTime: prayerObj.adhan,
    cityName: loc.cityName,
    modeLabel,
    voiceName: voice.name,
    loggedSuccess: false,
    loggedError: false,
  };

  audio.muted = false;
  if (audio.src !== primaryUrl) {
    audio.src = primaryUrl;
  }
  audio.currentTime = 0;
  audio.volume = Math.max(0.1, Math.min(1, Number(state.adhanVolume ?? 0.8)));

  // Mirror the adhan on the native overlay (SaudiTV-style) when running in the wrapper.
  // Tests call the overlay themselves with testMode so the volume is not ducked.
  if (!isTest) {
    startNativeAthanOverlay(prayerObj);
  }

  liveStore.adhanPlaying = true;
  liveStore.adhanStatus = isSnippet ? `مقطع (${snippetSec} ث)` : 'أذان كامل';
  pendingAutoplayPrayer = null;

  const titlePrefix = isTest ? 'تجربة الأذان' : `حان الآن موعد أذان ${prayerObj.name}`;
  showAdhanBanner({
    title: `${titlePrefix} · ${loc.cityName}`,
    sub: `${voice.name} (${voice.muezzin}) · ${modeLabel}`,
    showStopButton: true,
    autoHideMs: isSnippet ? (snippetSec + 6) * 1000 : 240000,
  });

  if (isSnippet) {
    liveStore.activeAdhanTimerId = window.setTimeout(() => {
      if (state.adhanDuaEnabled) {
        if (adhanAudio && !adhanAudio.paused) {
          adhanAudio.pause();
          adhanAudio.currentTime = 0;
        }
        playDuaAfterAdhanIfEnabled();
      } else {
        stopAdhanPlayback(true);
      }
    }, snippetSec * 1000);
  }

  audio.play().catch(() => {
    if (liveStore.activeAdhanTimerId !== null) {
      window.clearTimeout(liveStore.activeAdhanTimerId);
      liveStore.activeAdhanTimerId = null;
    }
    liveStore.adhanPlaying = false;
    liveStore.adhanStatus = 'بانتظار التفاعل';
    pendingAutoplayPrayer = { prayerObj, opts };
    playNotificationChime();
    recordAdhanLog({
      prayerName: activeAdhanSessionMeta.prayerName,
      scheduledTime: prayerObj.adhan,
      cityName: loc.cityName,
      modeLabel,
      voiceName: voice.name,
      statusText: 'حُظر التشغيل التلقائي — اضغط لتشغيله',
    });
    showAdhanBanner({
      title: `حان الآن موعد أذان ${prayerObj.name} · ${loc.cityName}`,
      sub: `اضغط «تشغيل الأذان الآن» للسماع (${voice.name})`,
      showStopButton: false,
      showRetryPlayButton: true,
      autoHideMs: 180000,
    });
    if (state.modalType === 'settings') openModal('settings');
  });

  if (state.modalType === 'settings') openModal('settings');
}

/** Smart reminder notifications measure lead time against 09:00 local on the event day. */
const NOTIF_EVENT_HOUR = 9;

/** @param {number} hour24 */
function isWithinQuietHours(hour24) {
  if (!state.notifQuietEnabled) return false;
  const start = Number(state.notifQuietStart ?? 23);
  const end = Number(state.notifQuietEnd ?? 7);
  if (start === end) return false;
  return start < end ? hour24 >= start && hour24 < end : hour24 >= start || hour24 < end;
}

/** Every upcoming occasion the launcher is allowed to notify about. */
function buildNotificationCandidates() {
  const loc = getActiveLocation();
  const tz = loc.timeZone;
  /** @type {Array<{ key: string, label: string, dateLabel: string, daysLeft: number }>} */
  const items = [];

  if (state.notifBirthdays !== false) {
    getUpcomingBirthdays(state.birthdays || [], tz).forEach((b) => {
      items.push({
        key: `bd:${b.id}`,
        label: b.type === 'memorial' ? `🕯️ ذكرى وفاة ${b.name}` : `عيد ميلاد ${b.name}`,
        dateLabel: b.yearsLabel ? `${b.dateLabel} · ${b.yearsLabel}` : b.dateLabel,
        daysLeft: b.daysLeft,
      });
    });
  }
  if (state.notifNational !== false) {
    getUpcomingNationalEvents(loc.countryCode, loc.countryName, tz).forEach((ev) => {
      items.push({
        key: `national:${ev.id}`,
        label: ev.name,
        dateLabel: ev.gregDateLabel,
        daysLeft: ev.daysLeft,
      });
    });
  }
  if (state.notifGlobal !== false) {
    getUpcomingGlobalEvents(tz).forEach((ev) => {
      items.push({
        key: `global:${ev.id}`,
        label: ev.name,
        dateLabel: ev.gregDateLabel,
        daysLeft: ev.daysLeft,
      });
    });
  }
  if (state.notifIslamic !== false) {
    getUpcomingIslamicEvents(tz).forEach((ev) => {
      items.push({
        key: `islamic:${ev.id}`,
        label: ev.name,
        dateLabel: ev.gregDateLabel,
        daysLeft: ev.daysLeft,
      });
    });
  }
  return items;
}

/**
 * Fire the scheduled reminder banner once its lead window opens, repeating it up to
 * the configured number of times with the configured gap between attempts.
 */
function checkSmartNotifications() {
  if (state.notificationsEnabled === false) return;
  const loc = getActiveLocation();
  const { hour24, minute, ymd } = getNowPartsInTimeZone(loc.timeZone);
  if (isWithinQuietHours(hour24)) return;

  // 1. Daily digest for pending tasks and notes
  if (state.notifTasks !== false) {
    const dailyKey = `${ymd}:tasks`;
    const targetHour = Number(state.notifTasksReminderHour ?? 20);
    if (hour24 === targetHour && liveStore.notifLastDailyKey !== dailyKey) {
      const pending = (Array.isArray(state.notesTasks) ? state.notesTasks : []).filter(
        (/** @type {any} */ n) => n && n.done !== true
      );
      if (pending.length > 0) {
        liveStore.notifLastDailyKey = dailyKey;
        const preview = pending
          .slice(0, 2)
          .map((/** @type {any} */ n) => String(n.text || '').trim())
          .filter(Boolean)
          .join(' · ');
        showAdhanBanner({
          title: `تذكير المهام والملاحظات · ${pending.length} عنصر معلّق`,
          sub: pending.length > 2 ? `${preview} …` : preview,
          showStopButton: false,
          autoHideMs: 16000,
        });
        if (state.notifSound) playNotificationChime();
      }
    }
  }

  // 2. Event reminders inside the configured lead window (days + hours)
  const leadTotalHours = Number(state.notifLeadDays ?? 1) * 24 + Number(state.notifLeadHours ?? 0);
  const repeatCount = Math.max(1, Number(state.notifRepeatCount ?? 2));
  const repeatGapMs = Math.max(1, Number(state.notifRepeatEveryMinutes ?? 30)) * 60000;
  const nowMs = Date.now();
  const hourFraction = hour24 + minute / 60;

  const due = buildNotificationCandidates()
    .map((item) => ({ ...item, hoursUntil: item.daysLeft * 24 + NOTIF_EVENT_HOUR - hourFraction }))
    .filter((item) => item.hoursUntil >= 0 && item.hoursUntil <= leadTotalHours)
    .sort((a, b) => a.hoursUntil - b.hoursUntil);

  for (const item of due) {
    const previous = liveStore.notifRuns[item.key];
    if (previous && (previous.count >= repeatCount || nowMs - previous.lastAt < repeatGapMs)) {
      continue;
    }
    liveStore.notifRuns[item.key] = {
      count: (previous ? previous.count : 0) + 1,
      lastAt: nowMs,
    };
    const remainingLabel =
      item.hoursUntil >= 24
        ? `${Math.max(1, Math.round(item.hoursUntil / 24))} يوم`
        : item.hoursUntil >= 1
          ? `${Math.round(item.hoursUntil)} ساعة`
          : `${Math.max(1, Math.round(item.hoursUntil * 60))} دقيقة`;
    showAdhanBanner({
      title: `تذكير: ${item.label}`,
      sub: `${item.dateLabel} · الموعد بعد ${remainingLabel}`,
      showStopButton: false,
      autoHideMs: 18000,
    });
    if (state.notifSound) playNotificationChime();
    // One banner at a time keeps the top strip readable.
    break;
  }
}

/** Show a banner using the current reminder preferences (used by the settings test button). */
function showNotificationPreview() {
  const leadDays = Number(state.notifLeadDays ?? 1);
  const leadHours = Number(state.notifLeadHours ?? 0);
  const repeat = Math.max(1, Number(state.notifRepeatCount ?? 2));
  const gap = Number(state.notifRepeatEveryMinutes ?? 30);
  showAdhanBanner({
    title: 'تجربة إشعار · تذكير قادم',
    sub: `سيظهر قبل الحدث بـ ${leadDays} يوم و ${leadHours} ساعة · يُكرَّر ${repeat} مرة كل ${gap} دقيقة`,
    showStopButton: false,
    autoHideMs: 16000,
  });
  if (state.notifSound) playNotificationChime();
}

function checkAdhanSchedule() {
  const loc = getActiveLocation();
  const country = (typeof getCountryByCode === 'function') ? getCountryByCode(loc.countryCode || 'PS') : null;
  const resolvedTz =
    loc.timeZone && String(loc.timeZone) !== 'auto'
      ? String(loc.timeZone)
      : String(country?.timeZone || 'Asia/Hebron');
  const city = getCityData();
  const { hour24, minute, ymd } = getNowPartsInTimeZone(resolvedTz);
  const nowMinutes = hour24 * 60 + minute;

  // Refresh Aladhan prayer timetable automatically if clock crossed midnight in location timezone
  if (lastPrayerFetchYmd && ymd !== lastPrayerFetchYmd) {
    lastPrayerFetchYmd = ymd;
    refreshCityLiveFeeds(loc);
  }

  const cityKey = getLocationCacheKey(loc);
  const prevState = lastAdhanMinuteByCity[cityKey];
  const prevMinute =
    prevState && prevState.ymd === ymd
      ? prevState.minute
      : nowMinutes > 0
        ? nowMinutes - 1
        : 0;
  lastAdhanMinuteByCity[cityKey] = { ymd, minute: nowMinutes };

  const scope = state.adhanEnabled === false ? 'off' : state.adhanScope || 'both';
  if (scope === 'off') return;

  const allowedIds = ['fajr', 'dhuhr', 'asr', 'maghrib', 'isha'];
  const prayerConf =
    state.adhanPrayers && typeof state.adhanPrayers === 'object' ? state.adhanPrayers : {};
  const prayerModes =
    state.adhanPrayerModes && typeof state.adhanPrayerModes === 'object'
      ? state.adhanPrayerModes
      : {};

  const prayers = Array.isArray(city?.prayers) ? city.prayers : [];
  for (const p of prayers) {
    if (!allowedIds.includes(p.id)) continue;
    const pMode = prayerModes[p.id] || (prayerConf[p.id] === false ? 'off' : 'full');
    if (pMode === 'off') continue;

    // Preload the adhan file shortly before the prayer so it starts on time.
    if (nowMinutes < p.minutes && p.minutes - nowMinutes <= 6) {
      preloadAdhanAudioForPrayer(p);
    }

    // 1. Pre-Adhan Reminder Notification
    if (state.adhanReminderEnabled) {
      const remMin = Number(state.adhanReminderMinutes ?? 10);
      const targetRemMinute = p.minutes - remMin;
      const crossedReminder =
        nowMinutes === targetRemMinute ||
        (prevMinute < targetRemMinute && nowMinutes >= targetRemMinute && nowMinutes < p.minutes);
      if (crossedReminder) {
        const remKey = `${ymd}:${cityKey}:${p.id}:rem:${remMin}`;
        if (liveStore.lastTriggeredReminderKey !== remKey) {
          liveStore.lastTriggeredReminderKey = remKey;
          if (state.adhanReminderSound) playNotificationChime();
          const remainingNow = Math.max(1, p.minutes - nowMinutes);
          showAdhanBanner({
            title: `تذكير قبل الأذان · اقتربت صلاة ${p.name}`,
            sub: `المتبقي ${remainingNow} دقيقة (${p.adhan}) حسب توقيت ${loc.cityName} · ${loc.countryName}`,
            showStopButton: false,
            autoHideMs: 14000,
          });
        }
      }
    }

    // 2. Exact Adhan Time Trigger (handles timer sleep/throttle up to +2 minutes cleanly)
    const crossedExact =
      nowMinutes === p.minutes ||
      (prevMinute < p.minutes && nowMinutes >= p.minutes && nowMinutes <= p.minutes + 2);
    if (crossedExact) {
      const scopeMatches =
        scope === 'both' ||
        (scope === 'screensaver' && Boolean(state.screensaver)) ||
        (scope === 'main' && !state.screensaver);
      const adhanKey = `${ymd}:${cityKey}:${p.id}`;
      if (liveStore.lastTriggeredAdhanKey !== adhanKey) {
        liveStore.lastTriggeredAdhanKey = adhanKey;
        if (!scopeMatches) {
          recordAdhanLog({
            prayerName: p.name,
            scheduledTime: p.adhan,
            cityName: loc.cityName,
            modeLabel: scope === 'screensaver' ? 'شاشة التوقف فقط' : 'الرئيسية فقط',
            voiceName: '—',
            statusText: 'متخطى (خارج النطاق المختار)',
          });
          continue;
        }
        playAdhanForPrayer(p, { isTest: false, modeOverride: pMode });
      }
    }
  }
}

function ensureRadioAudio() {
  if (radioAudio) return radioAudio;
  radioAudio = new Audio();
  radioAudio.preload = 'none';
  radioAudio.volume = state.radioVolume ?? 0.8;

  radioAudio.addEventListener('playing', () => {
    state.radioPlaying = true;
    radioStatusText = 'يبث الآن';
    renderToolsInlineBar(false);
    updateScreensaverWorshipStatus();
    if (state.modalType === 'radio' || state.modalType === 'settings') openModal(state.modalType);
  });
  radioAudio.addEventListener('waiting', () => {
    radioStatusText = 'جاري التحميل...';
    if (state.modalType === 'radio' || state.modalType === 'settings') openModal(state.modalType);
  });
  radioAudio.addEventListener('pause', () => {
    state.radioPlaying = false;
    radioStatusText = 'متوقف';
    renderToolsInlineBar(false);
    updateScreensaverWorshipStatus();
    if (state.modalType === 'radio' || state.modalType === 'settings') openModal(state.modalType);
  });
  radioAudio.addEventListener('error', () => {
    state.radioPlaying = false;
    radioStatusText = 'تعذّر الاتصال بالبث';
    renderToolsInlineBar(false);
    updateScreensaverWorshipStatus();
    showToast('تعذّر تشغيل البث المباشر حالياً — جرّب محطة أخرى');
    if (state.modalType === 'radio' || state.modalType === 'settings') openModal(state.modalType);
  });
  return radioAudio;
}

/** @param {string} stationId */
function playRadioStation(stationId) {
  const all = getAllRadioStations();
  const station = all.find((s) => s.id === stationId) || RADIO_STATIONS[0];
  state.radioStationId = station.id;
  savePreferences();
  if (window.AndroidTV && typeof window.AndroidTV.startRadio === 'function') {
    try {
      window.AndroidTV.startRadio(station.id, station.streamUrl || '');
      radioStatusText = 'جاري الاتصال...';
      state.radioPlaying = true;
      renderToolsInlineBar(false);
      updateScreensaverWorshipStatus();
      return;
    } catch (e) {}
  }
  const audio = ensureRadioAudio();
  if (audio.src !== station.streamUrl) {
    audio.src = station.streamUrl;
  }
  audio.volume = state.radioVolume ?? 0.8;
  radioStatusText = 'جاري الاتصال...';
  state.radioPlaying = true;
  renderToolsInlineBar(false);
  updateScreensaverWorshipStatus();
  audio.play().catch(() => {
    state.radioPlaying = false;
    radioStatusText = 'اضغط تشغيل لبدء البث';
    renderToolsInlineBar(false);
    updateScreensaverWorshipStatus();
  });
}

function toggleRadioPlayback() {
  if (
    window.AndroidTV &&
    typeof window.AndroidTV.startRadio === 'function' &&
    typeof window.AndroidTV.stopRadio === 'function'
  ) {
    if (state.radioPlaying) {
      try { window.AndroidTV.stopRadio(); } catch (e) {}
      state.radioPlaying = false;
      radioStatusText = 'متوقف';
      renderToolsInlineBar(false);
      updateScreensaverWorshipStatus();
      showToast('تم إيقاف الإذاعة');
    } else {
      if (state.radioPlaybackScope === 'off') {
        state.radioPlaybackScope = 'both';
        savePreferences();
      }
      const station =
        getAllRadioStations().find((s) => s.id === state.radioStationId) || RADIO_STATIONS[0];
      playRadioStation(station.id);
      showToast(`جاري تشغيل: ${station.name}`);
    }
    return;
  }
  const audio = ensureRadioAudio();
  if (state.radioPlaying && !audio.paused) {
    wasPlayingMainBeforeScreensaver = false;
    audio.pause();
    showToast('تم إيقاف الإذاعة');
  } else {
    if (state.radioPlaybackScope === 'off') {
      state.radioPlaybackScope = 'both';
      savePreferences();
    }
    const station =
      getAllRadioStations().find((s) => s.id === state.radioStationId) || RADIO_STATIONS[0];
    playRadioStation(station.id);
    showToast(`جاري تشغيل: ${station.name}`);
  }
}

/** @param {number} totalSeconds */
function formatMushafClock(totalSeconds) {
  const sec = Math.max(0, Math.floor(Number(totalSeconds) || 0));
  const hrs = Math.floor(sec / 3600);
  const mins = Math.floor((sec % 3600) / 60);
  const rem = sec % 60;
  if (hrs > 0) {
    return `${hrs}:${String(mins).padStart(2, '0')}:${String(rem).padStart(2, '0')}`;
  }
  return `${String(mins).padStart(2, '0')}:${String(rem).padStart(2, '0')}`;
}

function updateMushafPlayerUiDom() {
  const rangeEl = /** @type {HTMLInputElement | null} */ (document.getElementById('mushaf-progress-range'));
  const timeEl = document.getElementById('mushaf-time-label');
  if (rangeEl) {
    if (mushafDuration > 0) {
      rangeEl.disabled = false;
      rangeEl.max = String(Math.ceil(mushafDuration));
      rangeEl.value = String(Math.min(Math.ceil(mushafDuration), Math.floor(mushafCurrentTime)));
    } else {
      rangeEl.disabled = true;
      rangeEl.value = '0';
    }
  }
  if (timeEl) {
    timeEl.textContent = `${formatMushafClock(mushafCurrentTime)} / ${
      mushafDuration > 0 ? formatMushafClock(mushafDuration) : '--:--'
    }`;
  }
}

function ensureMushafAudio() {
  if (mushafAudio) return mushafAudio;
  mushafAudio = new Audio();
  mushafAudio.preload = 'metadata';

  mushafAudio.addEventListener('loadedmetadata', () => {
    mushafDuration = Number.isFinite(mushafAudio?.duration) ? Number(mushafAudio?.duration) : 0;
    updateMushafPlayerUiDom();
  });

  mushafAudio.addEventListener('timeupdate', () => {
    mushafCurrentTime = Number(mushafAudio?.currentTime || 0);
    mushafDuration = Number.isFinite(mushafAudio?.duration) ? Number(mushafAudio?.duration) : mushafDuration;
    updateMushafPlayerUiDom();
  });

  mushafAudio.addEventListener('playing', () => {
    mushafAudioPlaying = true;
    mushafAudioStatus = 'يتلو الآن';
    if (state.modalType === 'mushaf') openModal('mushaf');
  });

  mushafAudio.addEventListener('waiting', () => {
    mushafAudioStatus = 'جاري التحميل...';
  });

  mushafAudio.addEventListener('pause', () => {
    mushafAudioPlaying = false;
    if (mushafAudioStatus === 'يتلو الآن') mushafAudioStatus = 'متوقف مؤقتاً';
    if (state.modalType === 'mushaf') openModal('mushaf');
  });

  mushafAudio.addEventListener('ended', () => {
    mushafAudioPlaying = false;
    mushafCurrentTime = 0;
    const curNum = Number(state.activeSurahNum || 1);
    if (state.mushafAutoNext !== false && curNum < 114) {
      const nextNum = curNum + 1;
      selectMushafSurah(nextNum, true);
    } else {
      mushafAudioStatus = 'اكتملت السورة';
      if (state.modalType === 'mushaf') openModal('mushaf');
    }
  });

  mushafAudio.addEventListener('error', () => {
    mushafAudioPlaying = false;
    mushafAudioStatus = 'تعذّر التحميل';
    showToast('تعذّر تشغيل تلاوة السورة بهذا القارئ — جرّب قارئاً آخر');
    if (state.modalType === 'mushaf') openModal('mushaf');
  });

  return mushafAudio;
}

/**
 * @param {number} surahNumber
 * @param {string} [reciterId]
 */
function playMushafSurahAudio(surahNumber, reciterId) {
  const reciter =
    QURAN_AUDIO_RECITERS.find((r) => r.id === (reciterId || state.mushafReciterId)) ||
    QURAN_AUDIO_RECITERS[0];
  state.mushafReciterId = reciter.id;

  // Pause radio or adhan if playing so audio streams never overlap
  if (radioAudio && state.radioPlaying && !radioAudio.paused) {
    radioAudio.pause();
  }
  if (liveStore.adhanPlaying) {
    stopAdhanPlayback(true);
  }

  const padded = String(Math.max(1, Math.min(114, Number(surahNumber) || 1))).padStart(3, '0');
  const streamUrl = `${reciter.baseUrl}/${padded}.mp3`;
  const audio = ensureMushafAudio();
  if (audio.src !== streamUrl) {
    mushafCurrentTime = 0;
    mushafDuration = 0;
    audio.src = streamUrl;
  }
  audio.volume = Math.max(0.25, Math.min(1, Number(state.radioVolume ?? 0.85)));
  mushafAudioStatus = 'جاري الاتصال...';
  mushafAudioPlaying = true;
  savePreferences();
  audio.play().catch(() => {
    mushafAudioPlaying = false;
    mushafAudioStatus = 'اضغط تشغيل';
    if (state.modalType === 'mushaf') openModal('mushaf');
  });
}

function toggleMushafAudio() {
  const audio = ensureMushafAudio();
  if (mushafAudioPlaying && !audio.paused) {
    audio.pause();
  } else {
    playMushafSurahAudio(Number(state.activeSurahNum || 1), state.mushafReciterId);
  }
}

/**
 * @param {number} surahNumber
 * @param {boolean} [autoPlayAudio]
 */
async function selectMushafSurah(surahNumber, autoPlayAudio = false) {
  const clamped = Math.max(1, Math.min(114, Number(surahNumber) || 1));
  const shouldKeepPlaying = autoPlayAudio || mushafAudioPlaying;
  state.activeSurahNum = clamped;
  state.mushafBookmarkSurah = clamped;
  state.mushafBookmarkAyah = 1;
  state.mushafSelectedAyah = null;
  mushafCurrentTime = 0;
  mushafDuration = 0;
  savePreferences();
  if (state.modalType === 'mushaf') openModal('mushaf');
  if (shouldKeepPlaying) {
    playMushafSurahAudio(clamped, state.mushafReciterId);
  }
  if (!surahCache[clamped]) {
    try {
      const localSurah = await fetchLocalSurah(clamped);
      surahCache[clamped] = localSurah;
      if (state.modalType === 'mushaf' && Number(state.activeSurahNum) === clamped) {
        openModal('mushaf');
      }
    } catch {
      try {
        const liveSurah = await fetchLiveSurah(clamped);
        surahCache[clamped] = liveSurah;
        if (state.modalType === 'mushaf' && Number(state.activeSurahNum) === clamped) {
          openModal('mushaf');
        }
      } catch {
        // Keep offline fallback verses smoothly
      }
    }
  }
}

function getMergedHadithList() {
  const liveEntries = liveStore.sacredItems
    .filter((s) => s.hadith)
    .map((s, idx) => ({
      id: `live-h-${idx}`,
      topic: 'الحديث اليومي',
      sourceGroup: 'الموسوعة',
      title: 'حديث نبوي مختار',
      hadith: s.hadith,
      source: s.hadithSource || 'الموسوعة الحديثية',
      narrator: '',
      sharh: s.hadithSharh || '',
      benefits: [],
    }));
  return [...liveEntries, ...HADITH_COLLECTION];
}

/**
 * Toggle the horizontal inline tool pills right next to the Tools button
 * and focus the first option ('المصحف') automatically when expanded.
 * @param {boolean} [focusFirst]
 */
function renderToolsInlineBar(focusFirst = true) {
  const inlineBar = document.getElementById('tools-inline-bar');
  const toolsBtn = document.getElementById('btn-tools');
  const radioBtn = document.getElementById('tool-btn-radio');
  if (!inlineBar || !toolsBtn) return;

  const isExpanded = Boolean(state.toolsOpen || state.toolsPinnedOpen);
  const visibleToolPills = Array.from(inlineBar.querySelectorAll('.tools-inline-pill')).filter(
    (node) => !(/** @type {HTMLElement} */ (node)).hidden
  );

  toolsBtn.setAttribute('aria-expanded', isExpanded ? 'true' : 'false');
  toolsBtn.classList.toggle('is-tools-active', isExpanded);
  if (radioBtn) {
    radioBtn.classList.toggle('is-playing', Boolean(state.radioPlaying));
    const lbl = radioBtn.querySelector('.pill-label');
    if (lbl) {
      lbl.textContent = state.radioPlaying ? 'إيقاف الإذاعة' : 'إذاعة';
    }
    radioBtn.setAttribute('aria-pressed', state.radioPlaying ? 'true' : 'false');
  }

  if (!isExpanded || visibleToolPills.length === 0) {
    inlineBar.hidden = true;
    return;
  }

  inlineBar.hidden = false;
  if (focusFirst) {
    const firstPill = /** @type {HTMLElement | null} */ (visibleToolPills[0] || null);
    if (firstPill) {
      requestAnimationFrame(() => setFocusElement(firstPill));
    }
  }
}

/** Kept apps-grid markup (detached) so reopening the grid costs nothing. */
/** @type {DocumentFragment | null} */
let appsGridViewCache = null;
let appsGridViewCacheKey = '';
let appsGridViewScrollTop = 0;

/**
 * Everything that changes the apps grid markup. When it stays the same, the kept
 * nodes are reused as they are.
 * @returns {string}
 */
function getAppsGridViewKey() {
  return [
    Array.isArray(liveStore.deviceApps) ? liveStore.deviceApps.length : 0,
    getAllAvailableApps().length,
    (Array.isArray(state.enabledAppIds) ? state.enabledAppIds : []).join(','),
    state.experimentalMode === true ? 'exp' : 'std',
    state.expShowAppNames !== false ? 'names' : 'nonames',
    (Array.isArray(state.expAppHidden) ? state.expAppHidden : []).join(','),
    state.showNavHints !== false ? 'hints' : 'nohints',
  ].join('|');
}

/** @param {string} modalType */
function openModal(modalType) {
  invalidateFocusZoneCache();
  const prevModalType = state.modalType;
  if (prevModalType !== modalType) {
    modalElapsedMs = 0;
  }
  const overlay = document.getElementById('modal-overlay');
  const container = document.getElementById('modal-container');
  if (!overlay || !container) return;
  if (typeof scheduleAnimationTick === 'function') scheduleAnimationTick();
  // Lab readout: how many times the settings window is rebuilt from scratch.
  if (modalType === 'settings' && state.perfLabMode === true) perfLabRecordSettingsRebuild();
  delete container._settingsNavItems;
  delete container._settingsDetailItems;

  // Capture focused control attributes when refreshing the same modal so D-pad focus stays put
  const prevFocusedAction = (prevModalType === modalType && activeFocusEl) ? (activeFocusEl.dataset?.modalAction || '') : '';
  let focusMatchSelector = '';
  if (prevModalType === modalType && activeFocusEl && container.contains(activeFocusEl)) {
    const action = activeFocusEl.dataset.modalAction;
    if (action) {
      const extraAttrs = [
        ['data-idx', activeFocusEl.dataset.idx],
        ['data-city', activeFocusEl.dataset.city],
        ['data-tab-key', activeFocusEl.dataset.tabKey],
        ['data-app-id', activeFocusEl.dataset.appId],
        ['data-item', activeFocusEl.dataset.item],
        ['data-mode', activeFocusEl.dataset.mode],
        ['data-speed', activeFocusEl.dataset.speed],
        ['data-sec', activeFocusEl.dataset.sec],
        ['data-veil', activeFocusEl.dataset.veil],
        ['data-dim', activeFocusEl.dataset.dim],
        ['data-alpha', activeFocusEl.dataset.alpha],
        ['data-group', activeFocusEl.dataset.group],
        ['data-btn-id', activeFocusEl.dataset.btnId],
        ['data-dir', activeFocusEl.dataset.dir],
        ['data-source-id', activeFocusEl.dataset.sourceId],
        ['data-note-id', activeFocusEl.dataset.noteId],
        ['data-bd-id', activeFocusEl.dataset.bdId],
        ['data-team', activeFocusEl.dataset.team],
        ['data-league', activeFocusEl.dataset.league],
        ['data-surah-num', activeFocusEl.dataset.surahNum],
        ['data-ayah-num', activeFocusEl.dataset.ayahNum],
        ['data-hadith-id', activeFocusEl.dataset.hadithId],
        ['data-station-id', activeFocusEl.dataset.stationId],
        ['data-dhikr-id', activeFocusEl.dataset.dhikrId],
        ['data-min', activeFocusEl.dataset.min],
        ['data-style', activeFocusEl.dataset.style],
        ['data-numerals', activeFocusEl.dataset.numerals],
        ['data-color-hex', activeFocusEl.dataset.colorHex],
        ['data-modal-id', activeFocusEl.dataset.modalId],
        ['data-slot-idx', activeFocusEl.dataset.slotIdx],
        ['data-section', activeFocusEl.dataset.section],
        ['data-item-id', activeFocusEl.dataset.itemId],
        ['data-shape', activeFocusEl.dataset.shape],
        ['data-glow', activeFocusEl.dataset.glow],
        ['data-font-id', activeFocusEl.dataset.fontId],
        ['data-weight', activeFocusEl.dataset.weight],
        ['data-scope', activeFocusEl.dataset.scope],
        ['data-tab', activeFocusEl.dataset.tab],
        ['data-prayer-id', activeFocusEl.dataset.prayerId],
        ['data-adhan-id', activeFocusEl.dataset.adhanId],
        ['data-subpanel', activeFocusEl.dataset.subpanel],
        ['data-method-id', activeFocusEl.dataset.methodId],
        ['data-delta', activeFocusEl.dataset.delta],
        ['data-pct', activeFocusEl.dataset.pct],
        ['data-flag', activeFocusEl.dataset.flag],
        ['data-key', activeFocusEl.dataset.key],
        ['data-value', activeFocusEl.dataset.value],
      ]
        .filter(([, v]) => v !== undefined)
        .map(([k, v]) => `[${k}="${v}"]`)
        .join('');
      focusMatchSelector = `[data-modal-action="${action}"]${extraAttrs}`;
    }
  }

  if (!state.toolsPinnedOpen) {
    state.toolsOpen = false;
    renderToolsInlineBar(false);
  }
  setCardTabsActive(false);
  state.modalType = modalType;
  document.documentElement.classList.toggle('is-settings-open', modalType === 'settings');
  container.classList.toggle(
    'is-mushaf-fullscreen',
    modalType === 'mushaf' && Boolean(state.mushafFullscreen)
  );
  container.classList.toggle('is-compact-menu', modalType === 'app-options');
  overlay.classList.toggle('is-settings-overlay', modalType === 'settings');
  container.classList.toggle('is-settings-modal', modalType === 'settings');
  container.classList.toggle('is-settings-detail', modalType === 'settings' && state.settingsView === 'detail');
  if (modalType === 'settings') {
    container.style.scrollBehavior = 'auto';
  }

  if (modalType === 'apps') {
    const fetchedApps = readDeviceApps();
    if (fetchedApps.length > 0) liveStore.deviceApps = fetchedApps;
    // On a real device, make sure the dock is not empty after the first fetch.
    if (isRealDevice() && fetchedApps.length > 0) ensureDeviceDockDefaults(fetchedApps);
  }

  const activeLoc = getActiveLocation();
  // Preserve scroll position when refreshing the same expanded window, and
  // fade the container in when switching between different expanded windows.
  const preserveScroll = prevModalType === modalType;
  const savedScrollTop = preserveScroll ? container.scrollTop : 0;
  const switchingWindows = Boolean(prevModalType && prevModalType !== modalType);
  // The apps grid is built once and kept. Reopening it puts the same nodes back,
  // so no markup is built and no icon is decoded again.
  const reuseAppsView =
    modalType === 'apps' &&
    Boolean(appsGridViewCache) &&
    appsGridViewCacheKey === getAppsGridViewKey();
  if (switchingWindows) container.classList.add('is-fading');
  if (reuseAppsView && appsGridViewCache) {
    container.replaceChildren(appsGridViewCache);
    appsGridViewCache = null;
    container.scrollTop = appsGridViewScrollTop;
  } else {
    if (modalType === 'apps') appsGridViewCache = null;
    if (!modalsModuleCache) {
      container.innerHTML =
        '<div class="modal-loading-shell" role="status" aria-live="polite">' +
        '<div class="modal-loading-card">جاري فتح النافذة...</div>' +
        '</div>';
      overlay.hidden = false;
      loadModalsModule()
        .then(() => {
          if (state.modalType === modalType) {
            openModal(modalType);
          }
        })
        .catch(() => {
          if (state.modalType === modalType) {
            container.innerHTML =
              '<div class="modal-loading-shell"><div class="modal-loading-card">تعذّر تحميل محتوى النافذة. أعد المحاولة.</div></div>';
          }
        });
      return;
    }
    container.innerHTML = modalsModuleCache.renderModalContent({
    modalType,
    state,
    cityData: getCityData(),
    nextPrayerInfo: getNextPrayerInfo(),
    tabOrder: getActiveTabOrder(),
    newsCategories: liveStore.newsCategories,
    sourceNewsMap: {
      worldNews: getActiveNewsByGroup('worldNews'),
      localNews: getActiveNewsByGroup('localNews'),
      techNews: getActiveNewsByGroup('techNews'),
    },
    leagues: liveStore.leagues,
    matches: liveStore.matches,
    sacredItems: liveStore.sacredItems,
    hadithList: getMergedHadithList(),
    tvApps: getAllAvailableApps(),
    deviceApps: liveStore.deviceApps,
    surahCache,
    mushafAudioPlaying,
    mushafCurrentTime,
    mushafDuration,
    mushafAudioStatus,
    radioStatus: radioStatusText,
    allStations: getAllRadioStations(),
    adhanPlaying: liveStore.adhanPlaying,
    adhanStatus: liveStore.adhanStatus,
    audioAutoplayUnlocked,
    wallpapers: getWallpaperList(),
    wallpaperLoading: liveStore.wallpaperLoading,
    activeLocation: activeLoc,
    localTimeLabel: getFormattedLocalTimeLabel(activeLoc.timeZone),
    markets: liveStore.markets,
    });
  }
  overlay.hidden = false;
  if (preserveScroll && !reuseAppsView) container.scrollTop = savedScrollTop;
  if (switchingWindows) {
    requestAnimationFrame(() => requestAnimationFrame(() => container.classList.remove('is-fading')));
  }
  overlay.classList.toggle('is-app-context-menu', modalType === 'app-options');
  overlay.classList.toggle('is-apps-grid', modalType === 'apps');
  container.classList.toggle('is-apps-modal', modalType === 'apps');
  if (modalType === 'app-options') {
    positionAppContextMenu(container);
  } else {
    container.style.position = '';
    container.style.left = '';
    container.style.top = '';
    container.style.margin = '';
  }

  let restored = focusMatchSelector
    ? /** @type {HTMLElement | null} */ (container.querySelector(focusMatchSelector))
    : null;
  // Fallback: if the exact attribute match failed, try the same action alone so
  // focus does not jump to the top/title of the list.
  if (!restored && prevFocusedAction) {
    restored = /** @type {HTMLElement | null} */ (
      container.querySelector(`[data-modal-action="${prevFocusedAction}"]`)
    );
  }
  // Opening a window must land on the first item at the head of its list (the first
  // section of Settings, the first app of the grid), not on the close button or on a
  // detail control inside the branches.
  const headItem =
    modalType === 'settings'
      ? /** @type {HTMLElement | null} */ (
          container.querySelector('.settings-nav-item.is-active') ||
            container.querySelector('.settings-nav-item') ||
            // Drill-down: land on the heading just left, else the first heading, else
            // the first option inside the open heading. Disabled arrows (the first
            // move-up button of a list) are skipped, or focus falls back to the body.
            container.querySelector('.settings-group-list .focusable.is-last') ||
            firstEnabledFocusable(container, '.settings-group-list .focusable') ||
            firstEnabledFocusable(container, '.settings-inline-body .focusable') ||
            firstEnabledFocusable(container, '.settings-detail-view .focusable')
        )
      : modalType === 'apps'
        ? /** @type {HTMLElement | null} */ (container.querySelector('.apps-drawer-item'))
        : null;
  const firstFocusable =
    restored ||
    headItem ||
    /** @type {HTMLElement | null} */ (
      container.querySelector('.focusable.is-active, .focusable.is-selected, .focusable')
    );
  if (firstFocusable) setFocusElement(firstFocusable);
  // Auto-load-more for the apps grid (virtualization-lite): fetch the next page
  // when the "load more" button scrolls into view, so large grids feel smooth.
  if (modalType === 'apps') {
    const loadMoreBtn = /** @type {HTMLElement | null} */ (
      container.querySelector('[data-modal-action="apps-grid-load-more"]')
    );
    if (loadMoreBtn && typeof IntersectionObserver === 'function') {
      const obs = new IntersectionObserver((entries) => {
        for (const entry of entries) {
          if (entry.isIntersecting) {
            try { loadMoreBtn.click(); } catch (e) { /* ignore */ }
            obs.disconnect();
          }
        }
      });
      obs.observe(loadMoreBtn);
    }
  }
}

/**
 * First focusable inside `root` that can really take focus (skip disabled controls).
 * @param {HTMLElement} root
 * @param {string} selector
 * @returns {HTMLElement | null}
 */
function firstEnabledFocusable(root, selector) {
  return /** @type {HTMLElement | null} */ (
    Array.from(root.querySelectorAll(selector)).find(
      (node) => !(/** @type {any} */ (node).disabled) && node.getClientRects().length > 0
    ) || null
  );
}

function getDefaultHomeFocusElement() {
  if (state.showMainCard !== false) {
    const card = document.getElementById('main-info-card');
    if (card) return card;
  }
  return document.getElementById('btn-adhkar') || document.getElementById('btn-settings');
}

function closeModal() {
  if (IS_MODAL_ACTIVITY && window.AndroidTV && typeof window.AndroidTV.closeModal === 'function') {
    try { savePreferences(); } catch (e) {}
    try { window.AndroidTV.closeModal(); } catch (e) {}
    return;
  }
  invalidateFocusZoneCache();
  if (mushafAudio && !mushafAudio.paused) {
    mushafAudio.pause();
  }
  modalElapsedMs = 0;
  const container = document.getElementById('modal-container');
  // Move the built apps grid aside instead of throwing it away. The next open
  // reuses these same nodes when nothing about the apps changed.
  if (
    state.modalType === 'apps' &&
    container &&
    container.querySelector('.apps-drawer-grid, .apps-empty-state')
  ) {
    appsGridViewScrollTop = container.scrollTop;
    appsGridViewCacheKey = getAppsGridViewKey();
    const kept = document.createDocumentFragment();
    while (container.firstChild) kept.appendChild(container.firstChild);
    appsGridViewCache = kept;
  }
  state.modalType = null;
  if (typeof scheduleAnimationTick === 'function') scheduleAnimationTick();
  if (container) {
    container.classList.remove('is-mushaf-fullscreen', 'is-apps-modal', 'is-settings-modal', 'is-settings-detail');
    container.style.position = '';
    container.style.left = '';
    container.style.top = '';
    container.style.margin = '';
  }
  const overlay = document.getElementById('modal-overlay');
  // Drop the settings-open state first, so the home UI returns while the veil
  // still covers it — avoids a flash of the settings surface.
  document.documentElement.classList.remove('is-settings-open');
  if (overlay) {
    overlay.hidden = true;
    overlay.classList.remove('is-app-context-menu', 'is-apps-grid', 'is-settings-overlay');
  }
  // Restart the frozen home screen once, now that the settings panel is gone.
  updateClockAndDates();
  appMenuAnchor = null;
  if ((!window.AndroidHome || IS_MODAL_ACTIVITY) && !state.screensaver) {
    const fallbackFocus = getDefaultHomeFocusElement();
    if (fallbackFocus) setFocusElement(fallbackFocus);
  }
}

/** @param {boolean} enabled */
function setScreensaver(enabled) {
  state.screensaver = enabled;
  const scope = state.radioPlaybackScope || 'both';
  if (enabled) {
    state.toolsOpen = false;
    renderToolsInlineBar(false);
    closeModal();
    // Never let an element inside the card keep DOM focus in dream mode: focused-card
    // detection pauses the auto-flip and freezes the screensaver card on one tab.
    try {
      if (document.activeElement instanceof HTMLElement) document.activeElement.blur();
    } catch (e) {}
    if (scope === 'screensaver' && !state.radioPlaying) {
      playRadioStation(state.radioStationId);
    } else if (scope === 'main' && state.radioPlaying && radioAudio && !radioAudio.paused) {
      wasPlayingMainBeforeScreensaver = true;
      radioAudio.pause();
    } else if (scope === 'off' && state.radioPlaying && radioAudio && !radioAudio.paused) {
      radioAudio.pause();
    }
  } else {
    if (scope === 'screensaver' && state.radioPlaying && radioAudio && !radioAudio.paused) {
      radioAudio.pause();
    } else if (scope === 'main' && wasPlayingMainBeforeScreensaver) {
      wasPlayingMainBeforeScreensaver = false;
      playRadioStation(state.radioStationId);
    }
  }
  updateScreensaverWorshipStatus();
  applyLayoutVisibilityPrefs();
  const ssEl = document.getElementById('screensaver-overlay');
  const ssBotEl = document.getElementById('screensaver-bottom-ambient');
  const rootEl = document.getElementById('app');
  // Always keep the legacy overlay hidden so the REAL home screen engine
  // (wallpaper, top-left weather capsule, clock, Ramadan countdown, adhkar pill,
  // auto-rotating center card, info bar & ticker) renders identically with OLED drift.
  if (ssEl) ssEl.hidden = true;
  if (ssBotEl) ssBotEl.hidden = true;
  if (rootEl) rootEl.setAttribute('data-screensaver', enabled ? 'true' : 'false');
  applyScreensaverLayout();
  updateClockAndDates();
  renderCompactInfoBar();
  if (enabled) {
    if (screensaverIdleTimer) { clearTimeout(screensaverIdleTimer); screensaverIdleTimer = null; }
  } else {
    scheduleScreensaverIdle();
  }
}

/* ==========================================================================
   TV Remote D-Pad Spatial Navigation
   ========================================================================== */

/**
 * Toggle the card's tab-editing mode. While active, ◄ ► switch the card tabs; leaving
 * the card (or pressing Back) restores plain spatial navigation on the home screen.
 * @param {boolean} active
 */
function setCardTabsActive(active) {
  const card = document.getElementById('main-info-card');
  cardTabsActive = Boolean(active) && Boolean(card);
  if (card) card.classList.toggle('is-tabs-active', cardTabsActive);
  try {
    const shouldRun =
      !homePaused &&
      !document.hidden &&
      state.showMainCard !== false &&
      state.autoRotate &&
      !state.modalType &&
      !cardTabsActive &&
      !isCardFocusInside() &&
      (!state.toolsOpen || state.toolsPinnedOpen);
    syncCardProgress(getCardRotateMs(), shouldRun);
  } catch (e) {}
  if (typeof scheduleAnimationTick === 'function') scheduleAnimationTick();
}

/** @param {HTMLElement | null} el */
function setFocusElement(el) {
  if (!el) return;
  if (el.id !== 'main-info-card') setCardTabsActive(false);
  if (activeFocusEl) activeFocusEl.classList.remove('is-focused');
  activeFocusEl = el;
  el.classList.add('is-focused');
  if ((!window.AndroidHome || IS_MODAL_ACTIVITY || state.modalType) && typeof el.focus === 'function') {
    el.focus({ preventScroll: true });
  }
  if (el.dataset.zone === 'dock' || el.dataset.zone === 'topBar') {
    // Only scroll when the element is actually outside the visible strip, to avoid
    // a forced layout/scroll on every key press. scrollLeft is set directly instead of
    // scrollIntoView(): that call can scroll ancestor boxes too and made the dock look
    // like it jumped on a TV.
    const scroller = el.parentElement;
    if (scroller) {
      const eRect = el.getBoundingClientRect();
      const sRect = scroller.getBoundingClientRect();
      const pad = 6;
      if (eRect.left < sRect.left + pad) {
        scroller.scrollLeft -= sRect.left + pad - eRect.left;
      } else if (eRect.right > sRect.right - pad) {
        scroller.scrollLeft += eRect.right - (sRect.right - pad);
      }
    }
    return;
  }
  // Keep the focused row visible inside a scrollable pane (settings sections/details,
  // hadith list, mushaf sidebar, long modal content). Without this the D-pad can move
  // onto items below the fold while the pane never scrolls, so the end of a list is
  // unreachable on a TV.
  // Sections nest small scrollers (radio stations, tab strips) inside the panel, and the
  // apps grid puts its items inside a transparent panel that does not scroll. Walk every
  // ancestor and reveal the item in each real scroller, otherwise the modal container is
  // never reached and the bottom rows cannot be reached with the D-pad.
  // The scroll-box walk costs one getComputedStyle per ancestor. It is cached per element
  // because a D-pad press must not trigger a full style recalc of the modal tree.
  let scrollers = scrollBoxCache.get(el);
  if (!scrollers) {
    scrollers = [];
    let node = /** @type {HTMLElement | null} */ (el.parentElement);
    while (node && node !== document.body) {
      const style = getComputedStyle(node);
      if (/(auto|scroll|overlay)/.test(style.overflowY)) {
        scrollers.push(node);
      }
      node = node.parentElement;
    }
    scrollBoxCache.set(el, scrollers);
  }
  if (scrollers.length) {
    const margin = 10;
    for (const box of scrollers) {
      if (box.scrollHeight <= box.clientHeight + 1) continue;
      const elRect = el.getBoundingClientRect();
      const scRect = box.getBoundingClientRect();
      if (elRect.top < scRect.top + margin) {
        box.scrollTop -= scRect.top + margin - elRect.top;
      } else if (elRect.bottom > scRect.bottom - margin) {
        box.scrollTop += elRect.bottom - (scRect.bottom - margin);
      }
    }
  }
}

/** @type {Map<string, HTMLElement[]>} */
const focusZoneCache = new Map();

/**
 * Positions measured once per element. Arrow keys reuse them instead of reading the
 * layout of every tile on each press. A position is stored inside its scroll box, so
 * scrolling does not make the numbers wrong.
 * @type {WeakMap<Element, { cont: HTMLElement | null, x: number, y: number, w: number, h: number }>}
 */
let rectMeasureCache = new WeakMap();

/** @type {WeakMap<HTMLElement, HTMLElement[]>} */
let scrollBoxCache = new WeakMap();

function clearRectMeasureCache() {
  rectMeasureCache = new WeakMap();
  scrollBoxCache = new WeakMap();
}

/** Invalidate the cached focusable lists and positions (call after any DOM rebuild). */
function invalidateFocusZoneCache() {
  focusZoneCache.clear();
  clearRectMeasureCache();
}

/** @param {Element} el @returns {HTMLElement | null} */
function nearestScrollBox(el) {
  let node = /** @type {HTMLElement | null} */ (el.parentElement);
  while (node && node !== document.body) {
    const style = getComputedStyle(node);
    if (/(auto|scroll|overlay)/.test(`${style.overflowY} ${style.overflowX}`)) return node;
    node = node.parentElement;
  }
  return null;
}

/** @param {Element} el */
function measureElementRect(el) {
  const hit = rectMeasureCache.get(el);
  if (hit && (!hit.cont || hit.cont.isConnected)) return hit;
  const cont = nearestScrollBox(el);
  const r = el.getBoundingClientRect();
  let x = r.left;
  let y = r.top;
  if (cont) {
    const cr = cont.getBoundingClientRect();
    x = r.left - cr.left + cont.scrollLeft;
    y = r.top - cr.top + cont.scrollTop;
  }
  /** @type {{ cont: HTMLElement | null, x: number, y: number, w: number, h: number }} */
  const rec = { cont, x, y, w: r.width, h: r.height };
  rectMeasureCache.set(el, rec);
  return rec;
}

/** @param {string} zone */
function getZoneElements(zone) {
  // Cache the top bar by default too: it is rebuilt only in applyLayoutVisibilityPrefs,
  // and caching avoids a querySelectorAll + hidden filter on every D-pad press.
  if (!isPerfPackActive() && state.experimentalMode !== true && zone !== 'topBar') {
    return /** @type {HTMLElement[]} */ (
      Array.from(document.querySelectorAll(`.focusable[data-zone="${zone}"]`)).filter(
        (el) => !el.closest('[hidden]')
      )
    );
  }
  let cached = focusZoneCache.get(zone);
  if (!cached) {
    cached = /** @type {HTMLElement[]} */ (
      Array.from(document.querySelectorAll(`.focusable[data-zone="${zone}"]`))
    );
    focusZoneCache.set(zone, cached);
  }
  // Keep the hidden-filter dynamic so a hidden item never leaks into navigation.
  return cached.filter((el) => el.isConnected && !el.closest('[hidden]'));
}

/**
 * Spatial geometric nearest-element lookup inside modals or across launcher zones.
 * @param {HTMLElement[]} candidates
 * @param {HTMLElement} current
 * @param {'ArrowLeft' | 'ArrowRight' | 'ArrowUp' | 'ArrowDown'} dir
 */
function findNearestInDirection(candidates, current, dir) {
  // One scroll-box read per pass, then only cached tile positions are used.
  /** @type {Map<HTMLElement, { left: number, top: number }>} */
  const boxOffsets = new Map();
  /**
   * @param {Element} el
   * @returns {{ left: number, top: number, width: number, height: number }}
   */
  const viewportRect = (el) => {
    const m = measureElementRect(el);
    let left = m.x;
    let top = m.y;
    if (m.cont) {
      let off = boxOffsets.get(m.cont);
      if (!off) {
        const cr = m.cont.getBoundingClientRect();
        off = { left: cr.left - m.cont.scrollLeft, top: cr.top - m.cont.scrollTop };
        boxOffsets.set(m.cont, off);
      }
      left += off.left;
      top += off.top;
    }
    return { left, top, width: m.w, height: m.h };
  };
  const curRect = viewportRect(current);
  const cx = curRect.left + curRect.width / 2;
  const cy = curRect.top + curRect.height / 2;

  let best = null;
  let bestScore = Infinity;

  for (const el of candidates) {
    if (el === current) continue;
    const r = viewportRect(el);
    if (r.width === 0 || r.height === 0) continue;
    const ex = r.left + r.width / 2;
    const ey = r.top + r.height / 2;
    const dx = ex - cx;
    const dy = ey - cy;

    if (dir === 'ArrowLeft' && dx >= -6) continue;
    if (dir === 'ArrowRight' && dx <= 6) continue;
    if (dir === 'ArrowUp' && dy >= -6) continue;
    if (dir === 'ArrowDown' && dy <= 6) continue;

    const primaryDist = dir === 'ArrowLeft' || dir === 'ArrowRight' ? Math.abs(dx) : Math.abs(dy);
    const crossDist = dir === 'ArrowLeft' || dir === 'ArrowRight' ? Math.abs(dy) : Math.abs(dx);
    const score = primaryDist + crossDist * 4;
    if (score < bestScore) {
      bestScore = score;
      best = el;
    }
  }
  return best;
}


/** @param {HTMLElement | null} el */
function handleActionElement(el) {
  if (!el) return;

  const action = el.dataset.action;
  if (action === 'expand-active-tab') {
    const activeOrder = getActiveTabOrder();
    const targetTab = activeOrder[state.activeTabIdx] || 'prayer';
    const hiddenModals = Array.isArray(state.hiddenModalIds) ? state.hiddenModalIds : [];
    if (hiddenModals.includes(targetTab)) {
      showToast('تم إخفاء نافذة التوسعة لهذا القسم من الإعدادات');
      return;
    }
    openModal(targetTab);
    return;
  }
  if (action === 'open-settings') {
    state.settingsView = 'list';
    state.settingsGroupIdx = null;
    state.settingsGroupSec = null;
    openModal('settings');
    return;
  }
  if (action === 'open-search') {
    openSearch();
    return;
  }
  if (action === 'open-apps') {
    openModal('apps');
    return;
  }
  if (action === 'open-tools') {
    if (state.toolsPinnedOpen) {
      const firstVisibleTool = /** @type {HTMLElement | null} */ (
        Array.from(document.querySelectorAll('#tools-inline-bar .tools-inline-pill')).find(
          (node) => !(/** @type {HTMLElement} */ (node)).hidden
        ) || null
      );
      if (firstVisibleTool) setFocusElement(firstVisibleTool);
      return;
    }
    state.toolsOpen = !state.toolsOpen;
    renderToolsInlineBar(true);
    if (!state.toolsOpen) {
      const toolsBtn = document.getElementById('btn-tools');
      if (toolsBtn) setFocusElement(toolsBtn);
    }
    return;
  }
  if (action === 'open-weather-modal') {
    openModal('weather');
    return;
  }
  if (action === 'open-adhkar') {
    openModal('adhkar');
    return;
  }
  if (action === 'launch-app') {
    launchAppById(el.dataset.appId || '');
    showToast(`جاري تشغيل تطبيق ${el.dataset.appName || ''}...`);
    return;
  }

  const toolAction = el.dataset.toolAction;
  if (toolAction === 'open-mushaf') {
    openModal('mushaf');
    selectMushafSurah(state.activeSurahNum || 1);
    return;
  }
  if (toolAction === 'open-hadith') {
    openModal('hadith');
    return;
  }
  if (toolAction === 'open-radio') {
    toggleRadioPlayback();
    return;
  }
  if (toolAction === 'open-device-settings') {
    openModal('device-settings');
    return;
  }

  const modalAction = el.dataset.modalAction;
  if (!modalAction) return;
  if (modalAction === 'close') {
    closeModal();
  } else if (modalAction === 'set-city' && el.dataset.city) {
    applySelectedLocation(buildDefaultLocation(el.dataset.city));
  } else if (modalAction === 'set-catalog-city' && el.dataset.country && el.dataset.cityId) {
    const cMeta = getCountryByCode(el.dataset.country);
    const cityObj = cMeta.cities.find((c) => c.id === el.dataset.cityId) || cMeta.cities[0];
    if (cityObj) {
      applySelectedLocation({
        countryCode: cMeta.code,
        countryName: cMeta.name,
        cityId: cityObj.id,
        cityName: cityObj.name,
        lat: cityObj.lat,
        lon: cityObj.lon,
        timeZone: cityObj.timeZone || cMeta.timeZone,
        method: cMeta.method,
        gl: cMeta.gl,
        ceid: cMeta.ceid,
        source: 'catalog',
      });
    }
  } else if (modalAction === 'open-location-settings') {
    state.draftCountryCode = getActiveLocation().countryCode;
    openSettingsSectionById('location');
  } else if (modalAction === 'detect-device-location') {
    detectPreciseDeviceLocation();
  } else if (modalAction === 'search-location') {
    const input = /** @type {HTMLInputElement | null} */ (
      document.getElementById('location-search-input')
    );
    const query = (input ? input.value : state.locationSearchQuery || '').trim();
    state.locationSearchQuery = query;
    if (!query) {
      showToast('يرجى كتابة اسم المدينة أو المنطقة للبحث');
      input?.focus();
      return;
    }
    runManualLocationSearch(query);
  } else if (modalAction === 'select-searched-location' && el.dataset.resultIdx !== undefined) {
    const idx = Number(el.dataset.resultIdx);
    const picked = Array.isArray(state.locationSearchResults)
      ? state.locationSearchResults[idx]
      : null;
    if (picked) {
      state.locationStatusText = `تم تحديد الموقع بالبحث اليدوي: ${picked.cityName} · ${picked.countryName}`;
      applySelectedLocation({ ...picked, cityId: picked.id, source: 'search' });
    }
  } else if (modalAction === 'set-news-cat') {
    state.newsCategoryIdx = Number(el.dataset.idx || 0);
    state.newsArticleIdx = 0;
    openModal('news');
  } else if (modalAction === 'select-article') {
    state.newsArticleIdx = Number(el.dataset.idx || 0);
    openModal(state.modalType || 'news');
  } else if (modalAction === 'open-card-settings') {
    openSettingsSectionById('card');
  } else if (modalAction === 'set-league' && el.dataset.league) {
    state.leagueId = el.dataset.league;
    openModal('standings');
  } else if (modalAction === 'prev-sacred') {
    state.sacredIdx = (state.sacredIdx - 1 + liveStore.sacredItems.length) % liveStore.sacredItems.length;
    switchCardTab(getActiveTabOrder().indexOf('sacred'), false);
    openModal('sacred');
  } else if (modalAction === 'next-sacred') {
    state.sacredIdx = (state.sacredIdx + 1) % liveStore.sacredItems.length;
    switchCardTab(getActiveTabOrder().indexOf('sacred'), false);
    openModal('sacred');
  } else if (modalAction === 'select-surah') {
    selectMushafSurah(Number(el.dataset.surahNum || 1));
  } else if (modalAction === 'mushaf-toggle-tafsir') {
    state.mushafSidebarMode = state.mushafSidebarMode === 'tafsir' ? 'surahs' : 'tafsir';
    openModal('mushaf');
    const cur = Number(state.activeSurahNum || 1);
    if (state.mushafSidebarMode === 'tafsir' && !surahCache[cur]) {
      selectMushafSurah(cur);
    }
  } else if (modalAction === 'mushaf-toggle-fullscreen') {
    state.mushafFullscreen = !state.mushafFullscreen;
    openModal('mushaf');
  } else if (modalAction === 'mushaf-toggle-search') {
    state.mushafSearchOpen = !state.mushafSearchOpen;
    if (!state.mushafSearchOpen) state.mushafSearchQuery = '';
    openModal('mushaf');
    if (state.mushafSearchOpen) {
      requestAnimationFrame(() => {
        const inp = document.getElementById('mushaf-search-input');
        if (inp) setFocusElement(inp);
      });
    }
  } else if (modalAction === 'mushaf-select-ayah' && el.dataset.ayahNum) {
    state.mushafBookmarkSurah = Number(state.activeSurahNum || 1);
    state.mushafBookmarkAyah = Number(el.dataset.ayahNum || 1);
    state.mushafSelectedAyah = Number(el.dataset.ayahNum || 1);
    savePreferences();
    openModal('mushaf');
  } else if (modalAction === 'mushaf-focus-verse' && el.dataset.ayahNum) {
    state.mushafSelectedAyah = Number(el.dataset.ayahNum || 1);
    savePreferences();
    openModal('mushaf');
  } else if (modalAction === 'mushaf-clear-single-tafsir') {
    state.mushafSelectedAyah = null;
    savePreferences();
    openModal('mushaf');
  } else if (modalAction === 'mushaf-prev-ayah' && el.dataset.ayahNum) {
    state.mushafSelectedAyah = Number(el.dataset.ayahNum || 1);
    savePreferences();
    openModal('mushaf');
  } else if (modalAction === 'mushaf-next-ayah' && el.dataset.ayahNum) {
    state.mushafSelectedAyah = Number(el.dataset.ayahNum || 1);
    savePreferences();
    openModal('mushaf');
  } else if (modalAction === 'mushaf-resume-bookmark') {
    const targetSurah = Number(state.mushafBookmarkSurah || state.activeSurahNum || 1);
    const keepAyah = Number(state.mushafBookmarkAyah || 1);
    selectMushafSurah(targetSurah).then(() => {
      state.mushafBookmarkAyah = keepAyah;
      savePreferences();
      if (state.modalType === 'mushaf') openModal('mushaf');
    });
  } else if (modalAction === 'mushaf-toggle-play') {
    toggleMushafAudio();
  } else if (modalAction === 'mushaf-prev-surah') {
    const cur = Number(state.activeSurahNum || 1);
    if (cur > 1) selectMushafSurah(cur - 1, mushafAudioPlaying);
  } else if (modalAction === 'mushaf-next-surah') {
    const cur = Number(state.activeSurahNum || 1);
    if (cur < 114) selectMushafSurah(cur + 1, mushafAudioPlaying);
  } else if (modalAction === 'mushaf-toggle-autonext') {
    state.mushafAutoNext = state.mushafAutoNext === false;
    savePreferences();
    openModal('mushaf');
  } else if (modalAction === 'hadith-select' && el.dataset.hadithId) {
    state.selectedHadithId = el.dataset.hadithId;
    openModal('hadith');
  } else if (modalAction === 'hadith-cycle-topic') {
    const allTopics = ['الكل', ...new Set(getMergedHadithList().map((h) => h.topic).filter(Boolean))];
    const curIdx = allTopics.indexOf(state.hadithTopicFilter || 'الكل');
    state.hadithTopicFilter = allTopics[(curIdx + 1) % allTopics.length];
    openModal('hadith');
  } else if (modalAction === 'hadith-cycle-source') {
    const allSources = ['الكل', 'متفق عليه', 'البخاري', 'مسلم', 'السنن', 'الموسوعة'];
    const curIdx = allSources.indexOf(state.hadithSourceFilter || 'الكل');
    state.hadithSourceFilter = allSources[(curIdx + 1) % allSources.length];
    openModal('hadith');
  } else if (modalAction === 'hadith-toggle-favorites-only') {
    state.hadithFavoritesOnly = !state.hadithFavoritesOnly;
    openModal('hadith');
  } else if (modalAction === 'hadith-toggle-favorite' && el.dataset.hadithId) {
    const hid = el.dataset.hadithId;
    const favs = Array.isArray(state.favoriteHadithIds) ? [...state.favoriteHadithIds] : [];
    const exists = favs.includes(hid);
    state.favoriteHadithIds = exists
      ? favs.filter((/** @type {string} */ id) => id !== hid)
      : [...favs, hid];
    savePreferences();
    openModal('hadith');
  } else if (modalAction === 'hadith-toggle-search') {
    state.hadithSearchOpen = !state.hadithSearchOpen;
    if (!state.hadithSearchOpen) state.hadithSearchQuery = '';
    openModal('hadith');
    if (state.hadithSearchOpen) {
      requestAnimationFrame(() => {
        const inp = document.getElementById('hadith-search-input');
        if (inp) setFocusElement(inp);
      });
    }
  } else if (modalAction === 'prev-hadith') {
    state.hadithModalIdx = (state.hadithModalIdx || 0) - 1;
    openModal('hadith');
  } else if (modalAction === 'next-hadith') {
    state.hadithModalIdx = (state.hadithModalIdx || 0) + 1;
    openModal('hadith');
  } else if (modalAction === 'open-radio-worship-settings') {
    openSettingsSectionById('radioWorship');
  } else if (modalAction === 'select-radio-station' && el.dataset.stationId) {
    if (state.radioPlaybackScope === 'off') {
      state.radioPlaybackScope = 'both';
    }
    playRadioStation(el.dataset.stationId);
    openModal(state.modalType || 'settings');
  } else if (modalAction === 'toggle-radio') {
    toggleRadioPlayback();
    openModal(state.modalType || 'settings');
  } else if (modalAction === 'radio-vol-down') {
    state.radioVolume = Math.max(0, Number(((state.radioVolume ?? 0.8) - 0.15).toFixed(2)));
    if (radioAudio) radioAudio.volume = state.radioVolume;
    savePreferences();
    openModal(state.modalType);
  } else if (modalAction === 'radio-vol-up') {
    state.radioVolume = Math.min(1, Number(((state.radioVolume ?? 0.8) + 0.15).toFixed(2)));
    if (radioAudio) radioAudio.volume = state.radioVolume;
    savePreferences();
    openModal(state.modalType);
  } else if (modalAction === 'set-screen-dim') {
    state.screenDim = Number(el.dataset.dim || 0);
    applyLayoutVisibilityPrefs();
    savePreferences();
    openModal(state.modalType);
  } else if (modalAction === 'start-screensaver' || modalAction === 'start-screensaver-preview') {
    closeModal();
    setScreensaver(true);
    try { if (window.AndroidTV && typeof window.AndroidTV.previewScreensaver === 'function') window.AndroidTV.previewScreensaver(); } catch (e) { }
  } else if (modalAction === 'toggle-clock-format') {
    state.use24HourClock = !state.use24HourClock;
    savePreferences();
    updateClockAndDates();
    openModal(state.modalType);
  } else if (modalAction === 'open-launcher-settings') {
    state.settingsView = 'list';
    state.settingsGroupIdx = null;
    state.settingsGroupSec = null;
    openModal('settings');
  } else if (
    modalAction === 'open-real-device-settings' ||
    modalAction === 'open-display-settings' ||
    modalAction === 'open-sound-settings' ||
    modalAction === 'open-network-settings' ||
    modalAction === 'open-location-source-settings' ||
    modalAction === 'open-app-info-settings'
  ) {
    /** @type {Record<string, string>} */
    const systemPageByAction = {
      'open-real-device-settings': 'device',
      'open-display-settings': 'display',
      'open-sound-settings': 'sound',
      'open-network-settings': 'network',
      'open-location-source-settings': 'location',
      'open-app-info-settings': 'appInfo',
    };
    openSystemSettingsPage(systemPageByAction[modalAction] || 'device');
  } else if (modalAction === 'set-default-launcher') {
    openSystemSettingsPage('home');
  } else if (modalAction === 'set-default-screensaver') {
    openSystemSettingsPage('dream');
  } else if (modalAction === 'grant-overlay-permission') {
    const bridge = /** @type {any} */ (window).AdhanTV;
    let status = 'failed';
    if (bridge && typeof bridge.requestOverlayPermission === 'function') {
      try { status = bridge.requestOverlayPermission() ? 'ok' : 'failed'; } catch { status = 'failed'; }
    }
    if (status === 'ok') {
      showToast('تم فتح صفحة منح الإذن — فعّل "العرض فوق التطبيقات" ثم عُد.');
    } else {
      // Show IP + ADB commands fallback dialog
      showOverlayAdbDialog();
    }
  } else if (modalAction === 'run-full-setup') {
    const bridge = /** @type {any} */ (window).AndroidTV;
    if (bridge && typeof bridge.runFullSetup === 'function') {
      try { bridge.runFullSetup(); showToast('جاري الإعداد الكامل...'); } catch { showToast('تعذّر بدء الإعداد الكامل.'); }
    } else { showToast('الإعداد الكامل غير متوفر في هذا الغلاف.'); }
  } else if (modalAction === 'undo-full-setup') {
    const bridge = /** @type {any} */ (window).AndroidTV;
    if (bridge && typeof bridge.undoFullSetup === 'function') {
      try { bridge.undoFullSetup(); showToast('جاري التراجع...'); } catch { showToast('تعذّر التراجع.'); }
    } else { showToast('التراجع غير متوفر.'); }
  } else if (modalAction === 'apps-grid-load-more') {
    state.appsGridVisible = Number(state.appsGridVisible || 8) + 8;
    openModal('apps');
  } else if (modalAction === 'refresh-live-data') {
    clearLiveNewsCache();
    refreshCityLiveFeeds(getActiveLocation());
    refreshGlobalLiveFeeds(true);
    showToast('جاري تحديث الطقس والمواقيت وأحدث الأخبار الآن...');
  } else if (modalAction === 'select-settings-section') {
    state.settingsSectionIdx = Number(el.dataset.idx || 0);
    state.settingsView = 'detail';
    state.settingsGroupIdx = null;
    state.settingsGroupSec = null;
    openModal('settings');
  } else if (modalAction === 'select-settings-group') {
    state.settingsGroupIdx = Number(el.dataset.group || 0);
    state.settingsGroupSec = el.dataset.sectionId || null;
    state.settingsLastGroup = state.settingsGroupIdx;
    openModal('settings');
  } else if (modalAction === 'settings-back') {
    // Back goes up one level only: contents -> headings, headings -> settings list.
    if (state.settingsView === 'detail' && Number.isInteger(state.settingsGroupIdx)) {
      state.settingsGroupIdx = null;
    } else {
      state.settingsView = 'list';
      state.settingsGroupIdx = null;
      state.settingsGroupSec = null;
    }
    openModal('settings');
    // Returning from the contents level lands back on the heading just left.
    if (!Number.isInteger(state.settingsGroupIdx)) {
      const lastHeading = /** @type {HTMLElement | null} */ (
        document.querySelector('.settings-group-list .focusable.is-last')
      );
      if (lastHeading) setFocusElement(lastHeading);
    }
  } else if (modalAction === 'toggle-wallpaper-rotate') {
    state.wallpaperRotateMinutes = Number(state.wallpaperRotateMinutes ?? 5) > 0 ? 0 : 5;
    state.autoRotateWallpapers = state.wallpaperRotateMinutes > 0;
    resetWallpaperTimer();
    savePreferences();
    openModal('settings');
  } else if (modalAction === 'set-wallpaper-rotate-min') {
    const mins = Number(el.dataset.min ?? 5);
    state.wallpaperRotateMinutes = mins;
    state.autoRotateWallpapers = mins > 0;
    resetWallpaperTimer();
    savePreferences();
    openModal('settings');
  } else if (modalAction === 'pick-wallpaper-file') {
    const fileInput = /** @type {HTMLInputElement | null} */ (document.getElementById('wallpaper-file-input'));
    if (fileInput) fileInput.click();
  } else if (modalAction === 'pick-wallpaper-folder') {
    const folderInput = /** @type {HTMLInputElement | null} */ (document.getElementById('wallpaper-folder-input'));
    if (folderInput) folderInput.click();
  } else if (
    modalAction === 'fetch-wp-reddit' ||
    modalAction === 'fetch-wp-bing' ||
    modalAction === 'fetch-wp-wiki' ||
    modalAction === 'fetch-wp-unsplash' ||
    modalAction === 'fetch-wp-nasa' ||
    modalAction === 'fetch-wp-all'
  ) {
    /** @type {Record<string, 'reddit' | 'bing' | 'wikipedia' | 'unsplash' | 'nasa' | 'all'>} */
    const srcMap = {
      'fetch-wp-reddit': 'reddit',
      'fetch-wp-bing': 'bing',
      'fetch-wp-wiki': 'wikipedia',
      'fetch-wp-unsplash': 'unsplash',
      'fetch-wp-nasa': 'nasa',
      'fetch-wp-all': 'all',
    };
    handleFetchOnlineWallpapers(srcMap[modalAction]);
  } else if (
    modalAction === 'fetch-card-reddit' ||
    modalAction === 'fetch-card-bing' ||
    modalAction === 'fetch-card-wiki' ||
    modalAction === 'fetch-card-unsplash' ||
    modalAction === 'fetch-card-nasa' ||
    modalAction === 'fetch-card-all'
  ) {
    /** @type {Record<string, 'reddit' | 'bing' | 'wikipedia' | 'unsplash' | 'nasa' | 'all'>} */
    const srcMap = {
      'fetch-card-reddit': 'reddit',
      'fetch-card-bing': 'bing',
      'fetch-card-wiki': 'wikipedia',
      'fetch-card-unsplash': 'unsplash',
      'fetch-card-nasa': 'nasa',
      'fetch-card-all': 'all',
    };
    handleFetchOnlineCardImages(srcMap[modalAction]);
  } else if (modalAction === 'reset-wallpapers') {
    state.customWallpapers = [];
    liveStore.sessionWallpapers = [];
    loadWallpaper(0);
    openModal('settings');
    showToast('تمت استعادة الخلفيات الافتراضية');
  } else if (modalAction === 'set-theme-color-mode' && el.dataset.mode) {
    state.themeColorMode = el.dataset.mode === 'custom' ? 'custom' : 'adaptive';
    applyActiveThemeColors();
    savePreferences();
    openModal('settings');
  } else if (modalAction === 'toggle-ticker-adaptive-color') {
    state.tickerAdaptiveColor = state.tickerAdaptiveColor === false ? true : false;
    if (state.tickerAdaptiveColor) {
      applyActiveThemeColors();
    } else {
      document.documentElement.style.setProperty('--ticker-glass-rgb', '14, 18, 28');
    }
    savePreferences();
    openModal('settings');
  } else if (modalAction === 'color-pull-up') {
    state.colorPullDegree = Math.min(2, Math.round(((state.colorPullDegree ?? 1) + 0.1) * 10) / 10);
    applyActiveThemeColors();
    savePreferences();
    openModal('settings');
  } else if (modalAction === 'color-pull-down') {
    state.colorPullDegree = Math.max(0, Math.round(((state.colorPullDegree ?? 1) - 0.1) * 10) / 10);
    applyActiveThemeColors();
    savePreferences();
    openModal('settings');
  } else if (modalAction === 'color-pull-reset') {
    state.colorPullDegree = 1;
    applyActiveThemeColors();
    savePreferences();
    openModal('settings');
  } else if (modalAction === 'set-theme-color' && el.dataset.colorHex) {
    state.themeColorMode = 'custom';
    state.customColorHex = el.dataset.colorHex;
    applyActiveThemeColors();
    savePreferences();
    openModal('settings');
  } else if (modalAction === 'set-clock-numerals' && el.dataset.numerals) {
    state.clockNumerals = el.dataset.numerals === 'ar' ? 'ar' : 'en';
    updateClockAndDates();
    savePreferences();
    openModal('settings');
  } else if (modalAction === 'set-clock-style' && el.dataset.style) {
    state.clockStyle = el.dataset.style;
    updateClockAndDates();
    savePreferences();
    openModal('settings');
  } else if (modalAction === 'toggle-clock-adaptive-color') {
    state.clockAdaptiveColor = !state.clockAdaptiveColor;
    updateClockAndDates();
    savePreferences();
    openModal('settings');
  } else if (modalAction === 'set-clock-gradient-direction' && el.dataset.dir) {
    state.clockGradientDirection = el.dataset.dir;
    applyLayoutVisibilityPrefs();
    updateClockAndDates();
    savePreferences();
    openModal('settings');
  } else if (modalAction === 'toggle-main-card') {
    state.showMainCard = state.showMainCard === false;
    applyLayoutVisibilityPrefs();
    savePreferences();
    openModal('settings');
  } else if (modalAction === 'set-screensaver-timeout') {
    state.screensaverTimeout = Number(el.dataset.val || 0);
    savePreferences();
    scheduleScreensaverIdle();
    applyScreensaverLayout();
    openModal('settings');
  } else if (modalAction === 'set-screensaver-sleep') {
    state.screensaverSleepTimeout = Number(el.dataset.val || 0);
    savePreferences();
    openModal('settings');
  } else if (modalAction === 'toggle-screensaver-oled') {
    state.screensaverOledProtection = !state.screensaverOledProtection;
    savePreferences();
    openModal('settings');
  } else if (modalAction === 'set-screensaver-rotate-seconds') {
    state.screensaverRotateSeconds = Number(el.dataset.sec || 10);
    savePreferences();
    openModal('settings');
  } else if (modalAction === 'toggle-screensaver-tab') {
    if (!Array.isArray(state.screensaverTabs)) state.screensaverTabs = [...(state.enabledTabs || [])];
    const tid = el.dataset.tabId;
    const idx = state.screensaverTabs.indexOf(tid);
    if (idx >= 0) state.screensaverTabs = state.screensaverTabs.filter((/** @type {string} */ x) => x !== tid);
    else state.screensaverTabs = [...state.screensaverTabs, tid];
    savePreferences();
    invalidateFocusZoneCache();
    openModal('settings');
  } else if (modalAction === 'set-screensaver-font-scale') {
    state.screensaverFontSize = Number(el.dataset.scale || 1);
    applyScreensaverLayout();
    savePreferences();
    openModal('settings');
  } else if (modalAction === 'set-screensaver-card-alpha') {
    state.screensaverCardAlpha = Number(el.dataset.alpha || 0);
    applyScreensaverLayout();
    savePreferences();
    openModal('settings');
  } else if (modalAction === 'set-screensaver-clock-style') {
    state.screensaverClockStyle = el.dataset.style || state.screensaverClockStyle;
    updateClockAndDates();
    savePreferences();
    openModal('settings');
  } else if (modalAction === 'set-screensaver-clock-scale') {
    state.screensaverClockScale = Number(el.dataset.scale || 1.1);
    updateClockAndDates();
    savePreferences();
    openModal('settings');
  } else if (modalAction === 'set-screensaver-clock-alpha') {
    state.screensaverClockAlpha = Number(el.dataset.alpha || 0);
    updateClockAndDates();
    savePreferences();
    openModal('settings');
  } else if (modalAction === 'set-screensaver-ticker-mode') {
    state.screensaverTickerMode = el.dataset.mode || state.screensaverTickerMode;
    applyScreensaverLayout();
    savePreferences();
    openModal('settings');
  } else if (modalAction === 'toggle-screensaver-infobar') {
    state.screensaverShowInfobar = state.screensaverShowInfobar === false;
    applyScreensaverLayout();
    savePreferences();
    openModal('settings');
  } else if (modalAction === 'toggle-screensaver-dividers') {
    state.screensaverInfoBarDividers = state.screensaverInfoBarDividers === false;
    applyLayoutVisibilityPrefs();
    savePreferences();
    openModal('settings');
  } else if (modalAction === 'set-screensaver-info-source') {
    state.screensaverInfoSource = el.dataset.source === 'custom' ? 'custom' : 'main';
    if (state.screensaverInfoSource === 'custom' && (!Array.isArray(state.screensaverSlots) || state.screensaverSlots.length !== 3)) {
      state.screensaverSlots = structuredClone(DEFAULT_COMPACT_SLOTS);
    }
    applyScreensaverLayout();
    renderCompactInfoBar();
    savePreferences();
    openModal('settings');
  } else if (modalAction === 'set-screensaver-slot') {
    const idx = Number(el.dataset.slotIdx);
    const sel = /** @type {HTMLSelectElement | null} */ (document.querySelector(`select[data-ss-slot-idx="${idx}"]`));
    if (sel) state.screensaverSlots[idx].type = sel.value;
    renderCompactInfoBar();
    savePreferences();
    openModal('settings');
  } else if (modalAction === 'toggle-screensaver-slot-vis') {
    const idx = Number(el.dataset.slotIdx);
    state.screensaverSlots[idx].visible = state.screensaverSlots[idx].visible === false;
    renderCompactInfoBar();
    savePreferences();
    openModal('settings');
  } else if (modalAction === 'set-weather-border-thickness' && el.dataset.thickness !== undefined) {
    state.weatherBorderThickness = Math.max(0, Math.min(3, Number(el.dataset.thickness ?? 0)));
    applyLayoutVisibilityPrefs();
    savePreferences();
    openModal('settings');
  } else if (modalAction === 'set-weather-bg-alpha' && el.dataset.alpha !== undefined) {
    state.weatherBgAlpha = Math.max(0, Math.min(1, Number(el.dataset.alpha ?? 0)));
    applyLayoutVisibilityPrefs();
    savePreferences();
    openModal('settings');
  } else if (modalAction === 'toggle-screensaver-prayer-line') {
    state.screensaverShowPrayerLine = state.screensaverShowPrayerLine === false;
    updateClockAndDates();
    savePreferences();
    openModal('settings');
  } else if (modalAction === 'toggle-light-mode') {
    state.safePackMode = state.safePackMode !== true;
    if (!state.safePackMode) state.balancedPackMode = false;
    applyLayoutVisibilityPrefs();
    savePreferences();
    openModal('settings');
    showToast(state.safePackMode ? 'الوضع الخفيف مُفعّل — أوقفه من هنا في أي وقت' : 'الوضع الخفيف متوقف');
  } else if (modalAction === 'toggle-smart-favorites') {
    state.smartFavoritesEnabled = state.smartFavoritesEnabled === false;
    renderSmartFavorites();
    savePreferences();
    openModal('settings');
  } else if (modalAction === 'toggle-dock-sort-by-usage') {
    state.dockSortByUsage = state.dockSortByUsage === false;
    _lastDockSignature = '';
    renderAppDock();
    savePreferences();
    openModal('settings');
  } else if (modalAction === 'set-photo-mode-home') {
    const mode = el.dataset.mode;
    if (['off','replace'].includes(mode)) state.photoCardModeHome = mode;
    applyLayoutVisibilityPrefs();
    savePreferences();
    openModal('settings');
  } else if (modalAction === 'set-photo-mode-ss') {
    const mode = el.dataset.mode;
    if (['off','replace'].includes(mode)) state.photoCardModeSs = mode;
    applyLayoutVisibilityPrefs();
    savePreferences();
    openModal('settings');
  } else if (modalAction === 'set-photo-interval') {
    const sec = Number(el.dataset.sec);
    if ([2,3,5,8,10,15,30,60].includes(sec)) state.photoCardIntervalSec = sec;
    applyLayoutVisibilityPrefs();
    const inSs = Boolean(state.screensaver);
    const photoMode = inSs ? (state.photoCardModeSs || 'off') : (state.photoCardModeHome || 'off');
    if (photoMode !== 'off') startPhotoCardTimer();
    savePreferences();
    openModal('settings');
  } else if (modalAction === 'toggle-photo-dots') {
    state.photoCardShowDots = state.photoCardShowDots === false;
    applyLayoutVisibilityPrefs();
    savePreferences();
    openModal('settings');
  } else if (modalAction === 'toggle-photo-progress') {
    state.photoCardShowProgress = state.photoCardShowProgress === false;
    applyLayoutVisibilityPrefs();
    savePreferences();
    openModal('settings');
  } else if (modalAction === 'set-photo-transition') {
    const t = el.dataset.transition;
    if (['fade','slide','zoom','none'].includes(t)) state.photoCardTransition = t;
    applyLayoutVisibilityPrefs();
    savePreferences();
    openModal('settings');
  } else if (modalAction === 'set-photo-fit') {
    const f = el.dataset.fit;
    if (['cover','contain'].includes(f)) state.photoCardFit = f;
    updatePhotoCardView();
    applyLayoutVisibilityPrefs();
    savePreferences();
    openModal('settings');
  } else if (modalAction === 'toggle-ui-sounds') {
    state.uiSoundsEnabled = state.uiSoundsEnabled === false;
    savePreferences();
    openModal('settings');
  } else if (modalAction === 'toggle-ui-sounds-menu') {
    state.uiSoundsMenu = state.uiSoundsMenu === false;
    savePreferences();
    openModal('settings');
  } else if (modalAction === 'toggle-ui-sounds-topbar') {
    state.uiSoundsTopbar = state.uiSoundsTopbar === false;
    savePreferences();
    openModal('settings');
  } else if (modalAction === 'toggle-ui-sounds-apps') {
    state.uiSoundsApps = state.uiSoundsApps === false;
    savePreferences();
    openModal('settings');
  } else if (modalAction === 'add-photo-url') {
    const input = document.getElementById('photo-card-url-input');
    const url = String(input && input.value ? input.value : '').trim();
    if (url) {
      if (!Array.isArray(state.photoCardImages)) state.photoCardImages = [];
      state.photoCardImages.push(url);
      updatePhotoCardView();
      applyLayoutVisibilityPrefs();
      savePreferences();
    }
    openModal('settings');
  } else if (modalAction === 'add-photo-urls-bulk') {
    const text = window.prompt('أدخل روابط الصور، كل رابط في سطر') || '';
    const urls = text.split(/\n+/).map((s) => s.trim()).filter(Boolean);
    if (urls.length) {
      if (!Array.isArray(state.photoCardImages)) state.photoCardImages = [];
      state.photoCardImages.push(...urls);
      updatePhotoCardView();
      applyLayoutVisibilityPrefs();
      savePreferences();
    }
    openModal('settings');
  } else if (modalAction === 'add-photo-files') {
    const input = document.createElement('input');
    input.type = 'file';
    input.accept = 'image/*';
    input.multiple = true;
    input.onchange = () => {
      const files = Array.from(input.files || []);
      if (!files.length) { openModal('settings'); return; }
      if (!Array.isArray(state.photoCardImages)) state.photoCardImages = [];
      let pending = files.length;
      files.forEach((file) => {
        const reader = new FileReader();
        reader.onload = () => {
          if (typeof reader.result === 'string') state.photoCardImages.push(reader.result);
          pending -= 1;
          if (pending === 0) {
            updatePhotoCardView();
            applyLayoutVisibilityPrefs();
            savePreferences();
            openModal('settings');
          }
        };
        reader.readAsDataURL(file);
      });
    };
    input.click();
  } else if (modalAction === 'reset-photo-images') {
    state.photoCardImages = [
      'https://picsum.photos/seed/wael1/900/600',
      'https://picsum.photos/seed/wael2/900/600',
      'https://picsum.photos/seed/wael3/900/600',
      'https://picsum.photos/seed/wael4/900/600',
    ];
    state.photoCardIndex = 0;
    updatePhotoCardView();
    applyLayoutVisibilityPrefs();
    savePreferences();
    openModal('settings');
  } else if (modalAction === 'remove-photo-image') {
    const idx = Number(el.dataset.index);
    if (Array.isArray(state.photoCardImages) && idx >= 0 && idx < state.photoCardImages.length) {
      state.photoCardImages.splice(idx, 1);
      if (state.photoCardImages.length === 0) {
        state.photoCardImages = [
          'https://picsum.photos/seed/wael1/900/600',
        ];
      }
      state.photoCardIndex = 0;
      updatePhotoCardView();
      applyLayoutVisibilityPrefs();
      savePreferences();
    }
    openModal('settings');
  } else if (modalAction === 'toggle-icon-motion-home') {
    state.iconMotionHome = state.iconMotionHome === false;
    applyLayoutVisibilityPrefs();
    savePreferences();
    openModal('settings');
  } else if (modalAction === 'toggle-icon-motion-card') {
    state.iconMotionCard = state.iconMotionCard === false;
    applyLayoutVisibilityPrefs();
    savePreferences();
    openModal('settings');
  } else if (modalAction === 'toggle-icon-motion-ss') {
    state.iconMotionSs = state.iconMotionSs === false;
    applyLayoutVisibilityPrefs();
    savePreferences();
    openModal('settings');
  } else if (modalAction === 'clear-smart-favorites') {
    state.appLaunchCounts = {};
    renderSmartFavorites();
    savePreferences();
    showToast('تم مسح المفضلة الذكية');
    openModal('settings');
  } else if (modalAction === 'download-settings-backup') {
    downloadSettingsBackup();
  } else if (modalAction === 'restore-settings-backup') {
    document.getElementById('restore-prefs-input')?.click();
  } else if (modalAction === 'reset-all-settings') {
    if (state.resetArmed !== true) {
      state.resetArmed = true;
      showToast('اضغط مرة أخرى خلال 5 ثوانٍ لتأكيد إعادة الضبط');
      setTimeout(() => { state.resetArmed = false; }, 5000);
      openModal('settings');
    } else {
      state.resetArmed = false;
      try { localStorage.removeItem(STORAGE_KEY); } catch {}
      location.reload();
    }
  } else if (modalAction === 'run-self-check') {
    runSelfCheck();
    state.settingsView = 'detail';
    state.settingsGroupIdx = 2;
    state.settingsGroupSec = 'backup';
    openModal('settings');
  } else if (modalAction === 'toggle-screensaver-layout') {
    state.screensaverSwapLayout = !state.screensaverSwapLayout;
    applyScreensaverLayout();
    savePreferences();
    openModal('settings');
  } else if (modalAction === 'toggle-center-swap') {
    state.swapCenterStage = !state.swapCenterStage;
    applyLayoutVisibilityPrefs();
    savePreferences();
    openModal('settings');
  } else if (modalAction === 'toggle-exp-show-names') {
    state.expShowAppNames = state.expShowAppNames === false;
    renderAppDock();
    savePreferences();
    refreshExpSettingLabels();
  } else if (modalAction === 'cycle-exp-focus-effect') {
    const order = ['none', 'shadow', 'glow'];
    const i = order.indexOf(state.expFocusEffect || 'glow');
    state.expFocusEffect = order[(i + 1) % order.length];
    applyExperimentalCardVars();
    savePreferences();
    refreshExpSettingLabels();
  } else if (modalAction === 'cycle-exp-glow-shape') {
    const order = ['static', 'pulse-fast', 'breathe', 'border'];
    const i = order.indexOf(state.expGlowShape || 'breathe');
    state.expGlowShape = order[(i + 1) % order.length];
    applyExperimentalCardVars();
    savePreferences();
    refreshExpSettingLabels();
  } else if (modalAction === 'cycle-exp-glow-color') {
    state.expGlowColorMode = state.expGlowColorMode === 'unified' ? 'dynamic' : 'unified';
    // The colour is baked into each card's inline style, so the row is rebuilt once.
    renderAppDock();
    savePreferences();
    refreshExpSettingLabels();
  } else if (modalAction === 'exp-card-scale-up') {
    state.expCardScale = Math.min(1.6, Math.round(((state.expCardScale || 1.08) + 0.04) * 100) / 100);
    applyExperimentalCardVars();
    savePreferences();
    refreshExpSettingLabels();
  } else if (modalAction === 'exp-card-scale-down') {
    state.expCardScale = Math.max(0.6, Math.round(((state.expCardScale || 1.08) - 0.04) * 100) / 100);
    applyExperimentalCardVars();
    savePreferences();
    refreshExpSettingLabels();
  } else if (modalAction === 'exp-card-gap-up') {
    state.expCardGap = Math.min(40, (state.expCardGap ?? 12) + 2);
    applyExperimentalCardVars();
    savePreferences();
    refreshExpSettingLabels();
  } else if (modalAction === 'exp-card-gap-down') {
    state.expCardGap = Math.max(4, (state.expCardGap ?? 12) - 2);
    applyExperimentalCardVars();
    savePreferences();
    refreshExpSettingLabels();
  } else if (modalAction === 'exp-card-radius-up') {
    state.expCardRadius = Math.min(40, (state.expCardRadius ?? 16) + 2);
    applyExperimentalCardVars();
    savePreferences();
    refreshExpSettingLabels();
  } else if (modalAction === 'exp-card-radius-down') {
    state.expCardRadius = Math.max(4, (state.expCardRadius ?? 16) - 2);
    applyExperimentalCardVars();
    savePreferences();
    refreshExpSettingLabels();
  } else if (modalAction === 'exp-glow-spread-up') {
    state.expGlowSpread = Math.min(60, (state.expGlowSpread ?? 18) + 2);
    applyExperimentalCardVars();
    savePreferences();
    refreshExpSettingLabels();
  } else if (modalAction === 'exp-glow-spread-down') {
    state.expGlowSpread = Math.max(0, (state.expGlowSpread ?? 18) - 2);
    applyExperimentalCardVars();
    savePreferences();
    refreshExpSettingLabels();
  } else if (modalAction === 'exp-glow-opacity-up') {
    state.expGlowOpacity = Math.min(1, Math.round(((state.expGlowOpacity ?? 0.85) + 0.05) * 100) / 100);
    applyExperimentalCardVars();
    savePreferences();
    refreshExpSettingLabels();
  } else if (modalAction === 'exp-glow-opacity-down') {
    state.expGlowOpacity = Math.max(0.1, Math.round(((state.expGlowOpacity ?? 0.85) - 0.05) * 100) / 100);
    applyExperimentalCardVars();
    savePreferences();
    refreshExpSettingLabels();
  } else if (modalAction === 'toggle-tv-smooth') {
    state.tvSmoothMode = state.tvSmoothMode === false;
    applyLayoutVisibilityPrefs();
    savePreferences();
    renderMarqueeTicker();
    openModal('settings');
    showToast(
      state.tvSmoothMode
        ? 'وضع سلاسة TV مُفعّل: بلا ضبابية ولا ظلال ثقيلة مع الحفاظ على الألوان'
        : 'وضع سلاسة TV متوقف: رجعت الضبابية والظلال الزجاجية الكاملة'
    );
  } else if (modalAction === 'toggle-ultra-smooth') {
    state.ultraSmoothMode = state.ultraSmoothMode === false;
    if (state.ultraSmoothMode !== false) { state.balancedSmoothMode = false; state.proMode = false; state.customMode = false; state.tvSmoothMode = true; }
    applyLayoutVisibilityPrefs();
    savePreferences();
    openModal('settings');
    showToast(
      state.ultraSmoothMode
        ? 'وضع السلاسة الفائقة مُفعّل: أقصى سرعة استجابة (بدون ظلال/تمويه/توهج/حركات طويلة)'
        : 'وضع السلاسة الفائقة متوقف'
    );
  } else if (modalAction === 'toggle-experimental-mode') {
    state.experimentalMode = !state.experimentalMode;
    document.documentElement.classList.toggle('is-experimental', state.experimentalMode);
    applyLayoutVisibilityPrefs();
    // The dock markup is different in both modes, so it must be rebuilt right away.
    renderAppDock();
    savePreferences();
    openModal('settings');
    showToast(
      state.experimentalMode
        ? 'الوضع التجريبي مُفعّل: التصميم الجديد (بانرات، أسماء خارجية، وهج متعدد)'
        : 'الوضع التجريبي متوقف: رجوع للنظام الأساسي'
    );
  } else if (modalAction === 'toggle-safe-pack') {
    state.safePackMode = state.safePackMode !== true;
    // The balanced package includes the safe one, so turning safe off turns it off too.
    if (!state.safePackMode) state.balancedPackMode = false;
    applyLayoutVisibilityPrefs();
    savePreferences();
    openModal('settings');
    showToast(
      state.safePackMode
        ? 'الحزمة الآمنة مُفعّلة: عمل أقل في الخلفية بلا أي تغيير في الشكل'
        : 'الحزمة الآمنة متوقفة'
    );
  } else if (modalAction === 'toggle-balanced-pack') {
    state.balancedPackMode = state.balancedPackMode !== true;
    if (state.balancedPackMode) state.safePackMode = true;
    applyLayoutVisibilityPrefs();
    savePreferences();
    openModal('settings');
    showToast(
      state.balancedPackMode
        ? 'الحزمة المتوازنة مُفعّلة: أسرع أكثر مع بقاء حيوية الحركة وتبديل المحتوى'
        : 'الحزمة المتوازنة متوقفة'
    );
  } else if (modalAction === 'toggle-perf-pack') {
    state.perfPackMode = state.perfPackMode !== true;
    applyLayoutVisibilityPrefs();
    savePreferences();
    openModal('settings');
    showToast(
      state.perfPackMode
        ? 'حزمة الأداء مُفعّلة: تقليل العمل في الخلفية (rAF/تمويه/ظلال) — يعمل مع السلاسة الفائقة'
        : 'حزمة الأداء متوقفة'
    );
  } else if (modalAction === 'toggle-balanced-smooth') {
    state.balancedSmoothMode = state.balancedSmoothMode !== true;
    if (state.balancedSmoothMode === true) { state.ultraSmoothMode = false; state.proMode = false; state.customMode = false; state.tvSmoothMode = true; }
    applyLayoutVisibilityPrefs();
    savePreferences();
    openModal('settings');
    showToast(
      state.balancedSmoothMode
        ? 'وضع متوسط السلاسة مُفعّل: توازن بين الجمال والسرعة'
        : 'وضع متوسط السلاسة متوقف'
    );
  } else if (modalAction === 'toggle-pro-mode') {
    state.proMode = state.proMode !== true;
    if (state.proMode === true) { state.ultraSmoothMode = false; state.balancedSmoothMode = false; state.customMode = false; state.tvSmoothMode = false; }
    applyLayoutVisibilityPrefs();
    savePreferences();
    openModal('settings');
    showToast(
      state.proMode
        ? 'وضع برو مُفعّل: أعلى جودة (ظلال/توهج/شفافية/حركات كاملة)'
        : 'وضع برو متوقف'
    );
  } else if (modalAction === 'toggle-custom-mode') {
    state.customMode = state.customMode !== true;
    if (state.customMode === true) { state.ultraSmoothMode = false; state.balancedSmoothMode = false; state.proMode = false; state.tvSmoothMode = false; }
    applyLayoutVisibilityPrefs();
    savePreferences();
    openModal('settings');
    showToast(state.customMode ? 'الوضع المخصص مُفعّل' : 'الوضع المخصص متوقف');
  } else if (modalAction === 'toggle-grid-list') {
    state.gridListMode = true;
    state.simpleListMode = false;
    state.proListMode = false;
    state.settingsView = 'list';
    state.settingsGroupIdx = null;
    state.settingsGroupSec = null;
    savePreferences();
    openModal('settings');
    showToast('قائمة شبكة مُفعّلة');
  } else if (modalAction === 'toggle-simple-list') {
    state.gridListMode = false;
    state.simpleListMode = true;
    state.proListMode = false;
    state.settingsView = 'list';
    state.settingsGroupIdx = null;
    state.settingsGroupSec = null;
    savePreferences();
    openModal('settings');
    showToast('قائمة بسيطه مُفعّلة');
  } else if (modalAction === 'toggle-pro-list') {
    state.proListMode = true;
    state.simpleListMode = false;
    state.gridListMode = false;
    state.settingsView = 'list';
    state.settingsGroupIdx = null;
    state.settingsGroupSec = null;
    savePreferences();
    openModal('settings');
    showToast('قائمة برو مُفعّلة');
  } else if (modalAction === 'toggle-custom-shadows') {
    state.customShadows = state.customShadows !== true;
    applyLayoutVisibilityPrefs(); savePreferences(); openModal('settings');
  } else if (modalAction === 'toggle-custom-glow') {
    state.customGlow = state.customGlow !== true;
    applyLayoutVisibilityPrefs(); savePreferences(); openModal('settings');
  } else if (modalAction === 'toggle-custom-blur') {
    state.customBlur = state.customBlur !== true;
    applyLayoutVisibilityPrefs(); savePreferences(); openModal('settings');
  } else if (modalAction === 'toggle-custom-motion') {
    state.customMotion = state.customMotion !== true;
    applyLayoutVisibilityPrefs(); savePreferences(); openModal('settings');
  } else if (modalAction === 'toggle-custom-ticker-fast') {
    state.customTickerFast = state.customTickerFast !== true;
    applyLayoutVisibilityPrefs(); savePreferences(); openModal('settings');
  } else if (modalAction === 'toggle-custom-perf') {
    state.customPerf = state.customPerf !== true;
    applyLayoutVisibilityPrefs(); savePreferences(); openModal('settings');
  } else if (modalAction === 'toggle-perf-lab') {
    state.perfLabMode = state.perfLabMode !== true;
    if (state.perfLabMode) {
      // Remember the mode the user had, so leaving the lab restores it.
      state.perfLabPrevModes = {
        ultra: state.ultraSmoothMode !== false,
        balanced: state.balancedSmoothMode === true,
        pro: state.proMode === true,
        custom: state.customMode === true,
        tv: state.tvSmoothMode !== false,
      };
      state.perfLabHud = true;
      perfLabStats.settingsRebuilds = 0;
    } else {
      const p = state.perfLabPrevModes;
      state.ultraSmoothMode = p ? p.ultra === true : true;
      state.balancedSmoothMode = p ? p.balanced === true : false;
      state.proMode = p ? p.pro === true : false;
      state.customMode = p ? p.custom === true : false;
      state.tvSmoothMode = p ? p.tv === true : true;
      state.perfLabPrevModes = null;
    }
    applyLayoutVisibilityPrefs(); savePreferences(); openModal('settings');
    showToast(state.perfLabMode
      ? 'معمل الأداء مُفعّل: كل التأثيرات تعمل الآن. أطفئ واحداً في كل مرة.'
      : 'معمل الأداء متوقف: رجع الوضع السابق');
  } else if (modalAction === 'toggle-perf-lab-hud') {
    state.perfLabHud = state.perfLabHud === false;
    applyLayoutVisibilityPrefs(); savePreferences(); openModal('settings');
  } else if (modalAction === 'reset-perf-lab') {
    state.labNoBlur = false;
    state.labNoShadow = false;
    state.labNoFocusShadowAnim = false;
    state.labNoFilter = false;
    state.labNoMotion = false;
    state.labNoAnim = false;
    state.perfLabHud = true;
    applyLayoutVisibilityPrefs(); savePreferences(); openModal('settings');
    showToast('أُعيدت كل مفاتيح المعمل');
  } else if (modalAction && PERF_LAB_SWITCH_KEYS[modalAction]) {
    const key = PERF_LAB_SWITCH_KEYS[modalAction];
    state[key] = state[key] !== true;
    applyLayoutVisibilityPrefs(); savePreferences(); openModal('settings');
  } else if (modalAction === 'set-accessibility-launcher') {
    openSystemSettingsPage('accessibility');
  } else if (modalAction === 'toggle-card-noblur') {
    state.cardNoBlur = !state.cardNoBlur;
    applyLayoutVisibilityPrefs();
    savePreferences();
    openModal('settings');
  } else if (modalAction === 'topbar-alpha-down') {
    state.topbarAlpha = Math.max(
      TOPBAR_MIN_ALPHA,
      Number(((state.topbarAlpha ?? 0.62) - 0.1).toFixed(2))
    );
    applyLayoutVisibilityPrefs();
    savePreferences();
    openModal('settings');
  } else if (modalAction === 'topbar-alpha-up') {
    state.topbarAlpha = Math.min(
      TOPBAR_MAX_ALPHA,
      Number(((state.topbarAlpha ?? 0.62) + 0.1).toFixed(2))
    );
    applyLayoutVisibilityPrefs();
    savePreferences();
    openModal('settings');
  } else if (modalAction === 'topbar-alpha-set' && el.dataset.alpha) {
    state.topbarAlpha = Math.min(
      TOPBAR_MAX_ALPHA,
      Math.max(TOPBAR_MIN_ALPHA, Number(el.dataset.alpha || 0.62))
    );
    applyLayoutVisibilityPrefs();
    savePreferences();
    openModal('settings');
  } else if (modalAction === 'topbar-scale-down') {
    state.topbarScale = Math.max(
      TOPBAR_MIN_SCALE,
      Number(((state.topbarScale ?? 1) - 0.05).toFixed(2))
    );
    applyLayoutVisibilityPrefs();
    savePreferences();
    openModal('settings');
  } else if (modalAction === 'topbar-scale-up') {
    const nextScale = Number(((state.topbarScale ?? 1) + 0.05).toFixed(2));
    if (nextScale > TOPBAR_MAX_SCALE) {
      showToast('تم الوصول للحد الأقصى الآمن للحجم (115%) لمنع التداخل');
      return;
    }
    state.topbarScale = nextScale;
    applyLayoutVisibilityPrefs();
    savePreferences();
    openModal('settings');
  } else if (modalAction === 'topbar-scale-reset') {
    state.topbarScale = 1;
    applyLayoutVisibilityPrefs();
    savePreferences();
    openModal('settings');
  } else if (modalAction === 'toggle-topbar-circular') {
    state.topbarCircularMode = !state.topbarCircularMode;
    applyLayoutVisibilityPrefs();
    savePreferences();
    openModal('settings');
  } else if (modalAction === 'toggle-tools-pinned') {
    state.toolsPinnedOpen = !state.toolsPinnedOpen;
    state.toolsOpen = state.toolsPinnedOpen;
    applyLayoutVisibilityPrefs();
    savePreferences();
    openModal('settings');
  } else if (modalAction === 'toggle-topbar-swap-sides') {
    state.topbarSwappedSides = !state.topbarSwappedSides;
    applyLayoutVisibilityPrefs();
    savePreferences();
    openModal('settings');
  } else if (modalAction === 'move-top-item' && el.dataset.btnId && el.dataset.dir) {
    const isTool = el.dataset.group === 'tool';
    const arr = isTool
      ? [...normalizeOrderList(state.toolsOrder, TOOLS_DEFAULT_ORDER)]
      : [...normalizeOrderList(state.topBarOrder, TOP_BAR_DEFAULT_ORDER)];
    const idx = arr.indexOf(el.dataset.btnId);
    const delta = el.dataset.dir === 'prev' ? -1 : 1;
    const targetIdx = idx + delta;
    if (idx >= 0 && targetIdx >= 0 && targetIdx < arr.length) {
      [arr[idx], arr[targetIdx]] = [arr[targetIdx], arr[idx]];
      if (isTool) {
        state.toolsOrder = arr;
      } else {
        state.topBarOrder = arr;
      }
      applyLayoutVisibilityPrefs();
      savePreferences();
      openModal('settings');
    }
  } else if (modalAction === 'toggle-top-visibility' && el.dataset.btnId) {
    const id = el.dataset.btnId;
    if (id === 'settings') return;
    const hiddenIds = Array.isArray(state.hiddenTopIds) ? [...state.hiddenTopIds] : [];
    const exists = hiddenIds.includes(id);
    state.hiddenTopIds = exists ? hiddenIds.filter((/** @type {string} */ item) => item !== id) : [...hiddenIds, id];
    applyLayoutVisibilityPrefs();
    savePreferences();
    openModal('settings');
  } else if (modalAction === 'card-scale-down') {
    state.cardScale = Math.max(
      CARD_MIN_SCALE,
      Number(((state.cardScale ?? 1) - 0.04).toFixed(2))
    );
    applyLayoutVisibilityPrefs();
    savePreferences();
    openModal('settings');
  } else if (modalAction === 'card-scale-up') {
    const nextScale = Number(((state.cardScale ?? 1) + 0.04).toFixed(2));
    if (nextScale > CARD_MAX_SCALE) {
      showToast('تم الوصول للحد الأقصى الآمن لحجم البطاقة (112%)');
      return;
    }
    state.cardScale = nextScale;
    applyLayoutVisibilityPrefs();
    savePreferences();
    openModal('settings');
  } else if (modalAction === 'card-scale-reset') {
    state.cardScale = 1;
    applyLayoutVisibilityPrefs();
    savePreferences();
    openModal('settings');
  } else if (modalAction === 'card-alpha-down') {
    state.cardNoBlur = false;
    state.cardAlpha = Math.max(
      CARD_MIN_ALPHA,
      Number(((state.cardAlpha ?? 0.78) - 0.1).toFixed(2))
    );
    applyLayoutVisibilityPrefs();
    savePreferences();
    openModal('settings');
  } else if (modalAction === 'card-alpha-up') {
    state.cardNoBlur = false;
    state.cardAlpha = Math.min(
      CARD_MAX_ALPHA,
      Number(((state.cardAlpha ?? 0.78) + 0.1).toFixed(2))
    );
    applyLayoutVisibilityPrefs();
    savePreferences();
    openModal('settings');
  } else if (modalAction === 'card-alpha-set' && el.dataset.alpha) {
    state.cardNoBlur = false;
    state.cardAlpha = Math.min(
      CARD_MAX_ALPHA,
      Math.max(CARD_MIN_ALPHA, Number(el.dataset.alpha || 0.78))
    );
    applyLayoutVisibilityPrefs();
    savePreferences();
    openModal('settings');
  } else if (modalAction === 'card-glow-down') {
    state.cardGlow = Math.max(
      CARD_MIN_GLOW,
      Number(((state.cardGlow ?? 0.6) - 0.15).toFixed(2))
    );
    applyLayoutVisibilityPrefs();
    savePreferences();
    openModal('settings');
  } else if (modalAction === 'card-glow-up') {
    const nextGlow = Number(((state.cardGlow ?? 0.6) + 0.15).toFixed(2));
    if (nextGlow > CARD_MAX_GLOW) {
      showToast('تم الوصول للحد الأقصى لوهج البطاقة (200%)');
      return;
    }
    state.cardGlow = nextGlow;
    applyLayoutVisibilityPrefs();
    savePreferences();
    openModal('settings');
  } else if (modalAction === 'card-glow-reset') {
    state.cardGlow = 0.6;
    applyLayoutVisibilityPrefs();
    savePreferences();
    openModal('settings');
  } else if (modalAction === 'card-frame-down') {
    state.cardFrame = Math.max(
      CARD_MIN_FRAME,
      Number(((state.cardFrame ?? 1.3) - 0.3).toFixed(1))
    );
    applyLayoutVisibilityPrefs();
    savePreferences();
    openModal('settings');
  } else if (modalAction === 'card-frame-up') {
    const nextFrame = Number(((state.cardFrame ?? 1.3) + 0.3).toFixed(1));
    if (nextFrame > CARD_MAX_FRAME) {
      showToast('تم الوصول للحد الأقصى لسمك الإطار (4px)');
      return;
    }
    state.cardFrame = nextFrame;
    applyLayoutVisibilityPrefs();
    savePreferences();
    openModal('settings');
  } else if (modalAction === 'card-frame-reset') {
    state.cardFrame = 1.3;
    applyLayoutVisibilityPrefs();
    savePreferences();
    openModal('settings');
  } else if (modalAction === 'card-light-down') {
    state.cardLight = Math.max(
      CARD_MIN_LIGHT,
      Number(((state.cardLight ?? 1) - 0.1).toFixed(2))
    );
    applyLayoutVisibilityPrefs();
    savePreferences();
    openModal('settings');
  } else if (modalAction === 'card-light-up') {
    const nextLight = Number(((state.cardLight ?? 1) + 0.1).toFixed(2));
    if (nextLight > CARD_MAX_LIGHT) {
      showToast('تم الوصول للحد الأقصى لإضاءة البطاقة (160%)');
      return;
    }
    state.cardLight = nextLight;
    applyLayoutVisibilityPrefs();
    savePreferences();
    openModal('settings');
  } else if (modalAction === 'card-light-reset') {
    state.cardLight = 1;
    applyLayoutVisibilityPrefs();
    savePreferences();
    openModal('settings');
  } else if (modalAction === 'set-card-duration') {
    state.cardRotateSeconds = Number(el.dataset.sec || 10);
    resetCardProgress();
    savePreferences();
    openModal('settings');
  } else if (modalAction === 'move-card-tab' && el.dataset.tabKey && el.dataset.dir) {
    const arr = [...normalizeOrderList(state.tabOrder, TAB_ORDER)];
    const idx = arr.indexOf(el.dataset.tabKey);
    const delta = el.dataset.dir === 'prev' ? -1 : 1;
    const targetIdx = idx + delta;
    if (idx >= 0 && targetIdx >= 0 && targetIdx < arr.length) {
      [arr[idx], arr[targetIdx]] = [arr[targetIdx], arr[idx]];
      state.tabOrder = arr;
      savePreferences();
      switchCardTab(state.activeTabIdx, false);
      openModal('settings');
    }
  } else if (modalAction === 'toggle-card-tab' && el.dataset.tabKey) {
    const key = el.dataset.tabKey;
    const has = state.enabledTabs.includes(key);
    if (has && state.enabledTabs.length <= 1) {
      showToast('يجب إبقاء تبويب واحد على الأقل مفعّلاً');
      return;
    }
    state.enabledTabs = has
      ? state.enabledTabs.filter((/** @type {string} */ k) => k !== key)
      : [...state.enabledTabs, key];
    savePreferences();
    switchCardTab(0, true);
    openModal('settings');
  } else if (modalAction === 'toggle-add-note-form') {
    state.showAddNoteForm = !state.showAddNoteForm;
    openModal('settings');
    if (state.showAddNoteForm) {
      requestAnimationFrame(() => document.getElementById('settings-note-input')?.focus());
    }
  } else if (modalAction === 'save-new-note') {
    const prefix = el.dataset.formPrefix === 'modal' ? 'modal' : 'settings';
    const inputEl = /** @type {HTMLInputElement | null} */ (
      document.getElementById(`${prefix}-note-input`)
    );
    const kindEl = /** @type {HTMLSelectElement | null} */ (
      document.getElementById(`${prefix}-note-kind`)
    );
    const text = (inputEl ? inputEl.value : state.draftNoteText || '').trim();
    const kind = kindEl ? kindEl.value : state.draftNoteKind || 'مهمة';
    if (!text) {
      showToast('يرجى كتابة نص المذكرة أو المهمة أولاً');
      inputEl?.focus();
      return;
    }
    const curNotes = Array.isArray(state.notesTasks) ? state.notesTasks : [];
    state.notesTasks = [{ id: `note-${Date.now()}`, text, kind, done: false }, ...curNotes];
    state.draftNoteText = '';
    state.showAddNoteForm = false;
    savePreferences();
    const activeTabKey = getActiveTabOrder()[state.activeTabIdx];
    if (activeTabKey === 'notes') switchCardTab(state.activeTabIdx, false);
    showToast('تمت إضافة المذكرة بنجاح');
    openModal(state.modalType || 'notes');
  } else if (modalAction === 'toggle-note-done' && el.dataset.noteId) {
    const id = el.dataset.noteId;
    state.notesTasks = (state.notesTasks || []).map((/** @type {any} */ n) =>
      n.id === id ? { ...n, done: !n.done } : n
    );
    savePreferences();
    if (getActiveTabOrder()[state.activeTabIdx] === 'notes') {
      switchCardTab(state.activeTabIdx, false);
    }
    openModal(state.modalType || 'notes');
  } else if (modalAction === 'delete-note' && el.dataset.noteId) {
    const id = el.dataset.noteId;
    state.notesTasks = (state.notesTasks || []).filter((/** @type {any} */ n) => n.id !== id);
    savePreferences();
    if (getActiveTabOrder()[state.activeTabIdx] === 'notes') {
      switchCardTab(state.activeTabIdx, false);
    }
    openModal(state.modalType || 'notes');
  } else if (modalAction === 'toggle-add-birthday-form') {
    state.showAddBirthdayForm = !state.showAddBirthdayForm;
    if (!state.showAddBirthdayForm) {
      state.editingBdId = '';
    }
    openModal('settings');
    if (state.showAddBirthdayForm) {
      requestAnimationFrame(() => document.getElementById('settings-bd-name')?.focus());
    }
  } else if (modalAction === 'edit-birthday' && el.dataset.bdId) {
    const targetId = el.dataset.bdId;
    const item = (Array.isArray(state.birthdays) ? state.birthdays : []).find((/** @type {any} */ b) => b.id === targetId);
    if (item) {
      state.editingBdId = item.id;
      state.draftBdName = item.name || '';
      state.draftBdDay = Number(item.day || 1);
      state.draftBdMonth = Number(item.month || 1);
      state.draftBdType = item.type === 'memorial' ? 'memorial' : 'birthday';
      state.draftBdYear = item.year ? String(item.year) : '';
      openModal(state.modalType || 'birthdays');
      requestAnimationFrame(() => document.getElementById('modal-bd-name')?.focus());
    }
  } else if (modalAction === 'cancel-edit-birthday') {
    state.editingBdId = '';
    state.draftBdName = '';
    state.draftBdType = 'birthday';
    state.draftBdYear = '';
    openModal(state.modalType || 'birthdays');
  } else if (modalAction === 'save-new-birthday') {
    const prefix = el.dataset.formPrefix === 'modal' ? 'modal' : 'settings';
    const nameEl = /** @type {HTMLInputElement | null} */ (
      document.getElementById(`${prefix}-bd-name`)
    );
    const dayEl = /** @type {HTMLSelectElement | null} */ (
      document.getElementById(`${prefix}-bd-day`)
    );
    const monthEl = /** @type {HTMLSelectElement | null} */ (
      document.getElementById(`${prefix}-bd-month`)
    );
    const typeEl = /** @type {HTMLSelectElement | null} */ (
      document.getElementById(`${prefix}-bd-type`)
    );
    const yearEl = /** @type {HTMLInputElement | null} */ (
      document.getElementById(`${prefix}-bd-year`)
    );
    const name = (nameEl ? nameEl.value : state.draftBdName || '').trim();
    const day = Number(dayEl ? dayEl.value : state.draftBdDay || 1);
    const month = Number(monthEl ? monthEl.value : state.draftBdMonth || 1);
    const type = (typeEl ? typeEl.value : state.draftBdType || 'birthday') === 'memorial' ? 'memorial' : 'birthday';
    const rawYearStr = (yearEl ? yearEl.value : state.draftBdYear || '').trim();
    const parsedYear = Number(rawYearStr);
    const maxYear = new Date().getFullYear();
    const year =
      rawYearStr && Number.isFinite(parsedYear) && parsedYear >= 1900 && parsedYear <= maxYear
        ? Math.floor(parsedYear)
        : undefined;
    if (!name) {
      showToast('يرجى إدخال الاسم أو المناسبة');
      nameEl?.focus();
      return;
    }
    const curList = Array.isArray(state.birthdays) ? state.birthdays : [];
    const editId = state.editingBdId || '';
    if (editId) {
      state.birthdays = curList.map((/** @type {any} */ b) =>
        b.id === editId ? { ...b, name, day, month, type, year } : b
      );
    } else {
      state.birthdays = [
        ...curList,
        { id: `bd-${Date.now()}`, name, day, month, type, ...(year ? { year } : {}) },
      ];
    }
    state.editingBdId = '';
    state.draftBdName = '';
    state.draftBdType = 'birthday';
    state.draftBdYear = '';
    state.showAddBirthdayForm = false;
    savePreferences();
    renderCompactInfoBar();
    if (getActiveTabOrder()[state.activeTabIdx] === 'birthdays') {
      switchCardTab(state.activeTabIdx, false);
    }
    showToast(
      editId
        ? 'تم حفظ التعديل بنجاح'
        : type === 'memorial'
          ? 'تمت إضافة ذكرى الرحيل بنجاح'
          : 'تمت إضافة عيد الميلاد وحساب العد التنازلي'
    );
    openModal(state.modalType || 'birthdays');
  } else if (modalAction === 'delete-birthday' && el.dataset.bdId) {
    const id = el.dataset.bdId;
    if (state.editingBdId === id) {
      state.editingBdId = '';
      state.draftBdName = '';
      state.draftBdYear = '';
    }
    state.birthdays = (state.birthdays || []).filter((/** @type {any} */ b) => b.id !== id);
    savePreferences();
    renderCompactInfoBar();
    if (getActiveTabOrder()[state.activeTabIdx] === 'birthdays') {
      switchCardTab(state.activeTabIdx, false);
    }
    openModal(state.modalType || 'birthdays');
  } else if (modalAction === 'toggle-news-source' && el.dataset.group && el.dataset.sourceId) {
    const group = /** @type {'worldNews' | 'localNews' | 'techNews'} */ (el.dataset.group);
    const sourceId = el.dataset.sourceId;
    const current = Array.isArray(state.selectedNewsSources?.[group])
      ? state.selectedNewsSources[group]
      : DEFAULT_SELECTED_NEWS_SOURCES[group];
    const has = current.includes(sourceId);
    if (has && current.length <= 1) {
      showToast('يجب إبقاء مصدر واحد على الأقل مفعّلاً لهذا التبويب');
      return;
    }
    state.selectedNewsSources[group] = has
      ? current.filter((/** @type {string} */ id) => id !== sourceId)
      : [...current, sourceId];
    savePreferences();
    refreshSourceNewsGroup(group);
    if (getActiveTabOrder()[state.activeTabIdx] === group) {
      switchCardTab(state.activeTabIdx, false);
    }
    openModal('settings');
  } else if (modalAction === 'onboarding-open-wizard') {
    state.onboardingStep = 0;
    openModal('onboarding');
  } else if (modalAction === 'onboarding-next' || modalAction === 'onboarding-skip') {
    state.onboardingStep = Math.min(5, Number(state.onboardingStep || 0) + 1);
    openModal('onboarding');
  } else if (modalAction === 'onboarding-back') {
    state.onboardingStep = Math.max(0, Number(state.onboardingStep || 0) - 1);
    openModal('onboarding');
  } else if (modalAction === 'onboarding-finish' || modalAction === 'onboarding-defaults') {
    state.onboardingDone = true;
    state.onboardingStep = 0;
    savePreferences();
    closeModal();
    showToast(
      modalAction === 'onboarding-defaults'
        ? 'تم البدء بالإعدادات الافتراضية — يمكنك تخصيص كل شيء من الإعدادات'
        : 'تم حفظ إعدادات الترحيب بنجاح'
    );
  } else if (modalAction === 'onboarding-later') {
    state.onboardingStep = 0;
    savePreferences();
    closeModal();
    showToast('يمكنك إكمال معالج الترحيب لاحقاً من قائمة الإعدادات');
  } else if (modalAction === 'onboarding-team' && el.dataset.team) {
    state.favoriteTeam = el.dataset.team;
    savePreferences();
    switchCardTab(state.activeTabIdx, false);
    openModal('onboarding');
  } else if (modalAction === 'onboarding-toggle-tab' && el.dataset.tabKey) {
    const key = el.dataset.tabKey;
    const has = state.enabledTabs.includes(key);
    if (has && state.enabledTabs.length <= 1) {
      showToast('يجب إبقاء تبويب واحد على الأقل مفعّلاً');
      return;
    }
    state.enabledTabs = has
      ? state.enabledTabs.filter((/** @type {string} */ k) => k !== key)
      : [...state.enabledTabs, key];
    savePreferences();
    switchCardTab(0, true);
    openModal('onboarding');
  } else if (modalAction === 'onboarding-toggle-source' && el.dataset.group && el.dataset.sourceId) {
    const group = /** @type {'worldNews' | 'localNews' | 'techNews'} */ (el.dataset.group);
    const sourceId = el.dataset.sourceId;
    const current = Array.isArray(state.selectedNewsSources?.[group])
      ? state.selectedNewsSources[group]
      : DEFAULT_SELECTED_NEWS_SOURCES[group];
    const has = current.includes(sourceId);
    if (has && current.length <= 1) {
      showToast('يجب إبقاء مصدر واحد على الأقل مفعّلاً لهذا التبويب');
      return;
    }
    state.selectedNewsSources[group] = has
      ? current.filter((/** @type {string} */ id) => id !== sourceId)
      : [...current, sourceId];
    savePreferences();
    refreshSourceNewsGroup(group);
    openModal('onboarding');
  } else if (modalAction === 'toggle-notif-flag' && el.dataset.flag) {
    const flag = el.dataset.flag;
    if (flag === 'notificationsEnabled') {
      state.notificationsEnabled = state.notificationsEnabled === false;
    } else if (flag === 'notifTasks') {
      state.notifTasks = state.notifTasks === false;
    } else if (flag === 'notifBirthdays') {
      state.notifBirthdays = state.notifBirthdays === false;
    } else if (flag === 'notifNational') {
      state.notifNational = state.notifNational === false;
    } else if (flag === 'notifGlobal') {
      state.notifGlobal = state.notifGlobal === false;
    } else if (flag === 'notifIslamic') {
      state.notifIslamic = state.notifIslamic === false;
    } else if (flag === 'notifQuietEnabled') {
      state.notifQuietEnabled = !state.notifQuietEnabled;
    } else if (flag === 'notifSound') {
      state.notifSound = state.notifSound === false;
    } else {
      return;
    }
    savePreferences();
    openModal('settings');
  } else if (modalAction === 'set-notif-option' && el.dataset.key) {
    const key = el.dataset.key;
    const value = Number(el.dataset.value || 0);
    if (key === 'notifLeadDays') {
      state.notifLeadDays = Math.min(30, Math.max(0, value));
    } else if (key === 'notifLeadHours') {
      state.notifLeadHours = Math.min(23, Math.max(0, value));
    } else if (key === 'notifRepeatCount') {
      state.notifRepeatCount = Math.min(10, Math.max(1, value));
    } else if (key === 'notifRepeatEveryMinutes') {
      state.notifRepeatEveryMinutes = Math.min(240, Math.max(5, value));
    } else if (key === 'notifQuietStart') {
      state.notifQuietStart = Math.min(23, Math.max(0, value));
    } else if (key === 'notifQuietEnd') {
      state.notifQuietEnd = Math.min(23, Math.max(0, value));
    } else if (key === 'notifTasksReminderHour') {
      state.notifTasksReminderHour = Math.min(23, Math.max(0, value));
    } else {
      return;
    }
    savePreferences();
    openModal('settings');
  } else if (modalAction === 'test-notification') {
    showNotificationPreview();
  } else if (modalAction === 'set-league-pref' && el.dataset.league) {
    state.leagueId = el.dataset.league;
    savePreferences();
    switchCardTab(state.activeTabIdx, false);
    openModal('settings');
  } else if (modalAction === 'toggle-modal-autorotate') {
    state.modalAutoRotate = state.modalAutoRotate === false;
    modalElapsedMs = 0;
    savePreferences();
    openModal('settings');
  } else if (modalAction === 'set-modal-rotate-sec' && el.dataset.sec) {
    state.modalAutoRotate = true;
    state.modalRotateSeconds = Number(el.dataset.sec || 12);
    modalElapsedMs = 0;
    savePreferences();
    openModal('settings');
  } else if (modalAction === 'set-modal-veil' && el.dataset.veil) {
    state.modalVeilMode = el.dataset.veil;
    applyLayoutVisibilityPrefs();
    savePreferences();
    openModal('settings');
  } else if (modalAction === 'toggle-nav-hints') {
    state.showNavHints = state.showNavHints === false;
    applyLayoutVisibilityPrefs();
    savePreferences();
    openModal('settings');
  } else if (modalAction === 'move-modal-window' && el.dataset.modalId && el.dataset.dir) {
    const arr = [...normalizeOrderList(state.modalOrder, DEFAULT_MODAL_ORDER)];
    const idx = arr.indexOf(el.dataset.modalId);
    const delta = el.dataset.dir === 'prev' ? -1 : 1;
    const targetIdx = idx + delta;
    if (idx >= 0 && targetIdx >= 0 && targetIdx < arr.length) {
      [arr[idx], arr[targetIdx]] = [arr[targetIdx], arr[idx]];
      state.modalOrder = arr;
      savePreferences();
      openModal('settings');
    }
  } else if (modalAction === 'toggle-modal-visibility' && el.dataset.modalId) {
    const mId = el.dataset.modalId;
    const hidden = Array.isArray(state.hiddenModalIds) ? [...state.hiddenModalIds] : [];
    const exists = hidden.includes(mId);
    if (!exists && DEFAULT_MODAL_ORDER.length - hidden.length <= 1) {
      showToast('يجب إبقاء نافذة توسعة واحدة على الأقل ظاهرة');
      return;
    }
    state.hiddenModalIds = exists
      ? hidden.filter((/** @type {string} */ id) => id !== mId)
      : [...hidden, mId];
    savePreferences();
    openModal('settings');
  } else if (modalAction === 'open-target-modal' && el.dataset.target) {
    openModal(el.dataset.target);
  } else if (modalAction === 'toggle-app-dock') {
    state.showAppDock = state.showAppDock === false;
    applyLayoutVisibilityPrefs();
    savePreferences();
    openModal('settings');
  } else if (modalAction === 'toggle-apps-grid-on-dock-down') {
    state.openAppsGridOnDockDown = state.openAppsGridOnDockDown === false;
    savePreferences();
    openModal('settings');
  } else if (modalAction === 'dock-scale-down') {
    state.dockScale = Math.max(
      DOCK_MIN_SCALE,
      Number(((state.dockScale ?? 1) - 0.05).toFixed(2))
    );
    applyLayoutVisibilityPrefs();
    savePreferences();
    openModal('settings');
  } else if (modalAction === 'dock-scale-up') {
    const nextScale = Number(((state.dockScale ?? 1) + 0.05).toFixed(2));
    if (nextScale > DOCK_MAX_SCALE) {
      showToast('تم الوصول للحد الأقصى لحجم التطبيقات (130%)');
      return;
    }
    state.dockScale = nextScale;
    applyLayoutVisibilityPrefs();
    savePreferences();
    openModal('settings');
  } else if (modalAction === 'dock-scale-reset') {
    state.dockScale = 1;
    applyLayoutVisibilityPrefs();
    savePreferences();
    openModal('settings');
  } else if (modalAction === 'dock-focus-down') {
    state.dockFocusScale = Math.max(
      DOCK_MIN_FOCUS,
      Number(((state.dockFocusScale ?? 1.08) - 0.02).toFixed(2))
    );
    applyLayoutVisibilityPrefs();
    savePreferences();
    openModal('settings');
  } else if (modalAction === 'dock-focus-up') {
    const nextFocus = Number(((state.dockFocusScale ?? 1.08) + 0.02).toFixed(2));
    if (nextFocus > DOCK_MAX_FOCUS) {
      showToast('تم الوصول للحد الأقصى لتكبير التركيز (124%)');
      return;
    }
    state.dockFocusScale = nextFocus;
    applyLayoutVisibilityPrefs();
    savePreferences();
    openModal('settings');
  } else if (modalAction === 'dock-focus-reset') {
    state.dockFocusScale = 1.08;
    applyLayoutVisibilityPrefs();
    savePreferences();
    openModal('settings');
  } else if (modalAction === 'dock-glow-down') {
    state.dockGlow = Math.max(
      DOCK_MIN_GLOW,
      Number(((state.dockGlow ?? 0.45) - 0.2).toFixed(2))
    );
    applyLayoutVisibilityPrefs();
    savePreferences();
    openModal('settings');
  } else if (modalAction === 'dock-glow-up') {
    const nextGlow = Number(((state.dockGlow ?? 0.45) + 0.2).toFixed(2));
    if (nextGlow > DOCK_MAX_GLOW) {
      state.dockGlow = DOCK_MAX_GLOW;
    } else {
      state.dockGlow = nextGlow;
    }
    applyLayoutVisibilityPrefs();
    savePreferences();
    openModal('settings');
  } else if (modalAction === 'dock-glow-set' && el.dataset.glow !== undefined) {
    state.dockGlow = Math.min(
      DOCK_MAX_GLOW,
      Math.max(DOCK_MIN_GLOW, Number(el.dataset.glow || 0))
    );
    applyLayoutVisibilityPrefs();
    savePreferences();
    openModal('settings');
  } else if (modalAction === 'set-dock-glow-mode' && el.dataset.mode) {
    state.dockGlowColorMode = ['app', 'custom'].includes(el.dataset.mode)
      ? el.dataset.mode
      : 'adaptive';
    if (Number(state.dockGlow ?? 0) === 0) {
      state.dockGlow = 0.65;
    }
    applyLayoutVisibilityPrefs();
    savePreferences();
    openModal('settings');
  } else if (modalAction === 'set-dock-glow-color' && el.dataset.colorHex) {
    state.dockGlowColorMode = 'custom';
    state.dockGlowColorHex = el.dataset.colorHex;
    applyLayoutVisibilityPrefs();
    savePreferences();
    openModal('settings');
  } else if (modalAction === 'dock-bg-alpha-down') {
    state.dockBgAlpha = Math.max(
      0,
      Number(((state.dockBgAlpha ?? 0) - 0.1).toFixed(2))
    );
    applyLayoutVisibilityPrefs();
    savePreferences();
    openModal('settings');
  } else if (modalAction === 'dock-bg-alpha-up') {
    state.dockBgAlpha = Math.min(
      1,
      Number(((state.dockBgAlpha ?? 0) + 0.1).toFixed(2))
    );
    applyLayoutVisibilityPrefs();
    savePreferences();
    openModal('settings');
  } else if (modalAction === 'dock-bg-alpha-set' && el.dataset.alpha !== undefined) {
    state.dockBgAlpha = Math.min(
      1,
      Math.max(0, Number(el.dataset.alpha || 0))
    );
    applyLayoutVisibilityPrefs();
    savePreferences();
    openModal('settings');
  } else if (modalAction === 'dock-round-down') {
    const cur = Number(state.dockRoundness ?? 25);
    state.dockShape = 'custom';
    state.dockRoundness = Math.max(0, cur - 15);
    applyLayoutVisibilityPrefs();
    renderAppDock();
    savePreferences();
    openModal('settings');
  } else if (modalAction === 'dock-round-up') {
    const cur = Number(state.dockRoundness ?? 25);
    state.dockShape = 'custom';
    state.dockRoundness = Math.min(100, cur + 15);
    applyLayoutVisibilityPrefs();
    renderAppDock();
    savePreferences();
    openModal('settings');
  } else if (modalAction === 'set-dock-shape' && el.dataset.shape) {
    const shape = el.dataset.shape;
    state.dockShape = shape;
    if (shape in DOCK_PRESET_ROUNDNESS) {
      state.dockRoundness = DOCK_PRESET_ROUNDNESS[shape];
    }
    applyLayoutVisibilityPrefs();
    renderAppDock();
    savePreferences();
    openModal('settings');
  } else if (modalAction === 'toggle-favorite-app' && el.dataset.appId) {
    const appId = el.dataset.appId;
    const app = getMenuAppById(appId);
    if (!app) return;
    const has = Array.isArray(state.enabledAppIds) && state.enabledAppIds.includes(appId);
    if (has) {
      if (state.enabledAppIds.length <= 1) {
        showToast('يجب إبقاء تطبيق واحد على الأقل في شريط المفضلة');
        return;
      }
      state.enabledAppIds = state.enabledAppIds.filter((/** @type {string} */ id) => id !== appId);
    } else {
      if (app.packageName && !getAllAvailableApps().some((a) => a.id === appId)) {
        const label = String(app.name || '');
        state.customApps = [
          ...(Array.isArray(state.customApps) ? state.customApps : []),
          {
            id: appId,
            name: label,
            category: 'تطبيق مثبّت',
            bg: (app.dominantColor ? app.dominantColor : '#1e293b'),
            color: '#f8fafc',
            glowRgb: '96, 178, 224',
            badgeText: label.length > 14 ? `${label.slice(0, 14)}..` : label,
            iconType: 'play',
            iconUrl: app.iconUrl || '',
            packageName: app.packageName,
          },
        ];
      }
      if (!Array.isArray(state.enabledAppIds)) state.enabledAppIds = [];
      if (!state.enabledAppIds.includes(appId)) {
        state.enabledAppIds = [...state.enabledAppIds, appId];
      }
      if (!Array.isArray(state.dockOrder)) state.dockOrder = [];
      if (!state.dockOrder.includes(appId)) {
        state.dockOrder = [...state.dockOrder, appId];
      }
    }
    renderAppDock();
    savePreferences();
    state.appOptionsId = '';
    closeModal();
    showToast(has ? 'تمت إزالة التطبيق من المفضلة' : 'تمت إضافة التطبيق إلى المفضلة');
  } else if (modalAction === 'toggle-hide-app' && el.dataset.appId) {
    const appId = el.dataset.appId;
    if (!Array.isArray(state.expAppHidden)) state.expAppHidden = [];
    const idx = state.expAppHidden.indexOf(appId);
    if (idx >= 0) {
      state.expAppHidden = state.expAppHidden.filter((/** @type {string} */ x) => x !== appId);
      showToast('تم إظهار التطبيق');
    } else {
      state.expAppHidden = [...state.expAppHidden, appId];
      showToast('تم إخفاء التطبيق');
    }
    renderAppDock();
    savePreferences();
    openModal('app-options');
  } else if (modalAction === 'toggle-move-menu') {
    state.appOptionsMoveOpen = !state.appOptionsMoveOpen;
    openModal('app-options');
  } else if (modalAction === 'app-info' && el.dataset.appId) {
    const app = getMenuAppById(el.dataset.appId);
    const bridge = /** @type {any} */ (window).AndroidTV;
    let opened = false;
    if (app?.packageName && bridge && typeof bridge.openAppInfo === 'function') {
      try {
        opened = Boolean(bridge.openAppInfo(app.packageName));
      } catch {
        opened = false;
      }
    }
    if (opened) {
      closeModal();
    } else {
      showToast(
        app
          ? `${app.name} · ${app.packageName || app.category || 'تطبيق'}`
          : 'معلومات التطبيق غير متاحة'
      );
    }
  } else if (modalAction === 'uninstall-app' && el.dataset.appId) {
    const appId = el.dataset.appId;
    const app = getMenuAppById(appId);
    if (app?.packageName) {
      const bridge = /** @type {any} */ (window).AndroidTV;
      let opened = false;
      if (bridge && typeof bridge.uninstallApp === 'function') {
        try {
          opened = Boolean(bridge.uninstallApp(app.packageName));
        } catch {
          opened = false;
        }
      }
      if (opened) {
        state.customApps = (Array.isArray(state.customApps) ? state.customApps : []).filter(
          (/** @type {any} */ a) => a.id !== appId
        );
        state.enabledAppIds = (Array.isArray(state.enabledAppIds) ? state.enabledAppIds : []).filter(
          (/** @type {string} */ id) => id !== appId
        );
        state.dockOrder = (Array.isArray(state.dockOrder) ? state.dockOrder : []).filter(
          (/** @type {string} */ id) => id !== appId
        );
        renderAppDock();
        savePreferences();
        closeModal();
        showToast('تم فتح نافذة إلغاء التثبيت');
      } else {
        showToast('تعذّر إلغاء التثبيت من هذا الجهاز');
      }
      return;
    }
    state.customApps = (Array.isArray(state.customApps) ? state.customApps : []).filter(
      (/** @type {any} */ a) => a.id !== appId
    );
    state.enabledAppIds = (Array.isArray(state.enabledAppIds) ? state.enabledAppIds : []).filter(
      (/** @type {string} */ id) => id !== appId
    );
    state.dockOrder = (Array.isArray(state.dockOrder) ? state.dockOrder : []).filter(
      (/** @type {string} */ id) => id !== appId
    );
    state.appOptionsId = '';
    renderAppDock();
    savePreferences();
    closeModal();
    showToast('تم حذف التطبيق من الشبكة');
  } else if (modalAction === 'open-dock-order') {
    state.appOptionsMoveOpen = false;
    openSettingsSectionById('dock');
  } else if (modalAction === 'reset-favorites') {
    state.enabledAppIds = [...DEFAULT_DOCK_APP_IDS];
    state.dockOrder = [
      ...TV_APPS.map((a) => a.id),
      ...(Array.isArray(state.customApps)
        ? state.customApps.map((/** @type {any} */ a) => a.id)
        : []),
    ];
    renderAppDock();
    savePreferences();
    openModal('app-options');
    showToast('تمت إعادة المفضلة الافتراضية');
  } else if (modalAction === 'move-dock-app' && el.dataset.appId && el.dataset.dir) {
    const orderedActive = getOrderedActiveDockIds();
    const idx = orderedActive.indexOf(el.dataset.appId);
    const delta = el.dataset.dir === 'prev' ? -1 : 1;
    const targetIdx = idx + delta;
    if (idx >= 0 && targetIdx >= 0 && targetIdx < orderedActive.length) {
      [orderedActive[idx], orderedActive[targetIdx]] = [
        orderedActive[targetIdx],
        orderedActive[idx],
      ];
      const allIds = getAllAvailableApps().map((a) => a.id);
      const rest = allIds.filter((id) => !orderedActive.includes(id));
      state.dockOrder = [...orderedActive, ...rest];
      renderAppDock();
      savePreferences();
      openModal(state.modalType === 'app-options' ? 'app-options' : 'settings');
    }
  } else if (modalAction === 'remove-dock-app' && el.dataset.appId) {
    const appId = el.dataset.appId;
    if (state.enabledAppIds.length <= 1) {
      showToast('يجب إبقاء تطبيق واحد على الأقل في شريط المفضلة');
      return;
    }
    state.enabledAppIds = state.enabledAppIds.filter((/** @type {string} */ id) => id !== appId);
    renderAppDock();
    savePreferences();
    if (state.modalType === 'app-options') {
      state.appOptionsId = '';
      closeModal();
      showToast('تمت إزالة التطبيق من شريط المفضلة');
    } else {
      openModal('settings');
    }
  } else if (modalAction === 'add-dock-app') {
    const select = /** @type {HTMLSelectElement | null} */ (document.getElementById('add-dock-app-select'));
    const appId = select ? select.value : '';
    if (!appId) {
      showToast('اختر تطبيقاً للإضافة');
      return;
    }
    if (!Array.isArray(state.enabledAppIds)) state.enabledAppIds = [];
    if (!state.enabledAppIds.includes(appId)) state.enabledAppIds.push(appId);
    if (!Array.isArray(state.dockOrder)) state.dockOrder = [];
    if (!state.dockOrder.includes(appId)) state.dockOrder.push(appId);
    renderAppDock();
    savePreferences();
    if (state.modalType === 'app-options') {
      openModal('app-options');
    } else {
      openModal(state.modalType || 'settings');
    }
    showToast('تمت إضافة التطبيق إلى شريط المفضلة');
  } else if (modalAction === 'uninstall-custom-app' && el.dataset.appId) {
    const appId = el.dataset.appId;
    state.customApps = (Array.isArray(state.customApps) ? state.customApps : []).filter(
      (/** @type {any} */ app) => app.id !== appId
    );
    state.enabledAppIds = state.enabledAppIds.filter((/** @type {string} */ id) => id !== appId);
    state.dockOrder = (Array.isArray(state.dockOrder) ? state.dockOrder : []).filter(
      (/** @type {string} */ id) => id !== appId
    );
    state.appOptionsId = '';
    renderAppDock();
    savePreferences();
    closeModal();
    showToast('تم إلغاء تثبيت التطبيق وحذفه من الشبكة');
  } else if (modalAction === 'add-dock-app' && el.dataset.appId) {
    const appId = el.dataset.appId;
    if (!state.enabledAppIds.includes(appId)) {
      state.enabledAppIds = [...state.enabledAppIds, appId];
    }
    if (!Array.isArray(state.dockOrder) || !state.dockOrder.includes(appId)) {
      state.dockOrder = [...(state.dockOrder || []), appId];
    }
    renderAppDock();
    savePreferences();
    openModal('settings');
  } else if (modalAction === 'add-custom-dock-app') {
    const nameInput = /** @type {HTMLInputElement | null} */ (
      document.getElementById('custom-app-name-input')
    );
    const iconSelect = /** @type {HTMLSelectElement | null} */ (
      document.getElementById('custom-app-icon-select')
    );
    const colorSelect = /** @type {HTMLSelectElement | null} */ (
      document.getElementById('custom-app-color-select')
    );
    const rawName = (nameInput ? nameInput.value : state.draftCustomAppName || '').trim();
    if (!rawName) {
      showToast('يرجى إدخال اسم التطبيق المراد إضافته أولاً');
      nameInput?.focus();
      return;
    }
    const iconType = iconSelect ? iconSelect.value : state.draftCustomAppIcon || 'play';
    const colorKey = colorSelect ? colorSelect.value : state.draftCustomAppColor || 'blue';
    const palette = CUSTOM_APP_PALETTES[colorKey] || CUSTOM_APP_PALETTES.blue;
    const newId = `custom-${Date.now()}`;
    const newApp = {
      id: newId,
      name: rawName,
      category: 'مفضلة مخصصة',
      bg: palette.bg,
      color: palette.color,
      glowRgb: palette.glowRgb,
      badgeText: rawName.length > 14 ? `${rawName.slice(0, 14)}..` : rawName,
      iconType,
    };
    state.customApps = [...(Array.isArray(state.customApps) ? state.customApps : []), newApp];
    state.enabledAppIds = [...state.enabledAppIds, newId];
    state.dockOrder = [...(Array.isArray(state.dockOrder) ? state.dockOrder : []), newId];
    state.draftCustomAppName = '';
    renderAppDock();
    savePreferences();
    showToast(`تمت إضافة "${rawName}" إلى شريط التطبيقات المفضلة`);
    openModal('settings');
  } else if (modalAction === 'toggle-dock-app' && el.dataset.appId) {
    const appId = el.dataset.appId;
    const has = state.enabledAppIds.includes(appId);
    if (has && state.enabledAppIds.length <= 1) {
      showToast('يجب إبقاء تطبيق واحد على الأقل في الشريط');
      return;
    }
    state.enabledAppIds = has
      ? state.enabledAppIds.filter((/** @type {string} */ id) => id !== appId)
      : [...state.enabledAppIds, appId];
    if (!has && (!Array.isArray(state.dockOrder) || !state.dockOrder.includes(appId))) {
      state.dockOrder = [...(state.dockOrder || []), appId];
    }
    renderAppDock();
    savePreferences();
    openModal(state.modalType || 'settings');
  } else if (modalAction === 'toggle-compact-bar') {
    state.showCompactBar = state.showCompactBar === false;
    applyLayoutVisibilityPrefs();
    savePreferences();
    openModal('settings');
  } else if (modalAction === 'compact-bar-alpha-down') {
    state.compactBarNoBlur = false;
    state.compactBarAlpha = Math.max(
      0.1,
      Number(((state.compactBarAlpha ?? 0.78) - 0.1).toFixed(2))
    );
    applyLayoutVisibilityPrefs();
    savePreferences();
    openModal('settings');
  } else if (modalAction === 'compact-bar-alpha-up') {
    state.compactBarNoBlur = false;
    state.compactBarAlpha = Math.min(
      1,
      Number(((state.compactBarAlpha ?? 0.78) + 0.1).toFixed(2))
    );
    applyLayoutVisibilityPrefs();
    savePreferences();
    openModal('settings');
  } else if (modalAction === 'compact-bar-alpha-set' && el.dataset.alpha) {
    state.compactBarNoBlur = false;
    state.compactBarAlpha = Math.min(
      1,
      Math.max(0.1, Number(el.dataset.alpha))
    );
    applyLayoutVisibilityPrefs();
    savePreferences();
    openModal('settings');
  } else if (modalAction === 'toggle-compact-bar-noblur') {
    state.compactBarNoBlur = !state.compactBarNoBlur;
    applyLayoutVisibilityPrefs();
    savePreferences();
    openModal('settings');
  } else if (modalAction === 'compact-bar-color-pull-down') {
    state.compactBarColorPull = Math.max(0, Math.round(((state.compactBarColorPull ?? 1) - 0.1) * 10) / 10);
    applyActiveThemeColors();
    applyLayoutVisibilityPrefs();
    savePreferences();
    openModal('settings');
  } else if (modalAction === 'compact-bar-color-pull-up') {
    state.compactBarColorPull = Math.min(1, Math.round(((state.compactBarColorPull ?? 1) + 0.1) * 10) / 10);
    applyActiveThemeColors();
    applyLayoutVisibilityPrefs();
    savePreferences();
    openModal('settings');
  } else if (modalAction === 'compact-bar-color-pull-reset') {
    state.compactBarColorPull = 1;
    applyActiveThemeColors();
    applyLayoutVisibilityPrefs();
    savePreferences();
    openModal('settings');
  } else if (modalAction === 'toggle-compact-bar-glass') {
    state.compactBarGlass = !state.compactBarGlass;
    applyLayoutVisibilityPrefs();
    savePreferences();
    openModal('settings');
  } else if (modalAction === 'toggle-compact-bar-dividers') {
    state.compactBarDividers = state.compactBarDividers === false;
    applyLayoutVisibilityPrefs();
    savePreferences();
    openModal('settings');
  } else if (modalAction === 'ticker-color-pull-down') {
    state.tickerColorPull = Math.max(0, Math.round(((state.tickerColorPull ?? 1) - 0.1) * 10) / 10);
    applyActiveThemeColors();
    savePreferences();
    openModal('settings');
  } else if (modalAction === 'ticker-color-pull-up') {
    state.tickerColorPull = Math.min(1, Math.round(((state.tickerColorPull ?? 1) + 0.1) * 10) / 10);
    applyActiveThemeColors();
    savePreferences();
    openModal('settings');
  } else if (modalAction === 'ticker-color-pull-reset') {
    state.tickerColorPull = 1;
    applyActiveThemeColors();
    savePreferences();
    openModal('settings');
  } else if (modalAction === 'move-info-slot' && el.dataset.slotIdx !== undefined && el.dataset.dir) {
    const slots = Array.isArray(state.compactBarSlots)
      ? [...state.compactBarSlots]
      : structuredClone(DEFAULT_COMPACT_SLOTS);
    const idx = Number(el.dataset.slotIdx);
    const delta = el.dataset.dir === 'prev' ? -1 : 1;
    const targetIdx = idx + delta;
    if (idx >= 0 && targetIdx >= 0 && targetIdx < slots.length) {
      [slots[idx], slots[targetIdx]] = [slots[targetIdx], slots[idx]];
      state.compactBarSlots = slots;
      renderCompactInfoBar();
      savePreferences();
      openModal('settings');
    }
  } else if (modalAction === 'toggle-info-slot-visibility' && el.dataset.slotIdx !== undefined) {
    const slots = Array.isArray(state.compactBarSlots)
      ? [...state.compactBarSlots]
      : structuredClone(DEFAULT_COMPACT_SLOTS);
    const idx = Number(el.dataset.slotIdx);
    if (slots[idx]) {
      slots[idx] = { ...slots[idx], visible: slots[idx].visible === false };
      state.compactBarSlots = slots;
      renderCompactInfoBar();
      savePreferences();
      openModal('settings');
    }
  } else if (modalAction === 'toggle-ticker-bar') {
    state.showTickerBar = state.showTickerBar === false;
    applyLayoutVisibilityPrefs();
    savePreferences();
    openModal('settings');
  } else if (modalAction === 'set-ticker-speed') {
    state.tickerSpeed = Number(el.dataset.speed || 45);
    savePreferences();
    renderMarqueeTicker();
    openModal('settings');
  } else if (modalAction === 'ticker-scale-down') {
    state.tickerScale = Math.max(
      TICKER_MIN_SCALE,
      Number(((state.tickerScale ?? 1) - 0.05).toFixed(2))
    );
    applyLayoutVisibilityPrefs();
    savePreferences();
    openModal('settings');
  } else if (modalAction === 'ticker-scale-up') {
    const nextScale = Number(((state.tickerScale ?? 1) + 0.05).toFixed(2));
    if (nextScale > TICKER_MAX_SCALE) {
      showToast('تم الوصول للحد الأقصى لحجم الشريط المتحرك (135%)');
      return;
    }
    state.tickerScale = nextScale;
    applyLayoutVisibilityPrefs();
    savePreferences();
    openModal('settings');
  } else if (modalAction === 'ticker-scale-reset') {
    state.tickerScale = 1;
    applyLayoutVisibilityPrefs();
    savePreferences();
    openModal('settings');
  } else if (modalAction === 'ticker-alpha-down') {
    state.tickerNoBlur = false;
    state.tickerAlpha = Math.max(
      TICKER_MIN_ALPHA,
      Number(((state.tickerAlpha ?? 0.76) - 0.1).toFixed(2))
    );
    applyLayoutVisibilityPrefs();
    savePreferences();
    openModal('settings');
  } else if (modalAction === 'ticker-alpha-up') {
    state.tickerNoBlur = false;
    state.tickerAlpha = Math.min(
      TICKER_MAX_ALPHA,
      Number(((state.tickerAlpha ?? 0.76) + 0.1).toFixed(2))
    );
    applyLayoutVisibilityPrefs();
    savePreferences();
    openModal('settings');
  } else if (modalAction === 'ticker-alpha-set' && el.dataset.alpha) {
    state.tickerNoBlur = false;
    state.tickerAlpha = Math.min(
      TICKER_MAX_ALPHA,
      Math.max(TICKER_MIN_ALPHA, Number(el.dataset.alpha || 0.76))
    );
    applyLayoutVisibilityPrefs();
    savePreferences();
    openModal('settings');
  } else if (modalAction === 'toggle-ticker-noblur') {
    state.tickerNoBlur = !state.tickerNoBlur;
    applyLayoutVisibilityPrefs();
    savePreferences();
    openModal('settings');
  } else if (modalAction === 'toggle-ticker-section' && el.dataset.section) {
    const secKey = /** @type {keyof typeof DEFAULT_TICKER_SECTIONS} */ (el.dataset.section);
    const cur = { ...(state.tickerSections || DEFAULT_TICKER_SECTIONS) };
    const enabledCount = Object.values(cur).filter(Boolean).length;
    if (cur[secKey] && enabledCount <= 1) {
      showToast('يجب إبقاء قسم واحد على الأقل مفعّلاً في الشريط المتحرك');
      return;
    }
    cur[secKey] = !cur[secKey];
    state.tickerSections = cur;
    savePreferences();
    renderMarqueeTicker();
    openModal('settings');
  } else if (modalAction === 'add-local-forex-pairs') {
    const cMeta = getCountryByCode(getActiveLocation().countryCode || 'PS');
    const localCode = cMeta.currencyCode || 'ILS';
    const localShort =
      FOREX_CURRENCIES_AR.find((c) => c.code === localCode)?.shortName || cMeta.currencyName;
    const localPairs = buildLocalCurrencyForexPairs(
      localCode,
      localShort,
      cMeta.currencySymbol
    );
    const existing = Array.isArray(state.forexItems) ? [...state.forexItems] : [];
    const existingIds = new Set(existing.map((/** @type {any} */ x) => x.id));
    const added = localPairs.filter((p) => !existingIds.has(p.id));
    if (added.length === 0) {
      showToast(`جميع أزواج ${cMeta.currencyName} المشهورة مضافة بالفعل`);
      return;
    }
    state.forexItems = [...added, ...existing];
    liveStore.markets = [...added, ...(liveStore.markets || [])];
    savePreferences();
    renderMarqueeTicker();
    refreshMarketsLive();
    showToast(`تمت إضافة ${added.length} أزواج لعملة ${cMeta.currencyName} بالعربية`);
    openModal('settings');
  } else if (modalAction === 'add-custom-forex-pair') {
    const baseSel = /** @type {HTMLSelectElement | null} */ (document.getElementById('forex-base-select'));
    const quoteSel = /** @type {HTMLSelectElement | null} */ (document.getElementById('forex-quote-select'));
    const baseCode = baseSel ? baseSel.value : state.draftForexBase || 'USD';
    const quoteCode = quoteSel ? quoteSel.value : state.draftForexQuote || 'ILS';
    if (baseCode === quoteCode) {
      showToast('يرجى اختيار عملتين مختلفتين لتكوين الزوج');
      return;
    }
    const id = `fx-${baseCode}-${quoteCode}`;
    const existing = Array.isArray(state.forexItems) ? [...state.forexItems] : [];
    if (existing.some((/** @type {any} */ x) => x.id === id)) {
      showToast('هذا الزوج مضاف بالفعل في القائمة');
      return;
    }
    const bMeta = FOREX_CURRENCIES_AR.find((c) => c.code === baseCode);
    const qMeta = FOREX_CURRENCIES_AR.find((c) => c.code === quoteCode);
    const newPair = {
      id,
      kind: 'forex',
      base: baseCode,
      quote: quoteCode,
      label: `${bMeta?.shortName || baseCode} / ${qMeta?.shortName || quoteCode}`,
      symbol: qMeta?.symbol || quoteCode,
      value: 'جاري الجلب...',
      delta: 'مباشر',
      trend: 'up',
    };
    state.forexItems = [newPair, ...existing];
    liveStore.markets = [newPair, ...(liveStore.markets || [])];
    savePreferences();
    renderMarqueeTicker();
    refreshMarketsLive();
    showToast(`تمت إضافة زوج: ${newPair.label}`);
    openModal('settings');
  } else if (modalAction === 'toggle-forex-commodity' && el.dataset.itemId) {
    const itemId = el.dataset.itemId;
    const existing = Array.isArray(state.forexItems) ? [...state.forexItems] : [];
    const exists = existing.some((/** @type {any} */ x) => x.id === itemId);
    if (exists) {
      if (existing.length <= 1) {
        showToast('يجب إبقاء عنصر واحد على الأقل في قائمة الفوركس');
        return;
      }
      state.forexItems = existing.filter((/** @type {any} */ x) => x.id !== itemId);
      liveStore.markets = (liveStore.markets || []).filter((/** @type {any} */ x) => x.id !== itemId);
    } else {
      const cmd = FOREX_COMMODITIES_CATALOG.find((c) => c.id === itemId);
      if (cmd) {
        state.forexItems = [...existing, { ...cmd }];
        liveStore.markets = [...(liveStore.markets || []), { ...cmd }];
      }
    }
    savePreferences();
    renderMarqueeTicker();
    refreshMarketsLive();
    openModal('settings');
  } else if (modalAction === 'remove-forex-item' && el.dataset.itemId) {
    const itemId = el.dataset.itemId;
    const existing = Array.isArray(state.forexItems) ? [...state.forexItems] : [];
    if (existing.length <= 1) {
      showToast('يجب إبقاء زوج أو عنصر واحد على الأقل');
      return;
    }
    state.forexItems = existing.filter((/** @type {any} */ x) => x.id !== itemId);
    liveStore.markets = (liveStore.markets || []).filter((/** @type {any} */ x) => x.id !== itemId);
    savePreferences();
    renderMarqueeTicker();
    openModal('settings');
  } else if (modalAction === 'focus-linked-section' && el.dataset.sectionId) {
    const secId = el.dataset.sectionId;
    if (secId === 'modals') {
      const visibleModals = getVisibleExpandedModals();
      const activeTab = getActiveTabOrder()[state.activeTabIdx];
      const targetModal = visibleModals.includes(activeTab)
        ? activeTab
        : visibleModals[0] || 'prayer';
      openModal(targetModal);
      return;
    }
    if (secId === 'device') {
      openSystemSettingsPage('device');
      return;
    }
    closeModal();
    if (secId === 'location') {
      const target = document.getElementById('btn-weather');
      if (target && !target.hidden) setFocusElement(target);
      highlightMainSection('btn-weather');
    } else if (secId === 'appearance') {
      const wpList = getWallpaperList();
      const curWp = wpList[state.wallpaperIdx] || wpList[0];
      showToast(`الخلفية الحالية: ${curWp?.name || ''}`);
    } else if (secId === 'topbar') {
      const btn = document.getElementById('btn-settings');
      if (btn) setFocusElement(btn);
      highlightMainSection('top-bar');
    } else if (secId === 'card') {
      if (state.showMainCard === false) {
        showToast('البطاقة الرئيسية مخفية حالياً');
        return;
      }
      const card = document.getElementById('main-info-card');
      if (card) setFocusElement(card);
      highlightMainSection('main-info-card');
    } else if (secId === 'dock') {
      const firstDock = /** @type {HTMLElement | null} */ (
        document.querySelector('#app-dock .app-card')
      );
      if (firstDock) setFocusElement(firstDock);
      highlightMainSection('dock-wrapper');
    } else if (secId === 'infobar') {
      highlightMainSection('compact-info-bar');
    } else if (secId === 'ticker') {
      highlightMainSection('ticker-bar');
    } else if (secId === 'fonts') {
      showToast('تُطبق الخطوط المختارة على الساعة والبطاقة والنصوص مباشرة');
      highlightMainSection('digital-clock');
      const card = document.getElementById('main-info-card');
      if (card && state.showMainCard !== false) {
        setFocusElement(card);
        highlightMainSection('main-info-card');
      }
    } else if (secId === 'radioWorship') {
      if (!state.toolsPinnedOpen) {
        state.toolsOpen = true;
        renderToolsInlineBar(false);
      }
      const radioBtn = document.getElementById('tool-btn-radio');
      if (radioBtn && !radioBtn.hidden) {
        setFocusElement(radioBtn);
        highlightMainSection('tool-btn-radio');
      } else {
        highlightMainSection('top-bar');
      }
    } else if (secId === 'notifications') {
      showNotificationPreview();
      highlightMainSection('adhan-banner');
    }
  } else if (modalAction === 'set-font-ui' && el.dataset.fontId) {
    state.fontUi = el.dataset.fontId;
    applyLayoutVisibilityPrefs();
    savePreferences();
    openModal('settings');
  } else if (modalAction === 'set-font-sacred' && el.dataset.fontId) {
    state.fontSacred = el.dataset.fontId;
    applyLayoutVisibilityPrefs();
    savePreferences();
    openModal('settings');
  } else if (modalAction === 'set-font-clock' && el.dataset.fontId) {
    state.fontClock = el.dataset.fontId;
    applyLayoutVisibilityPrefs();
    savePreferences();
    openModal('settings');
  } else if (modalAction === 'font-scale-down') {
    state.fontScale = Math.max(FONT_MIN_SCALE, Number(((state.fontScale ?? 1) - 0.05).toFixed(2)));
    applyLayoutVisibilityPrefs();
    savePreferences();
    openModal('settings');
  } else if (modalAction === 'font-scale-up') {
    const nextFontScale = Number(((state.fontScale ?? 1) + 0.05).toFixed(2));
    if (nextFontScale > FONT_MAX_SCALE) {
      showToast('تم الوصول للحد الأقصى لحجم الخط (125%)');
      return;
    }
    state.fontScale = nextFontScale;
    applyLayoutVisibilityPrefs();
    savePreferences();
    openModal('settings');
  } else if (modalAction === 'font-scale-reset') {
    state.fontScale = 1;
    applyLayoutVisibilityPrefs();
    savePreferences();
    openModal('settings');
  } else if (modalAction === 'set-font-weight' && el.dataset.weight) {
    const w = Number(el.dataset.weight || 400);
    state.fontWeightMode = [400, 500, 700].includes(w) ? w : 400;
    applyLayoutVisibilityPrefs();
    savePreferences();
    openModal('settings');
  } else if (modalAction === 'reset-fonts') {
    state.fontUi = 'tajawal';
    state.fontSacred = 'amiri';
    state.fontClock = 'tajawal';
    state.fontScale = 1;
    state.fontWeightMode = 400;
    applyLayoutVisibilityPrefs();
    savePreferences();
    showToast('تمت استعادة الخطوط الافتراضية');
    openModal('settings');
  } else if (modalAction === 'set-radio-scope' && el.dataset.scope) {
    const nextScope = el.dataset.scope;
    state.radioPlaybackScope = nextScope;
    if (nextScope === 'off' && state.radioPlaying && radioAudio && !radioAudio.paused) {
      wasPlayingMainBeforeScreensaver = false;
      radioAudio.pause();
    } else if (nextScope === 'main' && state.screensaver && state.radioPlaying && radioAudio) {
      radioAudio.pause();
    } else if (nextScope === 'screensaver' && !state.screensaver && state.radioPlaying && radioAudio) {
      radioAudio.pause();
    }
    savePreferences();
    openModal('settings');
  } else if (modalAction === 'set-radio-catalog-tab' && el.dataset.tab) {
    state.radioCatalogTab = el.dataset.tab;
    state.radioSearchQuery = '';
    openModal('settings');
  } else if (modalAction === 'toggle-radio-favorite' && el.dataset.stationId) {
    const id = el.dataset.stationId;
    const favs = Array.isArray(state.favoriteRadioIds) ? [...state.favoriteRadioIds] : [];
    const has = favs.includes(id);
    state.favoriteRadioIds = has ? favs.filter((/** @type {string} */ x) => x !== id) : [...favs, id];
    savePreferences();
    openModal('settings');
  } else if (modalAction === 'load-more-local-radios') {
    refreshLocalCountryRadios(getActiveLocation().countryCode, true);
  } else if (modalAction === 'load-all-reciters') {
    loadExpandedQuranReciters();
  } else if (modalAction === 'add-custom-radio') {
    const nameIn = /** @type {HTMLInputElement | null} */ (document.getElementById('custom-radio-name-input'));
    const urlIn = /** @type {HTMLInputElement | null} */ (document.getElementById('custom-radio-url-input'));
    const name = (nameIn ? nameIn.value : state.draftCustomRadioName || '').trim();
    const streamUrl = (urlIn ? urlIn.value : state.draftCustomRadioUrl || '').trim();
    if (!name || !/^https?:\/\//i.test(streamUrl)) {
      showToast('يرجى إدخال اسم الإذاعة ورابط بث مباشر صحيح يبدأ بـ https://');
      if (!name) nameIn?.focus();
      else urlIn?.focus();
      return;
    }
    const newStation = {
      id: `custom-rad-${Date.now()}`,
      name,
      city: 'إذاعة مضافة يدوياً',
      category: 'بث مباشر مخصص',
      group: 'custom',
      streamUrl,
    };
    state.customRadioStations = [newStation, ...(Array.isArray(state.customRadioStations) ? state.customRadioStations : [])];
    state.favoriteRadioIds = [...new Set([newStation.id, ...(state.favoriteRadioIds || [])])];
    state.draftCustomRadioName = '';
    state.draftCustomRadioUrl = '';
    state.radioCatalogTab = 'favorites';
    savePreferences();
    playRadioStation(newStation.id);
    showToast(`تمت إضافة "${name}" وتشغيلها`);
    openModal('settings');
  } else if (modalAction === 'set-adhan-subpanel' && el.dataset.subpanel) {
    state.adhanSubPanel = el.dataset.subpanel;
    openModal('settings');
  } else if (modalAction === 'set-adhan-scope' && el.dataset.scope) {
    const nextScope = el.dataset.scope;
    state.adhanScope = nextScope;
    state.adhanEnabled = nextScope !== 'off';
    if (nextScope === 'off' && liveStore.adhanPlaying) {
      stopAdhanPlayback(true);
    }
    savePreferences();
    openModal('settings');
  } else if (modalAction === 'set-adhan-autoplay' && el.dataset.mode) {
    state.adhanAutoPlay = el.dataset.mode === 'notify' ? 'notify' : 'auto';
    savePreferences();
    openModal('settings');
  } else if (modalAction === 'set-adhan-play-mode' && el.dataset.mode) {
    state.adhanPlayMode = el.dataset.mode === 'snippet' ? 'snippet' : 'full';
    savePreferences();
    openModal('settings');
  } else if (modalAction === 'set-adhan-snippet-sec' && el.dataset.sec) {
    state.adhanSnippetSeconds = Number(el.dataset.sec || 25);
    savePreferences();
    openModal('settings');
  } else if (modalAction === 'adhan-vol-down' || modalAction === 'adhan-vol-up') {
    const step = modalAction === 'adhan-vol-up' ? 0.1 : -0.1;
    const next = Math.max(0.1, Math.min(1, Math.round((Number(state.adhanVolume ?? 0.8) + step) * 10) / 10));
    state.adhanVolume = next;
    if (adhanAudio) adhanAudio.volume = next;
    if (adhanDuaAudio) adhanDuaAudio.volume = next;
    savePreferences();
    openModal('settings');
  } else if (modalAction === 'set-adhan-duck' && el.dataset.pct !== undefined) {
    state.adhanDuckLevel = Math.max(0, Math.min(0.5, Number(el.dataset.pct) / 100));
    savePreferences();
    openModal('settings');
  } else if (modalAction === 'toggle-adhan-reminder') {
    state.adhanReminderEnabled = !state.adhanReminderEnabled;
    savePreferences();
    openModal('settings');
  } else if (modalAction === 'set-adhan-reminder-min' && el.dataset.min) {
    state.adhanReminderMinutes = Number(el.dataset.min || 10);
    savePreferences();
    openModal('settings');
  } else if (modalAction === 'toggle-adhan-reminder-sound') {
    state.adhanReminderSound = !state.adhanReminderSound;
    savePreferences();
    openModal('settings');
  } else if (modalAction === 'toggle-adhan-dua') {
    state.adhanDuaEnabled = !state.adhanDuaEnabled;
    savePreferences();
    openModal('settings');
  } else if (modalAction === 'cycle-adhan-prayer-mode' && el.dataset.prayerId) {
    const pid = el.dataset.prayerId;
    const modes = ['full', 'snippet', 'silent', 'off'];
    const curModes = { ...(state.adhanPrayerModes || { fajr: 'full', dhuhr: 'full', asr: 'full', maghrib: 'full', isha: 'full' }) };
    const curM = curModes[pid] || 'full';
    const nextM = modes[(modes.indexOf(curM) + 1) % modes.length];
    curModes[pid] = nextM;
    state.adhanPrayerModes = curModes;
    state.adhanPrayers = { ...(state.adhanPrayers || {}), [pid]: nextM !== 'off' };
    savePreferences();
    openModal('settings');
  } else if (modalAction === 'set-all-prayers-full') {
    state.adhanPrayerModes = { fajr: 'full', dhuhr: 'full', asr: 'full', maghrib: 'full', isha: 'full' };
    state.adhanPrayers = { fajr: true, dhuhr: true, asr: true, maghrib: true, isha: true };
    savePreferences();
    openModal('settings');
  } else if (modalAction === 'select-adhan-voice' && el.dataset.adhanId) {
    state.selectedAdhanId = el.dataset.adhanId;
    savePreferences();
    openModal('settings');
  } else if (modalAction === 'select-fajr-adhan-voice' && el.dataset.adhanId) {
    state.selectedFajrAdhanId = el.dataset.adhanId;
    savePreferences();
    openModal('settings');
  } else if (modalAction === 'set-prayer-method' && el.dataset.methodId) {
    state.prayerMethod = el.dataset.methodId;
    savePreferences();
    refreshCityLiveFeeds(getActiveLocation());
    openModal('settings');
  } else if (modalAction === 'adjust-prayer-offset' && el.dataset.prayerId) {
    const pid = el.dataset.prayerId;
    const delta = Number(el.dataset.delta || 0);
    const curOffsets = { ...(state.prayerOffsets || { fajr: 0, sunrise: 0, dhuhr: 0, asr: 0, maghrib: 0, isha: 0 }) };
    curOffsets[pid] = Math.max(-15, Math.min(15, Number(curOffsets[pid] || 0) + delta));
    state.prayerOffsets = curOffsets;
    savePreferences();
    updateClockAndDates();
    switchCardTab(state.activeTabIdx, false);
    openModal('settings');
  } else if (modalAction === 'reset-prayer-offsets') {
    state.prayerOffsets = { fajr: 0, sunrise: 0, dhuhr: 0, asr: 0, maghrib: 0, isha: 0 };
    savePreferences();
    updateClockAndDates();
    switchCardTab(state.activeTabIdx, false);
    openModal('settings');
  } else if (modalAction === 'clear-adhan-log') {
    state.adhanHistoryLog = [];
    savePreferences();
    openModal('settings');
  } else if (modalAction === 'test-adhan') {
    const nextPrayer = getNextPrayerInfo().prayer;
    const overlayOk = startNativeAthanOverlay(nextPrayer, { testMode: true });
    playAdhanForPrayer(nextPrayer, { isTest: true });
    showToast(
      overlayOk
        ? 'بدأت تجربة الأذان: شريط على الشاشة + نافذة النظام + الصوت.'
        : 'بدأت تجربة الأذان بالشريط والصوت. النافذة العائمة تحتاج إذن «العرض فوق التطبيقات».'
    );
  } else if (modalAction === 'test-fajr-adhan') {
    const city = getCityData();
    const fajrPrayer = (city?.prayers || []).find((/** @type {any} */ p) => p.id === 'fajr') || {
      id: 'fajr',
      name: 'الفجر',
      adhan: '5:04 ص',
    };
    startNativeAthanOverlay(fajrPrayer, { testMode: true });
    playAdhanForPrayer(fajrPrayer, { isTest: true, forceFajrVoice: true });
  } else if (modalAction === 'play-pending-adhan') {
    const pending = notifyOnlyPendingPrayer || pendingAutoplayPrayer;
    if (pending) {
      const p = pending;
      pendingAutoplayPrayer = null;
      notifyOnlyPendingPrayer = null;
      playAdhanForPrayer(p.prayerObj, { ...(p.opts || {}), forcePlay: true });
    } else {
      playAdhanForPrayer(getNextPrayerInfo().prayer, { isTest: true });
    }
  } else if (modalAction === 'stop-adhan') {
    stopAdhanPlayback(true);
  } else if (modalAction === 'test-adhan-reminder') {
    const loc = getActiveLocation();
    const nextPrayer = getNextPrayerInfo().prayer;
    const remMin = Number(state.adhanReminderMinutes ?? 10);
    playNotificationChime();
    startNativeAthanOverlay(nextPrayer, { shortMode: true, testMode: true });
    showAdhanBanner({
      title: `تجربة تذكير قبل الأذان · ${nextPrayer.name}`,
      sub: `سوف ينبّهك الجهاز قبل الأذان بـ ${remMin} دقائق حسب توقيت ${loc.cityName} (${nextPrayer.adhan})`,
      showStopButton: false,
      autoHideMs: 20000,
    });
    showToast('هذا هو إشعار التذكير: شريط ذهبي أعلى الشاشة + نغمة تنبيه.');
  } else if (modalAction === 'request-overlay-permission') {
    requestAthanOverlayPermission();
  } else if (modalAction === 'check-overlay-permission') {
    const bridge = /** @type {any} */ (window).AdhanTV;
    if (!bridge || typeof bridge.canDrawOverlays !== 'function') {
      showToast('الفحص يعمل داخل تطبيق التلفزيون فقط.');
    } else {
      let granted = false;
      try { granted = Boolean(bridge.canDrawOverlays()); } catch { granted = false; }
      showToast(
        granted
          ? 'النظام يقول: إذن الظهور فوق التطبيقات ممنوح.'
          : 'النظام يقول: الإذن غير ممنوح. افتح صفحة الإذن وامنحه.'
      );
    }
  } else if (modalAction === 'dismiss-adhan-banner') {
    hideAdhanBanner();
  } else if (modalAction === 'tap-dhikr' && el.dataset.dhikrId) {
    const id = el.dataset.dhikrId;
    if ((state.adhkarRemaining[id] ?? 0) > 0) {
      state.adhkarRemaining[id] -= 1;
      updateClockAndDates();
      openModal('adhkar');
    }
  } else if (modalAction === 'reset-adhkar') {
    state.adhkarRemaining = Object.fromEntries(ADHKAR_LIST.map((d) => [d.id, d.count]));
    updateClockAndDates();
    openModal('adhkar');
  } else if (modalAction === 'set-wallpaper') {
    loadWallpaper(Number(el.dataset.idx || 0));
    openModal('settings');
  } else if (modalAction === 'set-fav-team' && el.dataset.team) {
    state.favoriteTeam = el.dataset.team;
    savePreferences();
    switchCardTab(state.activeTabIdx, false);
    openModal('settings');
  } else if (modalAction === 'toggle-autorotate') {
    state.autoRotate = !state.autoRotate;
    savePreferences();
    openModal('settings');
  } else if (modalAction === 'cycle-ticker') {
    const modes = ['all', 'markets', 'news'];
    state.tickerMode = modes[(modes.indexOf(state.tickerMode) + 1) % modes.length];
    savePreferences();
    renderMarqueeTicker();
    openModal('settings');
  } else if (modalAction === 'launch-app') {
    launchAppById(el.dataset.appId || '');
    closeModal();
    showToast(`جاري تشغيل تطبيق ${el.dataset.appName || ''}...`);
  } else if (modalAction === 'launch-device-app' && el.dataset.devicePackage) {
    const bridge = /** @type {any} */ (window).AndroidTV;
    const pkg = el.dataset.devicePackage;
    let launched = false;
    if (bridge && typeof bridge.launchApp === 'function') {
      try {
        launched = Boolean(bridge.launchApp(pkg));
      } catch {
        launched = false;
      }
    }
    closeModal();
    showToast(
      launched
        ? `جاري تشغيل ${el.dataset.appName || 'التطبيق'}...`
        : 'تعذّر تشغيل التطبيق على هذا الجهاز'
    );
  }
}

/**
 * Detect the Back button of a TV remote or Smart TV browser.
 * Android KEYCODE_BACK is 4, LG 461, Samsung Tizen 10009, plus the plain Esc/Backspace keys.
 * @param {KeyboardEvent} e
 */
function isBackKey(e) {
  const key = e.key;
  if (
    key === 'Escape' ||
    key === 'Esc' ||
    key === 'Backspace' ||
    key === 'GoBack' ||
    key === 'BrowserBack' ||
    key === 'XF86Back'
  ) {
    return true;
  }
  const code = e.keyCode || e.which || 0;
  return code === 4 || code === 8 || code === 27 || code === 461 || code === 10009;
}

/**
 * Perform one Back action: dismiss the screensaver, leave Mushaf fullscreen,
 * close an open modal, then collapse the inline tools bar.
 * Native TV wrappers call this through `window.__tvBack()`.
 * @returns {boolean} true when the back press was consumed by the app
 */
function handleBackRequest() {
  if (state.screensaver) {
    setScreensaver(false);
    return true;
  }
  if (cardTabsActive) {
    setCardTabsActive(false);
    return true;
  }
  if (state.modalType === 'mushaf' && state.mushafFullscreen) {
    state.mushafFullscreen = false;
    openModal('mushaf');
    return true;
  }
  const adhanBannerEl = document.getElementById('adhan-banner');
  // A stale "playing" flag (blocked audio, banner already auto-hidden) must not swallow
  // every Back press: only a visible banner or real audio counts as an active adhan.
  const adhanAudible =
    Boolean(adhanAudio && !adhanAudio.paused && !adhanAudio.ended) ||
    Boolean(adhanDuaAudio && !adhanDuaAudio.paused && !adhanDuaAudio.ended);
  if (liveStore.adhanBannerVisible || (adhanBannerEl && !adhanBannerEl.hidden) || adhanAudible) {
    stopAdhanPlayback(true);
    if (state.modalType) closeModal();
    return true;
  }
  // Inside the settings drill-down the Back key steps up one level: contents ->
  // headings -> settings list, and only then closes the panel.
  if (state.modalType === 'settings' && state.settingsView === 'detail') {
    const backBtn = /** @type {HTMLElement | null} */ (
      document.querySelector('[data-modal-action="settings-back"]')
    );
    if (backBtn) {
      backBtn.click();
      return true;
    }
  }
  if (state.modalType) {
    closeModal();
    return true;
  }
  if (state.toolsOpen && !state.toolsPinnedOpen) {
    state.toolsOpen = false;
    renderToolsInlineBar(false);
    const toolsBtn = document.getElementById('btn-tools');
    if (toolsBtn) setFocusElement(toolsBtn);
    return true;
  }
  return false;
}

/** @type {number | null} */
let dockHoldTimerId = null;
/** @type {HTMLElement | null} */
let dockHoldTarget = null;
let dockHoldTriggered = false;
// A long press on OK must own the whole physical key hold. Every repeat of that key
// used to keep firing after the options modal opened; focus then fell back to the info
// card, so a held OK showed "choose the tab you want to enter" instead of app options.
let confirmHoldConsumed = false;
let lastConfirmKeydownTs = 0;
// Set once the WebView sends an OK key release. Without it a tap and a hold look the same.
let confirmKeyupSeen = false;
// Hold time on the remote's OK key before the app options menu opens.
const OK_HOLD_MS = 350;

let suppressAppLaunchClick = false;
/** @type {DOMRect | null} */
let appMenuAnchor = null;
let overlayClickWired = false;

/** @param {HTMLElement} el */
function openDockAppOptions(el) {
  const appId =
    el.dataset.appId || (el.dataset.devicePackage ? `device:${el.dataset.devicePackage}` : '');
  const app = getMenuAppById(appId);
  if (!app) return;
  state.appOptionsId = appId;
  state.appOptionsMoveOpen = false;
  appMenuAnchor = el.getBoundingClientRect();
  openModal('app-options');
}

/**
 * Place the app context menu next to the tile that was long-pressed, clamped to the screen.
 * @param {HTMLElement} container
 */
function positionAppContextMenu(container) {
  const margin = 18;
  const vw = window.innerWidth;
  const vh = window.innerHeight;
  const width = container.offsetWidth || 340;
  const height = container.offsetHeight || 420;
  let left = vw / 2 - width / 2;
  let top = vh / 2 - height / 2;
  if (appMenuAnchor) {
    left = appMenuAnchor.left + appMenuAnchor.width / 2 - width / 2;
    top = appMenuAnchor.top - height - 14;
    if (top < margin) top = appMenuAnchor.bottom + 14;
  }
  left = Math.max(margin, Math.min(vw - width - margin, left));
  top = Math.max(margin, Math.min(vh - height - margin, top));
  container.style.position = 'absolute';
  container.style.left = `${Math.round(left)}px`;
  container.style.top = `${Math.round(top)}px`;
  container.style.margin = '0';
}

function cancelDockLongPress() {
  if (dockHoldTimerId) window.clearTimeout(dockHoldTimerId);
  dockHoldTimerId = null;
  dockHoldTarget = null;
  dockHoldTriggered = false;
}

/**
 * @param {HTMLElement} el
 * @param {boolean} [fromKeyPress] true only for a held remote OK key (never for touch),
 *   so a touch long press does not swallow the next OK press.
 * @param {number} [holdMs] how long the press must last before the options menu opens.
 */
function beginDockLongPress(el, fromKeyPress = false, holdMs = 500) {
  if (dockHoldTimerId) window.clearTimeout(dockHoldTimerId);
  dockHoldTarget = el;
  dockHoldTriggered = false;
  dockHoldTimerId = window.setTimeout(() => {
    dockHoldTimerId = null;
    if (dockHoldTarget !== el) return;
    if (fromKeyPress && !confirmKeyupSeen) {
      // This WebView sends no OK release, so a tap and a hold look the same.
      // Launch at once instead of trapping the viewer in the options menu.
      dockHoldTarget = null;
      confirmHoldConsumed = true;
      lastConfirmKeydownTs = performance.now();
      handleActionElement(el);
      return;
    }
    dockHoldTriggered = true;
    confirmHoldConsumed = fromKeyPress;
    lastConfirmKeydownTs = performance.now();
    // The click that follows a long press must not also launch the app.
    suppressAppLaunchClick = true;
    window.setTimeout(() => {
      suppressAppLaunchClick = false;
    }, 700);
    openDockAppOptions(el);
  }, holdMs);
}

/**
 * Pointer/touch long-press on dock app cards. A phone or a touch TV never sent the
 * remote's key-hold, so the options menu was unreachable there; contextmenu is the
 * second path a touch WebView fires on a long press.
 */
function wireAppLongPress() {
  const root = document.getElementById('app');
  if (!root) return;

  const overlay = document.getElementById('modal-overlay');
  if (overlay && !overlayClickWired) {
    overlayClickWired = true;
    // A compact context menu closes when the dimmed area around it is clicked.
    overlay.addEventListener('click', (event) => {
      if (event.target === overlay) closeModal();
    });
  }

  /** @param {Event} event @returns {HTMLElement | null} */
  const cardFromEvent = (event) => {
    const target = event.target instanceof Element ? event.target : null;
    const card = target ? target.closest('.app-card, .apps-drawer-item[data-app-id]') : null;
    return /** @type {HTMLElement | null} */ (card);
  };

  root.addEventListener('pointerdown', (event) => {
    const card = cardFromEvent(event);
    if (!card) return;
    setFocusElement(card);
    beginDockLongPress(card);
  });

  for (const type of ['pointerup', 'pointercancel', 'pointerleave']) {
    root.addEventListener(type, (event) => {
      if (!cardFromEvent(event)) return;
      if (dockHoldTriggered) return;
      if (dockHoldTimerId) {
        window.clearTimeout(dockHoldTimerId);
        dockHoldTimerId = null;
        dockHoldTarget = null;
      }
    });
  }

  root.addEventListener('contextmenu', (event) => {
    const card = cardFromEvent(event);
    if (!card) return;
    event.preventDefault();
    // If the long-press timer already opened the menu, do not open it again.
    if (dockHoldTriggered) {
      dockHoldTriggered = false;
      dockHoldTarget = null;
      return;
    }
    cancelDockLongPress();
    suppressAppLaunchClick = true;
    window.setTimeout(() => {
      suppressAppLaunchClick = false;
    }, 700);
    openDockAppOptions(card);
  });
}

/**
 * OK on a TV remote arrives as Enter in most browsers, but some WebViews report it as
 * Select/Accept or only through keyCode 13/23/66, so accept every known form.
 * @param {KeyboardEvent} e
 */
function isConfirmKey(e) {
  return (
    e.key === 'Enter' ||
    e.key === ' ' ||
    e.key === 'Select' ||
    e.key === 'Accept' ||
    e.keyCode === 13 ||
    e.keyCode === 23 ||
    e.keyCode === 66
  );
}

/** @param {KeyboardEvent} e */
function handleKeyUp(e) {
  if (!isConfirmKey(e)) return;
  confirmKeyupSeen = true;
  // The held key is released: the next OK press is a fresh one again.
  confirmHoldConsumed = false;
  if (!dockHoldTarget) return;
  const target = dockHoldTarget;
  const triggered = dockHoldTriggered;
  if (dockHoldTimerId) {
    window.clearTimeout(dockHoldTimerId);
    dockHoldTimerId = null;
  }
  dockHoldTarget = null;
  dockHoldTriggered = false;
  if (!triggered) handleActionElement(target);
}

/** @param {KeyboardEvent} e */
let rapidNavTimer = null;
let topBarLastNavTs = 0;
let topBarFocusedIndex = -1;
function markRapidNav() {
  document.documentElement.classList.add('is-rapid-nav');
  if (rapidNavTimer) window.clearTimeout(rapidNavTimer);
  rapidNavTimer = window.setTimeout(() => {
    document.documentElement.classList.remove('is-rapid-nav');
    rapidNavTimer = null;
  }, 320);
}

function handleKeyDown(e) {
  if (state.screensaver) {
    e.preventDefault();
    setScreensaver(false);
    return;
  }
  if (state.searchOpen) {
    handleSearchKey(e);
    return;
  }
  if (e.key === '/' && !state.modalType) {
    e.preventDefault();
    openSearch();
    return;
  }
  if (e.key && e.key.startsWith('Arrow')) markRapidNav();

  const targetEl = /** @type {HTMLElement | null} */ (e.target);
  const targetTag = targetEl ? targetEl.tagName : '';
  // ▲▼ on a focused <select> or text field used to be swallowed for good, trapping the
  // D-pad inside the control (the settings search box could not be left at all). They now
  // leave the control, while ◄ ► and OK still work natively inside it.
  const verticalEscape =
    (targetTag === 'SELECT' || targetTag === 'INPUT') &&
    (e.key === 'ArrowUp' || e.key === 'ArrowDown');
  if (verticalEscape && targetEl) {
    targetEl.blur();
    if (activeFocusEl !== targetEl) setFocusElement(targetEl);
  }
        if (
        targetEl &&
        !verticalEscape &&
        (targetTag === 'INPUT' || targetTag === 'TEXTAREA' || targetTag === 'SELECT')
      ) {
    if (isBackKey(e)) {
      e.preventDefault();
      targetEl.blur();
      return;
    }
    if (e.key === 'Enter' && targetEl.tagName === 'INPUT') {
      e.preventDefault();
      if (targetEl.id === 'settings-note-input' || targetEl.id === 'modal-note-input') {
        const prefix = targetEl.id.startsWith('modal-') ? 'modal' : 'settings';
        const btn = /** @type {HTMLElement | null} */ (
          document.querySelector(`[data-modal-action="save-new-note"][data-form-prefix="${prefix}"]`)
        );
        if (btn) handleActionElement(btn);
      } else if (
        targetEl.id === 'settings-bd-name' ||
        targetEl.id === 'modal-bd-name' ||
        targetEl.id === 'settings-bd-year' ||
        targetEl.id === 'modal-bd-year'
      ) {
        const prefix = targetEl.id.startsWith('modal-') ? 'modal' : 'settings';
        const btn = /** @type {HTMLElement | null} */ (
          document.querySelector(`[data-modal-action="save-new-birthday"][data-form-prefix="${prefix}"]`)
        );
        if (btn) handleActionElement(btn);
      } else if (targetEl.id === 'location-search-input') {
        const btn = /** @type {HTMLElement | null} */ (
          document.querySelector('[data-modal-action="search-location"]')
        );
        if (btn) handleActionElement(btn);
      } else if (targetEl.id === 'custom-app-name-input') {
        const btn = /** @type {HTMLElement | null} */ (
          document.querySelector('[data-modal-action="add-custom-dock-app"]')
        );
        if (btn) handleActionElement(btn);
      } else if (targetEl.id === 'custom-radio-name-input' || targetEl.id === 'custom-radio-url-input') {
        const btn = /** @type {HTMLElement | null} */ (
          document.querySelector('[data-modal-action="add-custom-radio"]')
        );
        if (btn) handleActionElement(btn);
      }
    }
    return;
  }

  const key = e.key;
  if (state.modalType) modalElapsedMs = 0;

  if (isBackKey(e)) {
    e.preventDefault();
    handleBackRequest();
    return;
  }

  if (isConfirmKey(e)) {
    const nowTs = performance.now();
    if (confirmHoldConsumed) {
      // Some TV WebViews never deliver the OK keyup, so a repeat gap is also treated as
      // a fresh press instead of swallowing every later OK forever.
      const freshPress = !e.repeat && nowTs - lastConfirmKeydownTs > 1200;
      lastConfirmKeydownTs = nowTs;
      if (!freshPress) {
        e.preventDefault();
        return;
      }
      confirmHoldConsumed = false;
    }
    lastConfirmKeydownTs = nowTs;
    if (activeFocusEl) {
      e.preventDefault();
      if (activeFocusEl.id === 'main-info-card' && !cardTabsActive) {
        setCardTabsActive(true);
        try { syncCardProgress(getCardRotateMs(), false); } catch (e) {}
        showToast('اختر التبويب بـ ◄ ► ثم اضغط OK لعرض التفاصيل');
        return;
      }
      // On an app tile a short OK press launches on release, and a 350 ms hold opens
      // the app options. Every other control still acts at once on the key down.
      const appTile =
        /** @type {HTMLElement | null} */ (
          activeFocusEl.closest('.app-card, .apps-drawer-item[data-app-id]')
        ) || null;
      if (appTile) {
        e.preventDefault();
        // Key repeats belong to the press that already started the hold timer.
        if (e.repeat) return;
        beginDockLongPress(appTile, true, OK_HOLD_MS);
        return;
      }
      // The press is marked as used, so key repeats do nothing and the matching
      // keyup cannot run the action a second time.
      confirmHoldConsumed = true;
      lastConfirmKeydownTs = nowTs;
      handleActionElement(activeFocusEl);
    }
    return;
  }

  if (!['ArrowLeft', 'ArrowRight', 'ArrowUp', 'ArrowDown'].includes(key)) return;
  e.preventDefault();

  // Modal D-pad navigation (including ◄ ► switching between visible expanded modals in user-defined order)
  if (state.modalType) {
    const visibleModalOrder = getVisibleExpandedModals();
    const modalIdx = visibleModalOrder.indexOf(state.modalType);
    const container = document.getElementById('modal-container');
    if (!container) return;
    const modalFocusables = /** @type {HTMLElement[]} */ (
      Array.from(container.querySelectorAll('.focusable'))
    );
    // Settings has a fixed two-pane layout (sections right, details left). Pure geometric
    // navigation can strand focus on the wrong pane and skip the end of the section list,
    // so navigate it with explicit pane-aware arrows. OK is what opens a section; merely
    // moving over an item never changes the view.
    if (state.modalType === 'settings') {
      container.classList.add('is-navigating');
      requestAnimationFrame(() => container.classList.remove('is-navigating'));
      // Drill-down list/section views use different wrappers from the split layout, so
      // fall back to them; otherwise the pane-aware arrows never apply to a section.
      const navPane = /** @type {HTMLElement | null} */ (
        container.querySelector('.settings-nav-pane, .settings-accordion-list')
      );
      const detailPane = /** @type {HTMLElement | null} */ (
        container.querySelector('.settings-detail-pane, .settings-detail-view')
      );
      // Recompute focusable lists every key press: a stale cache (e.g. after a toggle
      // reveals/hides controls) caused arrow navigation to skip or jump over elements.
      container._settingsNavItems = navPane
        ? /** @type {HTMLElement[]} */ (Array.from(navPane.querySelectorAll('.focusable')))
        : [];
      container._settingsDetailItems = detailPane
        ? /** @type {HTMLElement[]} */ (Array.from(detailPane.querySelectorAll('.focusable')))
        : [];
      // In the drill-down layout only one pane exists at a time (the list is replaced by
      // the section), so require either pane, not both.
      if (navPane || detailPane) {
        const usable = (/** @type {Element} */ node) =>
          node.getClientRects().length > 0 &&
          !(/** @type {any} */ (node)).disabled;
        const navItems = (container._settingsNavItems || []).filter(usable);
        const detailItems = (container._settingsDetailItems || []).filter(usable);
        const inNav = Boolean(activeFocusEl && navPane && navPane.contains(activeFocusEl));
        const inDetail = Boolean(
          activeFocusEl && detailPane && detailPane.contains(activeFocusEl)
        );

        if (inNav && state.gridListMode === true) {
          const gridTarget = findNearestInDirection(navItems, activeFocusEl, key);
          if (gridTarget) setFocusElement(gridTarget);
          return;
        }

        if (inNav) {
          if (key === 'ArrowUp' || key === 'ArrowDown') {
            const navIdx = navItems.indexOf(/** @type {HTMLElement} */ (activeFocusEl));
            const nextNav = navItems[navIdx + (key === 'ArrowDown' ? 1 : -1)];
            if (nextNav) setFocusElement(nextNav);
            return;
          }
          if (key === 'ArrowLeft') {
            const target =
              (activeFocusEl && findNearestInDirection(detailItems, activeFocusEl, 'ArrowLeft')) ||
              detailItems[0];
            if (target) setFocusElement(target);
            return;
          }
          if (key === 'ArrowRight') return;
        }

        // Third layer: open directional navigation in all four directions.
        // It is separate from the second layer (headings) and from the
        // row-by-row fallback used by simple/grid modes.
        if (inDetail && activeFocusEl && activeFocusEl.closest('.settings-inline-body')) {
          let thirdNext = findNearestInDirection(
            detailItems,
            activeFocusEl,
            /** @type {any} */ (key)
          );
          // Fallback: if spatial search finds nothing (or would skip), move one
          // step in DOM order so no control is unreachable.
          if (!thirdNext) {
            const idx = detailItems.indexOf(/** @type {HTMLElement} */ (activeFocusEl));
            thirdNext =
              idx >= 0
                ? detailItems[idx + (key === 'ArrowDown' || key === 'ArrowRight' ? 1 : -1)] || null
                : null;
          }
          if (thirdNext) setFocusElement(thirdNext);
          return;
        }

        if (inDetail && (state.simpleListMode === true || state.gridListMode === true)) {
          // Two-column screens (the heading grid, the compact button grid) need spatial
          // movement; single-column contents stay linear so that no row is skipped.
          const inColumnGrid = Boolean(
            activeFocusEl &&
              /** @type {HTMLElement} */ (activeFocusEl).closest('.settings-group-list.is-grid')
          );
          if (inColumnGrid) {
            const gridCandidates = detailItems.filter((el) =>
              /** @type {HTMLElement} */ (el).classList.contains('settings-group-item')
            );
            const gridNext = findNearestInDirection(
              gridCandidates.length ? gridCandidates : detailItems,
              /** @type {HTMLElement} */ (activeFocusEl),
              /** @type {any} */ (key)
            );
            if (gridNext) setFocusElement(gridNext);
            return;
          }
          // Reorder lists (compound rows) need row-aware navigation so ▲/▼ move to
          // the same control slot in the next row and ◄/► move within the row.
          const inReorderList = Boolean(
            activeFocusEl &&
              /** @type {HTMLElement} */ (activeFocusEl).closest('.settings-reorder-list')
          );
          if (inReorderList) {
            // Inline row-aware navigation (avoids stale helper cache).
            const __container = /** @type {HTMLElement | null} */ (activeFocusEl.closest('.settings-reorder-list'));
            let __next = null;
            if (__container) {
              const __rowNodes = Array.from(__container.querySelectorAll('.settings-reorder-row')).filter(
                (el) => (/** @type {HTMLElement} */ (el)).getClientRects().length > 0
              );
              const __rows = __rowNodes.length > 0 ? __rowNodes : [activeFocusEl];
              const __dense = Boolean(__container.closest('.is-dense-grid'));
              const __cols = __dense ? 2 : 1;
              const __gridRows = Math.ceil(__rows.length / __cols);
              const __currentRow = /** @type {HTMLElement} */ (activeFocusEl.closest('.settings-reorder-row')) || activeFocusEl;
              let __rowIndex = __rows.indexOf(__currentRow);
              if (__rowIndex < 0) __rowIndex = __rows.findIndex((r) => r.contains(activeFocusEl));
              const __gridRow = Math.floor(__rowIndex / __cols);
              const __gridCol = __rowIndex % __cols;
              const __usable = (/** @type {any} */ node) => node.getClientRects().length > 0 && !node.disabled;
              const __allCurrent = Array.from(__currentRow.querySelectorAll('.focusable'));
              const __idxAll = __allCurrent.indexOf(activeFocusEl);
              if (key === 'ArrowDown') {
                const __nextGridRow = __gridRow + 1;
                if (__nextGridRow < __gridRows) {
                  const __targetRowIndex = __nextGridRow * __cols + __gridCol;
                  if (__targetRowIndex < __rows.length) {
                    const __allTarget = Array.from(/** @type {HTMLElement} */ (__rows[__targetRowIndex]).querySelectorAll('.focusable'));
                    let __tb = __idxAll >= 0 ? __allTarget[__idxAll] : null;
                    if (__tb && /** @type {any} */ (__tb).disabled) {
                      __tb = __allTarget.find((el) => !/** @type {any} */ (el).disabled) || null;
                    }
                    if (__tb && !/** @type {any} */ (__tb).disabled) __next = /** @type {HTMLElement} */ (__tb);
                  }
                }
              } else if (key === 'ArrowUp') {
                const __prevGridRow = __gridRow - 1;
                if (__prevGridRow >= 0) {
                  const __targetRowIndex = __prevGridRow * __cols + __gridCol;
                  if (__targetRowIndex >= 0 && __targetRowIndex < __rows.length) {
                    const __allTarget = Array.from(/** @type {HTMLElement} */ (__rows[__targetRowIndex]).querySelectorAll('.focusable'));
                    let __tb = __idxAll >= 0 ? __allTarget[__idxAll] : null;
                    if (__tb && /** @type {any} */ (__tb).disabled) {
                      __tb = __allTarget.find((el) => !/** @type {any} */ (el).disabled) || null;
                    }
                    if (__tb && !/** @type {any} */ (__tb).disabled) __next = /** @type {HTMLElement} */ (__tb);
                  }
                }
              } else if (key === 'ArrowRight') {
                const __curFocusables = __allCurrent.filter(__usable);
                const __bi = __curFocusables.indexOf(activeFocusEl);
                if (__bi >= 0 && __bi + 1 < __curFocusables.length) {
                  __next = __curFocusables[__bi + 1];
                } else if (__gridCol + 1 < __cols) {
                  const __tri = __gridRow * __cols + (__gridCol + 1);
                  if (__tri < __rows.length) {
                    const __tf = Array.from(/** @type {HTMLElement} */ (__rows[__tri]).querySelectorAll('.focusable')).filter(__usable);
                    if (__tf.length) __next = __tf[0];
                  }
                } else {
                  const __ngr = __gridRow + 1;
                  if (__ngr < __gridRows) {
                    const __tri = __ngr * __cols;
                    if (__tri < __rows.length) {
                      const __tf = Array.from(/** @type {HTMLElement} */ (__rows[__tri]).querySelectorAll('.focusable')).filter(__usable);
                      if (__tf.length) __next = __tf[0];
                    }
                  }
                }
              } else if (key === 'ArrowLeft') {
                const __curFocusables = __allCurrent.filter(__usable);
                const __bi = __curFocusables.indexOf(activeFocusEl);
                if (__bi > 0) {
                  __next = __curFocusables[__bi - 1];
                } else if (__gridCol > 0) {
                  const __tri = __gridRow * __cols + (__gridCol - 1);
                  if (__tri >= 0 && __tri < __rows.length) {
                    const __tf = Array.from(/** @type {HTMLElement} */ (__rows[__tri]).querySelectorAll('.focusable')).filter(__usable);
                    if (__tf.length) __next = __tf[__tf.length - 1];
                  }
                } else {
                  const __pgr = __gridRow - 1;
                  if (__pgr >= 0) {
                    const __lastCol = Math.min(__cols, __rows.length - __pgr * __cols) - 1;
                    const __tri = __pgr * __cols + __lastCol;
                    if (__tri >= 0 && __tri < __rows.length) {
                      const __tf = Array.from(/** @type {HTMLElement} */ (__rows[__tri]).querySelectorAll('.focusable')).filter(__usable);
                      if (__tf.length) __next = __tf[__tf.length - 1];
                    }
                  }
                }
              }
            }
            if (__next) setFocusElement(__next);
            return;
          }
          // Simple/grid mode: linear item-by-item navigation avoids row-group jumps.
          const idx = detailItems.indexOf(/** @type {HTMLElement} */ (activeFocusEl));
          const next = detailItems[idx + (key === 'ArrowDown' ? 1 : (key === 'ArrowUp' ? -1 : 0))];
          if (next) setFocusElement(next);
          return;
        }

        if (inDetail) {
          // Group the controls of the open section into visual rows once per key press.
          // Row-by-row movement guarantees that every control (the GPS button, the
          // search row, the pills of a strip) is reachable instead of being skipped by
          // pure geometry, and ◄/► stay inside the row until its right-hand edge.
          // Batch layout reads to avoid forced reflow per item.
          const rects = detailItems.map((item) => item.getBoundingClientRect());
          /** @type {{ centerY: number, items: HTMLElement[] }[]} */
          const rows = [];
          detailItems.forEach((item, i) => {
            const rect = rects[i];
            const centerY = rect.top + rect.height / 2;
            const row = rows.find(
              (r) => Math.abs(r.centerY - centerY) <= Math.max(10, rect.height * 0.5)
            );
            if (row) {
              row.items.push(item);
            } else {
              rows.push({ centerY, items: [item] });
            }
          });
          rows.sort((a, b) => a.centerY - b.centerY);

          const focusNow = activeFocusEl;
          const currentRow = focusNow
            ? rows.find((r) => r.items.includes(focusNow))
            : rows[0];
          if (!currentRow) {
            if (detailItems[0]) setFocusElement(detailItems[0]);
            return;
          }

          if (key === 'ArrowLeft' || key === 'ArrowRight') {
            // RTL rows are laid out right-to-left, so ► is the previous DOM item.
            const step = key === 'ArrowRight' ? -1 : 1;
            const pos = focusNow ? currentRow.items.indexOf(focusNow) : 0;
            const next = currentRow.items[pos + step];
            if (next) {
              setFocusElement(next);
              return;
            }
            // Stay inside the row at edges; do not auto-jump to the section list.
            return;
          }

          // Single-row content: vertical arrows must not masquerade as horizontal moves.
          if (rows.length <= 1) return;

          const rowIdx = rows.indexOf(currentRow);
          const nextRow = rows[rowIdx + (key === 'ArrowDown' ? 1 : -1)];
          if (nextRow) {
            const curRect = focusNow
              ? focusNow.getBoundingClientRect()
              : { left: 0, width: 0 };
            const cx = curRect.left + curRect.width / 2;
            let best = nextRow.items[0];
            let bestDist = Infinity;
            for (const item of nextRow.items) {
              const rect = item.getBoundingClientRect();
              const dist = Math.abs(rect.left + rect.width / 2 - cx);
              if (dist < bestDist) {
                bestDist = dist;
                best = item;
              }
            }
            setFocusElement(best);
          } else {
            // Last (or first) row: continue in DOM order so a control that shares the
            // final row, such as the search button next to its input, stays reachable.
            const idx = focusNow ? detailItems.indexOf(focusNow) : -1;
            const fallback = idx >= 0 ? detailItems[idx + (key === 'ArrowDown' ? 1 : -1)] : null;
            if (fallback) setFocusElement(fallback);
          }
          return;
        }
      }
    }

    const current = activeFocusEl && container.contains(activeFocusEl) ? activeFocusEl : modalFocusables[0];
    const nextEl = current ? findNearestInDirection(modalFocusables, current, /** @type {any} */ (key)) : null;

    if (nextEl) {
      // Only move the highlight. Opening a section or an article needs an explicit OK
      // press, so passing over an item doesn't reload the pane underneath the user.
      setFocusElement(nextEl);
      return;
    }

    // No focusable target in this direction: still let the user read long modal content
    // by scrolling the modal container up/down with the D-pad.
    if (key === 'ArrowDown' || key === 'ArrowUp') {
      const scroller = container;
      const step = Math.max(120, Math.round(scroller.clientHeight * 0.6));
      scroller.scrollTop += key === 'ArrowDown' ? step : -step;
      return;
    }

    // If at edge with ArrowLeft / ArrowRight inside an expanded window, cycle through visible expanded windows
    if (modalIdx !== -1 && visibleModalOrder.length > 1 && (key === 'ArrowLeft' || key === 'ArrowRight')) {
      if (Date.now() - lastModalWindowSwitchAt < 300) return;
      lastModalWindowSwitchAt = Date.now();
      const delta = key === 'ArrowLeft' ? 1 : -1;
      const nextModalId =
        visibleModalOrder[(modalIdx + delta + visibleModalOrder.length) % visibleModalOrder.length];
      // Independent from the card: only the expanded window (and its top dots) advances.
      openModal(nextModalId);
    }
    return;
  }

  // Main Launcher Spatial Navigation
  const current = activeFocusEl || getDefaultHomeFocusElement();
  if (!current) return;

  if (current.id === 'main-info-card') {
    // Card tabs are only reachable after an explicit OK press. Merely passing over the
    // card keeps ◄ ► free so the highlight can travel across the home screen.
    if (cardTabsActive && (key === 'ArrowLeft' || key === 'ArrowRight')) {
      switchCardTab(state.activeTabIdx + (key === 'ArrowLeft' ? 1 : -1));
      return;
    }
    if (!cardTabsActive && (key === 'ArrowLeft' || key === 'ArrowRight')) {
      // Move across the upper home surface only; the dock stays a separate row below.
      const adhkarBtn = document.getElementById('btn-adhkar');
      const towardClock = state.swapCenterStage ? 'ArrowRight' : 'ArrowLeft';
      if (key === towardClock && adhkarBtn && !adhkarBtn.hidden) {
        setFocusElement(adhkarBtn);
        return;
      }
      const homeSurface = [...getZoneElements('topBar'), ...getZoneElements('hero')];
      const nextEl = findNearestInDirection(homeSurface, current, /** @type {any} */ (key));
      if (nextEl) setFocusElement(nextEl);
      return;
    }
    if (key === 'ArrowUp') {
      setCardTabsActive(false);
      const topItems = getZoneElements('topBar');
      const targetBtn = topItems[0] || document.getElementById('btn-settings');
      if (targetBtn) setFocusElement(targetBtn);
      return;
    }
    if (key === 'ArrowDown') {
      setCardTabsActive(false);
      const favItems = getZoneElements('favs');
      if (favItems[0]) setFocusElement(favItems[0]);
      else {
        const dockItems = getZoneElements('dock');
        if (dockItems[0]) setFocusElement(dockItems[0]);
      }
      return;
    }
  }

  if (current.id === 'btn-adhkar') {
    const cardTargetDir = state.swapCenterStage ? 'ArrowLeft' : 'ArrowRight';
    if (key === cardTargetDir && state.showMainCard !== false) {
      const card = document.getElementById('main-info-card');
      if (card) setFocusElement(card);
      return;
    }
    if (key === 'ArrowUp') {
      const weatherBtn = document.getElementById('btn-weather');
      if (weatherBtn && !weatherBtn.hidden) {
        setFocusElement(weatherBtn);
      } else {
        const topItems = getZoneElements('topBar');
        if (topItems[0]) setFocusElement(topItems[0]);
      }
      return;
    }
    if (key === 'ArrowDown') {
      const dockItems = getZoneElements('dock');
      if (dockItems[dockItems.length - 1]) setFocusElement(dockItems[dockItems.length - 1]);
      return;
    }
  }

  const zone = current.dataset.zone;
  if (zone === 'topBar') {
    const topItems = getZoneElements('topBar');
    if (key === 'ArrowLeft' || key === 'ArrowRight') {
      // Coalesce rapid key-repeat presses to avoid redundant focus work on TV.
      const nowTs = (typeof performance !== 'undefined' ? performance.now() : Date.now());
      if (nowTs - topBarLastNavTs < 55) {
        e.preventDefault();
        return;
      }
      topBarLastNavTs = nowTs;
      // Cached index (O(1)) instead of indexOf on every press.
      let idx = topBarFocusedIndex;
      if (idx < 0 || idx >= topItems.length || topItems[idx] !== current) {
        idx = topItems.indexOf(current);
        topBarFocusedIndex = idx;
      }
      if (idx >= 0 && topItems.length > 1) {
        // RTL visual order: ArrowLeft moves to the next item, ArrowRight to the previous.
        const nextIdx = key === 'ArrowLeft'
          ? Math.min(topItems.length - 1, idx + 1)
          : Math.max(0, idx - 1);
        if (nextIdx !== idx && topItems[nextIdx]) {
          topBarFocusedIndex = nextIdx;
          setFocusElement(topItems[nextIdx]);
        }
      }
      return;
    }
    if (key === 'ArrowDown') {
      if (current.id === 'btn-weather' || state.showMainCard === false) {
        const adhkarBtn = document.getElementById('btn-adhkar');
        if (adhkarBtn) setFocusElement(adhkarBtn);
      } else {
        const card = document.getElementById('main-info-card');
        if (card) setFocusElement(card);
      }
      return;
    }
  }

  if (zone === 'favs') {
    const favItems = getZoneElements('favs');
    if (key === 'ArrowLeft' || key === 'ArrowRight') {
      const nextEl = findNearestInDirection(favItems, current, /** @type {any} */ (key));
      if (nextEl) setFocusElement(nextEl);
      return;
    }
    if (key === 'ArrowUp') {
      const target = getDefaultHomeFocusElement();
      if (target) setFocusElement(target);
      return;
    }
    if (key === 'ArrowDown') {
      const dockItems = getZoneElements('dock');
      if (dockItems[0]) setFocusElement(dockItems[0]);
      return;
    }
  }

  if (zone === 'dock') {
    const dockItems = getZoneElements('dock');
    if (key === 'ArrowLeft' || key === 'ArrowRight') {
      const nextEl = findNearestInDirection(dockItems, current, /** @type {any} */ (key));
      if (nextEl) setFocusElement(nextEl);
      return;
    }
    if (key === 'ArrowUp') {
      const target = getDefaultHomeFocusElement();
      if (target) setFocusElement(target);
    }
    if (key === 'ArrowDown') {
      // Moving down from the favorite dock unfolds the installed-apps grid (optional).
      if (state.openAppsGridOnDockDown === false) return;
      openModal('apps');
      const firstApp = /** @type {HTMLElement | null} */ (
        document.querySelector('#modal-container .apps-drawer-item')
      );
      if (firstApp) setFocusElement(firstApp);
      return;
    }
  }
}

/* ==========================================================================
   Device File/Folder & Online Wallpaper Loaders
   ========================================================================== */

/**
 * Downscale a local File object on canvas so single local wallpapers persist cleanly.
 * @param {File} file
 * @returns {Promise<string | null>}
 */
function resizeLocalImageToDataUrl(file) {
  return new Promise((resolve) => {
    const objUrl = URL.createObjectURL(file);
    const img = new Image();
    img.onload = () => {
      try {
        const maxW = 1600;
        const scale = img.naturalWidth > maxW ? maxW / img.naturalWidth : 1;
        const w = Math.max(1, Math.round(img.naturalWidth * scale));
        const h = Math.max(1, Math.round(img.naturalHeight * scale));
        const canvas = document.createElement('canvas');
        canvas.width = w;
        canvas.height = h;
        const ctx = canvas.getContext('2d');
        if (!ctx) {
          URL.revokeObjectURL(objUrl);
          resolve(null);
          return;
        }
        ctx.drawImage(img, 0, 0, w, h);
        const dataUrl = canvas.toDataURL('image/jpeg', 0.78);
        URL.revokeObjectURL(objUrl);
        resolve(dataUrl.length < 390000 ? dataUrl : null);
      } catch {
        URL.revokeObjectURL(objUrl);
        resolve(null);
      }
    };
    img.onerror = () => {
      URL.revokeObjectURL(objUrl);
      resolve(null);
    };
    img.src = objUrl;
  });
}

/** @param {FileList | null} fileList */
async function handlePickedDeviceFiles(fileList) {
  if (!fileList || fileList.length === 0) return;
  const imgFiles = Array.from(fileList).filter(
    (f) => f.type.startsWith('image/') || /\.(jpe?g|png|webp|gif|avif|bmp)$/i.test(f.name)
  );
  if (imgFiles.length === 0) {
    showToast('لم يتم العثور على صور صالحة في الاختيار');
    return;
  }

  const startIdx = getWallpaperList().length;
  if (imgFiles.length === 1) {
    const file = imgFiles[0];
    const dataUrl = await resizeLocalImageToDataUrl(file);
    const cleanName = file.name.replace(/\.[^.]+$/, '');
    const wpObj = {
      id: `local-${Date.now()}`,
      name: cleanName.length > 30 ? `${cleanName.slice(0, 30)}...` : cleanName || 'صورة من الجهاز',
      location: 'من الجهاز',
      url: dataUrl || URL.createObjectURL(file),
      fallbackAccent: [96, 178, 224],
    };
    if (dataUrl) {
      state.customWallpapers = [...(state.customWallpapers || []), wpObj].slice(-14);
    } else {
      liveStore.sessionWallpapers.push(wpObj);
    }
    loadWallpaper(getWallpaperList().length - 1);
  } else {
    for (const file of imgFiles.slice(0, 30)) {
      const cleanName = file.name.replace(/\.[^.]+$/, '');
      liveStore.sessionWallpapers.push({
        id: `folder-${Date.now()}-${Math.random().toString(36).slice(2, 6)}`,
        name: cleanName.length > 30 ? `${cleanName.slice(0, 30)}...` : cleanName || 'صورة',
        location: 'مجلد الجهاز',
        url: URL.createObjectURL(file),
        fallbackAccent: [96, 178, 224],
      });
    }
    loadWallpaper(startIdx);
  }

  showToast(`تمت إضافة ${Math.min(imgFiles.length, 30)} صورة من الجهاز`);
  if (state.modalType === 'settings') openModal('settings');
}

/**
 * Preload & strictly verify a remote wallpaper image in browser so broken, missing,
 * portrait, or low-resolution blurry images (< 1280x720) are discarded before entering the pool.
 * @param {any} wp
 * @returns {Promise<any | null>}
 */
function verifyWallpaperImage(wp) {
  return new Promise((resolve) => {
    if (!wp || !wp.url) {
      resolve(null);
      return;
    }
    const img = new Image();
    img.referrerPolicy = 'no-referrer';
    let done = false;
    const timer = window.setTimeout(() => {
      if (done) return;
      done = true;
      resolve(null);
    }, 6500);

    img.onload = () => {
      if (done) return;
      done = true;
      window.clearTimeout(timer);
      const w = Number(img.naturalWidth || 0);
      const h = Number(img.naturalHeight || 0);
      if (w >= 1280 && h >= 720 && w >= h * 1.15) {
        resolve(wp);
      } else {
        resolve(null);
      }
    };
    img.onerror = () => {
      if (done) return;
      done = true;
      window.clearTimeout(timer);
      resolve(null);
    };
    img.src = wp.url;
  });
}

/** @param {'reddit' | 'bing' | 'wikipedia' | 'unsplash' | 'nasa' | 'all'} source */
async function handleFetchOnlineWallpapers(source) {
  if (liveStore.wallpaperLoading) return;
  liveStore.wallpaperLoading = true;
  if (state.modalType === 'settings') openModal('settings');
  try {
    const fetched = await fetchOnlineWallpapers(source);
    if (!fetched || fetched.length === 0) {
      showToast('تعذّر جلب صور جديدة من هذا المصدر حالياً');
      return;
    }
    const existingUrls = new Set(getWallpaperList().map((w) => w.url));
    const candidates = fetched.filter((item) => item?.url && !existingUrls.has(item.url));
    const verifiedRes = await Promise.allSettled(
      candidates.slice(0, 32).map((wp) => verifyWallpaperImage(wp))
    );
    const verifiedFresh = verifiedRes
      .filter((r) => r.status === 'fulfilled' && r.value)
      .map((r) => /** @type {PromiseFulfilledResult<any>} */ (r).value);

    if (verifiedFresh.length === 0) {
      showToast('لم تجتز الصور الجديدة فحص الدقة العالية (HD+) — جرّب مصدراً آخر');
      return;
    }

    const existing = Array.isArray(state.customWallpapers) ? [...state.customWallpapers] : [];
    const merged = [...existing, ...verifiedFresh].slice(-80);
    state.customWallpapers = merged;
    const newFirstIdx = getWallpaperList().indexOf(verifiedFresh[0]);
    loadWallpaper(newFirstIdx >= 0 ? newFirstIdx : getWallpaperList().length - 1);
    showToast(`تم جلب وفحص ${verifiedFresh.length} خلفية عالية الدقة خالية من التلف والغباش`);
  } catch {
    showToast('حدث خطأ أثناء جلب الخلفيات من الإنترنت');
  } finally {
    liveStore.wallpaperLoading = false;
    if (state.modalType === 'settings') openModal('settings');
  }
}

/** @param {'reddit' | 'bing' | 'wikipedia' | 'unsplash' | 'nasa' | 'all'} source */
async function handleFetchOnlineCardImages(source) {
  if (liveStore.wallpaperLoading) return;
  liveStore.wallpaperLoading = true;
  if (state.modalType === 'settings') openModal('settings');
  try {
    const fetched = await fetchOnlineWallpapers(source);
    if (!fetched || fetched.length === 0) {
      showToast('تعذّر جلب صور جديدة حالياً');
      return;
    }
    const existing = new Set(Array.isArray(state.photoCardImages) ? state.photoCardImages : []);
    const urls = fetched.map((w) => w && w.url).filter((u) => typeof u === 'string' && !existing.has(u));
    if (!urls.length) {
      showToast('لا توجد صور جديدة');
      return;
    }
    if (!Array.isArray(state.photoCardImages)) state.photoCardImages = [];
    state.photoCardImages.push(...urls.slice(0, 24));
    state.photoCardIndex = 0;
    updatePhotoCardView();
    applyLayoutVisibilityPrefs();
    savePreferences();
    showToast(`تم جلب ${Math.min(urls.length, 24)} صورة للبطاقة`);
  } catch {
    showToast('حدث خطأ أثناء جلب الصور');
  } finally {
    liveStore.wallpaperLoading = false;
    if (state.modalType === 'settings') openModal('settings');
  }
}

/* ==========================================================================
   Animation Loop (RTL Progress Bar + Auto-Rotation) & Event Wiring
   ========================================================================== */

/** @returns {HTMLElement | null} */
function getCardProgressFill() {
  if (!cardProgressFillEl || !cardProgressFillEl.isConnected) {
    cardProgressFillEl = document.getElementById('card-progress-fill');
  }
  return cardProgressFillEl;
}

/**
 * The card rotate bar used to be painted from JS on every animation frame, which is why
 * it "stopped for a beat then carried on" whenever the main thread was busy (clock tick,
 * tab render, network hydration). One long-lived Web Animation keeps the fill on the
 * compositor, so nothing but real state changes can interrupt it. Its currentTime is also
 * the rotation clock.
 * @param {number} rotateMs
 * @param {boolean} running
 * @returns {Animation | null}
 */
function isCardFocusInside() {
  if (state.screensaver) return false;
  const active = document.activeElement;
  if (!active) return false;
  const card = document.getElementById('main-info-card');
  const photoCard = document.getElementById('photo-card');
  return Boolean(
    (card && (card === active || card.contains(active))) ||
    (photoCard && photoCard.hidden === false && (photoCard === active || photoCard.contains(active)))
  );
}

function syncCardProgress(rotateMs, running) {
  const fill = getCardProgressFill();
  if (!fill || typeof fill.animate !== 'function') return null;

  if (!cardProgressAnim) {
    cardProgressAnim = fill.animate([{ transform: 'scaleX(0)' }, { transform: 'scaleX(1)' }], {
      duration: rotateMs,
      iterations: 1,
      fill: 'both',
      easing: 'linear',
    });
    cardProgressAnim.pause();
    cardProgressAnim.currentTime = 0;
    cardProgressDuration = rotateMs;
    // The bar itself is the rotation clock now: when it ends, the card turns. That
    // removes the need for a per-frame poll on an idle home screen.
    cardProgressAnim.onfinish = () => {
      const rotating =
        state.showMainCard !== false &&
        state.autoRotate &&
        !state.modalType &&
        !cardTabsActive &&
        !isCardFocusInside() &&
        (!state.toolsOpen || state.toolsPinnedOpen);
      if (rotating) switchCardTab(state.activeTabIdx + 1, true);
    };
  }

  if (cardProgressDuration !== rotateMs) {
    const effect = /** @type {any} */ (cardProgressAnim.effect);
    const elapsed = Number(cardProgressAnim.currentTime) || 0;
    const progress = cardProgressDuration > 0 ? Math.min(1, elapsed / cardProgressDuration) : 0;
    if (effect && typeof effect.updateTiming === 'function') effect.updateTiming({ duration: rotateMs });
    cardProgressAnim.currentTime = progress * rotateMs;
    cardProgressDuration = rotateMs;
  }

  if (running) {
    if (cardProgressAnim.playState === 'finished' || cardProgressAnim.playState === 'paused') {
      if ((Number(cardProgressAnim.currentTime) || 0) >= rotateMs - 1) cardProgressAnim.currentTime = 0;
      cardProgressAnim.play();
    }
  } else if (cardProgressAnim.playState === 'running') {
    cardProgressAnim.pause();
  }
  return cardProgressAnim;
}

/** Restart the rotate bar for a newly shown tab, respecting paused/hold states. */
function resetCardProgress() {
  cardElapsedMs = 0;
  if (!cardProgressAnim) return;
  cardProgressAnim.currentTime = 0;
  const shouldRun =
    !homePaused &&
    !document.hidden &&
    state.showMainCard !== false &&
    state.autoRotate &&
    !state.modalType &&
    !cardTabsActive &&
    !isCardFocusInside() &&
    (!state.toolsOpen || state.toolsPinnedOpen);
  if (shouldRun) {
    if (cardProgressAnim.playState !== 'running') cardProgressAnim.play();
  } else {
    if (cardProgressAnim.playState === 'running') cardProgressAnim.pause();
  }
}

let _animFrameRequested = false;
function scheduleAnimationTick() {
  if (_animFrameRequested || document.hidden) return;
  _animFrameRequested = true;
  requestAnimationFrame((ts) => {
    _animFrameRequested = false;
    animationTick(ts);
  });
}

document.addEventListener('visibilitychange', () => {
  if (!document.hidden) scheduleAnimationTick();
});

/** @param {number} nowTs */
function animationTick(nowTs) {
  const delta = Math.min(100, Math.max(0, nowTs - lastFrameTs));
  lastFrameTs = nowTs;

  const rotateMs = getCardRotateMs();
  // Pause the auto-flip while the user enters tabs or opens a modal or hides the page.
  const cardRotating =
    !homePaused &&
    !document.hidden &&
    state.showMainCard !== false &&
    state.autoRotate &&
    !state.modalType &&
    !cardTabsActive &&
    !isCardFocusInside() &&
    (!state.toolsOpen || state.toolsPinnedOpen);

  const progressAnim = syncCardProgress(rotateMs, cardRotating);
  if (!progressAnim) {
    // Old WebViews without WAAPI keep the previous JS behaviour.
    const progressFill = getCardProgressFill();
    if (cardRotating) {
      cardElapsedMs += delta;
      if (cardElapsedMs >= rotateMs) {
        switchCardTab(state.activeTabIdx + 1, true);
      }
    }
    if (progressFill) {
      const pct = Math.min(1, Math.max(0, cardElapsedMs / rotateMs));
      const nextTransform = `scaleX(${pct.toFixed(4)})`;
      if (nextTransform !== lastCardProgressTransform) {
        lastCardProgressTransform = nextTransform;
        progressFill.style.transform = nextTransform;
      }
    }
  }

  // Expanded Modals Auto-Rotation (enabled by default, paused while typing).
  modalNeedsFrames = false;
  if (state.modalType && !homePaused && !document.hidden) {
    const modalTrack = document.getElementById('modal-progress-track');
    const modalFill = document.getElementById('modal-progress-fill');
    const visibleModalOrder = getVisibleExpandedModals();
    const modalIdx = state.modalType ? visibleModalOrder.indexOf(state.modalType) : -1;
    const activeTag = document.activeElement?.tagName || '';
    const isTypingInModal = activeTag === 'INPUT' || activeTag === 'TEXTAREA' || activeTag === 'SELECT';
    const canAutoRotateModal =
      Boolean(state.modalType) &&
      state.modalAutoRotate !== false &&
      !state.screensaver &&
      !isTypingInModal &&
      modalIdx !== -1 &&
      visibleModalOrder.length > 1;

    modalNeedsFrames = canAutoRotateModal;
    if (modalTrack) {
      modalTrack.hidden = !canAutoRotateModal;
    }
    if (canAutoRotateModal) {
      const modalRotateMs = Number(state.modalRotateSeconds || 12) * 1000;
      modalElapsedMs += delta;
      if (modalElapsedMs >= modalRotateMs) {
        modalElapsedMs = 0;
        const nextModalId = visibleModalOrder[(modalIdx + 1) % visibleModalOrder.length];
        openModal(nextModalId);
      } else if (modalFill) {
        const mPct = Math.min(1, Math.max(0, modalElapsedMs / modalRotateMs));
        const nextModalTransform = `scaleX(${mPct.toFixed(4)})`;
        if (nextModalTransform !== lastModalProgressTransform) {
          lastModalProgressTransform = nextModalTransform;
          modalFill.style.transform = nextModalTransform;
        }
      }
    }
  }

  // Zero idle polling when WAAPI handles card progress and no modal animation is running.
  if (!homePaused && !document.hidden && (modalNeedsFrames || !cardProgressAnim)) {
    scheduleAnimationTick();
  }
}

function wireEvents() {
  // Capture on window so keys also reach the launcher when a TV browser or a native
  // WebView wrapper dispatches them straight to window with bubbles: false.
  window.addEventListener('keydown', handleKeyDown, { capture: true });
  window.addEventListener('keyup', handleKeyUp, { capture: true });

  // Entry point used by the Android TV wrapper's Back key bridge.
  /** @type {any} */ (window).__tvBack = handleBackRequest;
  /** @type {any} */ (window).__tvLocationPermissionResult = handleNativeLocationPermissionResult;

  const wpFileInput = /** @type {HTMLInputElement | null} */ (document.getElementById('wallpaper-file-input'));
  if (wpFileInput) {
    wpFileInput.addEventListener('change', () => {
      handlePickedDeviceFiles(wpFileInput.files);
      wpFileInput.value = '';
    });
  }

  const wpFolderInput = /** @type {HTMLInputElement | null} */ (document.getElementById('wallpaper-folder-input'));
  if (wpFolderInput) {
    wpFolderInput.addEventListener('change', () => {
      handlePickedDeviceFiles(wpFolderInput.files);
      wpFolderInput.value = '';
    });
  }

  document.addEventListener('input', (e) => {
    const t = /** @type {HTMLInputElement | HTMLSelectElement | null} */ (e.target);
    if (!t) return;
    if (t.id === 'settings-note-input' || t.id === 'modal-note-input') {
      state.draftNoteText = t.value;
    } else if (t.id === 'settings-note-kind' || t.id === 'modal-note-kind') {
      state.draftNoteKind = t.value;
    } else if (t.id === 'settings-bd-name' || t.id === 'modal-bd-name') {
      state.draftBdName = t.value;
    } else if (t.id === 'settings-bd-day' || t.id === 'modal-bd-day') {
      state.draftBdDay = Number(t.value || 1);
    } else if (t.id === 'settings-bd-month' || t.id === 'modal-bd-month') {
      state.draftBdMonth = Number(t.value || 1);
    } else if (t.id === 'settings-bd-type' || t.id === 'modal-bd-type') {
      state.draftBdType = t.value === 'memorial' ? 'memorial' : 'birthday';
    } else if (t.id === 'settings-bd-year' || t.id === 'modal-bd-year') {
      state.draftBdYear = t.value;
    } else if (t.id === 'location-search-input') {
      state.locationSearchQuery = t.value;
      state.locationSearchDone = false;
    } else if (t.id === 'apps-search-input') {
      state.appsSearchQuery = t.value;
      if (state.modalType === 'apps') {
        const prevPos = t.selectionStart || t.value.length;
        openModal('apps');
        const reFocus = /** @type {HTMLInputElement | null} */ (document.getElementById('apps-search-input'));
        if (reFocus) {
          setFocusElement(reFocus);
          reFocus.setSelectionRange(prevPos, prevPos);
        }
      }
    } else if (t.id === 'custom-app-name-input') {
      state.draftCustomAppName = t.value;
    } else if (t.id === 'radio-search-input') {
      const searchEl = /** @type {HTMLInputElement} */ (t);
      state.radioSearchQuery = searchEl.value;
      if (state.modalType === 'settings') {
        const prevPos = searchEl.selectionStart || searchEl.value.length;
        openModal('settings');
        const reFocus = /** @type {HTMLInputElement | null} */ (document.getElementById('radio-search-input'));
        if (reFocus) {
          setFocusElement(reFocus);
          reFocus.setSelectionRange(prevPos, prevPos);
        }
      }
    } else if (t.id === 'custom-radio-name-input') {
      state.draftCustomRadioName = t.value;
    } else if (t.id === 'custom-radio-url-input') {
      state.draftCustomRadioUrl = t.value;
    } else if (t.id === 'custom-theme-color-picker') {
      state.themeColorMode = 'custom';
      state.customColorHex = t.value;
      applyActiveThemeColors();
    } else if (t.id === 'dock-glow-color-picker') {
      state.dockGlowColorMode = 'custom';
      state.dockGlowColorHex = t.value;
      applyLayoutVisibilityPrefs();
    } else if (t.id === 'mushaf-search-input') {
      const searchEl = /** @type {HTMLInputElement} */ (t);
      state.mushafSearchQuery = searchEl.value;
      if (state.modalType === 'mushaf') {
        const prevPos = searchEl.selectionStart || searchEl.value.length;
        openModal('mushaf');
        const reFocus = /** @type {HTMLInputElement | null} */ (document.getElementById('mushaf-search-input'));
        if (reFocus) {
          setFocusElement(reFocus);
          reFocus.setSelectionRange(prevPos, prevPos);
        }
      }
    } else if (t.id === 'hadith-search-input') {
      const searchEl = /** @type {HTMLInputElement} */ (t);
      state.hadithSearchQuery = searchEl.value;
      if (state.modalType === 'hadith') {
        const prevPos = searchEl.selectionStart || searchEl.value.length;
        openModal('hadith');
        const reFocus = /** @type {HTMLInputElement | null} */ (document.getElementById('hadith-search-input'));
        if (reFocus) {
          setFocusElement(reFocus);
          reFocus.setSelectionRange(prevPos, prevPos);
        }
      }
    } else if (t.id === 'mushaf-progress-range' && mushafAudio && mushafDuration > 0) {
      mushafAudio.currentTime = Math.min(mushafDuration, Math.max(0, Number(t.value || 0)));
    }
  });

  document.addEventListener('change', (e) => {
    const t = /** @type {HTMLInputElement | HTMLSelectElement | null} */ (e.target);
    if (!t) return;
    if (t.id === 'settings-note-kind' || t.id === 'modal-note-kind') {
      state.draftNoteKind = t.value;
    } else if (t.id === 'settings-bd-day' || t.id === 'modal-bd-day') {
      state.draftBdDay = Number(t.value || 1);
    } else if (t.id === 'settings-bd-month' || t.id === 'modal-bd-month') {
      state.draftBdMonth = Number(t.value || 1);
    } else if (t.id === 'settings-bd-type' || t.id === 'modal-bd-type') {
      state.draftBdType = t.value === 'memorial' ? 'memorial' : 'birthday';
    } else if (t.id === 'location-country-select') {
      const nextCode = t.value || 'PS';
      const countryMeta = getCountryByCode(nextCode);
      const firstCity = countryMeta.cities[0];
      state.draftCountryCode = countryMeta.code;
      if (firstCity) {
        state.locationStatusText = `اختر مدينة من قائمة مدن ${countryMeta.name} الآن.`;
        applySelectedLocation(
          {
            countryCode: countryMeta.code,
            countryName: countryMeta.name,
            cityId: firstCity.id,
            cityName: firstCity.name,
            lat: firstCity.lat,
            lon: firstCity.lon,
            timeZone: firstCity.timeZone || countryMeta.timeZone,
            method: countryMeta.method,
            gl: countryMeta.gl,
            ceid: countryMeta.ceid,
            source: 'catalog',
          },
          false
        );
      } else if (state.modalType === 'settings') {
        openModal('settings');
      }
      requestAnimationFrame(() => {
        const citySel = /** @type {HTMLElement | null} */ (
          document.getElementById('location-city-select')
        );
        if (citySel) setFocusElement(citySel);
      });
    } else if (t.id === 'location-city-select') {
      const countryCode = state.draftCountryCode || getActiveLocation().countryCode || 'PS';
      const countryMeta = getCountryByCode(countryCode);
      const cityObj = countryMeta.cities.find((c) => c.id === t.value) || countryMeta.cities[0];
      if (cityObj) {
        state.locationStatusText = `تم ربط ${cityObj.name} (${countryMeta.name}) بالصلاة والوقت والطقس والأخبار والمناسبات.`;
        applySelectedLocation({
          countryCode: countryMeta.code,
          countryName: countryMeta.name,
          cityId: cityObj.id,
          cityName: cityObj.name,
          lat: cityObj.lat,
          lon: cityObj.lon,
          timeZone: cityObj.timeZone || countryMeta.timeZone,
          method: countryMeta.method,
          gl: countryMeta.gl,
          ceid: countryMeta.ceid,
          source: 'catalog',
        });
      }
    } else if (t.id === 'onboarding-country-select') {
      const nextMeta = getCountryByCode(t.value || 'PS');
      state.draftCountryCode = nextMeta.code;
      openModal('onboarding');
      requestAnimationFrame(() => {
        const citySel = /** @type {HTMLElement | null} */ (
          document.getElementById('onboarding-city-select')
        );
        if (citySel) setFocusElement(citySel);
      });
    } else if (t.id === 'onboarding-city-select') {
      const countryCode = state.draftCountryCode || getActiveLocation().countryCode || 'PS';
      const countryMeta = getCountryByCode(countryCode);
      const cityObj = countryMeta.cities.find((c) => c.id === t.value) || countryMeta.cities[0];
      if (cityObj) {
        applySelectedLocation(
          {
            countryCode: countryMeta.code,
            countryName: countryMeta.name,
            cityId: cityObj.id,
            cityName: cityObj.name,
            lat: cityObj.lat,
            lon: cityObj.lon,
            timeZone: cityObj.timeZone || countryMeta.timeZone,
            method: countryMeta.method,
            gl: countryMeta.gl,
            ceid: countryMeta.ceid,
            source: 'catalog',
          },
          false
        );
      }
    } else if (t.id === 'custom-theme-color-picker') {
      state.themeColorMode = 'custom';
      state.customColorHex = t.value;
      applyActiveThemeColors();
      savePreferences();
    } else if (t.id === 'dock-glow-color-picker') {
      state.dockGlowColorMode = 'custom';
      state.dockGlowColorHex = t.value;
      applyLayoutVisibilityPrefs();
      savePreferences();
    } else if (t.classList.contains('info-slot-select')) {
      const slotIdx = Number(t.dataset.slotIdx ?? -1);
      const slots = Array.isArray(state.compactBarSlots)
        ? [...state.compactBarSlots]
        : structuredClone(DEFAULT_COMPACT_SLOTS);
      if (slotIdx >= 0 && slotIdx < slots.length && ALLOWED_INFO_TYPES.includes(t.value)) {
        slots[slotIdx] = { ...slots[slotIdx], type: t.value };
        state.compactBarSlots = slots;
        renderCompactInfoBar();
        savePreferences();
        if (state.modalType === 'settings') openModal('settings');
      }
    } else if (t.id === 'forex-base-select') {
      state.draftForexBase = t.value;
      savePreferences();
    } else if (t.id === 'forex-quote-select') {
      state.draftForexQuote = t.value;
      savePreferences();
    } else if (t.id === 'custom-app-icon-select') {
      state.draftCustomAppIcon = t.value;
    } else if (t.id === 'custom-app-color-select') {
      state.draftCustomAppColor = t.value;
    } else if (t.id === 'mushaf-reciter-select') {
      state.mushafReciterId = t.value || QURAN_AUDIO_RECITERS[0].id;
      savePreferences();
      if (mushafAudioPlaying) {
        playMushafSurahAudio(Number(state.activeSurahNum || 1), state.mushafReciterId);
      } else if (state.modalType === 'mushaf') {
        openModal('mushaf');
      }
    }
  });

  document.addEventListener('click', (e) => {
    const target = /** @type {HTMLElement | null} */ (e.target);
    if (!target) return;

    // A long press already opened the options menu; don't also launch the app.
    if (suppressAppLaunchClick) {
      suppressAppLaunchClick = false;
      if (target.closest('.app-card, .apps-drawer-item')) return;
    }

    const adhanBannerBtn = /** @type {HTMLElement | null} */ (
      target.closest('#adhan-banner [data-modal-action]')
    );
    if (adhanBannerBtn) {
      e.stopPropagation();
      handleActionElement(adhanBannerBtn);
      return;
    }

    if (state.screensaver) {
      setScreensaver(false);
      return;
    }

    const dotBtn = /** @type {HTMLElement | null} */ (target.closest('.card-dot[data-tab-idx]'));
    if (dotBtn) {
      e.stopPropagation();
      switchCardTab(Number(dotBtn.dataset.tabIdx || 0));
      return;
    }

    const focusTarget = /** @type {HTMLElement | null} */ (
      target.closest('[data-action], [data-tool-action], [data-modal-action]')
    );
    if (focusTarget) {
      setFocusElement(focusTarget);
      handleActionElement(focusTarget);
      return;
    }

    // Close inline tools bar when clicking outside tools button & inline bar (unless pinned open)
    if (
      state.toolsOpen &&
      !state.toolsPinnedOpen &&
      !target.closest('#tools-inline-bar') &&
      !target.closest('#btn-tools')
    ) {
      state.toolsOpen = false;
      renderToolsInlineBar(false);
    }

    // Close modal when clicking translucent veil
    if (state.modalType && target.classList.contains('modal-veil')) {
      closeModal();
    }
  });

  // Unlock browser audio playback on any early pointer/key gesture so scheduled Adhan plays automatically
  const earlyUnlockHandler = () => {
    unlockAudioPlaybackOnce();
  };
  document.addEventListener('pointerdown', earlyUnlockHandler, { capture: true, passive: true });
  document.addEventListener('keydown', earlyUnlockHandler, { capture: true, passive: true });
  document.addEventListener('visibilitychange', () => {
    if (!document.hidden) {
      updateClockAndDates();
      checkAdhanSchedule();
    }
  });
}

/**
 * Search Arab catalog + Open-Meteo geocoding API for manual location entry.
 * @param {string} query
 */
async function runManualLocationSearch(query) {
  if (state.locationSearching) return;
  state.locationSearching = true;
  state.locationSearchDone = false;
  if (state.modalType === 'settings') openModal('settings');
  try {
    const results = await searchLocationsOnline(query);
    state.locationSearchResults = results;
    state.locationSearchDone = true;
  } catch {
    state.locationSearchResults = [];
    state.locationSearchDone = true;
  } finally {
    state.locationSearching = false;
    if (state.modalType === 'settings') openModal('settings');
  }
}

/**
 * System settings pages the native bridge can open, with Arabic labels for the toast.
 * @type {Record<string, { method: string, label: string }>}
 */
const SYSTEM_SETTINGS_PAGES = {
  device: { method: 'openDeviceSettings', label: 'إعدادات الجهاز' },
  home: { method: 'openHomeSettings', label: 'إعدادات الواجهة الأساسية' },
  dream: { method: 'openDreamSettings', label: 'إعدادات شاشة التوقف' },
  accessibility: { method: 'openAccessibilitySettings', label: 'إعدادات تسهيلات الوصول' },
  location: { method: 'openLocationSettings', label: 'إعدادات الموقع في النظام' },
  appInfo: { method: 'openOwnAppInfo', label: 'معلومات التطبيق (الأذونات)' },
  display: { method: 'openDisplaySettings', label: 'إعدادات الشاشة والعرض' },
  sound: { method: 'openSoundSettings', label: 'إعدادات الصوت' },
  network: { method: 'openNetworkSettings', label: 'إعدادات الشبكة' },
};

/**
 * Normalize a bridge result: new APKs return 'ok' | 'already' | 'fallback' | 'failed',
 * older ones return a boolean. 'fallback' means the TV settings app opened
 * instead of the dedicated page, so the user must pick it up manually.
 * @param {any} value
 * @returns {'ok' | 'already' | 'fallback' | 'failed'}
 */
function normalizeBridgeStatus(value) {
  if (value === true) return 'ok';
  if (value === false || value === null || value === undefined) return 'failed';
  const text = String(value);
  return text === 'ok' || text === 'already' || text === 'fallback' || text === 'failed'
    ? text
    : 'ok';
}

/**
 * Open a real Android settings page through the native bridge.
 * @param {string} page key of SYSTEM_SETTINGS_PAGES
 * @returns {'ok' | 'fallback' | 'failed'}
 */
function openSystemSettingsPage(page) {
  const target = SYSTEM_SETTINGS_PAGES[page] || SYSTEM_SETTINGS_PAGES.device;
  const bridge = /** @type {any} */ (window).AndroidTV;
  /** @type {'ok' | 'already' | 'fallback' | 'failed'} */
  let status = 'failed';
  if (bridge && typeof bridge[target.method] === 'function') {
    try {
      status = normalizeBridgeStatus(bridge[target.method]());
    } catch {
      status = 'failed';
    }
  }
  if (status === 'ok') {
    showToast(`تم فتح ${target.label}`);
  } else if (status === 'already') {
    showToast('هذا التطبيق هو الواجهة الأساسية بالفعل.');
  } else if (status === 'fallback') {
    showToast(`تعذّر فتح ${target.label} مباشرة — فُتحت إعدادات التلفاز، اخترها من هناك يدوياً.`);
  } else {
    showToast(`تعذّر فتح ${target.label} على هذا الجهاز — افتح إعدادات التلفاز من الريموت.`);
  }
  return status;
}

function showOverlayAdbDialog() {
  const bridge = /** @type {any} */ (window).AndroidTV;
  const ip = (bridge && typeof bridge.getDeviceIp === 'function') ? (bridge.getDeviceIp() || 'IP التلفاز') : 'IP التلفاز';
  const msg = `تعذّر فتح صفحة الإذن مباشرة.\n\nعنوان IP للتلفاز: ${ip}\n\nأوامر ADB جاهزة (Saudi TV):\nadb connect ${ip}:5555\nadb shell appops set com.wael.tvlauncher SYSTEM_ALERT_WINDOW allow\n\nأو افتح: إعدادات → التطبيقات → مِحور TV → الأذونات → العرض فوق التطبيقات.`;
  showToast(msg);
}

/** Settings sections order; keep in sync with the `sections` array in modals.js. */
const SETTINGS_SECTION_IDS = [
  'device',
  'modes',
  'location',
  'appearance',
  'topbar',
  'card',
  'modals',
  'dock',
  'infobar',
  'ticker',
  'fonts',
  'radioWorship',
  'notifications',
  'screensaver',
  'setup',
  'backup',
];

/**
 * Open the settings modal on a named section (safe against section re-ordering).
 * @param {string} sectionId
 */
function openSettingsSectionById(sectionId) {
  const idx = SETTINGS_SECTION_IDS.indexOf(sectionId);
  if (idx >= 0) state.settingsSectionIdx = idx;
  state.settingsView = 'detail';
  state.settingsGroupIdx = null;
  state.settingsGroupSec = null;
  openModal('settings');
}

/**
 * Result of the native runtime permission dialog for location, sent by the
 * Android bridge through window.__tvLocationPermissionResult.
 * @param {boolean} granted
 * @param {boolean} permanentlyDenied
 */
function handleNativeLocationPermissionResult(granted, permanentlyDenied) {
  if (granted) {
    state.locationStatusText = 'تم منح إذن الموقع — جاري قراءة الإحداثيات...';
    if (state.modalType === 'settings') openModal('settings');
    requestDeviceCoordinates();
    return;
  }
  state.locationDetecting = false;
  state.locationStatusText = permanentlyDenied
    ? 'رفض النظام إذن الموقع نهائياً — تم فتح صفحة معلومات التطبيق: الأذونات ← الموقع ← السماح.'
    : 'تم رفض إذن الموقع — أعد المحاولة أو فعّله من معلومات التطبيق ← الأذونات ← الموقع.';
  if (state.modalType === 'settings') openModal('settings');
  showToast(state.locationStatusText);
  if (permanentlyDenied) openSystemSettingsPage('appInfo');
}

function requestDeviceCoordinates() {
  if (!navigator.geolocation) {
    state.locationDetecting = false;
    state.locationStatusText = 'هذا الجهاز لا يدعم خدمة تحديد الموقع — استخدم القوائم أو البحث اليدوي.';
    if (state.modalType === 'settings') openModal('settings');
    showToast(state.locationStatusText);
    return;
  }
  navigator.geolocation.getCurrentPosition(
    async (pos) => {
      try {
        const lat = Number(pos.coords.latitude);
        const lon = Number(pos.coords.longitude);
        const acc = Number(pos.coords.accuracy || 0);
        const detected = await reverseGeocodeLocation(lat, lon);
        state.locationDetecting = false;
        state.locationStatusText = `تم تحديد الموقع بدقة (${detected.cityName}، ${detected.countryName})${acc ? ` — دقة الإحداثيات ±${Math.round(acc)} متر` : ''}.`;
        applySelectedLocation({
          ...detected,
          accuracyMeters: acc > 0 ? acc : null,
          source: 'gps',
        });
      } catch {
        state.locationDetecting = false;
        state.locationStatusText = 'تم التقاط الإحداثيات لكن تعذّر مطابقة اسم المدينة عبر الشبكة.';
        if (state.modalType === 'settings') openModal('settings');
      }
    },
    (err) => {
      state.locationDetecting = false;
      if (err.code === 1) {
        state.locationStatusText =
          'النظام رفض إذن الموقع — افتح معلومات التطبيق ← الأذونات ← الموقع ← السماح، أو استخدم البحث اليدوي.';
      } else if (err.code === 3) {
        state.locationStatusText =
          'انتهت مهلة تحديد الموقع — تأكد من تفعيل خدمات الموقع في النظام أو استخدم البحث اليدوي.';
      } else {
        state.locationStatusText =
          'جهاز التلفاز لا يوفّر مصدر تحديد موقع (لا GPS ولا شبكة) — اختر الدولة والمدينة أو ابحث يدوياً، ويمكنك فتح خدمات الموقع من النظام.';
      }
      if (state.modalType === 'settings') openModal('settings');
      showToast(state.locationStatusText);
      if (err.code === 1) openSystemSettingsPage('appInfo');
    },
    {
      enableHighAccuracy: true,
      timeout: 15000,
      maximumAge: 0,
    }
  );
}

/**
 * Detect exact device location: ask the Android runtime permission first,
 * then read high-accuracy coordinates. When the system silently blocks the
 * permission the user is sent straight to the app info page to enable it.
 */
function detectPreciseDeviceLocation() {
  if (state.locationDetecting) return;
  state.locationDetecting = true;
  state.locationStatusText = 'جاري طلب إذن الموقع من النظام...';
  if (state.modalType === 'settings') openModal('settings');

  const bridge = /** @type {any} */ (window).AndroidTV;
  if (bridge && typeof bridge.requestLocationPermission === 'function') {
    let status = 'failed';
    try {
      status = String(bridge.requestLocationPermission());
    } catch {
      status = 'failed';
    }
    if (status === 'granted') {
      requestDeviceCoordinates();
      return;
    }
    if (status === 'requested') {
      state.locationStatusText =
        'بانتظار موافقة النظام على إذن الموقع... إن لم تظهر نافذة الإذن فسيفتح التطبيق صفحة الأذونات تلقائياً.';
      if (state.modalType === 'settings') openModal('settings');
      showToast('بانتظار موافقة النظام على إذن الموقع...');
      return;
    }
    state.locationDetecting = false;
    state.locationStatusText =
      'تعذّر طلب إذن الموقع من النظام — تم فتح معلومات التطبيق لتفعيل إذن الموقع يدوياً.';
    if (state.modalType === 'settings') openModal('settings');
    showToast(state.locationStatusText);
    openSystemSettingsPage('appInfo');
    return;
  }
  requestDeviceCoordinates();
}

/**
 * Fetch live headlines for a single configurable news group (worldNews / localNews / techNews).
 * @param {'worldNews' | 'localNews' | 'techNews'} group
 * @param {boolean} [forceRefresh]
 */
async function refreshSourceNewsGroup(group, forceRefresh = false) {
  const loc = getActiveLocation();
  const activeIds = state.selectedNewsSources?.[group] || DEFAULT_SELECTED_NEWS_SOURCES[group];
  try {
    const items = await fetchLiveNewsBySources(group, activeIds, loc, forceRefresh);
    if (items.length > 0) {
      liveStore.sourceNews[group] = items;
      if (getActiveTabOrder()[state.activeTabIdx] === group) {
        switchCardTab(state.activeTabIdx, false);
      }
      if (state.modalType === group) {
        openModal(group);
      }
    }
  } catch {
    // Keep source-filtered sample fallback smoothly
  }
}

/**
 * Refresh live weather & prayer times for the active location (coordinates + country method + timezone).
 * @param {any} [locParam]
 */
async function refreshCityLiveFeeds(locParam) {
  const loc =
    locParam && typeof locParam === 'object'
      ? locParam
      : typeof locParam === 'string'
        ? buildDefaultLocation(locParam)
        : getActiveLocation();
  const cacheKey = getLocationCacheKey(loc);

  const [weatherRes, prayerRes, prayerRes1, prayerRes2] = await Promise.allSettled([
    fetchLiveWeather(loc),
    fetchLivePrayers(loc, state.prayerMethod || 'auto', 0),
    fetchLivePrayers(loc, state.prayerMethod || 'auto', 1),
    fetchLivePrayers(loc, state.prayerMethod || 'auto', 2),
  ]);

  let changed = false;
  if (!liveStore.locationCache[cacheKey]) {
    const base =
      /** @type {Record<string, any>} */ (liveStore.cities)[loc.cityId] ||
      liveStore.cities.jericho;
    liveStore.locationCache[cacheKey] = structuredClone(base);
  }
  const targetEntry = liveStore.locationCache[cacheKey];
  targetEntry.id = loc.cityId;
  targetEntry.name = loc.cityName;

  if (weatherRes.status === 'fulfilled') {
    targetEntry.weather = weatherRes.value;
    if (
      weatherRes.value.resolvedTimeZone &&
      (!state.location.timeZone || state.location.timeZone === 'auto') &&
      cacheKey === getLocationCacheKey(getActiveLocation())
    ) {
      state.location.timeZone = weatherRes.value.resolvedTimeZone;
      savePreferences();
    }
    changed = true;
  }
  if (prayerRes.status === 'fulfilled') {
    targetEntry.prayers = prayerRes.value.prayers;
    applyPrayerOffsetsToEntry(targetEntry);
    const _prayerDays = [];
    for (const [idx, _res] of [prayerRes, prayerRes1, prayerRes2].entries()) {
      if (_res.status === 'fulfilled') {
        _prayerDays.push({
          offset: idx,
          label: _res.value.hijriFormatted || (idx === 0 ? 'اليوم' : `+${idx} يوم`),
          prayers: _res.value.prayers,
        });
      }
    }
    if (_prayerDays.length) targetEntry.prayerDays = _prayerDays;
    try { scheduleNativeAdhanAlarms(targetEntry.prayers); } catch (e) { }
    const _tz =
      state.location?.timeZone && state.location.timeZone !== 'auto'
        ? state.location.timeZone
        : loc.timeZone && loc.timeZone !== 'auto'
          ? loc.timeZone
          : 'Asia/Hebron';
    lastPrayerFetchYmd = getNowPartsInTimeZone(_tz).ymd;
    if (prayerRes.value.hijriFormatted) {
      liveStore.hijriDate = prayerRes.value.hijriFormatted;
    } else {
      // Native offline fallback (SaudiTV parity) when Aladhan is unavailable.
      const bridge = /** @type {any} */ (window).AdhanTV;
      try {
        const h = bridge && typeof bridge.getHijriDate === 'function' ? bridge.getHijriDate() : '';
        if (h) liveStore.hijriDate = h;
      } catch {
        // ignore
      }
    }
    if (
      prayerRes.value.metaTimezone &&
      (!state.location.timeZone || state.location.timeZone === 'auto') &&
      cacheKey === getLocationCacheKey(getActiveLocation())
    ) {
      state.location.timeZone = prayerRes.value.metaTimezone;
      savePreferences();
    }
    changed = true;
  }

  if (changed && cacheKey === getLocationCacheKey(getActiveLocation())) {
    // Always reflect freshly fetched weather/prayer data in the UI, even if the
    // user is currently on another card tab; otherwise the first render keeps
    // showing stale sample data until a manual refresh.
    updateTopWeatherBadge();
    updateClockAndDates();
    switchCardTab(state.activeTabIdx, false);
    if (state.modalType === 'prayer' || state.modalType === 'weather' || state.modalType === 'settings') {
      openModal(state.modalType);
    }
    refreshSourceNewsGroup('localNews');
  } else if (cacheKey === getLocationCacheKey(getActiveLocation())) {
    // Keep the chrome in sync even when only one of weather/prayer resolved.
    updateTopWeatherBadge();
    updateClockAndDates();
  }
}

/**
 * Refresh markets, sports, Quran/Hadith, and Arabic RSS news in parallel
 * with zero blocking on initial render and smooth fallback to sample data.
 */
async function refreshMarketsLive() {
  try {
    const items = await fetchLiveMarkets(state.forexItems);
    if (Array.isArray(items) && items.length > 0) {
      liveStore.markets = items;
      renderMarqueeTicker();
      if (state.modalType === 'settings') {
        openModal('settings');
      }
    }
  } catch {
    // Keep configured values smoothly
  }
}

/**
 * Refresh markets, sports, Quran/Hadith, and Arabic RSS news in parallel
 * with zero blocking on initial render and smooth fallback to sample data.
 * @param {boolean} [forceRefresh]
 */
async function refreshGlobalLiveFeeds(forceRefresh = false) {
  const [marketsRes, sportsRes, sacredRes, newsRes] = await Promise.allSettled([
    fetchLiveMarkets(state.forexItems),
    fetchLiveSports(),
    fetchLiveSacred(),
    fetchLiveNewsCategories(forceRefresh),
  ]);

  // Hydrate source-selectable news tabs in background
  refreshSourceNewsGroup('worldNews', forceRefresh);
  refreshSourceNewsGroup('localNews', forceRefresh);
  refreshSourceNewsGroup('techNews', forceRefresh);

  if (marketsRes.status === 'fulfilled' && marketsRes.value.length > 0) {
    liveStore.markets = marketsRes.value;
    renderMarqueeTicker();
  }

  if (sportsRes.status === 'fulfilled') {
    const { standings, matches } = sportsRes.value;
    if (standings.laliga) liveStore.leagues.laliga.standings = standings.laliga;
    if (standings.epl) liveStore.leagues.epl.standings = standings.epl;
    if (matches && matches.length > 0) {
      liveStore.matches = matches;
      updateClockAndDates();
    }
    const curTab = getActiveTabOrder()[state.activeTabIdx];
    if (curTab === 'standings' || curTab === 'matches') {
      switchCardTab(state.activeTabIdx, false);
    }
  }

  if (sacredRes.status === 'fulfilled') {
    const s = sacredRes.value;
    if (s.verse || s.hadith) {
      const base = VERSES_AND_HADITHS[0];
      liveStore.sacredItems.unshift({
        verse: s.verse || base.verse,
        surah: s.surah || base.surah,
        tafsir: s.tafsir || base.tafsir,
        hadith: s.hadith || base.hadith,
        hadithSource: s.hadithSource || base.hadithSource,
        hadithSharh: s.hadithSharh || base.hadithSharh,
      });
      state.sacredIdx = 0;
      if (getActiveTabOrder()[state.activeTabIdx] === 'sacred') {
        switchCardTab(state.activeTabIdx, false);
      }
    }
  }

  if (newsRes.status === 'fulfilled') {
    const updates = newsRes.value;
    let anyNews = false;
    for (const cat of liveStore.newsCategories) {
      if (updates[cat.id] && updates[cat.id].length > 0) {
        cat.items = updates[cat.id];
        anyNews = true;
      }
    }
    if (anyNews) {
      const freshHeadlines = liveStore.newsCategories
        .flatMap((c) => c.items.slice(0, 2).map((/** @type {any} */ i) => i.headline))
        .filter(Boolean);
      if (freshHeadlines.length > 0) {
        liveStore.headlines = freshHeadlines;
        renderMarqueeTicker();
      }
      if (getActiveTabOrder()[state.activeTabIdx] === 'news') {
        switchCardTab(state.activeTabIdx, false);
      }
    }
  }
}

let screensaverIdleTimer = null;
function scheduleScreensaverIdle() {
  // Native builds use the system DreamService screensaver; never swap the home page itself.
  if (window.AndroidHome) return;
  if (screensaverIdleTimer) {
    clearTimeout(screensaverIdleTimer);
    screensaverIdleTimer = null;
  }
  const mins = Number(state.screensaverTimeout || 0);
  if (state.screensaver || state.screensaverEnabled === false || mins <= 0) return;
  screensaverIdleTimer = setTimeout(() => {
    try {
      if (!state.screensaver && state.screensaverEnabled !== false) setScreensaver(true);
    } catch (e) {}
  }, mins * 60 * 1000);
}

/* ==========================================================================
   البحث الشامل (Search)
   ========================================================================== */
/** @param {any} raw */
function normalizeArabicText(raw) {
  return String(raw || '')
    .toLowerCase()
    .replace(/[\u064B-\u065F\u0670\u06D6-\u06ED]/g, '')
    .replace(/[أإآٱ]/g, 'ا')
    .replace(/ى/g, 'ي')
    .replace(/ؤ/g, 'و')
    .replace(/ئ/g, 'ي')
    .replace(/ة/g, 'ه')
    .replace(/[٠-٩]/g, (d) => String('٠١٢٣٤٥٦٧٨٩'.indexOf(d)))
    .replace(/\s+/g, ' ')
    .trim();
}

let searchReturnFocus = /** @type {HTMLElement | null} */ (null);
function openSearch() {
  if (state.screensaver) return;
  searchReturnFocus = activeFocusEl;
  state.searchOpen = true;
  state.searchQuery = '';
  state.searchIndex = 0;
  const overlay = document.getElementById('search-overlay');
  const input = /** @type {HTMLInputElement | null} */ (document.getElementById('search-input'));
  if (overlay) overlay.hidden = false;
  if (input) { input.value = ''; input.focus(); }
  renderSearchResults();
}
function closeSearch() {
  const overlay = document.getElementById('search-overlay');
  if (overlay) overlay.hidden = true;
  state.searchOpen = false;
  state.searchQuery = '';
  if (searchReturnFocus && searchReturnFocus.isConnected) setFocusElement(searchReturnFocus);
  else { const f = getDefaultHomeFocusElement(); if (f) setFocusElement(f); }
  searchReturnFocus = null;
}
/** @returns {any[]} */
function buildSearchEntries() {
  const q = normalizeArabicText(state.searchQuery || '');
  const entries = [];
  try {
    for (const a of getAllAvailableApps()) {
      entries.push({ id: 'app:' + a.id, kind: 'app', label: a.name || a.badgeText || a.id, sub: a.category || 'تطبيق', hay: normalizeArabicText((a.name || '') + ' ' + (a.badgeText || '') + ' ' + (a.category || '')), action: () => { launchAppById(a.id); showToast(`جاري تشغيل تطبيق ${a.name || a.id}...`); } });
    }
  } catch {}
  try {
    for (const r of getAllRadioStations()) {
      entries.push({ id: 'radio:' + r.id, kind: 'radio', label: r.name || r.id, sub: r.city || 'إذاعة', hay: normalizeArabicText((r.name || '') + ' ' + (r.city || '')), action: () => { playRadioStation(r.id); showToast(`جاري تشغيل ${r.name || r.id}`); } });
    }
  } catch {}
  try {
    const tasks = Array.isArray(state.notesTasks) ? state.notesTasks : [];
    for (const t of tasks) {
      entries.push({ id: 'task:' + (t.id || t.text), kind: 'task', label: t.text || 'مهمة', sub: 'مهمة', hay: normalizeArabicText(t.text || ''), action: () => { openSettingsSectionById('notes'); } });
    }
  } catch {}
  try {
    const markets = Array.isArray(state.forexItems) ? state.forexItems : [];
    for (const m of markets) {
      entries.push({ id: 'market:' + m.id, kind: 'market', label: m.name || m.id, sub: 'سوق', hay: normalizeArabicText(m.name || ''), action: () => { openSettingsSectionById('ticker'); } });
    }
  } catch {}
  try {
    for (const [id, label] of Object.entries(SETTINGS_SECTION_TITLES)) {
      entries.push({ id: 'sec:' + id, kind: 'section', label, sub: 'إعدادات', hay: normalizeArabicText(label), action: () => { openSettingsSectionById(id); } });
    }
  } catch {}
  if (!q) return entries.slice(0, 12);
  const filtered = entries.filter((e) => e.hay.includes(q));
  return filtered.slice(0, 18);
}
function renderSearchResults() {
  const input = /** @type {HTMLInputElement | null} */ (document.getElementById('search-input'));
  const box = document.getElementById('search-results');
  const empty = document.getElementById('search-empty');
  if (input) state.searchQuery = input.value;
  const results = buildSearchEntries();
  if (box) {
    box.innerHTML = results
      .map((r, i) => `<button type="button" class="search-result focusable ${i === state.searchIndex ? 'is-focused' : ''}" data-search-idx="${i}" data-zone="search">${escapePlain(r.label)}<span class="search-result-sub">${escapePlain(r.sub)}</span></button>`)
      .join('');
    // focus highlight
    const nodes = Array.from(box.querySelectorAll('.search-result'));
    if (nodes[state.searchIndex]) setFocusElement(/** @type {HTMLElement} */ (nodes[state.searchIndex]));
  }
  if (empty) empty.hidden = results.length > 0;
}
/** @param {any} idx */
function runSearchResult(idx) {
  const results = buildSearchEntries();
  const r = results[idx];
  if (!r) return;
  closeSearch();
  try { r.action(); } catch {}
}
/** @param {any} e */
function handleSearchKey(e) {
  const input = /** @type {HTMLInputElement | null} */ (document.getElementById('search-input'));
  const box = document.getElementById('search-results');
  const nodes = box ? Array.from(box.querySelectorAll('.search-result')) : [];
  if (isBackKey(e)) { e.preventDefault(); closeSearch(); return; }
  if (e.key === 'ArrowDown') {
    e.preventDefault();
    if (document.activeElement === input) {
      state.searchIndex = 0;
      if (nodes[0]) setFocusElement(/** @type {HTMLElement} */ (nodes[0]));
    } else {
      state.searchIndex = Math.min(nodes.length - 1, state.searchIndex + 1);
      if (nodes[state.searchIndex]) setFocusElement(/** @type {HTMLElement} */ (nodes[state.searchIndex]));
    }
    return;
  }
  if (e.key === 'ArrowUp') {
    e.preventDefault();
    if (state.searchIndex > 0) {
      state.searchIndex -= 1;
      if (nodes[state.searchIndex]) setFocusElement(/** @type {HTMLElement} */ (nodes[state.searchIndex]));
    } else if (input) {
      input.focus();
    }
    return;
  }
  if (e.key === 'Enter') {
    e.preventDefault();
    if (document.activeElement && document.activeElement.classList && document.activeElement.classList.contains('search-result')) {
      const idx = Number((/** @type {any} */ (document.activeElement)).dataset.searchIdx);
      runSearchResult(Number.isNaN(idx) ? state.searchIndex : idx);
    } else {
      runSearchResult(0);
    }
    return;
  }
  // typing while a result is focused: redirect to input
  if (e.key && e.key.length === 1 && !e.ctrlKey && !e.metaKey && document.activeElement && document.activeElement !== input) {
    e.preventDefault();
    if (input) { input.focus(); input.value += e.key; state.searchQuery = input.value; renderSearchResults(); }
    return;
  }
  // let input handle typing; re-render on input event
}
// wire input event
setTimeout(() => {
  const input = /** @type {HTMLInputElement | null} */ (document.getElementById('search-input'));
  if (input) input.addEventListener('input', () => { state.searchIndex = 0; renderSearchResults(); });
  const overlay = document.getElementById('search-overlay');
  if (overlay) overlay.addEventListener('click', (ev) => { if (ev.target === overlay) closeSearch(); });
  const restore = document.getElementById('restore-prefs-input');
  if (restore) restore.addEventListener('change', handleRestorePrefsFile);
}, 0);

/* ==========================================================================
   المفضلة الذكية (Smart Favorites)
   ========================================================================== */
/** @param {any} appId */
function recordAppLaunch(appId) {
  if (!appId) return;
  const counts = Object.assign({}, state.appLaunchCounts || {});
  counts[appId] = Number(counts[appId] || 0) + 1;
  state.appLaunchCounts = counts;
  if (state.dockSortByUsage !== false) {
    _lastDockSignature = '';
    renderAppDock();
  }
  savePreferences();
}
/** @param {any} limit */
function getSmartFavoriteIds(limit) {
  if (state.smartFavoritesEnabled === false) return [];
  const all = getAllAvailableApps();
  const idSet = new Set(all.map((/** @type {any} */ a) => a.id));
  return Object.entries(state.appLaunchCounts || {})
    .filter(([id, c]) => idSet.has(id) && Number(c) > 0)
    .sort((a, b) => Number(b[1]) - Number(a[1]))
    .slice(0, limit || 6)
    .map(([id]) => id);
}
function renderSmartFavorites() {
  const wrap = document.getElementById('smart-favorites');
  const row = document.getElementById('smart-favorites-row');
  if (!wrap || !row) return;
  const ids = getSmartFavoriteIds(6);
  if (ids.length === 0) { wrap.hidden = true; row.innerHTML = ''; invalidateFocusZoneCache(); return; }
  const all = getAllAvailableApps();
  const map = new Map(all.map((/** @type {any} */ a) => [a.id, a]));
  row.innerHTML = ids
    .map((id) => {
      const a = map.get(id);
      if (!a) return '';
      const icon = a.iconUrl ? `<img class="smart-fav-icon" src="${escapePlain(a.iconUrl)}" alt="" loading="lazy" />` : renderAppIcon(a.iconType);
      return `<button type="button" class="smart-fav-card focusable" data-zone="favs" data-action="launch-app" data-app-id="${escapePlain(a.id)}" data-app-name="${escapePlain(a.name || a.id)}">${icon}<span class="smart-fav-label">${escapePlain(a.badgeText || a.name || a.id)}</span></button>`;
    })
    .join('');
  wrap.hidden = false;
  invalidateFocusZoneCache();
}

/* ==========================================================================
   نسخ احتياطي / استعادة / إعادة ضبط / فحص داخلي
   ========================================================================== */
function downloadSettingsBackup() {
  try {
    const raw = localStorage.getItem(STORAGE_KEY) || '{}';
    const blob = new Blob([raw], { type: 'application/json' });
    const url = URL.createObjectURL(blob);
    const a = document.createElement('a');
    a.href = url;
    const d = new Date();
    a.download = `wael-tv-backup-${d.getFullYear()}-${String(d.getMonth() + 1).padStart(2, '0')}-${String(d.getDate()).padStart(2, '0')}.json`;
    document.body.appendChild(a);
    a.click();
    document.body.removeChild(a);
    URL.revokeObjectURL(url);
    showToast('تم تنزيل النسخة الاحتياطية');
  } catch { showToast('تعذّر تنزيل النسخة'); }
}
/** @param {any} ev */
function handleRestorePrefsFile(ev) {
  const input = /** @type {HTMLInputElement} */ (ev.target);
  const file = input.files && input.files[0];
  if (!file) return;
  const reader = new FileReader();
  reader.onload = () => {
    try {
      const obj = JSON.parse(String(reader.result || '{}'));
      if (!obj || typeof obj !== 'object' || Array.isArray(obj)) throw new Error('bad');
      localStorage.setItem(STORAGE_KEY, JSON.stringify(obj));
      showToast('تمت الاستعادة — جارٍ إعادة التحميل');
      setTimeout(() => location.reload(), 400);
    } catch { showToast('ملف غير صالح'); }
    input.value = '';
  };
  reader.readAsText(file);
}
function runSelfCheck() {
   const results = /** @type {any[]} */ ([]);
  const add = (/** @type {any} */ label, /** @type {any} */ ok, /** @type {any} */ detail) => results.push({ label, ok: Boolean(ok), detail: detail || '' });
  let parsed = null;
  try { parsed = JSON.parse(localStorage.getItem(STORAGE_KEY) || '{}'); add('قراءة التفضيلات', true, 'localStorage OK'); }
  catch (e) { add('قراءة التفضيلات', false, String(e)); }
  add('تحليل JSON', parsed && typeof parsed === 'object', parsed ? 'صالح' : 'غير صالح');
  add('عنصر الساعة', !!document.getElementById('digital-clock'), '');
  add('شريط المعلومات', !!document.getElementById('compact-info-bar'), '');
  add('شريط التطبيقات', !!document.getElementById('app-dock'), '');
  add('شريط البحث', !!document.getElementById('btn-search'), '');
  const apps = (Array.isArray(state.enabledAppIds) ? state.enabledAppIds.length : 0);
  add('التطبيقات المفضلة', apps > 0, `${apps} تطبيق`);
  add('الأذان مُهيأ', !!state.selectedAdhanId, state.selectedAdhanId || '—');
  add('الجسر (Android)', !!(/** @type {any} */ (window)).AndroidTV, (/** @type {any} */ (window)).AndroidTV ? 'موجود' : 'غير موجود (متصفح)');
  let kb = 0;
  try { kb = Math.round((localStorage.getItem(STORAGE_KEY) || '').length / 1024); } catch {}
  add('حجم التخزين', kb < 4000, `${kb} كيلوبايت`);
  try { localStorage.setItem('__sc_test', '1'); localStorage.removeItem('__sc_test'); add('كتابة التخزين', true, 'OK'); }
  catch (e) { add('كتابة التخزين', false, String(e)); }
  state.selfCheckResults = results;
  showToast('تم الفحص الداخلي');
}

/* ==========================================================================
   الوضع الخفيف: اقتراح اختياري مرة واحدة
   ========================================================================== */
let perfHintStarted = false;
function startPerfHintWatch() {
  if (perfHintStarted || state.perfHintShown === true) return;
  perfHintStarted = true;
  const startTs = performance.now();
  let last = startTs;
  let slow = 0;
  const tick = () => {
    const now = performance.now();
    const gap = now - last;
    last = now;
    if (state.screensaver || document.hidden) slow = 0;
    else if (gap > 40) slow += 1;
    else if (gap < 25) slow = Math.max(0, slow - 1);
    if (slow >= 10 && !state.modalType && state.perfHintShown !== true) {
      state.perfHintShown = true;
      savePreferences();
      showToast('الجهاز يعمل ببطء. الإعدادات ← الأوضاع ← الوضع الخفيف (يدوي).');
      return;
    }
    if (now - startTs < 300000) requestAnimationFrame(tick);
  };
  requestAnimationFrame(tick);
}

function init() {
  try {
    if (window.AndroidTV && typeof window.AndroidTV.isRadioPlaying === 'function') {
      state.radioPlaying = Boolean(window.AndroidTV.isRadioPlaying());
      radioStatusText = state.radioPlaying ? 'يبث الآن' : 'متوقف';
    }
  } catch (e) {}
  if (Array.isArray(state.forexItems) && state.forexItems.length > 0) {
    liveStore.markets = structuredClone(state.forexItems);
  }
  applyLayoutVisibilityPrefs();
  // On a real Android device, fetch installed apps up front so the dock is
  // populated on first paint instead of showing an empty bar.
  if (isRealDevice()) {
    const fetched = readDeviceApps();
    if (fetched.length > 0) {
      liveStore.deviceApps = fetched;
      ensureDeviceDockDefaults(fetched);
    }
  }
  renderAppDock();
  renderSmartFavorites();
  // A different screen size moves every tile, so drop the saved positions.
  window.addEventListener('resize', clearRectMeasureCache);
  // Prefetch app icons during idle so the dock/grid show instantly later.
  const prefetchIcons = () => {
    try {
      const apps = getAllAvailableApps();
      const urls = new Set();
      for (const a of apps) {
        if (a && a.iconUrl) urls.add(a.iconUrl);
        if (a && a.banner) urls.add(a.banner);
      }
      urls.forEach((u) => { const i = new Image(); i.src = u; });
    } catch (e) {}
  };
  if (typeof requestIdleCallback === 'function') requestIdleCallback(prefetchIcons, { timeout: 3000 });
  else setTimeout(prefetchIcons, 1500);
  renderMarqueeTicker();
  renderToolsInlineBar(false);
  updateTopWeatherBadge();
  updateClockAndDates();
  loadWallpaper(state.wallpaperIdx, true);
  resetWallpaperTimer();
  switchCardTab(0, true);
  wireEvents();
  wireAppLongPress();

  const uiSoundScopeFor = (target) => {
    if (!target || !(target instanceof HTMLElement)) return 'menu';
    if (target.closest('#app-dock')) return 'apps';
    if (target.closest('#top-bar')) return 'topbar';
    return 'menu';
  };
  if (!window.AndroidHome || IS_MODAL_ACTIVITY) {
    document.addEventListener('focusin', (e) => {
      const t = e.target;
      if (!(t instanceof HTMLElement)) return;
      if (t.tagName !== 'BUTTON' && !t.classList.contains('focusable')) return;
      playUiSound(uiSoundScopeFor(t));
    });
    document.addEventListener('click', (e) => {
      const t = e.target instanceof HTMLElement ? e.target.closest('button, .focusable') : null;
      if (!t) return;
      playUiSound(uiSoundScopeFor(t));
    }, true);
    const navSoundKeys = new Set(['ArrowUp', 'ArrowDown', 'ArrowLeft', 'ArrowRight', 'Enter', 'Escape', 'Backspace']);
    document.addEventListener('keydown', (e) => {
      if (!navSoundKeys.has(e.key)) return;
      const t = document.activeElement;
      if (t instanceof HTMLElement && (t.tagName === 'INPUT' || t.tagName === 'TEXTAREA' || t.isContentEditable)) return;
      playUiSound(uiSoundScopeFor(t));
    }, true);
  }
  startPerfHintWatch();

  if ((!window.AndroidHome || IS_MODAL_ACTIVITY) && !state.screensaver) {
    const initialFocus = getDefaultHomeFocusElement();
    if (initialFocus) setFocusElement(initialFocus);
  }

  if (!state.onboardingDone && !window.AndroidHome && !IS_MODAL_ACTIVITY && !IS_DREAM) {
    openModal('onboarding');
  }

  // Location is optional and user-driven: the onboarding location step (or the
  // settings button) asks for the device permission only when the user chooses it.
  // Do not prompt on every launcher start.

  // Kick off non-blocking live API hydration (with retries so the first paint
  // does not stay on stale sample data when the first request is dropped).
  const hydrateLiveFeeds = () => {
    if (homePaused) return;
    refreshCityLiveFeeds(getActiveLocation());
    refreshGlobalLiveFeeds();
  };
  hydrateLiveFeeds();
  window.setTimeout(hydrateLiveFeeds, 3000);
  window.setTimeout(hydrateLiveFeeds, 9000);
  refreshLocalCountryRadios(getActiveLocation().countryCode, false);

  // Staggered idle preloading: keep frame 0.0s minimal, then warm secondary chunks quietly.
  const scheduleIdleTask = (delayMs, task) => {
    window.setTimeout(() => {
      if (typeof window.requestIdleCallback === 'function') {
        window.requestIdleCallback(() => { try { task(); } catch (e) {} }, { timeout: 1500 });
      } else {
        try { task(); } catch (e) {}
      }
    }, delayMs);
  };
  scheduleIdleTask(1500, () => {
    import('./data.js').catch(() => {});
    import('./locationsData.js').catch(() => {});
  });
  scheduleIdleTask(3000, () => {
    loadModalsModule().catch(() => {});
  });

  window.setInterval(() => { if (!homePaused) updateClockAndDates(); }, 5000);
  window.setInterval(() => { if (!homePaused) checkAdhanSchedule(); }, 2000);
  window.setInterval(() => { if (!homePaused) checkSmartNotifications(); }, 30000);
  window.setTimeout(() => { if (!homePaused) checkSmartNotifications(); }, 8000);
  window.setInterval(() => { if (!homePaused) refreshCityLiveFeeds(getActiveLocation()); }, 10 * 60 * 1000);
  window.setInterval(() => { if (!homePaused) refreshGlobalLiveFeeds(); }, 5 * 60 * 1000);

  // Persist settings on exit/background so nothing is lost between sessions.
  window.addEventListener('pagehide', () => { try { savePreferences(); } catch (e) {} });
  document.addEventListener('visibilitychange', () => {
    if (document.visibilityState === 'hidden') { try { savePreferences(); } catch (e) {} }
  });

  lastFrameTs = performance.now();
  requestAnimationFrame(animationTick);

  // Auto-start modal or screensaver synchronously when launched from a native wrapper.
  try {
    const __sp = new URLSearchParams(window.location.search || '');
    if (!window.AndroidHome) {
      if (__sp.get('dream') === '1') {
        // Explicit system DreamService / preview host entry: always enter the ambient layout.
        document.documentElement.setAttribute('data-dream', '1');
        try { setScreensaver(true); } catch (e) {}
      } else if (__sp.get('screensaver') === '1' && state.screensaverEnabled !== false) {
        try { setScreensaver(true); } catch (e) {}
      }
    }
    const __modal = __sp.get('modal');
    if (__modal) {
      try { openModal(__modal); } catch (e) {}
    }
    if (__sp.get('onboarding') === '1') {
      try { state.onboardingStep = 0; openModal('onboarding'); } catch (e) {}
    }
  } catch (e) {}

  // Auto-start screensaver after idle (screensaverTimeout minutes).
  const resetIdle = () => { scheduleScreensaverIdle(); };
  window.addEventListener('keydown', resetIdle, { capture: true, passive: true });
  document.addEventListener('pointerdown', resetIdle, { capture: true, passive: true });
  document.addEventListener('mousemove', resetIdle, { passive: true });
  scheduleScreensaverIdle();
}

init();

// Settings watch: keep this tab in sync when prefs change in another tab/window.
window.addEventListener('storage', (e) => {
  if (e.key !== STORAGE_KEY || !e.newValue) return;
  try {
    const saved = JSON.parse(e.newValue);
    if (saved && typeof saved === 'object') {
      Object.assign(state, saved);
      renderAppDock();
    }
  } catch {
    // ignore malformed storage events
  }
});

// Back key handling for Android TV wrapper: never exit launcher on Home screen.
// Returns true when Back was consumed inside the web UI, false when closed/idle.
/** @type {any} */ (window).__tvBack = function () {
  try {
    return Boolean(handleBackRequest());
  } catch (e) {
    return false;
  }
};

// Passive WebView <-> Android home bridge (ResizeObserver + Classic Card step + focus mirror).
(function setupHomeBridge() {
  try {
    const bridge = window.AndroidHome;
    const lastRectSig = {};
    const pendingRectRaf = {};
    let lastChromeSig = '';
    let pendingChromeRaf = 0;

    const sendRectNow = (id, fn) => {
      if (!bridge || typeof bridge[fn] !== 'function') return;
      const el = document.getElementById(id);
      if (!el) return;
      const r = el.getBoundingClientRect();
      const vw = window.innerWidth || 0;
      const vh = window.innerHeight || 0;
      const rx = Math.round(r.left);
      const ry = Math.round(r.top);
      const rw = Math.round(r.width);
      const rh = Math.round(r.height);
      const sig = `${rx},${ry},${rw},${rh},${vw},${vh}`;
      if (lastRectSig[fn] === sig) return;
      lastRectSig[fn] = sig;
      try {
        bridge[fn](JSON.stringify({
          x: r.left,
          y: r.top,
          width: r.width,
          height: r.height,
          viewW: vw,
          viewH: vh
        }));
      } catch (e) {}
    };

    const sendRect = (id, fn) => {
      if (pendingRectRaf[fn]) return;
      pendingRectRaf[fn] = requestAnimationFrame(() => {
        pendingRectRaf[fn] = 0;
        sendRectNow(id, fn);
      });
    };

    const observe = (id, fn) => {
      const el = document.getElementById(id);
      if (!el) return;
      if (typeof ResizeObserver !== 'undefined') {
        const ro = new ResizeObserver(() => sendRect(id, fn));
        ro.observe(el);
      }
      sendRectNow(id, fn);
    };
    observe('main-info-card', 'onCardRect');
    observe('btn-adhkar', 'onAdhkarRect');
    observe('btn-weather', 'onWeatherRect');

    const reportBottomChromeNow = () => {
      if (!bridge || typeof bridge.onBottomChromeHeight !== 'function') return;
      const bc = document.querySelector('.bottom-chrome');
      const h = bc ? Math.round(bc.getBoundingClientRect().height) : 0;
      const vh = window.innerHeight || 0;
      const sig = `${h},${vh}`;
      if (lastChromeSig === sig) return;
      lastChromeSig = sig;
      try { bridge.onBottomChromeHeight(h, vh); } catch (e) {}
    };
    const reportBottomChrome = () => {
      if (pendingChromeRaf) return;
      pendingChromeRaf = requestAnimationFrame(() => {
        pendingChromeRaf = 0;
        reportBottomChromeNow();
      });
    };

    const bcEl = document.querySelector('.bottom-chrome');
    if (bcEl && typeof ResizeObserver !== 'undefined') {
      new ResizeObserver(reportBottomChrome).observe(bcEl);
    }
    reportBottomChromeNow();
    window.addEventListener('resize', () => {
      sendRect('main-info-card', 'onCardRect');
      sendRect('btn-adhkar', 'onAdhkarRect');
      sendRect('btn-weather', 'onWeatherRect');
      reportBottomChrome();
    });
    /** @type {any} */ (window).__tvHasBanner = () => Boolean(liveStore.adhanBannerVisible);
    /** @type {any} */ (window).__tvDismissBanner = () => {
      try {
        hideAdhanBanner();
        if (liveStore.adhanPlaying) stopAdhanPlayback(false);
        return true;
      } catch (e) { return false; }
    };

    const stepCard = (delta) => {
      try {
        const activeOrder = getActiveTabOrder();
        if (!activeOrder.length) return;
        const d = Number(delta) || 0;
        switchCardTab(state.activeTabIdx + d, true);
        const cur = getActiveTabOrder()[state.activeTabIdx] || 'prayer';
        if (bridge && typeof bridge.onPanelChanged === 'function') {
          bridge.onPanelChanged(cur);
        }
        window.setTimeout(() => sendRect('main-info-card', 'onCardRect'), 360);
      } catch (e) {}
    };

    /** @type {any} */ (window).sauditvStep = stepCard;
    /** @type {any} */ (window).sauditvSetFocused = (on) => {
      const focused = on === true || on === 'on' || on === 1;
      const glowOn = state.cardFocusGlow !== false;
      document.documentElement.classList.toggle('home-lit', focused && glowOn);
      const card = document.getElementById('main-info-card');
      if (card) card.classList.toggle('is-focused', focused);
      if (typeof scheduleAnimationTick === 'function') scheduleAnimationTick();
    };
    /** @type {any} */ (window).setCardHovered = (on) => {
      const hovered = on === true || on === 'on' || on === 1;
      const glowOn = state.cardFocusGlow !== false;
      const card = document.getElementById('main-info-card');
      document.documentElement.classList.toggle('card-hovered-lit', hovered && glowOn);
      if (card) card.classList.toggle('is-hovered', hovered && glowOn);
    };
    /** @type {any} */ (window).sauditvAdFocused = (on) => {
      const focused = on === true || on === 'on' || on === 1;
      document.documentElement.classList.toggle('adhkar-lit', focused);
    };
    /** @type {any} */ (window).sauditvWeatherFocused = (on) => {
      const focused = on === true || on === 'on' || on === 1;
      const w = document.getElementById('btn-weather');
      if (w) w.classList.toggle('is-focused', focused);
    };
    /** @type {any} */ (window).sauditvHold = (on) => {
      try {
        const hold = Boolean(on);
        if (typeof setCardTabsActive === 'function') setCardTabsActive(hold);
        if (hold && typeof syncCardProgress === 'function') {
          syncCardProgress(getCardRotateMs(), false);
        }
      } catch (e) {}
    };
    /** @type {any} */ (window).sauditvCurrentPanel = () => {
      try {
        const order = getActiveTabOrder();
        return order[state.activeTabIdx] || 'prayer';
      } catch (e) {
        return 'prayer';
      }
    };
    /** @type {any} */ (window).sauditvDetailList = () => {
      try {
        return getActiveTabOrder().join(',');
      } catch (e) {
        return 'prayer,weather,news,standings,matches,sacred,notes';
      }
    };

    /** @type {any} */ (window).__onHomeReserveChanged = () => {
      sendRect('main-info-card', 'onCardRect');
      sendRect('btn-adhkar', 'onAdhkarRect');
      sendRect('btn-weather', 'onWeatherRect');
    };
    window.__onHomeLighting = (cmd) => {
      const on = cmd === true || cmd === 'on' || cmd === 1;
      /** @type {any} */ (window).sauditvSetFocused(on);
    };
    window.__onHomeFlip = (cmd) => {
      if (cmd === 'prev' || cmd === -1 || cmd === '-1') {
        stepCard(-1);
      } else {
        stepCard(1);
      }
    };
    window.__setHomePaused = (paused) => {
      const next = Boolean(paused);
      if (homePaused === next) return;
      homePaused = next;
      document.documentElement.classList.toggle('is-home-paused', homePaused);
      if (!homePaused) {
        try { updateClockAndDates(); } catch (e) {}
        try { updateTopWeatherBadge(); } catch (e) {}
        if (typeof scheduleAnimationTick === 'function') scheduleAnimationTick();
      }
    };
    const LIGHT_CSS_ONLY_RE = /^(weatherBgAlpha|weatherBorderThickness|ssWeatherBgAlpha|ssWeatherBorderWidth|adhkarAlpha|screensaverAdhkarAlpha|screenDim|cardAlpha|cardScale|cardGlow|cardLight|cardFrame|cardNoBlur|topBarAlpha|topBarScale|compactBarAlpha|compactBarGlass|compactBarNoBlur|compactBarColorPull|compactBarDividers|tickerAlpha|tickerScale|tickerNoBlur|tickerColorPull)$/i;
    window.__applyLightCssVars = (vars) => {
      try {
        if (!vars || typeof vars !== 'object') return;
        const rootStyle = document.documentElement.style;
        const clamp01 = (v, d) => {
          const n = Number(v);
          return Number.isFinite(n) ? Math.max(0, Math.min(1, n)) : d;
        };
        const clampRange = (v, lo, hi, d) => {
          const n = Number(v);
          return Number.isFinite(n) ? Math.max(lo, Math.min(hi, n)) : d;
        };
        const applyCapsule = (el, alpha, thick) => {
          if (!el) return;
          const isTransparent = alpha <= 0.005;
          const showBorder = thick > 0.01 && !isTransparent;
          el.style.setProperty('--weather-bg-alpha', alpha.toFixed(3));
          el.style.setProperty('--weather-border-thickness', showBorder ? (thick + 'px') : '0px');
          el.classList.toggle('has-adaptive-border', showBorder);
          el.classList.toggle('no-adaptive-border', !showBorder);
          el.classList.toggle('is-weather-transparent', isTransparent);
          if (!showBorder) {
            el.style.border = 'none';
            el.style.boxShadow = 'none';
            el.style.outline = 'none';
          } else {
            el.style.border = '';
            el.style.boxShadow = '';
            el.style.outline = '';
          }
          el.style.background = isTransparent ? 'transparent' : '';
        };

        const isSs = document.querySelector('.launcher-root')?.getAttribute('data-screensaver') === 'true';

        if ('weatherBgAlpha' in vars) state.weatherBgAlpha = clamp01(vars.weatherBgAlpha, 0.62);
        if ('weatherBorderThickness' in vars) state.weatherBorderThickness = clampRange(vars.weatherBorderThickness, 0, 3, 1.5);
        if ('ssWeatherBgAlpha' in vars) state.ssWeatherBgAlpha = clamp01(vars.ssWeatherBgAlpha, 0.62);
        if ('ssWeatherBorderWidth' in vars) state.ssWeatherBorderWidth = clampRange(vars.ssWeatherBorderWidth, 0, 3, 1.5);
        if ('weatherBgAlpha' in vars || 'weatherBorderThickness' in vars || 'ssWeatherBgAlpha' in vars || 'ssWeatherBorderWidth' in vars) {
          const homeA = clamp01(state.weatherBgAlpha, 0.62);
          const homeT = clampRange(state.weatherBorderThickness, 0, 3, 1.5);
          const ssA = clamp01(state.ssWeatherBgAlpha, 0.62);
          const ssT = clampRange(state.ssWeatherBorderWidth, 0, 3, 1.5);
          const activeA = isSs ? ssA : homeA;
          const activeT = isSs ? ssT : homeT;
          const showBorder = activeT > 0.01 && activeA > 0.01;
          rootStyle.setProperty('--weather-bg-alpha', activeA.toFixed(3));
          rootStyle.setProperty('--weather-border-thickness', showBorder ? (activeT + 'px') : '0px');
          applyCapsule(document.getElementById('btn-weather'), homeA, homeT);
          applyCapsule(document.querySelector('#screensaver-overlay .ss-weather'), ssA, ssT);
        }

        if ('adhkarAlpha' in vars) state.adhkarAlpha = clamp01(vars.adhkarAlpha, 0.78);
        if ('screensaverAdhkarAlpha' in vars) state.screensaverAdhkarAlpha = clamp01(vars.screensaverAdhkarAlpha, 0.78);
        if ('adhkarAlpha' in vars || 'screensaverAdhkarAlpha' in vars) {
          const op = clamp01(isSs ? (state.screensaverAdhkarAlpha ?? state.adhkarAlpha) : state.adhkarAlpha, 0.78);
          rootStyle.setProperty('--adhkar-alpha', op.toFixed(3));
          const pillEl = document.getElementById('btn-adhkar');
          if (pillEl) {
            pillEl.style.setProperty('--adhkar-alpha', op.toFixed(3));
            pillEl.classList.toggle('is-adhkar-transparent', op <= 0.01);
          }
        }
        try {
          const rawLs = localStorage.getItem(STORAGE_KEY);
          const lsObj = rawLs ? JSON.parse(rawLs) : {};
          if (lsObj && typeof lsObj === 'object') {
            Object.assign(lsObj, vars);
            localStorage.setItem(STORAGE_KEY, JSON.stringify(lsObj));
          }
        } catch (_) {}

        if ('screenDim' in vars) {
          state.screenDim = clampRange(vars.screenDim, 0, 0.75, 0);
          rootStyle.setProperty('--screen-dim', String(state.screenDim));
        }
        if ('cardNoBlur' in vars) state.cardNoBlur = !!vars.cardNoBlur;
        if ('cardAlpha' in vars) state.cardAlpha = clampRange(vars.cardAlpha, 0.2, 1, 0.78);
        if ('cardAlpha' in vars || 'cardNoBlur' in vars) {
          rootStyle.setProperty('--card-bg-alpha', state.cardNoBlur ? '0' : String(state.cardAlpha ?? 0.78));
        }
        if ('cardScale' in vars) {
          state.cardScale = clampRange(vars.cardScale, 0.75, 1.25, 1.0);
          rootStyle.setProperty('--card-scale', String(state.cardScale));
        }
        if ('cardGlow' in vars || 'cardFrame' in vars || 'cardLight' in vars) {
          if ('cardGlow' in vars) state.cardGlow = clampRange(vars.cardGlow, CARD_MIN_GLOW, CARD_MAX_GLOW, 0.6);
          if ('cardFrame' in vars) state.cardFrame = clampRange(vars.cardFrame, CARD_MIN_FRAME, CARD_MAX_FRAME, 1.3);
          if ('cardLight' in vars) state.cardLight = clampRange(vars.cardLight, CARD_MIN_LIGHT, CARD_MAX_LIGHT, 1.0);
          const cg = clampRange(state.cardGlow ?? 0.6, CARD_MIN_GLOW, CARD_MAX_GLOW, 0.6);
          const cf = clampRange(state.cardFrame ?? 1.3, CARD_MIN_FRAME, CARD_MAX_FRAME, 1.3);
          const cl = clampRange(state.cardLight ?? 1.0, CARD_MIN_LIGHT, CARD_MAX_LIGHT, 1.0);
          rootStyle.setProperty('--card-border-px', `${Math.max(1, Math.round(cf))}px`);
          rootStyle.setProperty('--card-border-alpha', Math.min(0.9, 0.18 + cg * 0.32).toFixed(2));
          rootStyle.setProperty('--card-border-strong-alpha', Math.min(0.95, 0.36 + cg * 0.32).toFixed(2));
          rootStyle.setProperty('--card-glow-spread', `${Math.round(cg * 20)}px`);
          rootStyle.setProperty('--card-glow-alpha', Math.min(0.55, cg * 0.26).toFixed(2));
          rootStyle.setProperty('--card-inset-alpha', Math.min(0.2, cg * 0.08).toFixed(2));
          rootStyle.setProperty('--card-light-shift', (cl - 1).toFixed(2));
        }
        if ('compactBarAlpha' in vars) {
          state.compactBarAlpha = clampRange(vars.compactBarAlpha, 0, 1, 0.78);
        }
        if ('compactBarGlass' in vars) state.compactBarGlass = !!vars.compactBarGlass;
        if ('compactBarNoBlur' in vars) state.compactBarNoBlur = !!vars.compactBarNoBlur;
        if ('compactBarColorPull' in vars) {
          state.compactBarColorPull = clampRange(vars.compactBarColorPull, 0, 1, 1.0);
          applyCompactBarGlassVar(lastExtractedColors.accentRgb);
        }
        if ('compactBarAlpha' in vars || 'compactBarGlass' in vars || 'compactBarNoBlur' in vars || 'compactBarColorPull' in vars) {
          const cb = document.getElementById('compact-info-bar');
          const rawA = clampRange(state.compactBarAlpha, 0, 1, 0.78);
          const effA = state.compactBarNoBlur || rawA <= 0.004 ? 0 : rawA;
          rootStyle.setProperty('--compact-bar-bg-alpha', String(effA));
          if (cb) {
            cb.classList.toggle('is-no-blur', Boolean(state.compactBarNoBlur));
            cb.classList.toggle('is-glass', Boolean(state.compactBarGlass));
            cb.classList.toggle('is-alpha-zero', Boolean(state.compactBarNoBlur) || rawA <= 0.004);
          }
        }
        if ('compactBarDividers' in vars) {
          state.compactBarDividers = !!vars.compactBarDividers;
          const cb = document.getElementById('compact-info-bar');
          if (cb) cb.classList.toggle('no-dividers', !state.compactBarDividers);
        }
        if ('tickerAlpha' in vars) {
          state.tickerAlpha = clampRange(vars.tickerAlpha, 0, 1, 0.76);
        }
        if ('tickerNoBlur' in vars) state.tickerNoBlur = !!vars.tickerNoBlur;
        if ('tickerAlpha' in vars || 'tickerNoBlur' in vars) {
          const effT = state.tickerNoBlur || state.tickerAlpha <= 0.004 ? 0 : state.tickerAlpha;
          rootStyle.setProperty('--ticker-bg-alpha', String(effT));
          const tb = document.getElementById('ticker-bar');
          if (tb) {
            tb.classList.toggle('is-no-blur', Boolean(state.tickerNoBlur));
            tb.classList.toggle('is-alpha-zero', Boolean(state.tickerNoBlur) || state.tickerAlpha <= 0.004);
          }
        }
        if ('tickerScale' in vars) {
          state.tickerScale = clampRange(vars.tickerScale, 0.8, 1.3, 1.0);
          rootStyle.setProperty('--ticker-scale', String(state.tickerScale));
        }
        if ('tickerColorPull' in vars) {
          state.tickerColorPull = clampRange(vars.tickerColorPull, 0, 1, 1.0);
          applyTickerGlassVar(lastExtractedColors.accentRgb);
        }
        if ('topBarAlpha' in vars) {
          state.topBarAlpha = clampRange(vars.topBarAlpha, 0.2, 1, 0.78);
          rootStyle.setProperty('--topbar-alpha', String(state.topBarAlpha));
        }
        if ('topBarScale' in vars) {
          state.topBarScale = clampRange(vars.topBarScale, 0.8, 1.08, 1.0);
          rootStyle.setProperty('--topbar-scale', String(state.topBarScale));
        }
        try { window.AndroidNativeHome && window.AndroidNativeHome.applySettings && window.AndroidNativeHome.applySettings(); } catch (e) {}
        try { window.AndroidNativeSS && window.AndroidNativeSS.applySettings && window.AndroidNativeSS.applySettings(); } catch (e) {}
      } catch (e) {}
    };

    let prefsBatchSeq = 0;
    window.__onNativePrefsBatch = (payload) => {
      try {
        const seq = ++prefsBatchSeq;
        let changedKeys = null;
        let raw = '';
        if (payload && typeof payload === 'object') {
          if (Array.isArray(payload.keys)) changedKeys = new Set(payload.keys);
          if (typeof payload.raw === 'string') raw = payload.raw;
        }
        if (!raw && window.AndroidSettings && typeof window.AndroidSettings.getPrefs === 'function') {
          raw = window.AndroidSettings.getPrefs() || '';
        }
        if (raw) localStorage.setItem(STORAGE_KEY, raw);

        const isFull = !changedKeys || changedKeys.size === 0;
        const hasAny = (fn) => {
          if (isFull) return true;
          for (const k of changedKeys) {
            if (fn(k)) return true;
          }
          return false;
        };

        const prevWpIdx = state.wallpaperIdx;
        const prevCityId = state.cityId;
        const prevForexStr = JSON.stringify(state.forexItems || []);
        const nextPrefs = loadPreferences();
        Object.assign(state, nextPrefs);
        if (window.AndroidHome && state.screensaver) {
          try { setScreensaver(false); } catch (e) {}
        }

        // Fast path: if ONLY lightweight CSS alpha/scale/border vars changed, update vars directly with 0 DOM rebuilds.
        if (!isFull && changedKeys.size > 0 && Array.from(changedKeys).every((k) => LIGHT_CSS_ONLY_RE.test(k))) {
          const subset = {};
          for (const k of changedKeys) {
            if (k in state) subset[k] = state[k];
          }
          window.__applyLightCssVars(subset);
          return;
        }

        const htmlEl = document.documentElement;
        htmlEl.classList.add('is-batch-syncing');

        const needsWallpaper = isFull || state.wallpaperIdx !== prevWpIdx || hasAny((k) => /wallpaper|autoRotate/i.test(k));
        const needsCity = isFull || state.cityId !== prevCityId || hasAny((k) => /city|location/i.test(k));
        const needsForex = isFull || JSON.stringify(state.forexItems || []) !== prevForexStr || hasAny((k) => /forex/i.test(k));
        const needsInfoBar = isFull || hasAny((k) => !LIGHT_CSS_ONLY_RE.test(k) && /compactBar|showCompact|prayer|occasion|match|islamic|national|global/i.test(k));
        const needsTicker = isFull || hasAny((k) => !LIGHT_CSS_ONLY_RE.test(k) && /ticker|forex|news|font/i.test(k));
        const needsCard = isFull || hasAny((k) => !LIGHT_CSS_ONLY_RE.test(k) && /card|tab|photo|prayer|city|location|font|theme|color|wallpaper|mode|smooth|perf|imsak|sport|match|standings|news|sacred|note|birthday|event/i.test(k));

        // Frame 1: lightweight layout & theme CSS variables only.
        window.requestAnimationFrame(() => {
          if (seq !== prefsBatchSeq) return;
          try { applyLayoutVisibilityPrefs(); } catch (e) {}
          try { applyActiveThemeColors(); } catch (e) {}

          // Frame 2: clock, weather badge, and wallpaper only if changed.
          window.requestAnimationFrame(() => {
            if (seq !== prefsBatchSeq) return;
            try {
              if (needsWallpaper && state.wallpaperIdx !== prevWpIdx) {
                loadWallpaper(state.wallpaperIdx, true);
              }
              if (needsWallpaper) resetWallpaperTimer();
              updateTopWeatherBadge();
              updateClockAndDates();
            } catch (e) {}

            // Frame 3: bars & main card tab only if affected.
            window.requestAnimationFrame(() => {
              if (seq !== prefsBatchSeq) return;
              try {
                if (needsInfoBar) renderCompactInfoBar();
                if (needsTicker) renderMarqueeTicker();
                if (needsCard) switchCardTab(state.activeTabIdx, true);
                if (typeof scheduleAnimationTick === 'function') scheduleAnimationTick();
              } catch (e) {}

              // Frame 4: live network refreshes (if needed), rect sync & soft fade-in settle.
              window.requestAnimationFrame(() => {
                if (seq !== prefsBatchSeq) return;
                try {
                  if (needsCity && state.cityId !== prevCityId) {
                    refreshCityLiveFeeds(getActiveLocation());
                  }
                  if (needsForex && JSON.stringify(state.forexItems || []) !== prevForexStr) {
                    liveStore.markets = structuredClone(state.forexItems || TICKER_MARKETS);
                    refreshMarketsLive();
                  }
                  reportBottomChrome();
                  sendRect('main-info-card', 'onCardRect');
                  sendRect('btn-adhkar', 'onAdhkarRect');
                  sendRect('btn-weather', 'onWeatherRect');
                } catch (e) {}
                window.setTimeout(() => {
                  if (seq === prefsBatchSeq) htmlEl.classList.remove('is-batch-syncing');
                }, 120);
              });
            });
          });
        });
      } catch (e) {
        try { document.documentElement.classList.remove('is-batch-syncing'); } catch (_) {}
      }
    };
    window.__onNativePrefsChanged = () => {
      window.__onNativePrefsBatch(null);
    };
  } catch (e) {}
})();
