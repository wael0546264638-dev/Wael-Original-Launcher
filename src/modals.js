import {
  ADHKAR_LIST,
  CITIES,
  FAJR_ADHANS,
  FAMOUS_ADHANS,
  FAMOUS_LEAGUES_CATALOG,
  FONT_FAMILIES_CLOCK,
  FONT_FAMILIES_SACRED,
  FONT_FAMILIES_UI,
  FOREX_COMMODITIES_CATALOG,
  FOREX_CURRENCIES_AR,
  HADITH_COLLECTION,
  INTERNATIONAL_CLUBS,
  LOCAL_RADIO_BY_COUNTRY,
  LOCAL_SPORTS_TEAMS_BY_COUNTRY,
  MUSHAF_SURAHS,
  MUSHAF_SURAH_INDEX,
  NEWS_SOURCES_CATALOG,
  PRAYER_CALCULATION_METHODS,
  QURAN_AUDIO_RECITERS,
  QURAN_RECITERS_CATALOG,
  RADIO_STATIONS,
  TICKER_MARKETS,
  WALLPAPERS,
  WORLD_CUP_TEAMS,
  getTeamProfile,
} from './data.js';
import {
  AR_GREG_MONTHS,
  getUpcomingBirthdays,
  getUpcomingGlobalEvents,
  getUpcomingIslamicEvents,
  getUpcomingNationalEvents,
} from './eventsHelper.js';
import { ARAB_COUNTRIES, getCountryByCode } from './locationsData.js';
import { renderAppIcon, renderWeatherIcon } from './icons.js';

/**
 * Device images arrive from Android as base64 data URLs. Decoding one on every
 * redraw is slow on a TV, so each image becomes a blob URL once and is reused
 * until the app list changes.
 * @type {Map<string, { source: string, url: string }>}
 */
const deviceImageCache = new Map();

/**
 * @param {string} key Unique cache key (package name, plus a suffix for the icon).
 * @param {string} dataUrl Base64 data URL from the Android bridge.
 * @returns {string} A cached blob URL, or the original data URL.
 */
function deviceImageUrl(key, dataUrl) {
  if (!dataUrl) return '';
  const cached = deviceImageCache.get(key);
  if (cached && cached.source === dataUrl) return cached.url;
  let url = dataUrl;
  try {
    const comma = dataUrl.indexOf(',');
    const base64 = comma >= 0 ? dataUrl.slice(comma + 1) : '';
    if (comma >= 0 && base64) {
      const binary = atob(base64);
      const bytes = new Uint8Array(binary.length);
      for (let i = 0; i < binary.length; i += 1) bytes[i] = binary.charCodeAt(i);
      const mime = /^data:([^;,]+)/.exec(dataUrl);
      const blob = new Blob([bytes], { type: mime ? mime[1] : 'image/png' });
      const blobUrl = URL.createObjectURL(blob);
      if (cached && String(cached.url).startsWith('blob:')) URL.revokeObjectURL(cached.url);
      url = blobUrl;
    }
  } catch (err) {
    url = dataUrl;
  }
  deviceImageCache.set(key, { source: dataUrl, url });
  return url;
}

/**
 * Safely escape user-entered plain text for HTML interpolation.
 * @param {string} raw
 * @returns {string}
 */
function escapeHtml(raw) {
  return String(raw || '')
    .replace(/&/g, '&amp;')
    .replace(/</g, '&lt;')
    .replace(/>/g, '&gt;')
    .replace(/"/g, '&quot;');
}

/**
 * Small monochrome icons for the app long-press context menu.
 * @param {string} name
 * @returns {string}
 */
function ctxIcon(name) {
  const open =
    '<svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.8" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true">';
  switch (name) {
    case 'play':
      return `${open}<circle cx="12" cy="12" r="9"></circle><path d="M10 8.5 16 12l-6 3.5z" fill="currentColor" stroke="none"></path></svg>`;
    case 'star':
      return `${open}<path d="m12 3 2.7 5.6 6.1.9-4.4 4.3 1 6.1-5.4-2.9-5.4 2.9 1-6.1L3.2 9.5l6.1-.9L12 3Z"></path></svg>`;
    case 'move':
      return `${open}<path d="M12 3v18M3 12h18M12 3l-3 3M12 3l3 3M12 21l-3-3M12 21l3-3M3 12l3-3M3 12l3 3M21 12l-3-3M21 12l-3 3"></path></svg>`;
    case 'info':
      return `${open}<circle cx="12" cy="12" r="9"></circle><path d="M12 11v5"></path><circle cx="12" cy="7.6" r="1" fill="currentColor" stroke="none"></circle></svg>`;
    case 'trash':
      return `${open}<path d="M4 7h16M9 7V5h6v2M6 7l1 13h10l1-13M10 11v5M14 11v5"></path></svg>`;
    case 'sort':
      return `${open}<path d="M4 6h16M4 12h11M4 18h7"></path></svg>`;
    case 'reset':
      return `${open}<path d="M3 4v6h6"></path><path d="M3.5 13a9 9 0 1 0 2.6-7.4L3 10"></path></svg>`;
    case 'arrowRight':
      return `${open}<path d="M5 12h14M13 6l6 6-6 6"></path></svg>`;
    case 'arrowLeft':
      return `${open}<path d="M19 12H5M11 6l-6 6 6 6"></path></svg>`;
    case 'eye':
      return `${open}<path d="M2 12s3.5-7 10-7 10 7 10 7-3.5 7-10 7-10-7-10-7Z"></path><circle cx="12" cy="12" r="3"></circle></svg>`;
    default:
      return open;
  }
}

/**
 * Format Quranic verse text with adaptive wallpaper-colored brackets ﴿ ﴾.
 * @param {string} raw
 * @returns {string}
 */
function formatQuranVerseHtml(raw) {
  return escapeHtml(raw).replace(/[﴿﴾]/g, (m) => `<span class="quran-bracket">${m}</span>`);
}

/**
 * Render Favorite Team Spotlight HTML card.
 * @param {string} teamName
 * @param {string} [countryCode]
 * @returns {string}
 */
function renderTeamSpotlightCard(teamName, countryCode) {
  const profile = getTeamProfile(teamName, countryCode);
  const formHtml = (profile.form || ['W', 'W', 'W', 'W', 'W'])
    .map((/** @type {any} */ res) => {
      const cls = res.toLowerCase();
      const label = cls === 'w' ? 'ف' : cls === 'd' ? 'ت' : 'خ';
      return `<span class="form-pill ${cls}" title="${res === 'W' ? 'فوز' : res === 'D' ? 'تعادل' : 'خسارة'}">${label}</span>`;
    })
    .join('');

  return `
    <div class="team-spotlight-card">
      <div class="team-spotlight-header">
        <div style="display:flex;align-items:center;gap:12px;">
          <div class="team-spotlight-emblem-wrap" style="border-color:${profile.primaryColor || 'var(--accent-color)'};">
            <span>${profile.emblem || '⚽'}</span>
          </div>
          <div>
            <div class="team-spotlight-title">${escapeHtml(profile.name)}</div>
            <div class="team-spotlight-meta">${escapeHtml(profile.fullName || profile.name)} · ${escapeHtml(profile.league || '')}</div>
          </div>
        </div>
        <div class="team-form-pills" title="آخر نتائج الفريق (من اليمين لليسار)">
          <span style="font-size:11.5px;color:var(--text-muted);margin-left:4px;">النتائج الأخيرة:</span>
          ${formHtml}
        </div>
      </div>
      <div class="team-spotlight-grid">
        <div class="team-stat-chip">
          <span class="team-stat-label">الملعب الرئيسي</span>
          <span class="team-stat-value">${escapeHtml(profile.stadium || '—')}</span>
        </div>
        <div class="team-stat-chip">
          <span class="team-stat-label">المدير الفني</span>
          <span class="team-stat-value">${escapeHtml(profile.coach || '—')}</span>
        </div>
        <div class="team-stat-chip">
          <span class="team-stat-label">قائد الفريق</span>
          <span class="team-stat-value">${escapeHtml(profile.captain || '—')}</span>
        </div>
        <div class="team-stat-chip">
          <span class="team-stat-label">الترتيب والنقاط</span>
          <span class="team-stat-value">${escapeHtml(profile.standing || 'متصدر الدوري')}</span>
        </div>
        <div class="team-stat-chip" style="grid-column:1/-1;">
          <span class="team-stat-label">أبرز الألقاب والبطولات</span>
          <span class="team-stat-value">${escapeHtml(profile.honors || '—')}</span>
        </div>
      </div>
      ${
        profile.upcomingFixture
          ? `
        <div class="team-upcoming-fixture">
          <div>
            <span style="font-weight:700;color:var(--accent-color);">المباراة القادمة: </span>
            <span>${escapeHtml(profile.name)} ضد ${escapeHtml(profile.upcomingFixture.opponent)}</span>
            <span style="font-size:11.5px;color:var(--text-muted);margin-right:6px;">(${escapeHtml(profile.upcomingFixture.competition)})</span>
          </div>
          <div style="font-size:12px;color:var(--text-secondary);">
            <span>${escapeHtml(profile.upcomingFixture.date)} ${escapeHtml(profile.upcomingFixture.time)}</span>
            <span style="margin:0 4px;">·</span>
            <span>${escapeHtml(profile.upcomingFixture.channel)}</span>
          </div>
        </div>
      `
          : ''
      }
    </div>
  `;
}

/**
 * Format audio seconds as MM:SS or H:MM:SS.
 * @param {number} totalSeconds
 * @returns {string}
 */
function formatAudioClock(totalSeconds) {
  const sec = Math.max(0, Math.floor(Number(totalSeconds) || 0));
  const hrs = Math.floor(sec / 3600);
  const mins = Math.floor((sec % 3600) / 60);
  const rem = sec % 60;
  if (hrs > 0) {
    return `${hrs}:${String(mins).padStart(2, '0')}:${String(rem).padStart(2, '0')}`;
  }
  return `${String(mins).padStart(2, '0')}:${String(rem).padStart(2, '0')}`;
}

/**
 * Render the expanded modal shell header with D-pad remote legend, tab dots, and auto-rotate progress bar.
 * @param {string} title
 * @param {number} activeTabIdx
 * @param {number} totalTabs
 * @param {boolean} [showNavHints]
 * @returns {string}
 */
function renderModalHeader(title, activeTabIdx = -1, totalTabs = 6, showNavHints = true) {
  const dotsHtml =
    activeTabIdx >= 0
      ? `<div class="modal-dots-row" aria-hidden="true">
          ${Array.from({ length: totalTabs }, (_, i) =>
            `<span class="card-dot ${i === activeTabIdx ? 'is-active' : ''}"></span>`
          ).join('')}
        </div>`
      : '';

  const hintsHtml = showNavHints
    ? '<span class="modal-nav-hint">◄ ► للتبديل · ▲ ▼ للتنقل · OK للاختيار · رجوع للعودة</span>'
    : '';

  return `
    <div class="modal-top-bar">
      <div class="modal-title-group">
        <h2 class="modal-title" id="modal-title">${title}</h2>
        ${dotsHtml}
        <div class="modal-progress-track" id="modal-progress-track" hidden>
          <div class="modal-progress-fill" id="modal-progress-fill"></div>
        </div>
      </div>
      <div style="display:flex;align-items:center;gap:16px;">
        ${hintsHtml}
        <button type="button" class="modal-close-btn focusable" data-modal-action="close">إغلاق (Esc)</button>
      </div>
    </div>
  `;
}

/**
 * Render Expanded Modal content matching active modal state.
 * @param {{
 *   modalType: string | null,
 *   state: any,
 *   cityData: any,
 *   nextPrayerInfo: any,
 *   tabOrder: string[],
 *   newsCategories: any[],
 *   sourceNewsMap?: Record<string, any[]>,
 *   leagues: Record<string, any>,
 *   matches: any[],
 *   sacredItems: any[],
 *   hadithList?: any[],
 *   tvApps: any[],
 *   deviceApps?: any[],
 *   surahCache?: Record<number, any>,
 *   mushafAudioPlaying?: boolean,
 *   mushafCurrentTime?: number,
 *   mushafDuration?: number,
 *   mushafAudioStatus?: string,
 *   radioStatus?: string,
 *   wallpapers?: any[],
 *   wallpaperLoading?: boolean,
 *   activeLocation?: any,
 *   localTimeLabel?: string,
 *   markets?: any[],
 *   allStations?: any[],
 *   adhanPlaying?: boolean,
 *   adhanStatus?: string,
 *   audioAutoplayUnlocked?: boolean
 * }} ctx
 * @returns {string}
 */
export function renderModalContent(ctx) {
  const {
    modalType,
    state,
    cityData,
    nextPrayerInfo,
    tabOrder,
    newsCategories,
    sourceNewsMap = {},
    leagues,
    matches,
    sacredItems,
    hadithList = [],
    tvApps,
    deviceApps = [],
    surahCache = {},
    mushafAudioPlaying = false,
    mushafCurrentTime = 0,
    mushafDuration = 0,
    mushafAudioStatus = 'جاهز',
    radioStatus = 'متوقف',
    wallpapers = WALLPAPERS,
    wallpaperLoading = false,
    activeLocation,
    localTimeLabel = '',
    markets = [],
    allStations = RADIO_STATIONS,
    adhanPlaying = false,
    adhanStatus = 'جاهز',
    audioAutoplayUnlocked = false,
  } = ctx;

  const fallbackCity = /** @type {Record<string, any>} */ (CITIES)[state.cityId] || CITIES.jericho;
  const loc = activeLocation || {
    countryCode: 'PS',
    countryName: 'فلسطين',
    cityId: fallbackCity.id,
    cityName: cityData?.name || fallbackCity.name,
    lat: 31.8611,
    lon: 35.4618,
    timeZone: 'Asia/Hebron',
    method: 3,
    source: 'catalog',
  };
  const countryCatalog = getCountryByCode(loc.countryCode || 'PS');

  if (modalType === 'onboarding') {
    /** @type {Record<string, string>} */
    const obTabLabels = {
      prayer: 'مواقيت اليوم',
      weather: 'الطقس',
      news: 'الأخبار',
      standings: 'ترتيب الدوري',
      matches: 'مباريات فرقك',
      sacred: 'آية اليوم / حديث اليوم',
      notes: 'المذكرة والمهام',
      birthdays: 'المناسبات والذكريات',
      islamicEvents: 'المناسبات الدينية',
      nationalEvents: 'المناسبات الوطنية',
      globalEvents: 'المناسبات العالمية',
      worldNews: 'الأخبار العالمية',
      localNews: 'الأخبار المحلية',
      techNews: 'الأخبار التقنية',
    };
    const obStep = Math.max(0, Math.min(5, Number(state.onboardingStep || 0)));
    const obTitles = [
      'مرحباً بك في مِحور TV',
      'حدّد موقعك',
      'اختر فريقك المفضل',
      'اختر مصادر الأخبار',
      'اختر التبويبات الظاهرة',
      'جاهز للانطلاق',
    ];
    const obSubtitles = [
      'ست خطوات سريعة فقط لتجهيز واجهتك: موقعك، فريقك، مصادر أخبارك، والتبويبات التي تهمّك. كل خطوة اختيارية ويمكن تخطيها الآن أو تعديلها لاحقاً من الإعدادات.',
      'الموقع يضبط مواقيت الصلاة والوقت والتاريخ والطقس والأخبار المحلية والمناسبات الوطنية تلقائياً.',
      'يُستخدم فريقك المفضل لترتيب تبويبي الدوري والمباريات وإبراز مبارياته أولاً.',
      'اختر مصادر الأخبار التي تريد متابعتها في تبويبات الأخبار العالمية والمحلية والتقنية.',
      'حدّد التبويبات التي تظهر في بطاقة المعلومات الرئيسية — ويمكنك إعادة ترتيبها لاحقاً.',
      'راجع ملخّص إعداداتك، ثم ابدأ الاستخدام أو عدّل أي خطوة من الإعدادات في أي وقت.',
    ];
    const obTabs = Array.isArray(state.enabledTabs)
      ? state.enabledTabs
      : Object.keys(obTabLabels);
    const obSources = state.selectedNewsSources || {};
    const obCountryCode = state.draftCountryCode || loc.countryCode || 'PS';
    const obCountry = getCountryByCode(obCountryCode);
    const obCountryOpts = ARAB_COUNTRIES.map(
      (c) =>
        `<option value="${c.code}" ${c.code === obCountryCode ? 'selected' : ''}>${escapeHtml(c.name)}</option>`
    ).join('');
    const obCityOpts = obCountry.cities
      .map(
        (c) =>
          `<option value="${c.id}" ${c.id === loc.cityId ? 'selected' : ''}>${escapeHtml(c.name)}</option>`
      )
      .join('');
    const obLocalSports =
      LOCAL_SPORTS_TEAMS_BY_COUNTRY[loc.countryCode] || LOCAL_SPORTS_TEAMS_BY_COUNTRY.PS;
    const obTeams = Array.from(
      new Set([obLocalSports.national.name, ...obLocalSports.clubs, ...INTERNATIONAL_CLUBS])
    ).slice(0, 18);

    /** @param {'worldNews' | 'localNews' | 'techNews'} group @param {string} title */
    const obSourceGroup = (group, title) => {
      const catalog = NEWS_SOURCES_CATALOG[group] || [];
      const activeIds = Array.isArray(obSources[group]) ? obSources[group] : [];
      return `
        <div style="display:flex;flex-direction:column;gap:6px;">
          <div style="font-size:13px;color:var(--text-secondary);font-weight:600;">${title}</div>
          <div class="onboarding-choice-grid">
            ${catalog
              .map(
                (src) => `
                <button
                  type="button"
                  class="onboarding-choice focusable ${activeIds.includes(src.id) ? 'is-active' : ''}"
                  data-modal-action="onboarding-toggle-source"
                  data-group="${group}"
                  data-source-id="${src.id}"
                >
                  ${activeIds.includes(src.id) ? '✓ ' : ''}${src.id === 'city_local' ? `أخبار ${escapeHtml(loc.cityName)}` : escapeHtml(src.name)}
                </button>
              `
              )
              .join('')}
          </div>
        </div>
      `;
    };

    const obSourcesCount =
      (Array.isArray(obSources.worldNews) ? obSources.worldNews.length : 0) +
      (Array.isArray(obSources.localNews) ? obSources.localNews.length : 0) +
      (Array.isArray(obSources.techNews) ? obSources.techNews.length : 0);

    let obBody = '';
    if (obStep === 0) {
      obBody = `
        <div class="onboarding-choice-grid">
          <div class="onboarding-choice">📍 موقعك ومدينتك</div>
          <div class="onboarding-choice">⚽ فريقك المفضل</div>
          <div class="onboarding-choice">📰 مصادر الأخبار</div>
          <div class="onboarding-choice">🗂️ التبويبات الظاهرة</div>
        </div>
        <div class="onboarding-hint">
          يمكنك الضغط على «لاحقاً» لإكمال الإعداد من قائمة الإعدادات لاحقاً، أو «البدء بالإعدادات الافتراضية» للانتقال مباشرة إلى الشاشة الرئيسية.
        </div>
      `;
    } else if (obStep === 1) {
      obBody = `
        <div class="settings-group-block">
          <div class="settings-group-title">اختر الدولة ثم المدينة</div>
          <div class="settings-location-grid">
            <label class="settings-location-field">
              <span class="settings-location-field-label">الدولة</span>
              <select id="onboarding-country-select" class="settings-select-input focusable">${obCountryOpts}</select>
            </label>
            <label class="settings-location-field">
              <span class="settings-location-field-label">المدينة (${obCountry.cities.length} مدينة)</span>
              <select id="onboarding-city-select" class="settings-select-input focusable">${obCityOpts}</select>
            </label>
          </div>
          <div class="settings-counter-pill">الموقع الحالي: ${escapeHtml(loc.cityName)} · ${escapeHtml(loc.countryName)}</div>
          <div class="modal-tabs-strip">
            <button type="button" class="modal-tab-btn focusable" data-modal-action="detect-device-location">
              📡 طلب إذن الموقع وتحديد موقعي (اختياري)
            </button>
          </div>
          <div class="onboarding-hint">هذا الإذن اختياري — يمكنك تخطي هذه الخطوة وضبط الموقع يدوياً.</div>
        </div>
      `;
    } else if (obStep === 2) {
      obBody = `
        <div class="settings-group-block">
          <div class="settings-group-title">اختر فريقك المفضل</div>
          <div class="onboarding-choice-grid">
            ${obTeams
              .map(
                (team) => `
                <button
                  type="button"
                  class="onboarding-choice focusable ${state.favoriteTeam === team ? 'is-active' : ''}"
                  data-modal-action="onboarding-team"
                  data-team="${escapeHtml(team)}"
                >
                  ${state.favoriteTeam === team ? '✓ ' : ''}${escapeHtml(team)}
                </button>
              `
              )
              .join('')}
          </div>
          <div class="onboarding-hint">المختار حالياً: ${escapeHtml(state.favoriteTeam || 'ريال مدريد')}</div>
        </div>
      `;
    } else if (obStep === 3) {
      obBody = `
        <div class="settings-group-block">
          ${obSourceGroup('worldNews', 'مصادر الأخبار العالمية')}
          ${obSourceGroup('localNews', `مصادر الأخبار المحلية (${escapeHtml(loc.cityName)})`)}
          ${obSourceGroup('techNews', 'مصادر الأخبار التقنية')}
          <div class="onboarding-hint">المختار: ${obSourcesCount} مصدر · يجب إبقاء مصدر واحد على الأقل لكل تبويب.</div>
        </div>
      `;
    } else if (obStep === 4) {
      obBody = `
        <div class="settings-group-block">
          <div class="settings-group-title">التبويبات التي تظهر في البطاقة (${obTabs.length} من ${Object.keys(obTabLabels).length})</div>
          <div class="onboarding-choice-grid">
            ${Object.keys(obTabLabels)
              .map(
                (key) => `
                <button
                  type="button"
                  class="onboarding-choice focusable ${obTabs.includes(key) ? 'is-active' : ''}"
                  data-modal-action="onboarding-toggle-tab"
                  data-tab-key="${key}"
                >
                  ${obTabs.includes(key) ? '✓ ' : '○ '}${obTabLabels[key]}
                </button>
              `
              )
              .join('')}
          </div>
          <div class="onboarding-hint">يمكنك إعادة ترتيب التبويبات لاحقاً من قسم «البطاقة والتبويبات».</div>
        </div>
      `;
    } else {
      const obSummary = [
        { label: '📍 الموقع', value: `${loc.cityName} · ${loc.countryName}` },
        { label: '⚽ الفريق المفضل', value: state.favoriteTeam || 'ريال مدريد' },
        { label: '📰 مصادر الأخبار', value: `${obSourcesCount} مصدر مختار` },
        { label: '🗂️ التبويبات الظاهرة', value: `${obTabs.length} تبويب` },
        {
          label: '🔔 الإشعارات',
          value:
            state.notificationsEnabled === false
              ? 'ملغاة — يمكن تفعيلها من الإعدادات'
              : `مفعّلة · قبل ${Number(state.notifLeadDays ?? 1)} يوم و ${Number(state.notifLeadHours ?? 0)} ساعة`,
        },
      ];
      obBody = `
        <div class="settings-reorder-list">
          ${obSummary
            .map(
              (row) => `
              <div class="settings-reorder-row">
                <span style="font-size:14px;font-weight:600;">${row.label}</span>
                <span class="settings-counter-pill">${escapeHtml(row.value)}</span>
              </div>
            `
            )
            .join('')}
        </div>
        <div class="onboarding-hint">
          كل هذه الإعدادات قابلة للتعديل من قائمة الإعدادات، ويمكنك إعادة هذا المعالج من زر «✨ معالج الترحيب» أسفل قائمة الإعدادات.
        </div>
      `;
    }

    return `
      <div class="modal-top-bar">
        <div class="modal-title-group">
          <h2 class="modal-title" id="modal-title">الإعداد الترحيبي · الخطوة ${obStep + 1} من 6</h2>
          <div class="onboarding-progress-row" aria-hidden="true">
            ${Array.from(
              { length: 6 },
              (_, i) => `<span class="card-dot ${i === obStep ? 'is-active' : ''}"></span>`
            ).join('')}
          </div>
        </div>
        <button type="button" class="modal-close-btn focusable" data-modal-action="close">إغلاق (Esc)</button>
      </div>

      <div class="onboarding-panel">
        <div class="onboarding-head">
          <div class="onboarding-hero-title">${obTitles[obStep]}</div>
          <div class="onboarding-hero-text">${obSubtitles[obStep]}</div>
        </div>
        <div class="onboarding-scroll">${obBody}</div>
        <div class="onboarding-actions">
          <div class="onboarding-actions-group">
            <button type="button" class="modal-tab-btn focusable" data-modal-action="onboarding-later">لاحقاً</button>
            <button type="button" class="modal-tab-btn focusable" data-modal-action="onboarding-defaults">البدء بالإعدادات الافتراضية</button>
          </div>
          <div class="onboarding-actions-group">
            ${
              obStep > 0
                ? `<button type="button" class="modal-tab-btn focusable" data-modal-action="onboarding-back">◀ السابق</button>`
                : ''
            }
            ${
              obStep > 0 && obStep < 5
                ? `<button type="button" class="modal-tab-btn focusable" data-modal-action="onboarding-skip">تخطي هذه الخطوة</button>`
                : ''
            }
            ${
              obStep < 5
                ? `<button type="button" class="modal-tab-btn focusable is-active onboarding-primary" data-modal-action="onboarding-next">التالي ▶</button>`
                : `<button type="button" class="modal-tab-btn focusable is-active onboarding-primary" data-modal-action="onboarding-finish">ابدأ الآن ✓</button>`
            }
          </div>
        </div>
      </div>
    `;
  }

  if (modalType === 'weather') {
    const w = cityData.weather;
    const tabIdx = tabOrder.indexOf('weather');
    const hourlyHtml = w.hourly
      .map(
        (/** @type {any} */ h) => `
        <div class="weather-hour-col">
          <span class="weather-hour-time">${h.time}</span>
          ${renderWeatherIcon(h.icon, 'row-icon')}
          <span class="weather-hour-temp">${h.temp}°</span>
          <span class="weather-hour-rain">${h.rain}%</span>
        </div>
      `
      )
      .join('');

    const fiveDayHtml = w.fiveDay
      .map(
        (/** @type {any} */ d, /** @type {number} */ idx) => `
        <tr class="${idx === 0 ? 'is-accented' : ''}">
          <td>${d.day}</td>
          <td><span style="display:inline-flex;align-items:center;gap:8px;">${renderWeatherIcon(d.icon, 'row-icon')}${d.condition}</span></td>
          <td>${d.high}° / ${d.low}°</td>
          <td>${d.rain}</td>
          <td>${d.sun}</td>
        </tr>
      `
      )
      .join('');

    return `
      ${renderModalHeader(`الطقس · ${loc.cityName} (${loc.countryName})`, tabIdx, tabOrder.length)}
      <div class="weather-hero-row">
        <div>
          <div class="weather-hero-temp">${w.currentTemp}°</div>
          <div style="font-size:20px;font-weight:500;margin-top:4px;">${w.condition}</div>
          <div style="font-size:14px;color:var(--text-secondary);margin-top:4px;">
            الإحساس ${w.feelsLike}° · الرطوبة ${w.humidity}% · الرياح ${w.windSpeed} كم/س · التوقيت: ${escapeHtml(loc.timeZone || '')}
          </div>
        </div>

      </div>

      <div class="modal-glass-panel">
        <div style="font-size:14px;font-weight:500;color:var(--text-secondary);margin-bottom:10px;">الساعات القادمة (12 ساعة)</div>
        <div class="weather-hourly-strip">${hourlyHtml}</div>
      </div>

      <div class="modal-glass-panel">
        <div style="font-size:14px;font-weight:500;color:var(--text-secondary);margin-bottom:8px;">الأيام القادمة</div>
        <table class="modal-table">
          <thead>
            <tr>
              <th>اليوم</th>
              <th>الحالة</th>
              <th>العظمى / الصغرى</th>
              <th>المطر</th>
              <th>الشروق / الغروب</th>
            </tr>
          </thead>
          <tbody>${fiveDayHtml}</tbody>
        </table>
      </div>
    `;
  }

  if (modalType === 'prayer') {
    const tabIdx = tabOrder.indexOf('prayer');
    const rowsHtml = cityData.prayers
      .map((/** @type {any} */ p) => {
        const isNext = p.id === nextPrayerInfo.prayer.id;
        const statusText = isNext
          ? nextPrayerInfo.isIqamaPhase
            ? `الإقامة بعد ${nextPrayerInfo.remainingLabel}`
            : `القادمة · بعد ${nextPrayerInfo.remainingLabel}`
          : p.minutes < nextPrayerInfo.nowMinutes
            ? 'أُقيمت'
            : 'لاحقاً اليوم';
        return `
          <tr class="${isNext ? 'is-accented' : ''}">
            <td>${p.name}</td>
            <td>${p.adhan}</td>
            <td>${p.iqama}</td>
            <td>${statusText}</td>
          </tr>
        `;
      })
      .join('');

    return `
      ${renderModalHeader(`مواقيت الصلاة · ${loc.cityName} (${loc.countryName})`, tabIdx, tabOrder.length)}

      <div class="modal-glass-panel">
        <div style="display:flex;justify-content:space-between;align-items:center;margin-bottom:12px;flex-wrap:wrap;gap:8px;">
          <span style="font-size:16px;font-weight:700;color:var(--accent-color);">
            الصلاة القادمة: ${nextPrayerInfo.prayer.name} (${nextPrayerInfo.prayer.adhan})
          </span>
          <span style="font-size:14px;color:var(--text-secondary);">
            ${nextPrayerInfo.countdownSummary}${localTimeLabel ? ` · الساعة الآن: ${localTimeLabel}` : ''}
          </span>
        </div>
        <table class="modal-table">
          <thead>
            <tr>
              <th>الصلاة</th>
              <th>موعد الأذان</th>
              <th>موعد الإقامة</th>
              <th>الحالة والعد التنازلي</th>
            </tr>
          </thead>
          <tbody>${rowsHtml}</tbody>
        </table>
      </div>
      ${Array.isArray(cityData.prayerDays) && cityData.prayerDays.length > 1 ? cityData.prayerDays.slice(1).map((/** @type {any} */ day) => `
        <div class="modal-glass-panel" style="margin-top:12px;">
          <div style="font-size:15px;font-weight:700;color:var(--accent-color);margin-bottom:8px;">${escapeHtml(day.label || '')}</div>
          <div style="display:flex;flex-wrap:wrap;gap:6px 14px;font-size:14px;">
            ${(Array.isArray(day.prayers) ? day.prayers : []).map((/** @type {any} */ p) => `<span>${escapeHtml(p.name)}: ${escapeHtml(p.adhan)}</span>`).join('')}
          </div>
        </div>
      `).join('') : ''}
    `;
  }

  if (modalType === 'worldNews' || modalType === 'localNews' || modalType === 'techNews') {
    const tabIdx = tabOrder.indexOf(modalType);
    /** @type {Record<string, string>} */
    const groupTitles = {
      worldNews: 'الأخبار العالمية',
      localNews: `الأخبار المحلية · ${loc.cityName} (${loc.countryName})`,
      techNews: 'الأخبار التقنية',
    };
    const items = Array.isArray(sourceNewsMap[modalType]) && sourceNewsMap[modalType].length > 0
      ? sourceNewsMap[modalType]
      : newsCategories[0]?.items || [];
    const safeIdx = Math.min(items.length - 1, Math.max(0, Number(state.newsArticleIdx || 0)));
    const selectedArticle = items[safeIdx] || items[0];

    const listItems = items
      .map(
        (/** @type {any} */ item, /** @type {number} */ idx) => `
        <button type="button" class="news-list-item focusable ${idx === safeIdx ? 'is-selected' : ''}" data-modal-action="select-article" data-idx="${idx}">
          <span style="font-size:16px;font-weight:700;line-height:1.45;">${escapeHtml(item.headline)}</span>
          <span style="font-size:13px;color:var(--text-muted);">${escapeHtml(item.source)} · ${escapeHtml(item.time)}</span>
        </button>
      `
      )
      .join('');

    const bullets = (selectedArticle?.bullets || [])
      .map((/** @type {string} */ b) => `<li>${escapeHtml(b)}</li>`)
      .join('');

    return `
      ${renderModalHeader(groupTitles[modalType], tabIdx, tabOrder.length)}

      <div class="news-split-layout">
        <div class="news-list-pane">${listItems}</div>
        <article class="modal-glass-panel news-preview-pane">
          <div style="font-size:13px;color:var(--accent-color);font-weight:500;">
            ${escapeHtml(selectedArticle?.source || '')} · ${escapeHtml(selectedArticle?.time || '')}
          </div>
          <h3 class="news-preview-headline">${escapeHtml(selectedArticle?.headline || '')}</h3>
          <p class="news-preview-summary">${escapeHtml(selectedArticle?.summary || '')}</p>
          <ul class="news-preview-bullets">${bullets}</ul>
        </article>
      </div>
    `;
  }

  if (modalType === 'notes') {
    const tabIdx = tabOrder.indexOf('notes');
    const notes = Array.isArray(state.notesTasks) ? state.notesTasks : [];
    const rowsHtml =
      notes.length === 0
        ? '<div style="font-size:14px;color:var(--text-muted);padding:10px 0;">لا توجد مذكرات أو مهام حالياً. أضف أول مذكرة من الحقل أعلاه.</div>'
        : notes
            .map(
              (/** @type {any} */ n) => `
              <div class="settings-reorder-row">
                <div style="display:flex;align-items:center;gap:10px;min-width:0;">
                  <span class="settings-mini-btn ${n.done ? '' : 'is-active'}">${escapeHtml(n.kind || 'مهمة')}</span>
                  <span class="${n.done ? 'note-done-text' : ''}" style="font-size:15px;">${escapeHtml(n.text)}</span>
                </div>
                <div class="settings-reorder-controls">
                  <button type="button" class="settings-mini-btn focusable ${n.done ? 'is-active' : ''}" data-modal-action="toggle-note-done" data-note-id="${n.id}">
                    ${n.done ? 'مكتملة ✓' : 'تحديد كمكتمل'}
                  </button>
                  <button type="button" class="settings-mini-btn focusable" data-modal-action="delete-note" data-note-id="${n.id}">
                    حذف
                  </button>
                </div>
              </div>
            `
            )
            .join('');

    return `
      ${renderModalHeader('المذكرة والمهام', tabIdx, tabOrder.length)}
      <div class="settings-inline-form">
        <input
          type="text"
          id="modal-note-input"
          class="settings-text-input"
          placeholder="اكتب مذكرة أو مهمة جديدة..."
          value="${escapeHtml(state.draftNoteText || '')}"
        />
        <select id="modal-note-kind" class="settings-select-input">
          <option value="مهمة" ${state.draftNoteKind !== 'مذكرة' ? 'selected' : ''}>مهمة</option>
          <option value="مذكرة" ${state.draftNoteKind === 'مذكرة' ? 'selected' : ''}>مذكرة</option>
        </select>
        <button type="button" class="modal-tab-btn focusable is-active" data-modal-action="save-new-note" data-form-prefix="modal">
          إضافة وحفظ
        </button>
      </div>
      <div class="modal-glass-panel settings-reorder-list">${rowsHtml}</div>
    `;
  }

  if (modalType === 'birthdays') {
    const tabIdx = tabOrder.indexOf('birthdays');
    const sorted = getUpcomingBirthdays(state.birthdays || [], loc.timeZone);
    const isEditing = Boolean(state.editingBdId);
    const draftType = state.draftBdType === 'memorial' ? 'memorial' : 'birthday';
    const dayOpts = Array.from({ length: 31 }, (_, i) => i + 1)
      .map((d) => `<option value="${d}" ${Number(state.draftBdDay || 1) === d ? 'selected' : ''}>${d}</option>`)
      .join('');
    const monthOpts = AR_GREG_MONTHS.map(
      (mName, i) => `<option value="${i + 1}" ${Number(state.draftBdMonth || 1) === i + 1 ? 'selected' : ''}>${mName}</option>`
    ).join('');

    const rowsHtml =
      sorted.length === 0
        ? '<div style="font-size:14px;color:var(--text-muted);padding:10px 0;">لا توجد مناسبات أو ذكريات مسجّلة. أضف أول مناسبة من النموذج أعلاه.</div>'
        : sorted
            .map((b, idx) => {
              const isMemorial = b.type === 'memorial';
              const icon = isMemorial ? '🕯️' : '🎂';
              const titleText = isMemorial ? `ذكرى وفاة ${escapeHtml(b.name)}` : escapeHtml(b.name);
              const badgeText = isMemorial
                ? b.yearsLabel
                  ? `${b.yearsLabel} / ${b.countdownShort}`
                  : b.countdownShort
                : b.countdownLabel;
              return `
              <div class="settings-reorder-row">
                <div style="display:flex;align-items:center;gap:12px;min-width:0;">
                  <span style="font-size:16px;">${icon}</span>
                  <span style="font-size:15.5px;font-weight:700;color:${isMemorial ? '#CBD5E1' : idx === 0 ? 'var(--accent-color)' : 'var(--text-primary)'};">
                    ${titleText}
                  </span>
                  <span style="font-size:13px;color:var(--text-muted);">${b.dateLabel}</span>
                </div>
                <div class="settings-reorder-controls">
                  <span class="settings-mini-btn ${idx === 0 && !isMemorial ? 'is-active' : ''}">${badgeText}</span>
                  <button type="button" class="settings-mini-btn focusable" data-modal-action="edit-birthday" data-bd-id="${b.id}">
                    تعديل
                  </button>
                  <button type="button" class="settings-mini-btn focusable" data-modal-action="delete-birthday" data-bd-id="${b.id}">
                    حذف
                  </button>
                </div>
              </div>
            `;
            })
            .join('');

    return `
      ${renderModalHeader('أعياد الميلاد وذكريات الرحيل · التذكيرات العائلية', tabIdx, tabOrder.length)}
      <div class="settings-inline-form" style="flex-wrap:wrap;">
        <select id="modal-bd-type" class="settings-select-input">
          <option value="birthday" ${draftType === 'birthday' ? 'selected' : ''}>🎂 عيد ميلاد</option>
          <option value="memorial" ${draftType === 'memorial' ? 'selected' : ''}>🕯️ تاريخ وفاة / ذكرى رحيل</option>
        </select>
        <input
          type="text"
          id="modal-bd-name"
          class="settings-text-input"
          placeholder="${draftType === 'memorial' ? 'اسم الفقيد رحمه الله...' : 'الاسم أو المناسبة...'}"
          value="${escapeHtml(state.draftBdName || '')}"
        />
        <select id="modal-bd-day" class="settings-select-input">${dayOpts}</select>
        <select id="modal-bd-month" class="settings-select-input">${monthOpts}</select>
        <input
          type="number"
          id="modal-bd-year"
          class="settings-text-input"
          style="max-width:110px;"
          min="1900"
          max="2100"
          placeholder="السنة (اختياري)"
          value="${escapeHtml(state.draftBdYear || '')}"
        />
        <button type="button" class="modal-tab-btn focusable is-active" data-modal-action="save-new-birthday" data-form-prefix="modal">
          ${isEditing ? 'حفظ التعديل' : 'إضافة مناسبة'}
        </button>
        ${
          isEditing
            ? `<button type="button" class="modal-tab-btn focusable" data-modal-action="cancel-edit-birthday">إلغاء</button>`
            : ''
        }
      </div>
      <div class="modal-glass-panel settings-reorder-list">${rowsHtml}</div>
    `;
  }

  if (modalType === 'islamicEvents') {
    const tabIdx = tabOrder.indexOf('islamicEvents');
    const events = getUpcomingIslamicEvents(loc.timeZone);
    const rowsHtml = events
      .map(
        (ev, idx) => `
        <tr class="${idx === 0 ? 'is-accented' : ''}">
          <td>${ev.name}</td>
          <td>${ev.hijriDateLabel}</td>
          <td>${ev.gregDateLabel}</td>
          <td>${ev.countdownLabel}</td>
        </tr>
      `
      )
      .join('');

    return `
      ${renderModalHeader('المناسبات الدينية القادمة · التقويم الهجري', tabIdx, tabOrder.length)}
      <div class="modal-glass-panel">
        <table class="modal-table">
          <thead>
            <tr>
              <th>المناسبة الإسلامية</th>
              <th>التاريخ الهجري</th>
              <th>الموافق ميلادياً</th>
              <th>الوقت المتبقي</th>
            </tr>
          </thead>
          <tbody>${rowsHtml}</tbody>
        </table>
      </div>
    `;
  }

  if (modalType === 'nationalEvents') {
    const tabIdx = tabOrder.indexOf('nationalEvents');
    const events = getUpcomingNationalEvents(loc.countryCode, loc.countryName, loc.timeZone);
    const rowsHtml = events
      .map(
        (ev, idx) => `
        <tr class="${idx === 0 ? 'is-accented' : ''}">
          <td>${escapeHtml(ev.name)}</td>
          <td>${escapeHtml(ev.gregDateLabel)}</td>
          <td>${escapeHtml(ev.countdownLabel)}</td>
        </tr>
      `
      )
      .join('');

    return `
      ${renderModalHeader(`المناسبات الوطنية · ${loc.countryName}`, tabIdx, tabOrder.length)}

      <div class="modal-glass-panel">
        <table class="modal-table">
          <thead>
            <tr>
              <th>المناسبة الوطنية</th>
              <th>التاريخ الميلادي</th>
              <th>الوقت المتبقي</th>
            </tr>
          </thead>
          <tbody>${rowsHtml}</tbody>
        </table>
      </div>
    `;
  }

  if (modalType === 'globalEvents') {
    const tabIdx = tabOrder.indexOf('globalEvents');
    const events = getUpcomingGlobalEvents(loc.timeZone);
    const rowsHtml = events
      .map(
        (ev, idx) => `
        <tr class="${idx === 0 ? 'is-accented' : ''}">
          <td>${ev.name}</td>
          <td>${ev.gregDateLabel}</td>
          <td>${ev.countdownLabel}</td>
        </tr>
      `
      )
      .join('');

    return `
      ${renderModalHeader('المناسبات العالمية القادمة · التقويم الميلادي', tabIdx, tabOrder.length)}
      <div class="modal-glass-panel">
        <table class="modal-table">
          <thead>
            <tr>
              <th>المناسبة العالمية</th>
              <th>التاريخ الميلادي</th>
              <th>الوقت المتبقي</th>
            </tr>
          </thead>
          <tbody>${rowsHtml}</tbody>
        </table>
      </div>
    `;
  }

  if (modalType === 'news') {
    const tabIdx = tabOrder.indexOf('news');
    const category = newsCategories[state.newsCategoryIdx] || newsCategories[0];
    const selectedArticle = category.items[state.newsArticleIdx] || category.items[0];

    const catButtons = newsCategories.map(
      (cat, idx) => `
        <button type="button" class="modal-tab-btn focusable ${idx === state.newsCategoryIdx ? 'is-active' : ''}" data-modal-action="set-news-cat" data-idx="${idx}">
          ${cat.label}
        </button>
      `
    ).join('');

    const listItems = category.items
      .map(
        (/** @type {any} */ item, /** @type {number} */ idx) => `
        <button type="button" class="news-list-item focusable ${idx === state.newsArticleIdx ? 'is-selected' : ''}" data-modal-action="select-article" data-idx="${idx}">
          <span style="font-size:16px;font-weight:700;line-height:1.45;">${item.headline}</span>
          <span style="font-size:13px;color:var(--text-muted);">${item.source} · ${item.time}</span>
        </button>
      `
      )
      .join('');

    const bullets = (selectedArticle.bullets || []).map((/** @type {string} */ b) => `<li>${b}</li>`).join('');

    return `
      ${renderModalHeader(`الأخبار · ${category.label}`, tabIdx, tabOrder.length)}

      <div class="news-split-layout">
        <div class="news-list-pane">${listItems}</div>
        <article class="modal-glass-panel news-preview-pane">
          <div style="font-size:13px;color:var(--accent-color);font-weight:500;">
            ${selectedArticle.source} · ${selectedArticle.time} · وقت القراءة: ${selectedArticle.readTime}
          </div>
          <h3 class="news-preview-headline">${selectedArticle.headline}</h3>
          <p class="news-preview-summary">${selectedArticle.summary}</p>
          <ul class="news-preview-bullets">${bullets}</ul>
        </article>
      </div>
    `;
  }

  if (modalType === 'standings') {
    const tabIdx = tabOrder.indexOf('standings');
    const league = leagues[state.leagueId] || leagues.laliga;
    const rows = league.standings
      .map((/** @type {any} */ row) => {
        const isFav = row.team === state.favoriteTeam;
        return `
          <tr class="${isFav ? 'is-accented' : ''}">
            <td>${row.rank}</td>
            <td>${row.team}</td>
            <td>${row.played}</td>
            <td>${row.won}</td>
            <td>${row.draw}</td>
            <td>${row.lost}</td>
            <td>${row.gd}</td>
            <td>${row.points} نقطة</td>
          </tr>
        `;
      })
      .join('');

    return `
      ${renderModalHeader(league.name, tabIdx, tabOrder.length)}

      <div class="modal-glass-panel">
        <table class="modal-table">
          <thead>
            <tr>
              <th>#</th>
              <th>الفريق</th>
              <th>لعب</th>
              <th>فوز</th>
              <th>تعادل</th>
              <th>خسارة</th>
              <th>الفارق</th>
              <th>النقاط</th>
            </tr>
          </thead>
          <tbody>${rows}</tbody>
        </table>
      </div>
    `;
  }

  if (modalType === 'matches') {
    const tabIdx = tabOrder.indexOf('matches');
    const filterMode = state.matchesFilterMode || 'all';
    const favTeam = state.favoriteTeam || 'ريال مدريد';
    const favMatches = matches.filter(
      (m) =>
        m.home.includes(favTeam) ||
        m.away.includes(favTeam) ||
        favTeam.includes(m.home) ||
        favTeam.includes(m.away)
    );
    const displayedMatches = filterMode === 'fav' ? favMatches : matches;

    const cards = displayedMatches.map(
      (m) => `
      <div class="modal-glass-panel match-modal-card ${m.home.includes(favTeam) || m.away.includes(favTeam) ? 'is-accented' : ''}">
        <div style="display:flex;justify-content:space-between;font-size:13px;color:var(--text-muted);">
          <span>${m.league}</span>
          <span class="${m.status === 'مباشر' ? 'match-live-tag' : ''}">${m.displayTime}</span>
        </div>
        <div class="match-modal-teams">
          <span style="${m.home.includes(favTeam) ? 'font-weight:800;color:var(--accent-color);' : ''}">${m.home}</span>
          <span style="color:var(--accent-color);font-variant-numeric:tabular-nums;">${m.status === 'مباشر' || m.status === 'انتهت' ? m.scoreOrTime : '×'}</span>
          <span style="${m.away.includes(favTeam) ? 'font-weight:800;color:var(--accent-color);' : ''}">${m.away}</span>
        </div>
        <div style="display:flex;justify-content:space-between;font-size:13.5px;color:var(--text-secondary);border-top:1px solid var(--row-divider);padding-top:8px;">
          <span>${m.channel} · ${m.commentator}</span>
          <span>${m.stadium}</span>
        </div>
      </div>
    `
    ).join('');

    return `
      ${renderModalHeader('مباريات فرقك والبطولات الكبرى', tabIdx, tabOrder.length)}

      ${renderTeamSpotlightCard(favTeam, loc.countryCode)}
      <div class="matches-modal-grid" style="margin-top:12px;">
        ${cards.length > 0 ? cards : `<div class="modal-glass-panel" style="grid-column:1/-1;text-align:center;padding:24px;font-size:14px;color:var(--text-secondary);">لا توجد مباريات جارية اليوم لفريق ${escapeHtml(favTeam)} — تفاصيل اللقاء القادم والقناة الناقلة موضحة في بطاقة الفريق أعلاه.</div>`}
      </div>
    `;
  }

  if (modalType === 'sacred') {
    const tabIdx = tabOrder.indexOf('sacred');
    const item = sacredItems[state.sacredIdx % sacredItems.length];
    return `
      ${renderModalHeader('آية اليوم والتفسير · حديث اليوم', tabIdx, tabOrder.length)}

      <div class="dual-sacred-grid">
        <section class="modal-glass-panel sacred-modal-card">
          <div class="sacred-modal-title">آية اليوم · ${item.surah}</div>
          <div class="sacred-modal-arabic">${formatQuranVerseHtml(item.verse)}</div>
          <div class="sacred-modal-tafsir"><strong style="color:var(--text-primary);">التفسير الميسر:</strong> ${item.tafsir}</div>
        </section>
        <section class="modal-glass-panel sacred-modal-card">
          <div class="sacred-modal-title">حديث اليوم · ${item.hadithSource}</div>
          <div class="sacred-modal-arabic" style="font-size:21px;">${item.hadith}</div>
          <div class="sacred-modal-tafsir"><strong style="color:var(--text-primary);">معنى الحديث:</strong> ${item.hadithSharh}</div>
        </section>
      </div>
    `;
  }

  if (modalType === 'adhkar') {
    const rows = ADHKAR_LIST.map((d) => {
      const rem = state.adhkarRemaining[d.id] ?? d.count;
      return `
        <button type="button" class="adhkar-row-btn focusable" data-modal-action="tap-dhikr" data-dhikr-id="${d.id}">
          <div>
            <div class="adhkar-row-text">${d.text}</div>
            <div style="font-size:13px;color:var(--text-muted);margin-top:4px;">${d.note}</div>
          </div>
          <span class="adhkar-counter-badge">${rem > 0 ? `${rem} متبقي` : 'تم ✓'}</span>
        </button>
      `;
    }).join('');

    return `
      ${renderModalHeader('أذكار الصباح والمساء · اضغط للتسبيح')}

      <div class="modal-glass-panel adhkar-list">${rows}</div>
    `;
  }

  if (modalType === 'app-options') {
    const catalogApps = Array.isArray(tvApps) ? tvApps : [];
    const installedApps = Array.isArray(deviceApps) ? deviceApps : [];
    const appId = String(state.appOptionsId || '');
    let app = /** @type {any} */ (catalogApps.find((a) => a.id === appId) || null);
    if (!app && appId.startsWith('device:')) {
      const pkg = appId.slice('device:'.length);
      const dev = installedApps.find((/** @type {any} */ d) => d.packageName === pkg);
      if (dev) {
        app = {
          id: appId,
          name: dev.name,
          packageName: pkg,
          iconUrl: dev.icon || '',
          category: 'تطبيق مثبّت',
          bg: 'rgba(255, 255, 255, 0.08)',
          color: '#f8fafc',
        };
      }
    }

    if (!app) {
      return `
        <h2 class="visually-hidden" id="modal-title">خيارات التطبيق</h2>
        <div class="app-ctx-menu">
          <div class="app-ctx-row" style="cursor:default;">لم يعد هذا التطبيق موجوداً في الشبكة.</div>
        </div>
      `;
    }

    const inDock = Array.isArray(state.enabledAppIds) && state.enabledAppIds.includes(app.id);
    const isInstalled = Boolean(app.packageName);
    const isCustomApp = String(app.id).startsWith('custom-');
    const moveOpen = Boolean(state.appOptionsMoveOpen);
    const escapedId = escapeHtml(app.id);
    const launchAttrs = isInstalled
      ? `data-modal-action="launch-device-app" data-package="${escapeHtml(app.packageName)}" data-device-package="${escapeHtml(app.packageName)}" data-app-name="${escapeHtml(app.name)}"`
      : `data-modal-action="launch-app" data-app-id="${escapedId}" data-app-name="${escapeHtml(app.name)}"`;

    const rows = [
      `<button type="button" class="app-ctx-row focusable" role="menuitem" ${launchAttrs}><span class="app-ctx-label">فتح</span><span class="app-ctx-icon">${ctxIcon('play')}</span></button>`,
      `<button type="button" class="app-ctx-row focusable" role="menuitem" data-modal-action="toggle-favorite-app" data-app-id="${escapedId}"><span class="app-ctx-label">${inDock ? 'إزالة من المفضلة' : 'إضافة إلى المفضلة'}</span><span class="app-ctx-icon">${ctxIcon('star')}</span></button>`,
    ];

    if (inDock) {
      rows.push(
        `<button type="button" class="app-ctx-row focusable ${moveOpen ? 'is-open' : ''}" role="menuitem" data-modal-action="toggle-move-menu"><span class="app-ctx-label">نقل</span><span class="app-ctx-icon">${ctxIcon('move')}</span></button>`
      );
      if (moveOpen) {
        rows.push(
          `<button type="button" class="app-ctx-row app-ctx-sub focusable" role="menuitem" data-modal-action="move-dock-app" data-app-id="${escapedId}" data-dir="prev"><span class="app-ctx-label">تحريك لليمين</span><span class="app-ctx-icon">${ctxIcon('arrowRight')}</span></button>`,
          `<button type="button" class="app-ctx-row app-ctx-sub focusable" role="menuitem" data-modal-action="move-dock-app" data-app-id="${escapedId}" data-dir="next"><span class="app-ctx-label">تحريك لليسار</span><span class="app-ctx-icon">${ctxIcon('arrowLeft')}</span></button>`
        );
      }
    }

    const isHidden = Array.isArray(state.expAppHidden) && state.expAppHidden.includes(app.id);
    rows.push(
      `<button type="button" class="app-ctx-row focusable" role="menuitem" data-modal-action="toggle-hide-app" data-app-id="${escapedId}"><span class="app-ctx-label">${isHidden ? 'إظهار التطبيق' : 'إخفاء التطبيق'}</span><span class="app-ctx-icon">${ctxIcon('eye')}</span></button>`
    );

    rows.push(
      `<button type="button" class="app-ctx-row focusable" role="menuitem" data-modal-action="app-info" data-app-id="${escapedId}"><span class="app-ctx-label">معلومات التطبيق</span><span class="app-ctx-icon">${ctxIcon('info')}</span></button>`
    );

    if (isInstalled || isCustomApp) {
      rows.push(
        `<button type="button" class="app-ctx-row is-danger focusable" role="menuitem" data-modal-action="uninstall-app" data-app-id="${escapedId}"><span class="app-ctx-label">إلغاء التثبيت</span><span class="app-ctx-icon">${ctxIcon('trash')}</span></button>`
      );
    }

    rows.push(
      `<button type="button" class="app-ctx-row focusable" role="menuitem" data-modal-action="open-dock-order"><span class="app-ctx-label">ترتيب المفضلة...</span><span class="app-ctx-icon">${ctxIcon('sort')}</span></button>`,
      `<button type="button" class="app-ctx-row focusable" role="menuitem" data-modal-action="reset-favorites"><span class="app-ctx-label">إعادة المفضلة الافتراضية</span><span class="app-ctx-icon">${ctxIcon('reset')}</span></button>`
    );

    return `
      <h2 class="visually-hidden" id="modal-title">خيارات ${escapeHtml(app.name)}</h2>
      <div class="app-ctx-menu" role="menu" aria-label="خيارات ${escapeHtml(app.name)}">
        ${rows.join('')}
      </div>
    `;
  }

  if (modalType === 'apps') {
    const installedApps = Array.isArray(deviceApps) ? deviceApps : [];
    const catalogApps = Array.isArray(tvApps) ? tvApps : [];
    const isRealDevice = Boolean(window.AndroidTV && typeof window.AndroidTV.getInstalledApps === 'function');
    const favoriteIds = Array.isArray(state.enabledAppIds) ? state.enabledAppIds : [];
    const favoriteBadge = '<span class="apps-fav-badge" title="في المفضلة" aria-hidden="true">★</span>';

    const exp = state.experimentalMode === true;
    const hiddenSet = new Set(Array.isArray(state.expAppHidden) ? state.expAppHidden : []);
    const filteredInstalled = exp
      ? installedApps.filter((/** @type {any} */ a) => !hiddenSet.has(`device:${a.packageName}`) && !hiddenSet.has(a.packageName))
      : installedApps;
    // Show all installed apps at once (no search, no grouping, no pagination).
    const visibleInstalled = filteredInstalled;
    const deviceGrid = visibleInstalled
      .map((app) => {
        const id = `device:${app.packageName}`;
        const inDock = favoriteIds.includes(id);
        const dominant = app.dominantColor || '';
        const banner = deviceImageUrl(app.packageName, app.banner || '');
        const icon = deviceImageUrl(`${app.packageName}:icon`, app.icon || '');
        const isPhone = !banner;
        const showName = !banner && (exp ? state.expShowAppNames !== false : true);
        const expClass = exp ? ' apps-drawer-item--exp' : '';
        const solidBg = dominant || '#1e293b';
        const useBanner = !!banner;
        const bgStyle = useBanner
          ? `style="background-image:url('${escapeHtml(banner)}');background-size:cover;background-repeat:no-repeat;background-position:center;background-color:${escapeHtml(solidBg)};"`
          : exp && isPhone
          ? `style="background:linear-gradient(135deg, ${escapeHtml(dominant || '#38bdf8')}, rgba(0,0,0,0.55));"`
          : `style="background:${escapeHtml(solidBg)};"`;
        return `
        <button
          type="button"
          class="apps-drawer-item is-device focusable ${inDock ? 'is-favorite' : ''}${expClass} ${exp && isPhone ? 'is-phone-app' : ''}"
          ${bgStyle}
          data-modal-action="launch-device-app"
          data-device-package="${escapeHtml(app.packageName)}"
          data-app-id="${escapeHtml(id)}"
          data-app-name="${escapeHtml(app.name)}"
        >
          ${inDock ? favoriteBadge : ''}
          ${useBanner ? '' : (icon ? (exp && isPhone ? `<img class="apps-drawer-icon apps-drawer-icon--center" src="${escapeHtml(icon)}" alt="" loading="lazy" decoding="async" />` : `<img class="apps-drawer-icon apps-drawer-icon--fill" src="${escapeHtml(icon)}" alt="" loading="lazy" decoding="async" />`) : `<span class="apps-drawer-icon apps-drawer-icon--fallback">${escapeHtml((app.name || '?').charAt(0))}</span>`)}
          ${showName ? `<span class="apps-drawer-name">${escapeHtml(app.name)}</span>` : ''}
        </button>`;
      })
      .join('');

    const filteredCatalog = exp
      ? catalogApps.filter((/** @type {any} */ a) => !hiddenSet.has(a.id))
      : catalogApps;
    const catalogGrid = filteredCatalog
      .map((app) => {
        const inDock = favoriteIds.includes(app.id);
        const showName = exp ? state.expShowAppNames !== false : true;
        const expClass = exp ? ' apps-drawer-item--exp' : '';
        return `
      <button
        type="button"
        class="apps-drawer-item focusable ${inDock ? 'is-favorite' : ''}${expClass}"
        style="background:${app.bg};color:${app.color};"
        data-modal-action="launch-app"
        data-app-id="${escapeHtml(app.id)}"
        data-app-name="${escapeHtml(app.name)}"
      >
        ${inDock ? favoriteBadge : ''}
        ${app.iconUrl ? `<img class="apps-drawer-icon" src="${escapeHtml(app.iconUrl)}" alt="" loading="lazy" decoding="async" />` : renderAppIcon(app.iconType)}
        ${showName ? `<span class="apps-drawer-name">${escapeHtml(app.name)}</span>` : ''}
      </button>`;
      })
      .join('');

    const useDevice = installedApps.length > 0;
    const total = useDevice ? installedApps.length : catalogApps.length;
    const emptyState = isRealDevice && !useDevice
      ? `<div class="apps-empty-state">لا توجد تطبيقات مثبتة — اضغط لإعادة المحاولة</div>`
      : '';
    return `
      ${renderModalHeader(useDevice ? `التطبيقات المثبّتة (${total})` : `كل التطبيقات (${total})`, -1, 6, state.showNavHints !== false)}
      <div class="modal-glass-panel apps-panel">
        <div class="apps-hint">اضغط OK للتشغيل · اضغط مطولاً على OK لخيارات التطبيق وإلغاء التثبيت</div>
        ${emptyState ? emptyState : `<div class="apps-drawer-grid">${useDevice ? deviceGrid : catalogGrid}</div>`}
      </div>
    `;
  }

  if (modalType === 'mushaf') {
    const activeSurahNum = Number(state.activeSurahNum || 1);
    const surahMeta =
      MUSHAF_SURAH_INDEX.find((s) => s.number === activeSurahNum) || MUSHAF_SURAH_INDEX[0];
    const fallbackSurah = MUSHAF_SURAHS.find((s) => s.number === activeSurahNum);
    const cachedSurah = surahCache[activeSurahNum];
    const surah = cachedSurah || fallbackSurah || {
      number: surahMeta.number,
      name: `سورة ${surahMeta.name}`,
      type: `${surahMeta.revelation} · ${surahMeta.ayahCount} آية`,
      juz: surahMeta.juz,
      bismillah: surahMeta.number !== 1 && surahMeta.number !== 9,
      ayahs: [],
    };

    const isFullscreen = Boolean(state.mushafFullscreen);
    const isTafsirMode = state.mushafSidebarMode === 'tafsir';
    const isSearchOpen = Boolean(state.mushafSearchOpen);
    const searchQuery = String(state.mushafSearchQuery || '').trim();
    const activeAyahNum = Number(state.mushafBookmarkAyah || 1);
    const bookmarkSurahNum = Number(state.mushafBookmarkSurah || activeSurahNum);
    const bookmarkMeta =
      MUSHAF_SURAH_INDEX.find((s) => s.number === bookmarkSurahNum) || surahMeta;

    const filteredSurahIndex = searchQuery
      ? MUSHAF_SURAH_INDEX.filter(
          (s) =>
            s.name.includes(searchQuery) ||
            String(s.number) === searchQuery ||
            s.revelation.includes(searchQuery)
        )
      : MUSHAF_SURAH_INDEX;

    const selectedAyahNum =
      state.mushafSelectedAyah != null && !Number.isNaN(Number(state.mushafSelectedAyah))
        ? Number(state.mushafSelectedAyah)
        : null;
    const selectedAyah =
      selectedAyahNum && Array.isArray(surah.ayahs)
        ? surah.ayahs.find((/** @type {any} */ a) => a.n === selectedAyahNum)
        : null;

    let sidebarListHtml = '';
    if (isTafsirMode) {
      if (selectedAyah) {
        sidebarListHtml = `
          <div class="mushaf-single-tafsir-card">
            <div class="mushaf-single-tafsir-header">
              <div style="display:flex;align-items:center;gap:6px;">
                <span class="mushaf-surah-num-badge" style="width:auto;padding:0 8px;border-radius:6px;font-size:12px;">آية ${selectedAyah.n}</span>
                <span style="font-size:12.5px;color:var(--text-secondary);font-weight:700;">سورة ${escapeHtml(surahMeta.name)}</span>
              </div>
              <button
                type="button"
                class="settings-mini-btn focusable"
                data-modal-action="mushaf-clear-single-tafsir"
                title="عرض التفسير كاملاً لجميع الآيات"
              >
                عرض كامل السورة
              </button>
            </div>
            <div class="mushaf-single-ayah-text">
              ${escapeHtml(selectedAyah.text)}
            </div>
            <div class="mushaf-single-tafsir-body">
              <div class="mushaf-tafsir-section-title">
                <span>📖</span>
                <span>التفسير الميسر:</span>
              </div>
              <p class="mushaf-single-tafsir-p">
                ${escapeHtml(selectedAyah.tafsir || 'التفسير الميسر لهذه الآية الكريمة.')}
              </p>
            </div>
            <div class="mushaf-single-tafsir-nav">
              <button
                type="button"
                class="settings-mini-btn focusable"
                data-modal-action="mushaf-prev-ayah"
                data-ayah-num="${selectedAyah.n - 1}"
                ${selectedAyah.n <= 1 ? 'disabled' : ''}
              >
                ▶ الآية السابقة (${selectedAyah.n > 1 ? selectedAyah.n - 1 : '—'})
              </button>
              <button
                type="button"
                class="settings-mini-btn focusable"
                data-modal-action="mushaf-next-ayah"
                data-ayah-num="${selectedAyah.n + 1}"
                ${selectedAyah.n >= (surah.ayahs?.length || 1) ? 'disabled' : ''}
              >
                الآية التالية (${selectedAyah.n < (surah.ayahs?.length || 1) ? selectedAyah.n + 1 : '—'}) ◀
              </button>
            </div>
          </div>
        `;
      } else if (Array.isArray(surah.ayahs) && surah.ayahs.length > 0) {
        sidebarListHtml = `
          <div style="padding:4px 8px 10px;font-size:12px;color:var(--text-muted);display:flex;align-items:center;justify-content:space-between;border-bottom:1px solid rgba(255,255,255,0.06);margin-bottom:6px;">
            <span>تفسير سورة ${escapeHtml(surahMeta.name)} كاملة (${surah.ayahs.length} آية)</span>
            <span style="font-size:11px;">انقر على أي آية لعزل تفسيرها</span>
          </div>
          ${surah.ayahs
            .map(
              (/** @type {any} */ a) => `
              <button
                type="button"
                class="mushaf-tafsir-item focusable ${activeAyahNum === a.n ? 'is-active' : ''}"
                data-modal-action="mushaf-focus-verse"
                data-ayah-num="${a.n}"
              >
                <span class="mushaf-tafsir-ayah-tag">الآية ${a.n} · الجزء ${a.juz || surahMeta.juz}</span>
                <span class="mushaf-tafsir-text">${escapeHtml(a.tafsir || 'التفسير الميسر غير متوفر بدون اتصال لهذه السورة.')}</span>
              </button>
            `
            )
            .join('')}
        `;
      } else {
        sidebarListHtml = '<div style="font-size:13.5px;color:var(--text-secondary);padding:12px;">جاري تحميل التفسير الميسر...</div>';
      }
    } else {
      sidebarListHtml = (filteredSurahIndex.length > 0 ? filteredSurahIndex : MUSHAF_SURAH_INDEX)
        .map(
          (s) => `
          <button
            type="button"
            class="mushaf-surah-btn focusable ${s.number === activeSurahNum ? 'is-active' : ''}"
            data-modal-action="select-surah"
            data-surah-num="${s.number}"
          >
            <div style="display:flex;align-items:center;gap:10px;min-width:0;">
              <span class="mushaf-surah-num-badge">${s.number}</span>
              <span style="font-size:14.5px;font-weight:700;">سورة ${escapeHtml(s.name)}</span>
            </div>
            <span style="font-size:11.5px;color:var(--text-muted);">${s.ayahCount} آية</span>
          </button>
        `
        )
        .join('');
    }

    const matchedAyahs =
      searchQuery && Array.isArray(surah.ayahs)
        ? surah.ayahs.filter((/** @type {any} */ a) => String(a.text || '').includes(searchQuery))
        : [];
    const displayAyahs = matchedAyahs.length > 0 ? matchedAyahs : surah.ayahs || [];

    const versesHtml =
      displayAyahs.length > 0
        ? displayAyahs
            .map(
              (/** @type {any} */ a) =>
                `<span class="mushaf-verse-span focusable ${selectedAyahNum === a.n ? 'is-selected' : ''}" tabindex="0" role="button" data-modal-action="mushaf-focus-verse" data-ayah-num="${a.n}" aria-label="الآية ${a.n}"><span class="mushaf-verse-text">${escapeHtml(a.text)}</span> <button type="button" class="mushaf-ayah-num focusable ${activeAyahNum === a.n ? 'is-active' : ''}" data-modal-action="mushaf-select-ayah" data-ayah-num="${a.n}" title="الآية ${a.n}">﴿${a.n}﴾</button></span>`
            )
            .join(' ')
        : `<div style="text-align:center;padding:36px 12px;font-size:16px;color:var(--text-secondary);">جاري تحميل آيات سورة ${escapeHtml(surahMeta.name)} بالرسم العثماني والتفسير الميسر...</div>`;

    const activeReciterId = state.mushafReciterId || QURAN_AUDIO_RECITERS[0].id;
    const activeReciter =
      QURAN_AUDIO_RECITERS.find((r) => r.id === activeReciterId) || QURAN_AUDIO_RECITERS[0];
    const reciterOptsHtml = QURAN_AUDIO_RECITERS.map(
      (r) =>
        `<option value="${r.id}" ${r.id === activeReciter.id ? 'selected' : ''}>${escapeHtml(r.name)} · ${escapeHtml(r.style)}</option>`
    ).join('');

    const curSec = Number(mushafCurrentTime || 0);
    const durSec = Number(mushafDuration || 0);

    return `
      <div class="mushaf-tv-shell ${isFullscreen ? 'is-fullscreen' : ''}">
        <aside class="mushaf-tv-sidebar" aria-label="${isTafsirMode ? 'التفسير الميسر' : 'فهرس السور'}">
          <div class="mushaf-sidebar-header">
            <div class="mushaf-sidebar-title-row">
              <div class="mushaf-sidebar-title">${isTafsirMode ? (selectedAyah ? `تفسير الآية ${selectedAyah.n}` : 'التفسير الميسر') : 'القرآن الكريم'}</div>
              <span style="font-size:12px;color:var(--text-muted);">${isTafsirMode ? (selectedAyah ? `سورة ${surahMeta.name}` : `${surahMeta.name}`) : '114 سورة'}</span>
            </div>
            <button
              type="button"
              class="mushaf-resume-pill focusable"
              data-modal-action="mushaf-resume-bookmark"
            >
              <span>تابع: ${escapeHtml(bookmarkMeta.name)} · آية ${activeAyahNum}</span>
              <span>🔖</span>
            </button>
          </div>
          <div class="mushaf-sidebar-scroll">${sidebarListHtml}</div>
        </aside>

        <section class="mushaf-tv-main">
          <div class="mushaf-top-controls">
            <div style="display:flex;flex-direction:column;gap:2px;">
              <div style="font-size:20px;font-weight:700;">سورة ${escapeHtml(surahMeta.name)}</div>
              <div style="font-size:12.5px;color:var(--text-secondary);">
                حفص عن عاصم · ${surahMeta.revelation} · الجزء ${surahMeta.juz} · ${surahMeta.ayahCount} آية
              </div>
            </div>
            <div class="mushaf-top-btn-group">
              <button
                type="button"
                class="modal-tab-btn focusable ${isSearchOpen ? 'is-active' : ''}"
                data-modal-action="mushaf-toggle-search"
              >بحث</button>
              <button
                type="button"
                class="modal-tab-btn focusable ${isTafsirMode ? 'is-active' : ''}"
                data-modal-action="mushaf-toggle-tafsir"
              >${isTafsirMode ? 'قائمة السور' : 'التفسير'}</button>
              <button
                type="button"
                class="modal-tab-btn focusable ${isFullscreen ? 'is-active' : ''}"
                data-modal-action="mushaf-toggle-fullscreen"
              >${isFullscreen ? 'إلغاء ملء الشاشة' : 'ملء الشاشة'}</button>
              <button type="button" class="modal-close-btn focusable" data-modal-action="close">إغلاق</button>
            </div>
          </div>

          ${
            isSearchOpen
              ? `<div class="mushaf-search-bar">
                  <input
                    type="text"
                    id="mushaf-search-input"
                    class="settings-text-input focusable"
                    placeholder="ابحث باسم السورة أو كلمة من الآيات..."
                    value="${escapeHtml(state.mushafSearchQuery || '')}"
                  />
                  ${
                    searchQuery && matchedAyahs.length > 0
                      ? `<span class="settings-counter-pill">${matchedAyahs.length} آية مطابقة</span>`
                      : ''
                  }
                </div>`
              : ''
          }

          <div class="mushaf-page-panel">
            <div class="mushaf-page-frame">
              <div class="mushaf-surah-banner">
                <span class="mushaf-surah-banner-title">سورة ${escapeHtml(surahMeta.name)}</span>
                <span class="mushaf-surah-banner-meta">الجزء ${surahMeta.juz} · ${surahMeta.revelation} · ${surahMeta.ayahCount} آية</span>
              </div>
              ${surah.bismillah ? '<div class="mushaf-bismillah">بِسْمِ اللَّهِ الرَّحْمَٰنِ الرَّحِيمِ</div>' : ''}
              <div class="mushaf-verses-flow">${versesHtml}</div>
            </div>
          </div>
        </section>

        <footer class="mushaf-player-bar" aria-label="مشغل تلاوة المصحف">
          <div class="mushaf-player-reciter-wrap">
            <select id="mushaf-reciter-select" class="mushaf-reciter-select focusable" aria-label="اختر القارئ">
              ${reciterOptsHtml}
            </select>
          </div>
          <div class="mushaf-player-progress-wrap">
            <div class="mushaf-player-meta-row">
              <span>تلاوة: سورة ${escapeHtml(surahMeta.name)} — ${escapeHtml(activeReciter.name)} (${escapeHtml(mushafAudioStatus)})</span>
              <span id="mushaf-time-label" style="font-variant-numeric:tabular-nums;">
                ${formatAudioClock(curSec)} / ${durSec > 0 ? formatAudioClock(durSec) : '--:--'}
              </span>
            </div>
            <input
              type="range"
              id="mushaf-progress-range"
              class="mushaf-progress-range focusable"
              min="0"
              max="${durSec > 0 ? Math.ceil(durSec) : 100}"
              value="${Math.min(durSec > 0 ? Math.ceil(durSec) : 100, Math.floor(curSec))}"
              ${durSec <= 0 ? 'disabled' : ''}
            />
          </div>
          <div class="mushaf-player-controls">
            <button
              type="button"
              class="mushaf-ctrl-btn focusable"
              data-modal-action="mushaf-prev-surah"
              ${activeSurahNum <= 1 ? 'disabled style="opacity:0.4;"' : ''}
              title="السورة السابقة"
            >⏮ السابق</button>
            <button
              type="button"
              class="mushaf-ctrl-btn focusable ${mushafAudioPlaying ? 'is-active' : ''}"
              data-modal-action="mushaf-toggle-play"
            >${mushafAudioPlaying ? '⏸ إيقاف' : '▶ تشغيل'}</button>
            <button
              type="button"
              class="mushaf-ctrl-btn focusable"
              data-modal-action="mushaf-next-surah"
              ${activeSurahNum >= 114 ? 'disabled style="opacity:0.4;"' : ''}
              title="السورة التالية"
            >التالي ⏭</button>
            <button
              type="button"
              class="mushaf-ctrl-btn focusable ${state.mushafAutoNext !== false ? 'is-active' : ''}"
              data-modal-action="mushaf-toggle-autonext"
            >متابعة</button>
          </div>
        </footer>
      </div>
    `;
  }

  if (modalType === 'hadith') {
    const allHadiths =
      Array.isArray(hadithList) && hadithList.length > 0
        ? hadithList
        : [
            ...sacredItems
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
              })),
            ...HADITH_COLLECTION,
          ];

    const topicFilter = state.hadithTopicFilter || 'الكل';
    const sourceFilter = state.hadithSourceFilter || 'الكل';
    const favoritesOnly = Boolean(state.hadithFavoritesOnly);
    const favIds = Array.isArray(state.favoriteHadithIds) ? state.favoriteHadithIds : [];
    const searchQuery = String(state.hadithSearchQuery || '').trim().toLowerCase();

    const filteredHadiths = allHadiths.filter((h) => {
      if (topicFilter !== 'الكل' && h.topic !== topicFilter) return false;
      if (sourceFilter !== 'الكل' && h.sourceGroup !== sourceFilter) return false;
      if (favoritesOnly && !favIds.includes(h.id)) return false;
      if (searchQuery) {
        const hay = `${h.title} ${h.hadith} ${h.source} ${h.sharh || ''} ${h.topic}`.toLowerCase();
        if (!hay.includes(searchQuery)) return false;
      }
      return true;
    });

    const selectedHadith =
      filteredHadiths.find((h) => h.id === state.selectedHadithId) ||
      filteredHadiths[0] ||
      allHadiths[0];
    const isFavSelected = selectedHadith ? favIds.includes(selectedHadith.id) : false;

    const cardsHtml =
      filteredHadiths.length > 0
        ? filteredHadiths
            .map(
              (h) => `
              <button
                type="button"
                class="hadith-sidebar-card focusable ${selectedHadith && h.id === selectedHadith.id ? 'is-selected' : ''}"
                data-modal-action="hadith-select"
                data-hadith-id="${escapeHtml(h.id)}"
              >
                <div class="hadith-card-snippet">${escapeHtml(h.hadith)}</div>
                <div class="hadith-card-meta">
                  <span>${escapeHtml(h.source)}</span>
                  <span>${favIds.includes(h.id) ? '★ مفضلة' : escapeHtml(h.topic)}</span>
                </div>
              </button>
            `
            )
            .join('')
        : '<div style="font-size:13.5px;color:var(--text-secondary);padding:16px;text-align:center;">لا توجد أحاديث مطابقة للتصفية الحالية.</div>';

    const benefitsHtml =
      selectedHadith?.benefits && selectedHadith.benefits.length > 0
        ? `<ul class="news-preview-bullets" style="margin-top:4px;">${selectedHadith.benefits
            .map((/** @type {string} */ b) => `<li>${escapeHtml(b)}</li>`)
            .join('')}</ul>`
        : '';

    return `
      <div class="hadith-tv-shell">
        <aside class="hadith-tv-sidebar" aria-label="قائمة الأحاديث النبوية">
          <div style="font-size:20px;font-weight:700;">الأحاديث</div>
          <div class="hadith-filter-strip">
            <button
              type="button"
              class="hadith-filter-btn focusable ${topicFilter !== 'الكل' ? 'is-active' : ''}"
              data-modal-action="hadith-cycle-topic"
              title="تبديل الموضوع: ${escapeHtml(topicFilter)}"
            >الموضوع: ${escapeHtml(topicFilter)}</button>
            <button
              type="button"
              class="hadith-filter-btn focusable ${sourceFilter !== 'الكل' ? 'is-active' : ''}"
              data-modal-action="hadith-cycle-source"
              title="تبديل المصدر: ${escapeHtml(sourceFilter)}"
            >المصدر: ${escapeHtml(sourceFilter)}</button>
            <button
              type="button"
              class="hadith-filter-btn focusable ${favoritesOnly ? 'is-active' : ''}"
              data-modal-action="hadith-toggle-favorites-only"
            >المفضلة (${favIds.length})</button>
          </div>
          <div class="hadith-sidebar-count">${filteredHadiths.length} حديثاً</div>
          <div class="hadith-sidebar-list">${cardsHtml}</div>
        </aside>

        <section class="hadith-tv-main">
          <div class="mushaf-top-controls">
            <div style="font-size:20px;font-weight:700;">الحديث الشريف · شرح وفوائد</div>
            <div class="mushaf-top-btn-group">
              <button
                type="button"
                class="modal-tab-btn focusable ${state.hadithSearchOpen ? 'is-active' : ''}"
                data-modal-action="hadith-toggle-search"
              >بحث</button>
              <button
                type="button"
                class="modal-tab-btn focusable ${isFavSelected ? 'is-active' : ''}"
                data-modal-action="hadith-toggle-favorite"
                data-hadith-id="${escapeHtml(selectedHadith?.id || '')}"
              >${isFavSelected ? '★ في المفضلة' : '☆ أضف إلى المفضلة'}</button>
              <button type="button" class="modal-close-btn focusable" data-modal-action="close">إغلاق</button>
            </div>
          </div>

          ${
            state.hadithSearchOpen
              ? `<div class="mushaf-search-bar">
                  <input
                    type="text"
                    id="hadith-search-input"
                    class="settings-text-input focusable"
                    placeholder="ابحث في متن الحديث أو الشرح أو المصدر..."
                    value="${escapeHtml(state.hadithSearchQuery || '')}"
                  />
                </div>`
              : ''
          }

          <div class="modal-glass-panel hadith-detail-panel">
            ${
              selectedHadith
                ? `
                <div class="hadith-topic-badge">${escapeHtml(selectedHadith.topic)} · ${escapeHtml(selectedHadith.title)}</div>
                <div class="hadith-detail-body">${escapeHtml(selectedHadith.hadith)}</div>
                <div class="hadith-detail-source">
                  ${escapeHtml(selectedHadith.source)}${selectedHadith.narrator ? ` · ${escapeHtml(selectedHadith.narrator)}` : ''}
                </div>
                ${
                  selectedHadith.sharh
                    ? `<div style="border-top:1px solid var(--row-divider);padding-top:14px;">
                        <div class="hadith-sharh-heading">الشرح</div>
                        <div class="sacred-modal-tafsir">${escapeHtml(selectedHadith.sharh)}</div>
                      </div>`
                    : ''
                }
                ${benefitsHtml}
              `
                : '<div style="font-size:15px;color:var(--text-secondary);">اختر حديثاً من القائمة لعرض نصه وشرحه.</div>'
            }
          </div>
        </section>
      </div>
    `;
  }

  if (modalType === 'radio') {
    const activeStation =
      allStations.find((st) => st.id === state.radioStationId) || RADIO_STATIONS[0];
    const volPct = Math.round((state.radioVolume ?? 0.8) * 100);
    return `
      ${renderModalHeader('الإذاعة المباشرة')}
      <div class="modal-glass-panel" style="display:flex;flex-direction:column;gap:14px;">
        <div style="font-size:16px;font-weight:700;color:var(--accent-color);">${escapeHtml(activeStation.name)}</div>
        <div style="font-size:13.5px;color:var(--text-secondary);">الحالة: ${escapeHtml(radioStatus)} · مستوى الصوت: ${volPct}%</div>
        <div class="modal-tabs-strip">
          <button type="button" class="modal-tab-btn focusable ${state.radioPlaying ? 'is-active' : ''}" data-modal-action="toggle-radio">
            ${state.radioPlaying ? 'إيقاف البث' : 'تشغيل الإذاعة'}
          </button>
          <button type="button" class="modal-tab-btn focusable is-active" data-modal-action="open-radio-worship-settings">
            فتح إعدادات الإذاعة والعبادة الكاملة
          </button>
        </div>
      </div>
    `;
  }

  if (modalType === 'device-settings') {
    const dimPreset = Number(state.screenDim ?? 0);
    const volPct = Math.round((state.radioVolume ?? 0.8) * 100);
    return `
      ${renderModalHeader('نبذة عن الجهاز والنظام')}
      <div class="device-settings-grid">
        <section class="device-section-card">
          <div class="sacred-modal-title">الشاشة والسطوع</div>
          <div class="modal-tabs-strip">
            <button type="button" class="modal-tab-btn focusable ${dimPreset === 0 ? 'is-active' : ''}" data-modal-action="set-screen-dim" data-dim="0">سطوع كامل 100%</button>
            <button type="button" class="modal-tab-btn focusable ${dimPreset === 0.2 ? 'is-active' : ''}" data-modal-action="set-screen-dim" data-dim="0.2">مريح 80%</button>
            <button type="button" class="modal-tab-btn focusable ${dimPreset === 0.4 ? 'is-active' : ''}" data-modal-action="set-screen-dim" data-dim="0.4">ليلي 60%</button>
          </div>
          <div class="device-info-row">
            <span>دقة العرض</span>
            <span style="color:var(--accent-color);font-weight:700;">4K UHD · 60Hz HDR</span>
          </div>
        </section>

        <section class="device-section-card">
          <div class="sacred-modal-title">الصوت والوقت</div>
          <div class="device-info-row">
            <span>مستوى صوت الإذاعة (${volPct}%)</span>
            <div style="display:flex;gap:6px;">
              <button type="button" class="modal-tab-btn focusable" data-modal-action="radio-vol-down">-</button>
              <button type="button" class="modal-tab-btn focusable" data-modal-action="radio-vol-up">+</button>
            </div>
          </div>
          <div class="device-info-row">
            <span>تنسيق الساعة</span>
            <button type="button" class="modal-tab-btn focusable ${state.use24HourClock ? 'is-active' : ''}" data-modal-action="toggle-clock-format">
              ${state.use24HourClock ? 'نظام 24 ساعة' : 'نظام 12 ساعة (ص/م)'}
            </button>
          </div>
          <div class="device-info-row">
            <span>الخلفيات والساعة</span>
            <button type="button" class="modal-tab-btn focusable" data-modal-action="open-launcher-settings">إعدادات الواجهة</button>
          </div>
        </section>

        <section class="device-section-card">
          <div class="sacred-modal-title">الشبكة والاتصال</div>
          <div class="device-info-row">
            <span>شبكة Wi-Fi</span>
            <span style="color:#4ade80;font-weight:700;">wael · متصل</span>
          </div>
          <div class="device-info-row">
            <span>قوة الإشارة</span>
            <span>ممتازة · 5 GHz</span>
          </div>
          <div class="device-info-row">
            <span>مزامنة البيانات الحية</span>
            <button type="button" class="modal-tab-btn focusable" data-modal-action="refresh-live-data">تحديث فوري الآن</button>
          </div>
        </section>

        <section class="device-section-card">
          <div class="sacred-modal-title">إعدادات النظام الفعلية</div>
          <div class="device-info-row">
            <span>إعدادات التلفاز (الشاشة والصوت والشبكة)</span>
            <button type="button" class="modal-tab-btn focusable is-active" data-modal-action="open-real-device-settings">فتح إعدادات الجهاز</button>
          </div>
          <div class="device-info-row">
            <span>أذونات التطبيق (الموقع)</span>
            <button type="button" class="modal-tab-btn focusable" data-modal-action="open-app-info-settings">معلومات التطبيق</button>
          </div>
          <div style="font-size:12px;color:var(--text-secondary);line-height:1.8;">
            خيارات تعيين الواجهة الأساسية وشاشة التوقف انتقلت إلى قسم «الأوضاع» في الإعدادات.
          </div>
        </section>

        <section class="device-section-card">
          <div class="sacred-modal-title">معلومات الجهاز</div>
          <div class="device-info-row">
            <span>اسم الجهاز</span>
            <span>غرفة المعيشة · Android TV</span>
          </div>
          <div class="device-info-row">
            <span>إصدار الواجهة</span>
            <span>مِحور TV · 2.4</span>
          </div>
          <div class="device-info-row">
            <span>السعة المتوفرة</span>
            <span>24.6 GB / 32 GB</span>
          </div>
        </section>
      </div>
    `;
  }

  // Adaptive 8-Section Settings Split Menu
  const showHints = state.showNavHints !== false;
  const activeCity = /** @type {Record<string, any>} */ (CITIES)[state.cityId] || CITIES.jericho;
  const wpList = Array.isArray(wallpapers) && wallpapers.length > 0 ? wallpapers : WALLPAPERS;
  const activeWp = wpList[state.wallpaperIdx] || wpList[0];
  const enabledTabs = Array.isArray(state.enabledTabs) ? state.enabledTabs : tabOrder;
  const enabledAppIds = Array.isArray(state.enabledAppIds)
    ? state.enabledAppIds
    : tvApps.map((a) => a.id);

  /** @type {Record<string, string>} */
  const TAB_LABELS = {
    prayer: 'مواقيت اليوم',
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
  const allTabKeys = Array.isArray(state.tabOrder) ? state.tabOrder : Object.keys(TAB_LABELS);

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
  /** @type {Record<string, string>} */
  const MODAL_WINDOW_LABELS = {
    prayer: 'مواقيت الصلاة والإقامة',
    weather: 'الطقس والتوقعات المفصلة',
    notes: 'المذكرة والمهام',
    birthdays: 'أعياد الميلاد والذكريات',
    islamicEvents: 'المناسبات الدينية',
    nationalEvents: 'المناسبات الوطنية',
    globalEvents: 'المناسبات العالمية',
    standings: 'ترتيب الدوري',
    matches: 'جدول المباريات',
    sacred: 'آية اليوم والحديث الشريف',
    worldNews: 'الأخبار العالمية',
    localNews: 'الأخبار المحلية',
    techNews: 'الأخبار التقنية',
    news: 'الأخبار العامة',
  };
  const modalOrder = Array.isArray(state.modalOrder) && state.modalOrder.length > 0
    ? state.modalOrder
    : DEFAULT_MODAL_ORDER;
  const hiddenModalIds = Array.isArray(state.hiddenModalIds) ? state.hiddenModalIds : [];
  const visibleModalIds = modalOrder.filter((/** @type {string} */ id) => !hiddenModalIds.includes(id));

  const compactSlots =
    Array.isArray(state.compactBarSlots) && state.compactBarSlots.length === 3
      ? state.compactBarSlots
      : [
          { id: 'slot-1', type: 'prayer', visible: true },
          { id: 'slot-2', type: 'islamicEvents', visible: true },
          { id: 'slot-3', type: 'match', visible: true },
        ];
  const visibleSlotCount = compactSlots.filter((/** @type {any} */ s) => s.visible !== false).length;

  const tickerAlphaVal = Number(state.tickerAlpha ?? 0.76);
  const tickerScaleVal = Number(state.tickerScale ?? 1);
  const tickerEnabledSections =
    state.tickerSections && typeof state.tickerSections === 'object'
      ? Object.values(state.tickerSections).filter(Boolean).length
      : 5;

  const sections = [
    {
      id: 'device',
      label: 'إعدادات الجهاز',
      meta: 'إعدادات التلفاز الفعلية · الشاشة · الصوت · الشبكة',
      linkedArea: 'إعدادات Android TV الأصلية + الأذونات + الواجهة الأساسية وشاشة التوقف',
      jumpLabel: 'فتح إعدادات التلفاز الآن',
    },
    {
      id: 'modes',
      label: 'الأوضاع',
      meta: `${state.ultraSmoothMode !== false ? 'السلاسة الفائقة: مُفعّل' : (state.balancedSmoothMode === true ? 'متوسط السلاسة: مُفعّل' : (state.proMode === true ? 'برو: مُفعّل' : (state.customMode === true ? 'مخصص: مُفعّل' : 'الأوضاع: متوقف')))}${state.balancedPackMode === true ? ' · المتوازنة: مُفعّلة' : (state.safePackMode === true ? ' · الآمنة: مُفعّلة' : '')}${state.perfPackMode === true ? ' · الأداء: مُفعّلة' : ''}${state.simpleListMode === true ? ' · قائمة بسيطه' : ' · قائمة برو (أصلية)'}`,

      linkedArea: 'الأوضاع (السلاسة الفائقة · الأداء · الحركات)',
      jumpLabel: 'الانتقال إلى الأوضاع',
    },
    {
      id: 'location',
      label: 'الموقع',
      meta: `${loc.cityName} · ${loc.countryName}`,
      linkedArea: 'مواقيت الصلاة + الوقت والتاريخ + الطقس + الأخبار المحلية + المناسبات الوطنية',
      jumpLabel: 'تحديد الموقع في الواجهة',
    },
    {
      id: 'appearance',
      label: 'الخلفيات والساعة',
      meta: activeWp.name,
      linkedArea: 'الخلفية الكاملة + الساعة الرقمية + ألوان الإعدادات والواجهة',
      jumpLabel: 'معاينة الخلفية والساعة',
    },
    {
      id: 'topbar',
      label: 'الشريط العلوي',
      meta: `${Math.round((state.topbarScale ?? 1) * 100)}% · ${state.topbarCircularMode ? 'دائري' : 'قياسي'}`,
      linkedArea: 'الشريط العلوي (الإعدادات · التطبيقات · الأدوات · الشبكة · الطقس)',
      jumpLabel: 'تحديد الشريط العلوي',
    },
    {
      id: 'card',
      label: 'البطاقة والتبويبات',
      meta: `${enabledTabs.length} / ${allTabKeys.length} تبويب`,
      linkedArea: 'بطاقة المعلومات الرئيسية يمين الشاشة',
      jumpLabel: 'الانتقال إلى البطاقة',
    },
    {
      id: 'modals',
      label: 'نوافذ التوسعة',
      meta: `${visibleModalIds.length} / ${modalOrder.length} نافذة · ${state.modalAutoRotate !== false ? `تقليب ${Number(state.modalRotateSeconds || 12)}ث` : 'ثابت'}`,
      linkedArea: 'النوافذ التفصيلية المنبثقة فوق الخلفية',
      jumpLabel: 'فتح نافذة البطاقة الحالية',
    },
    {
      id: 'dock',
      label: 'شريط التطبيقات المفضلة',
      meta:
        state.showAppDock === false
          ? 'مخفي'
          : `${enabledAppIds.length} مفضلة · ${Math.round(Number(state.dockScale ?? 1) * 100)}%`,
      linkedArea: 'شريط التطبيقات السريع أسفل الوسط',
      jumpLabel: 'الانتقال إلى التطبيقات',
    },
    {
      id: 'infobar',
      label: 'شريط المعلومات',
      meta: state.showCompactBar === false ? 'مخفي' : `${visibleSlotCount} / 3 عناصر`,
      linkedArea: 'شريط المعلومات المختصر فوق الشريط المتحرك',
      jumpLabel: 'تحديد شريط المعلومات',
    },
    {
      id: 'ticker',
      label: 'الشريط المتحرك',
      meta: `${state.tickerNoBlur ? 'شفاف كامل' : `${Math.round(tickerAlphaVal * 100)}%`} · ${Math.round(tickerScaleVal * 100)}% · ${tickerEnabledSections} أقسام`,
      linkedArea: 'الشريط المتحرك أسفل الشاشة (الأسعار والفوركس والأخبار)',
      jumpLabel: 'تحديد الشريط المتحرك',
    },
    {
      id: 'fonts',
      label: 'الخطوط',
      meta: `${FONT_FAMILIES_UI.find((f) => f.id === (state.fontUi || 'tajawal'))?.label.split(' ')[0] || 'تجوال'} · ${Math.round(Number(state.fontScale ?? 1) * 100)}%`,
      linkedArea: 'خط الواجهة + خط الآيات والأحاديث + خط الساعة',
      jumpLabel: 'معاينة الخطوط في الواجهة',
    },
    {
      id: 'radioWorship',
      label: 'الإذاعة والعبادة',
      meta: `${state.radioPlaying ? 'يبث الآن' : 'إذاعة متوقفة'} · ${state.adhanScope === 'off' || state.adhanEnabled === false ? 'الأذان متوقف' : 'الأذان مفعّل'}`,
      linkedArea: 'الزر العلوي للإذاعة + شاشة التوقف + تنبيهات الأذان والمواقيت',
      jumpLabel: 'تحديد زر الإذاعة العلوي',
    },
    {
      id: 'notifications',
      label: 'الإشعارات',
      meta:
        state.notificationsEnabled === false
          ? 'ملغاة'
          : `${[state.notifTasks, state.notifBirthdays, state.notifNational, state.notifGlobal, state.notifIslamic].filter((f) => f !== false).length} فئات · قبل ${Number(state.notifLeadDays ?? 1)} يوم ${Number(state.notifLeadHours ?? 0)} س`,
      linkedArea: 'التذكيرات والمهام + أعياد الميلاد + المناسبات الوطنية والعالمية والدينية + شريط التنبيهات العلوي',
      jumpLabel: 'معاينة شريط التنبيهات',
    },
    {
      id: 'screensaver',
      label: 'شاشة التوقف',
      meta: `${state.screensaverEnabled === false ? 'متوقفة' : `${state.screensaverTimeout || 5} د`} · ${state.screensaverClockStyle === 'analog-simple' ? 'عقارب بسيطة' : state.screensaverClockStyle === 'analog-classic' ? 'عقارب كلاسيكية' : 'رقمية'} · ${state.screensaverOledProtection ? 'حماية OLED' : 'عادي'}`,
      linkedArea: 'شاشة التوقف المحيطية + حماية شاشات OLED من التطبيع + إيقاف الشاشة التلقائي',
      jumpLabel: 'معاينة شاشة التوقف الآن',
    },
    {
      id: 'setup',
      label: 'الإعداد الكامل',
      meta: 'الإعداد الكامل عبر ADB المحلي · شاشة التوقف · الواجهة الأساسية · التراجع',
      linkedArea: 'إعدادات التلفاز الفعلية · الواجهة الأساسية · شاشة التوقف',
      jumpLabel: 'فتح الإعداد',
    },
    {
      id: 'backup',
      label: 'النسخ الاحتياطي والفحص',
      meta: 'نسخة احتياطية · استعادة · إعادة ضبط · فحص داخلي',
      linkedArea: 'النسخ الاحتياطي والفحص',
      jumpLabel: 'فتح النسخ الاحتياطي',
    },
  ];

  let activeSecIdx = Math.max(
    0,
    Math.min(sections.length - 1, Number(state.settingsSectionIdx || 0))
  );
  // The "device settings" entry opens the real device settings on click and has no
  // inner panel, so never land on it by default.
  if (sections[activeSecIdx]?.id === 'device') {
    activeSecIdx = Math.min(sections.length - 1, activeSecIdx + 1);
  }
  const activeSec = sections[activeSecIdx];

  const navItemsHtml = sections
    .map(
      (sec, idx) => `
      <button
        type="button"
        class="settings-nav-item focusable ${idx === activeSecIdx ? 'is-active' : ''}"
        data-modal-action="${sec.id === 'device' ? 'open-real-device-settings' : 'select-settings-section'}"
        ${sec.id === 'device' ? '' : `data-idx="${idx}"`}
      >
        <span class="settings-nav-label">${sec.label}</span>
        <span class="settings-nav-meta">${escapeHtml(sec.meta)}</span>
      </button>
    `
    )
    .join('') + `
      <button
        type="button"
        class="settings-nav-item focusable"
        data-modal-action="onboarding-open-wizard"
      >
        <span class="settings-nav-label">✨ معالج الترحيب ${state.onboardingDone === false ? '(لم يكتمل)' : '(إعادة)'}</span>
      </button>
    `;

  const settingsSectionIcon = {
    device: '📺',
    modes: '⚡',
    location: '📍',
    appearance: '🎨',
    topbar: '📊',
    card: '🗂️',
    modals: '🪟',
    dock: '📌',
    infobar: 'ℹ️',
    ticker: '📰',
    fonts: '🔤',
    radioWorship: '📻',
    notifications: '🔔',
    screensaver: '💤',
    setup: '🛠️',
    backup: '💾',
  };

  // navItemsHtml is built after detailBodyHtml below (accordion layout).
  let detailBodyHtml = '';

  if (activeSec.id === 'modes') {
    detailBodyHtml = `
      <div class="settings-group-block">
        <div class="settings-group-title">أصوات الواجهة</div>
        <div class="modal-tabs-strip">
          <button type="button" class="modal-tab-btn focusable ${state.uiSoundsEnabled !== false ? 'is-active' : ''}" data-modal-action="toggle-ui-sounds">الصوت: ${state.uiSoundsEnabled !== false ? 'مُفعّل' : 'متوقف'}</button>
          <button type="button" class="modal-tab-btn focusable ${state.uiSoundsMenu !== false ? 'is-active' : ''}" data-modal-action="toggle-ui-sounds-menu">قائمة: ${state.uiSoundsMenu !== false ? 'مُفعّل' : 'متوقف'}</button>
          <button type="button" class="modal-tab-btn focusable ${state.uiSoundsTopbar !== false ? 'is-active' : ''}" data-modal-action="toggle-ui-sounds-topbar">علوي: ${state.uiSoundsTopbar !== false ? 'مُفعّل' : 'متوقف'}</button>
          <button type="button" class="modal-tab-btn focusable ${state.uiSoundsApps !== false ? 'is-active' : ''}" data-modal-action="toggle-ui-sounds-apps">تطبيقات: ${state.uiSoundsApps !== false ? 'مُفعّل' : 'متوقف'}</button>
        </div>
      </div>
      <div class="settings-group-block">
        <div class="settings-group-title">الوضع الخفيف (يدوي بالكامل)</div>
        <div style="font-size:12.5px;color:var(--text-secondary);line-height:1.9;margin-bottom:8px;">
          لا يشتغل وحده أبداً. لا كشف تلقائي، لا تشغيل تلقائي. اختره بحرية، وأوقفه من هنا في أي وقت.
          الحزم الخمس (الآمنة، المتوازنة، الأداء، السلاسة الفائقة، برو) كلها اختيارية ومستقلة.
        </div>
        <div class="modal-tabs-strip">
          <button type="button" class="modal-tab-btn focusable ${state.safePackMode === true ? 'is-active' : ''}" data-modal-action="toggle-light-mode">
            الوضع الخفيف: ${state.safePackMode === true ? 'مُفعّل' : 'متوقف'}
          </button>
          <button type="button" class="modal-tab-btn focusable" data-modal-action="clear-smart-favorites">
            مسح ما تعلّمت المفضلة الذكية
          </button>
        </div>
      </div>

              <div class="settings-group-block">
        <div class="modal-tabs-strip">
          <button
            type="button"
            class="modal-tab-btn focusable ${state.ultraSmoothMode !== false ? 'is-active' : ''}"
            data-modal-action="toggle-ultra-smooth"
          >
            وضع السلاسة الفائقة (Ultra Smooth): ${state.ultraSmoothMode !== false ? 'مُفعّل' : 'متوقف'}
          </button>
          <button
            type="button"
            class="modal-tab-btn focusable ${state.experimentalMode === true ? 'is-active' : ''}"
            data-modal-action="toggle-experimental-mode"
            style="background:linear-gradient(135deg,#7c3aed,#ec4899);color:#fff;"
          >
            الوضع التجريبي (Experimental): ${state.experimentalMode === true ? 'مُفعّل' : 'متوقف'}
          </button>
          <button
            type="button"
            class="modal-tab-btn focusable ${state.proMode === true ? 'is-active' : ''}"
            data-modal-action="toggle-pro-mode"
          >
            وضع برو (Pro Mode): ${state.proMode === true ? 'مُفعّل' : 'متوقف'}
          </button>
          <button
            type="button"
            class="modal-tab-btn focusable ${state.customMode === true ? 'is-active' : ''}"
            data-modal-action="toggle-custom-mode"
          >
            الوضع المخصص (Custom Mode): ${state.customMode === true ? 'مُفعّل' : 'متوقف'}
          </button>
        </div>
        ${state.customMode === true ? `
        <div class="modal-tabs-strip" style="margin-top:8px;flex-wrap:wrap;">
          <button type="button" class="modal-tab-btn focusable ${state.customShadows !== false ? 'is-active' : ''}" data-modal-action="toggle-custom-shadows">الظلال: ${state.customShadows !== false ? 'مُفعّل' : 'متوقف'}</button>
          <button type="button" class="modal-tab-btn focusable ${state.customGlow !== false ? 'is-active' : ''}" data-modal-action="toggle-custom-glow">التوهج: ${state.customGlow !== false ? 'مُفعّل' : 'متوقف'}</button>
          <button type="button" class="modal-tab-btn focusable ${state.customBlur !== false ? 'is-active' : ''}" data-modal-action="toggle-custom-blur">التمويه: ${state.customBlur !== false ? 'مُفعّل' : 'متوقف'}</button>
          <button type="button" class="modal-tab-btn focusable ${state.customMotion !== false ? 'is-active' : ''}" data-modal-action="toggle-custom-motion">الحركات: ${state.customMotion !== false ? 'مُفعّل' : 'متوقف'}</button>
          <button type="button" class="modal-tab-btn focusable ${state.customTickerFast === true ? 'is-active' : ''}" data-modal-action="toggle-custom-ticker-fast">تمرير سريع: ${state.customTickerFast === true ? 'مُفعّل' : 'متوقف'}</button>
          <button type="button" class="modal-tab-btn focusable ${state.customPerf !== false ? 'is-active' : ''}" data-modal-action="toggle-custom-perf">تحسينات الأداء: ${state.customPerf !== false ? 'مُفعّل' : 'متوقف'}</button>
        </div>` : ''}
      </div>
      <div class="settings-group-block" style="margin-top:6px;">
        <div class="settings-group-title">معمل الأداء (قياس)</div>
        <div class="modal-tabs-strip">
          <button
            type="button"
            class="modal-tab-btn focusable ${state.perfLabMode === true ? 'is-active' : ''}"
            data-modal-action="toggle-perf-lab"
            style="background:linear-gradient(135deg,#0e7490,#22d3ee);color:#fff;"
          >
            معمل الأداء: ${state.perfLabMode === true ? 'مُفعّل' : 'متوقف'}
          </button>
          ${state.perfLabMode === true ? `
          <button type="button" class="modal-tab-btn focusable ${state.perfLabHud !== false ? 'is-active' : ''}" data-modal-action="toggle-perf-lab-hud">العدّاد: ${state.perfLabHud !== false ? 'ظاهر' : 'مخفي'}</button>
          <button type="button" class="modal-tab-btn focusable" data-modal-action="reset-perf-lab" style="background:linear-gradient(135deg,#7f1d1d,#dc2626);color:#fff;">إرجاع كل شيء</button>` : ''}
        </div>
        ${state.perfLabMode === true ? `
        <div class="settings-group-title" style="margin-top:6px;">كل التأثيرات تعمل الآن. أطفئ واحداً في كل مرة، وقارن رقم «أسوأ إطار».</div>
        <div class="modal-tabs-strip" style="margin-top:8px;flex-wrap:wrap;">
          <button type="button" class="modal-tab-btn focusable ${state.labNoBlur === true ? 'is-active' : ''}" data-modal-action="toggle-lab-blur">قطع التمويه: ${state.labNoBlur === true ? 'مقطوع' : 'يعمل'}</button>
          <button type="button" class="modal-tab-btn focusable ${state.labNoShadow === true ? 'is-active' : ''}" data-modal-action="toggle-lab-shadow">قطع الظلال: ${state.labNoShadow === true ? 'مقطوع' : 'يعمل'}</button>
          <button type="button" class="modal-tab-btn focusable ${state.labNoFocusShadowAnim === true ? 'is-active' : ''}" data-modal-action="toggle-lab-focus-shadow-anim">تحريك ظل التركيز: ${state.labNoFocusShadowAnim === true ? 'متوقف' : 'يعمل'}</button>
          <button type="button" class="modal-tab-btn focusable ${state.labNoFilter === true ? 'is-active' : ''}" data-modal-action="toggle-lab-filter">الفلاتر (drop-shadow): ${state.labNoFilter === true ? 'مقطوعة' : 'تعمل'}</button>
          <button type="button" class="modal-tab-btn focusable ${state.labNoMotion === true ? 'is-active' : ''}" data-modal-action="toggle-lab-motion">الحركات (transitions): ${state.labNoMotion === true ? 'مقطوعة' : 'تعمل'}</button>
          <button type="button" class="modal-tab-btn focusable ${state.labNoAnim === true ? 'is-active' : ''}" data-modal-action="toggle-lab-anim">الشريط والوهج (animations): ${state.labNoAnim === true ? 'مقطوعة' : 'تعمل'}</button>
        </div>` : ''}
      </div>
      <div class="settings-group-block" style="margin-top:6px;">
        <div class="settings-group-title">القائمة</div>
        <div class="modal-tabs-strip">
          <button
            type="button"
            class="modal-tab-btn focusable ${state.gridListMode === true ? 'is-active' : ''}"
            data-modal-action="toggle-grid-list"
            style="background:linear-gradient(135deg,#7c3aed,#a855f7);color:#fff;"
          >
            قائمة شبكة (مثل النظام): ${state.gridListMode === true ? 'مُفعّلة' : 'متوقفة'}
          </button>
          <button
            type="button"
            class="modal-tab-btn focusable ${state.simpleListMode === true ? 'is-active' : ''}"
            data-modal-action="toggle-simple-list"
            style="background:linear-gradient(135deg,#2563eb,#3b82f6);color:#fff;"
          >
            قائمة بسيطه (Simple List): ${state.simpleListMode === true ? 'مُفعّلة' : 'متوقفة'}
          </button>
          <button
            type="button"
            class="modal-tab-btn focusable ${state.proListMode === true ? 'is-active' : ''}"
            data-modal-action="toggle-pro-list"
          >
            قائمة برو (Pro List - أصلية): ${state.proListMode === true ? 'مُفعّلة' : 'متوقفة'}
          </button>
        </div>
      </div>
    `;
  } else if (activeSec.id === 'location') {
    const selectedCountryCode = state.draftCountryCode || loc.countryCode || 'PS';
    const selectedCountryMeta = getCountryByCode(selectedCountryCode);
    const countryOptsHtml = ARAB_COUNTRIES.map(
      (c) =>
        `<option value="${c.code}" ${c.code === selectedCountryCode ? 'selected' : ''}>${escapeHtml(c.name)} (${c.cities.length} مدينة)</option>`
    ).join('');
    const cityOptsHtml = selectedCountryMeta.cities
      .map(
        (c) =>
          `<option value="${c.id}" ${c.id === loc.cityId ? 'selected' : ''}>${escapeHtml(c.name)}</option>`
      )
      .join('');

    const sourceLabel =
      loc.source === 'gps'
        ? 'تحديد دقيق من الجهاز (GPS)'
        : loc.source === 'search'
          ? 'بحث يدوي'
          : 'قائمة الدول والمدن';
    const accuracyBadge =
      typeof loc.accuracyMeters === 'number' && loc.accuracyMeters > 0
        ? ` · الدقة ±${Math.round(loc.accuracyMeters)} م`
        : '';

    const searchResults = Array.isArray(state.locationSearchResults)
      ? state.locationSearchResults
      : [];
    const resultsHtml = state.locationSearching
      ? '<div style="font-size:13px;color:var(--accent-color);padding:6px 2px;">جاري البحث عن الموقع...</div>'
      : searchResults.length > 0
        ? `<div class="settings-location-results">
            ${searchResults
              .map(
                (/** @type {any} */ r, /** @type {number} */ idx) => `
                <div class="settings-reorder-row">
                  <div style="display:flex;flex-direction:column;gap:2px;min-width:0;">
                    <span style="font-size:14px;font-weight:700;">${escapeHtml(r.cityName)} — ${escapeHtml(r.countryName)}</span>
                    <span style="font-size:12px;color:var(--text-muted);">${escapeHtml(r.admin1 || r.timeZone || '')} (${Number(r.lat).toFixed(2)}, ${Number(r.lon).toFixed(2)})</span>
                  </div>
                  <button type="button" class="settings-mini-btn is-active focusable" data-modal-action="select-searched-location" data-result-idx="${idx}">
                    اعتماد الموقع
                  </button>
                </div>
              `
              )
              .join('')}
          </div>`
        : state.locationSearchQuery && state.locationSearchDone
          ? '<div style="font-size:13px;color:var(--text-muted);padding:4px 2px;">لم يتم العثور على نتائج مطابقة — جرّب كتابة اسم المدينة بالعربية أو الإنجليزية.</div>'
          : '';

    detailBodyHtml = `
      <div class="settings-group-block">
        <div class="settings-location-summary">
          <div style="display:flex;flex-direction:column;gap:4px;">
            <div style="font-size:16px;font-weight:700;color:var(--accent-color);">
              ${escapeHtml(loc.cityName)} · ${escapeHtml(loc.countryName)}
            </div>
            <div class="settings-location-meta-row">
              <span>المصدر: ${sourceLabel}${accuracyBadge}</span>
              <span>الإحداثيات: ${Number(loc.lat).toFixed(4)}, ${Number(loc.lon).toFixed(4)}</span>
              <span>المنطقة الزمنية: ${escapeHtml(loc.timeZone || '')}</span>
            </div>
            <div class="settings-location-meta-row">
              <span>الوقت المحلي الآن: <strong style="color:var(--text-primary);">${escapeHtml(localTimeLabel)}</strong></span>
              <span>الطقس: ${cityData.weather.currentTemp}° (${cityData.weather.condition})</span>
              <span>الصلاة القادمة: ${nextPrayerInfo.prayer.name} (${nextPrayerInfo.prayer.adhan})</span>
            </div>
          </div>
          <button type="button" class="modal-tab-btn focusable" data-modal-action="refresh-live-data">
            تحديث البيانات الآن
          </button>
        </div>
      </div>

      <div class="settings-group-block">
        <div class="settings-group-title">1. اختيار البلد العربي ثم المدينة (خطوتان متسلسلتان)</div>
        <div class="settings-location-grid">
          <label class="settings-location-field">
            <span class="settings-location-field-label">الخطوة الأولى: اختر الدولة العربية</span>
            <select id="location-country-select" class="settings-select-input focusable">
              ${countryOptsHtml}
            </select>
          </label>
          <label class="settings-location-field">
            <span class="settings-location-field-label">الخطوة الثانية: اختر المدينة (${selectedCountryMeta.cities.length} مدينة)</span>
            <select id="location-city-select" class="settings-select-input focusable">
              ${cityOptsHtml}
            </select>
          </label>
        </div>
      </div>

      <div class="settings-group-block">
        <div class="settings-group-title">2. تحديد الموقع الحالي بدقة عالية عبر الجهاز</div>
        <div class="modal-tabs-strip">
          <button
            type="button"
            class="modal-tab-btn focusable is-active"
            data-modal-action="detect-device-location"
            ${state.locationDetecting ? 'disabled' : ''}
          >
            ${state.locationDetecting ? 'جاري تحديد الموقع بدقة (GPS)...' : 'تحديد الموقع الحالي بدقة عبر الجهاز (GPS)'}
          </button>
        </div>
        <div class="modal-tabs-strip" style="margin-top:8px;flex-wrap:wrap;">
          <button type="button" class="modal-tab-btn focusable" data-modal-action="open-app-info-settings">
            معلومات التطبيق (تفعيل إذن الموقع يدوياً)
          </button>
          <button type="button" class="modal-tab-btn focusable" data-modal-action="open-location-source-settings">
            خدمات الموقع في النظام
          </button>
        </div>
      </div>

      <div class="settings-group-block">
        <div class="settings-group-title">3. البحث اليدوي عن الموقع (أي مدينة أو قرية)</div>
        <div class="settings-inline-form">
          <input
            type="text"
            id="location-search-input"
            class="settings-text-input focusable"
            placeholder="اكتب اسم المدينة أو القرية (مثال: نابلس، القدس، دبي، الرياض)..."
            value="${escapeHtml(state.locationSearchQuery || '')}"
          />
          <button type="button" class="modal-tab-btn focusable is-active" data-modal-action="search-location">
            بحث عن الموقع
          </button>
        </div>
        ${resultsHtml}
      </div>
    `;
  } else if (activeSec.id === 'appearance') {
    const wallpapersHtml = wpList
      .map(
        (wp, idx) => `
      <button
        type="button"
        class="wallpaper-thumb-btn focusable ${idx === state.wallpaperIdx ? 'is-active' : ''}"
        data-modal-action="set-wallpaper"
        data-idx="${idx}"
      >
        <img src="${escapeHtml(wp.url)}" alt="${escapeHtml(wp.name)}" class="wallpaper-thumb-img" referrerpolicy="no-referrer" loading="lazy" onerror="var b=this.closest('button');if(b)b.style.display='none';" />
        <span style="font-size:13.5px;font-weight:700;">${escapeHtml(wp.name)}</span>
        <span style="font-size:11.5px;color:var(--text-muted);">${escapeHtml(wp.location || wp.source || '')}</span>
      </button>
    `
      )
      .join('');
    const dimPreset = Number(state.screenDim ?? 0);
    const rotMin = Number(state.wallpaperRotateMinutes ?? 5);
    const colorMode = state.themeColorMode === 'custom' ? 'custom' : 'adaptive';
    const customHex = state.customColorHex || '#38bdf8';
    const clockNumerals = state.clockNumerals === 'ar' ? 'ar' : 'en';
    const clockStyle = state.clockStyle || 'classic';
    const swatches = [
      { hex: '#38bdf8', name: 'سماوي' },
      { hex: '#fbbf24', name: 'ذهبي' },
      { hex: '#34d399', name: 'زمردي' },
      { hex: '#a78bfa', name: 'بنفسجي' },
      { hex: '#fb7185', name: 'وردي ياقوتي' },
      { hex: '#f97316', name: 'برتقالي' },
      { hex: '#e2e8f0', name: 'فضي' },
    ];

    detailBodyHtml = `
      <div class="settings-group-block">
        <div class="settings-group-title">الأداء والسلاسة (موصى به للتلفاز)</div>
        <div style="font-size:12.5px;color:var(--text-secondary);line-height:1.9;">
          وضع سلاسة TV يوقف الضبابية الخلفية والظلال الثقيلة في الشريط العلوي والبطاقة والشريط المتحرك
          ليبقى التنقل سريعاً بلا تعليق، مع الحفاظ الكامل على الألوان والدرجات والشفافية.
        </div>
        <div class="modal-tabs-strip">
          <button
            type="button"
            class="modal-tab-btn focusable ${state.tvSmoothMode !== false ? 'is-active' : ''}"
            data-modal-action="toggle-tv-smooth"
          >
            وضع سلاسة TV: ${state.tvSmoothMode !== false ? 'مُفعّل' : 'متوقف'}
          </button>
        </div>
      </div>

      <div class="settings-group-block">
        <div class="settings-group-title">مصادر اختيار الخلفية (من الجهاز أو مواقع الإنترنت · صور 4K نقية ومفحوصة)</div>
        <div class="modal-tabs-strip">
          <button type="button" class="modal-tab-btn focusable" data-modal-action="pick-wallpaper-file">
            اختيار صورة من الجهاز
          </button>
          <button type="button" class="modal-tab-btn focusable" data-modal-action="pick-wallpaper-folder">
            اختيار مجلد صور كامل
          </button>
          <button type="button" class="modal-tab-btn focusable" data-modal-action="fetch-wp-reddit" ${wallpaperLoading ? 'disabled' : ''}>
            جلب من Reddit
          </button>
          <button type="button" class="modal-tab-btn focusable" data-modal-action="fetch-wp-bing" ${wallpaperLoading ? 'disabled' : ''}>
            جلب من Bing 4K
          </button>
          <button type="button" class="modal-tab-btn focusable" data-modal-action="fetch-wp-wiki" ${wallpaperLoading ? 'disabled' : ''}>
            جلب من ويكيبيديا
          </button>
          <button type="button" class="modal-tab-btn focusable" data-modal-action="fetch-wp-unsplash" ${wallpaperLoading ? 'disabled' : ''}>
            جلب من Wallhaven 4K
          </button>
          <button type="button" class="modal-tab-btn focusable" data-modal-action="fetch-wp-nasa" ${wallpaperLoading ? 'disabled' : ''}>
            جلب من NASA الفضاء
          </button>
          <button type="button" class="modal-tab-btn focusable is-active" data-modal-action="fetch-wp-all" ${wallpaperLoading ? 'disabled' : ''}>
            ${wallpaperLoading ? 'جاري الفحص والجلب...' : 'جلب من جميع المواقع معاً'}
          </button>
          ${
            wpList.length > WALLPAPERS.length
              ? `<button type="button" class="modal-tab-btn focusable" data-modal-action="reset-wallpapers">استعادة الافتراضية</button>`
              : ''
          }
        </div>
        <div class="wallpaper-picker-grid">${wallpapersHtml}</div>
      </div>

      <div class="settings-group-block">
        <div class="settings-group-title">التقليب التلقائي للخلفيات (بالدقائق) وسطوع الشاشة</div>
        <div class="modal-tabs-strip">
          <button type="button" class="modal-tab-btn focusable ${rotMin === 0 ? 'is-active' : ''}" data-modal-action="set-wallpaper-rotate-min" data-min="0">
            بدون تقليب (ثابت)
          </button>
          ${[1, 3, 5, 10, 15, 30]
            .map(
              (m) => `
              <button type="button" class="modal-tab-btn focusable ${rotMin === m ? 'is-active' : ''}" data-modal-action="set-wallpaper-rotate-min" data-min="${m}">
                كل ${m === 1 ? 'دقيقة' : m === 10 ? '10 دقائق' : `${m} د`}
              </button>
            `
            )
            .join('')}
        </div>
        <div class="modal-tabs-strip">
          <button type="button" class="modal-tab-btn focusable ${dimPreset === 0 ? 'is-active' : ''}" data-modal-action="set-screen-dim" data-dim="0">
            سطوع 100%
          </button>
          <button type="button" class="modal-tab-btn focusable ${dimPreset === 0.2 ? 'is-active' : ''}" data-modal-action="set-screen-dim" data-dim="0.2">
            مريح 80%
          </button>
          <button type="button" class="modal-tab-btn focusable ${dimPreset === 0.4 ? 'is-active' : ''}" data-modal-action="set-screen-dim" data-dim="0.4">
            ليلي 60%
          </button>
        </div>
      </div>

      <div class="settings-group-block">
        <div class="settings-group-title">ألوان قائمة الإعدادات والواجهة</div>
        <div class="modal-tabs-strip">
          <button type="button" class="modal-tab-btn focusable ${colorMode === 'adaptive' ? 'is-active' : ''}" data-modal-action="set-theme-color-mode" data-mode="adaptive">
            تكيّفية تلقائياً من الخلفية
          </button>
          <button type="button" class="modal-tab-btn focusable ${colorMode === 'custom' ? 'is-active' : ''}" data-modal-action="set-theme-color-mode" data-mode="custom">
            لون محدد يدوياً
          </button>
        </div>
        ${
          colorMode === 'custom'
            ? `<div class="settings-color-row">
                ${swatches
                  .map(
                    (sw) => `
                    <button
                      type="button"
                      class="settings-color-swatch focusable ${customHex.toLowerCase() === sw.hex ? 'is-active' : ''}"
                      style="background:${sw.hex};"
                      title="${sw.name}"
                      aria-label="اختيار لون ${sw.name}"
                      data-modal-action="set-theme-color"
                      data-color-hex="${sw.hex}"
                    ></button>
                  `
                  )
                  .join('')}
                <label class="settings-color-picker-wrap">
                  <span>لون مخصص:</span>
                  <input type="color" id="custom-theme-color-picker" class="settings-color-input" value="${escapeHtml(customHex)}" />
                </label>
              </div>`
            : `<div style="font-size:12.5px;color:var(--text-secondary);">تُستخرج الألوان تلقائياً من الخلفية الحالية وتنعكس على قائمة الإعدادات والبطاقات.</div>`
        }
      </div>

      <div class="settings-group-block">
        <div class="settings-group-title">أشكال عرض الساعة ولغة الأرقام (عربي / إنجليزي)</div>
        <div class="modal-tabs-strip">
          <button type="button" class="modal-tab-btn focusable ${clockNumerals === 'en' ? 'is-active' : ''}" data-modal-action="set-clock-numerals" data-numerals="en">
            أرقام إنجليزية (12:45)
          </button>
          <button type="button" class="modal-tab-btn focusable ${clockNumerals === 'ar' ? 'is-active' : ''}" data-modal-action="set-clock-numerals" data-numerals="ar">
            أرقام عربية (١٢:٤٥)
          </button>
          <button type="button" class="modal-tab-btn focusable ${state.use24HourClock ? 'is-active' : ''}" data-modal-action="toggle-clock-format">
            ${state.use24HourClock ? 'نظام 24 ساعة' : 'نظام 12 ساعة (ص/م)'}
          </button>
        </div>
        <div class="modal-tabs-strip">
          <button type="button" class="modal-tab-btn focusable ${clockStyle === 'classic' ? 'is-active' : ''}" data-modal-action="set-clock-style" data-style="classic">
            كلاسيكية أنيقة
          </button>
          <button type="button" class="modal-tab-btn focusable ${clockStyle === 'arabic-thin' ? 'is-active' : ''}" data-modal-action="set-clock-style" data-style="arabic-thin">
            عربي رفيع أنيق
          </button>
          <button type="button" class="modal-tab-btn focusable ${clockStyle === 'digital-bold' ? 'is-active' : ''}" data-modal-action="set-clock-style" data-style="digital-bold">
            رقمي عريض عصري
          </button>
          <button type="button" class="modal-tab-btn focusable ${clockStyle === 'classic-balanced' ? 'is-active' : ''}" data-modal-action="set-clock-style" data-style="classic-balanced">
            كلاسيكي متوازن
          </button>
          <button type="button" class="modal-tab-btn focusable ${clockStyle === 'ruqaa' ? 'is-active' : ''}" data-modal-action="set-clock-style" data-style="ruqaa">
            خط الرقعة المزخرف
          </button>
          <button type="button" class="modal-tab-btn focusable ${clockStyle === 'kufi' ? 'is-active' : ''}" data-modal-action="set-clock-style" data-style="kufi">
            كوفي ريم الحديث
          </button>
          <button type="button" class="modal-tab-btn focusable ${clockStyle === 'amiri' ? 'is-active' : ''}" data-modal-action="set-clock-style" data-style="amiri">
            أميري نسخي فاخر
          </button>
          <button type="button" class="modal-tab-btn focusable ${clockStyle === 'diwani' ? 'is-active' : ''}" data-modal-action="set-clock-style" data-style="diwani">
            ثلث / ديواني مزخرف
          </button>
          <button type="button" class="modal-tab-btn focusable ${state.clockAdaptiveColor ? 'is-active' : ''}" data-modal-action="toggle-clock-adaptive-color">
            🎨 تلوين الساعة باللون التكيفي
          </button>
        </div>
        <div style="font-size:12.5px;color:var(--text-secondary);margin-top:8px;margin-bottom:6px;">اتجاه تدرج لون الساعة:</div>
        <div class="modal-tabs-strip">
          ${[
            { id: 'to-left', label: 'من اليمين لليسار' },
            { id: 'to-right', label: 'من اليسار لليمين' },
            { id: 'to-top', label: 'من الأسفل للأعلى' },
            { id: 'to-bottom', label: 'من الأعلى للأسفل' },
          ]
            .map(
              (d) => `
            <button type="button" class="modal-tab-btn focusable ${state.clockGradientDirection === d.id ? 'is-active' : ''}" data-modal-action="set-clock-gradient-direction" data-dir="${d.id}">
              ${d.label}
            </button>
          `
            )
            .join('')}
        </div>
      </div>
    `;
  } else if (activeSec.id === 'topbar') {
    const alphaPct = Math.round((state.topbarAlpha ?? 0.62) * 100);
    const scalePct = Math.round((state.topbarScale ?? 1) * 100);
    const hiddenTopIds = Array.isArray(state.hiddenTopIds) ? state.hiddenTopIds : [];
    const topOrder = Array.isArray(state.topBarOrder)
      ? state.topBarOrder
      : ['settings', 'apps', 'tools', 'wifi'];
    const toolOrder = Array.isArray(state.toolsOrder)
      ? state.toolsOrder
      : ['mushaf', 'hadith', 'radio', 'device'];

    /** @type {Record<string, string>} */
    const topLabels = {
      settings: 'الإعدادات',
      apps: 'التطبيقات',
      tools: 'الأدوات',
      wifi: 'شارة الشبكة (Wi-Fi)',
      weather: 'شارة الطقس العلوية',
      mushaf: 'أداة: المصحف',
      hadith: 'أداة: الحديث الشريف',
      radio: 'أداة: إذاعة',
      device: 'أداة: نبذة عن الجهاز',
    };

    /**
     * @param {string} id
     * @param {'top' | 'tool' | 'weather'} group
     * @param {number} idx
     * @param {number} len
     */
    const renderTopRow = (id, group, idx, len) => {
      const isVisible = !hiddenTopIds.includes(id);
      const canReorder = group !== 'weather';
      const isEssential = id === 'settings';
      return `
        <div class="settings-reorder-row">
          <span style="font-size:14px;font-weight:600;">${topLabels[id] || id}</span>
          <div class="settings-reorder-controls">
            ${
              canReorder
                ? `
              <button
                type="button"
                class="settings-mini-btn focusable"
                data-modal-action="move-top-item"
                data-group="${group}"
                data-btn-id="${id}"
                data-dir="prev"
                ${idx === 0 ? 'disabled style="opacity:0.4;"' : ''}
              >يمين ►</button>
              <button
                type="button"
                class="settings-mini-btn focusable"
                data-modal-action="move-top-item"
                data-group="${group}"
                data-btn-id="${id}"
                data-dir="next"
                ${idx === len - 1 ? 'disabled style="opacity:0.4;"' : ''}
              >◄ يسار</button>
            `
                : ''
            }
            ${
              isEssential
                ? `<span class="settings-mini-btn is-active" style="opacity:0.85;">أساسي (ظاهر)</span>`
                : `<button
                    type="button"
                    class="settings-mini-btn focusable ${isVisible ? 'is-active' : ''}"
                    data-modal-action="toggle-top-visibility"
                    data-btn-id="${id}"
                  >${isVisible ? 'ظاهر' : 'مخفي'}</button>`
            }
          </div>
        </div>
      `;
    };

    detailBodyHtml = `
      <div class="settings-group-block">
        <div class="settings-group-title">الشفافية والحجم الآمن لأزرار الشريط (${alphaPct}% عتامة · ${scalePct}% حجم)</div>
        <div class="modal-tabs-strip">
          <button type="button" class="modal-tab-btn focusable" data-modal-action="topbar-alpha-down">
            شفافية أعلى (-)
          </button>
          <button type="button" class="modal-tab-btn focusable" data-modal-action="topbar-alpha-up">
            عتامة أعلى (+)
          </button>
          <button type="button" class="modal-tab-btn focusable ${alphaPct <= 30 ? 'is-active' : ''}" data-modal-action="topbar-alpha-set" data-alpha="0.25">
            زجاجي 25%
          </button>
          <button type="button" class="modal-tab-btn focusable ${alphaPct > 45 && alphaPct <= 70 ? 'is-active' : ''}" data-modal-action="topbar-alpha-set" data-alpha="0.62">
            قياسي 62%
          </button>
          <button type="button" class="modal-tab-btn focusable ${alphaPct >= 80 ? 'is-active' : ''}" data-modal-action="topbar-alpha-set" data-alpha="0.85">
            واضح 85%
          </button>
        </div>
        <div class="modal-tabs-strip">
          <button type="button" class="modal-tab-btn focusable" data-modal-action="topbar-scale-down">
            تصغير الحجم (-)
          </button>
          <button type="button" class="modal-tab-btn focusable ${scalePct === 100 ? 'is-active' : ''}" data-modal-action="topbar-scale-reset">
            الحجم الطبيعي (100%)
          </button>
          <button type="button" class="modal-tab-btn focusable" data-modal-action="topbar-scale-up">
            تكبير الحجم (+) · حد أقصى 115%
          </button>
        </div>
      </div>

      <div class="settings-group-block">
        <div class="settings-group-title">الشكل الدائري، حالة الأدوات، وتبديل الجهة</div>
        <div class="modal-tabs-strip">
          <button type="button" class="modal-tab-btn focusable ${state.topbarCircularMode ? 'is-active' : ''}" data-modal-action="toggle-topbar-circular">
            أزرار دائرية (تتسع عند التمرير): ${state.topbarCircularMode ? 'مُفعّل' : 'متوقف'}
          </button>
          <button type="button" class="modal-tab-btn focusable ${state.toolsPinnedOpen ? 'is-active' : ''}" data-modal-action="toggle-tools-pinned">
            أزرار الأدوات: ${state.toolsPinnedOpen ? 'منبثقة دائماً' : 'مُجمّعة في الأدوات'}
          </button>
          <button type="button" class="modal-tab-btn focusable ${state.topbarSwappedSides ? 'is-active' : ''}" data-modal-action="toggle-topbar-swap-sides">
            تبديل الجهتين (يمين ↔ يسار): ${state.topbarSwappedSides ? 'مُبدّل' : 'قياسي'}
          </button>
          <button type="button" class="modal-tab-btn focusable ${state.use24HourClock ? 'is-active' : ''}" data-modal-action="toggle-clock-format">
            الساعة: ${state.use24HourClock ? '24 ساعة' : '12 ساعة'}
          </button>
        </div>
      </div>

      <div class="settings-group-block">
        <div class="settings-group-title">ترتيب الأزرار وإظهارها أو إخفاؤها بشكل منفرد</div>
        <div class="settings-reorder-list">
          ${topOrder.map((/** @type {string} */ id, /** @type {number} */ idx) => renderTopRow(id, 'top', idx, topOrder.length)).join('')}
          ${renderTopRow('weather', 'weather', 0, 1)}
          ${toolOrder.map((/** @type {string} */ id, /** @type {number} */ idx) => renderTopRow(id, 'tool', idx, toolOrder.length)).join('')}
        </div>
      </div>
    `;
  } else if (activeSec.id === 'card') {
    const rotSec = Number(state.cardRotateSeconds || 10);
    const cardScalePct = Math.round((state.cardScale ?? 1) * 100);
    const cardAlphaPct = Math.round((state.cardAlpha ?? 0.78) * 100);
    const cardGlowPct = Math.round((state.cardGlow ?? 0.6) * 100);
    const cardLightPct = Math.round((state.cardLight ?? 1) * 100);
    const cardFramePx = Number(state.cardFrame ?? 1.3);
    const notesList = Array.isArray(state.notesTasks) ? state.notesTasks : [];
    const sortedBirthdays = getUpcomingBirthdays(state.birthdays || [], loc.timeZone);
    const selectedSources = state.selectedNewsSources || {};
    const dayOpts = Array.from({ length: 31 }, (_, i) => i + 1)
      .map((d) => `<option value="${d}" ${Number(state.draftBdDay || 1) === d ? 'selected' : ''}>${d}</option>`)
      .join('');
    const monthOpts = AR_GREG_MONTHS.map(
      (mName, i) => `<option value="${i + 1}" ${Number(state.draftBdMonth || 1) === i + 1 ? 'selected' : ''}>${mName}</option>`
    ).join('');

    const reorderTabsHtml = allTabKeys
      .map((/** @type {string} */ tKey, /** @type {number} */ idx) => {
        const isShown = enabledTabs.includes(tKey);
        return `
          <div class="settings-reorder-row">
            <div style="display:flex;align-items:center;gap:8px;min-width:0;">
              <span style="font-size:14px;font-weight:600;">${TAB_LABELS[tKey] || tKey}</span>
              ${
                tKey === 'notes'
                  ? `<button type="button" class="settings-mini-btn is-active focusable" data-modal-action="toggle-add-note-form">+ إضافة مذكرة/مهمة</button>`
                  : tKey === 'birthdays'
                    ? `<button type="button" class="settings-mini-btn is-active focusable" data-modal-action="toggle-add-birthday-form">+ إضافة مناسبة / ذكرى رحيل</button>`
                    : ''
              }
            </div>
            <div class="settings-reorder-controls">
              <button
                type="button"
                class="settings-mini-btn focusable"
                data-modal-action="move-card-tab"
                data-tab-key="${tKey}"
                data-dir="prev"
                ${idx === 0 ? 'disabled style="opacity:0.4;"' : ''}
              >أعلى ▲</button>
              <button
                type="button"
                class="settings-mini-btn focusable"
                data-modal-action="move-card-tab"
                data-tab-key="${tKey}"
                data-dir="next"
                ${idx === allTabKeys.length - 1 ? 'disabled style="opacity:0.4;"' : ''}
              >▼ أسفل</button>
              <button
                type="button"
                class="settings-mini-btn focusable ${isShown ? 'is-active' : ''}"
                data-modal-action="toggle-card-tab"
                data-tab-key="${tKey}"
              >${isShown ? 'ظاهر' : 'مخفي'}</button>
            </div>
          </div>
        `;
      })
      .join('');

    /**
     * @param {'worldNews' | 'localNews' | 'techNews'} group
     * @param {string} title
     */
    const renderSourceGroup = (group, title) => {
      const catalog = NEWS_SOURCES_CATALOG[group] || [];
      const activeIds = Array.isArray(selectedSources[group]) ? selectedSources[group] : [];
      return `
        <div style="display:flex;flex-direction:column;gap:6px;">
          <div style="font-size:13px;color:var(--text-secondary);font-weight:600;">${title}</div>
          <div class="modal-tabs-strip">
            ${catalog
              .map(
                (src) => `
                <button
                  type="button"
                  class="modal-tab-btn focusable ${activeIds.includes(src.id) ? 'is-active' : ''}"
                  data-modal-action="toggle-news-source"
                  data-group="${group}"
                  data-source-id="${src.id}"
                >
                  ${src.id === 'city_local' ? `أخبار ${escapeHtml(loc.cityName)}` : src.name}
                </button>
              `
              )
              .join('')}
          </div>
        </div>
      `;
    };

    const effectiveAlphaPct = state.cardNoBlur ? 0 : cardAlphaPct;
    const transparencyPct = 100 - effectiveAlphaPct;

    detailBodyHtml = `
      <div class="settings-group-block">
        <div class="settings-group-title">حركة الرموز (أيقونة الطقس)</div>
        <div style="font-size:12.5px;color:var(--text-secondary);line-height:1.9;margin-bottom:8px;">
          أوقف حركة الأيقونة في أي شاشة بحسب رغبتك.
        </div>
        <div class="modal-tabs-strip">
          <button type="button" class="modal-tab-btn focusable ${state.iconMotionHome !== false ? 'is-active' : ''}" data-modal-action="toggle-icon-motion-home">
            الشاشة الرئيسية: ${state.iconMotionHome !== false ? 'مُفعّلة' : 'متوقفة'}
          </button>
          <button type="button" class="modal-tab-btn focusable ${state.iconMotionCard !== false ? 'is-active' : ''}" data-modal-action="toggle-icon-motion-card">
            البطاقة: ${state.iconMotionCard !== false ? 'مُفعّلة' : 'متوقفة'}
          </button>
          <button type="button" class="modal-tab-btn focusable ${state.iconMotionSs !== false ? 'is-active' : ''}" data-modal-action="toggle-icon-motion-ss">
            شاشة التوقف: ${state.iconMotionSs !== false ? 'مُفعّلة' : 'متوقفة'}
          </button>
        </div>
      </div>

      <div class="settings-group-block">
        <div style="display:flex;align-items:center;justify-content:space-between;gap:10px;flex-wrap:wrap;">
          <div class="settings-group-title">إطار البطاقة والوهج والإضاءة</div>
          <div class="settings-counter-pill">
            الإطار: ظاهر · سمك ${cardFramePx.toFixed(1)}px · ${cardGlowPct === 0 ? 'بدون وهج' : `الوهج: ${cardGlowPct}%`} · الإضاءة: ${cardLightPct}%
          </div>
        </div>
        <div class="onboarding-hint" style="margin-bottom:6px;">
          تتحكّم هذه الأزرار في نحف وسمك إطار بطاقة المعلومات، وفي وهجه المحيط، وفي سطوع خلفيتها الزجاجية — دون أي تغيير في الشفافية أو الألوان.
        </div>
        <div class="modal-tabs-strip">
          <button type="button" class="modal-tab-btn focusable" data-modal-action="card-frame-down">إطار أنحف (-0.3px)</button>
          <button type="button" class="modal-tab-btn focusable" data-modal-action="card-frame-up">إطار أسمك (+0.3px)</button>
          <button type="button" class="modal-tab-btn focusable ${Math.abs(cardFramePx - 1.3) < 0.05 ? 'is-active' : ''}" data-modal-action="card-frame-reset">السمك الطبيعي (1.3px)</button>
        </div>
        <div class="modal-tabs-strip">
          <button type="button" class="modal-tab-btn focusable" data-modal-action="card-glow-down">تقليل الوهج (-15%)</button>
          <button type="button" class="modal-tab-btn focusable" data-modal-action="card-glow-up">زيادة الوهج (+15%)</button>
          <button type="button" class="modal-tab-btn focusable ${cardGlowPct >= 55 && cardGlowPct <= 65 ? 'is-active' : ''}" data-modal-action="card-glow-reset">الوهج الطبيعي (60%)</button>
        </div>
        <div class="modal-tabs-strip">
          <button type="button" class="modal-tab-btn focusable" data-modal-action="card-light-down">تقليل الإضاءة (-10%)</button>
          <button type="button" class="modal-tab-btn focusable" data-modal-action="card-light-up">زيادة الإضاءة (+10%)</button>
          <button type="button" class="modal-tab-btn focusable ${cardLightPct === 100 ? 'is-active' : ''}" data-modal-action="card-light-reset">الإضاءة الطبيعية (100%)</button>
        </div>
      </div>

      <div class="settings-group-block">
        <div class="settings-group-title">عرض البطاقة وموقعها في الشاشة الرئيسية</div>
        <div class="modal-tabs-strip">
          <button type="button" class="modal-tab-btn focusable ${state.showMainCard !== false ? 'is-active' : ''}" data-modal-action="toggle-main-card">
            حالة البطاقة: ${state.showMainCard !== false ? 'ظاهرة' : 'مخفية بالكامل'}
          </button>
          <button type="button" class="modal-tab-btn focusable ${state.swapCenterStage ? 'is-active' : ''}" data-modal-action="toggle-center-swap">
            تبديل الساعة مكان البطاقة: ${state.swapCenterStage ? 'مُبدّل (الساعة يمين)' : 'قياسي (البطاقة يمين)'}
          </button>
        </div>
      </div>

      <div class="settings-group-block">
        <div style="display:flex;align-items:center;justify-content:space-between;gap:10px;flex-wrap:wrap;">
          <div class="settings-group-title">حجم البطاقة والشفافية (${cardScalePct}% حجم)</div>
          <div class="settings-counter-pill" id="card-opacity-counter">
            ${
              state.cardNoBlur
                ? 'الشفافية: 100% · العتامة: 0% (بدون ضبابية)'
                : `العتامة: ${effectiveAlphaPct}% · الشفافية: ${transparencyPct}%`
            }
          </div>
        </div>
        <div class="modal-tabs-strip">
          <button type="button" class="modal-tab-btn focusable" data-modal-action="card-scale-down">تصغير البطاقة (-)</button>
          <button type="button" class="modal-tab-btn focusable ${cardScalePct === 100 ? 'is-active' : ''}" data-modal-action="card-scale-reset">الحجم الطبيعي (100%)</button>
          <button type="button" class="modal-tab-btn focusable" data-modal-action="card-scale-up">تكبير البطاقة (+) · حد 112%</button>
        </div>
        <div class="modal-tabs-strip">
          <button type="button" class="modal-tab-btn focusable" data-modal-action="card-alpha-down">شفافية أعلى (-10%)</button>
          <button type="button" class="modal-tab-btn focusable" data-modal-action="card-alpha-up">عتامة أعلى (+10%)</button>
          <button type="button" class="modal-tab-btn focusable ${!state.cardNoBlur && cardAlphaPct <= 45 ? 'is-active' : ''}" data-modal-action="card-alpha-set" data-alpha="0.38">زجاجي 38%</button>
          <button type="button" class="modal-tab-btn focusable ${!state.cardNoBlur && cardAlphaPct >= 70 && cardAlphaPct <= 82 ? 'is-active' : ''}" data-modal-action="card-alpha-set" data-alpha="0.78">قياسي 78%</button>
          <button type="button" class="modal-tab-btn focusable ${!state.cardNoBlur && cardAlphaPct >= 88 ? 'is-active' : ''}" data-modal-action="card-alpha-set" data-alpha="0.92">واضح 92%</button>
          <button type="button" class="modal-tab-btn focusable ${state.cardNoBlur ? 'is-active' : ''}" data-modal-action="toggle-card-noblur">
            شفافية كاملة بدون ضبابية (الإطارات والكتابة فقط): ${state.cardNoBlur ? 'مُفعّل' : 'متوقف'}
          </button>
        </div>
      </div>

      <div class="settings-group-block">
        <div class="settings-group-title">التقليب التلقائي واختيار وقت التبديل</div>
        <div class="modal-tabs-strip">
          <button type="button" class="modal-tab-btn focusable ${state.autoRotate ? 'is-active' : ''}" data-modal-action="toggle-autorotate">
            التقليب التلقائي: ${state.autoRotate ? 'مُفعّل' : 'متوقف'}
          </button>
          ${[5, 8, 10, 15, 20, 30]
            .map(
              (sec) => `
              <button type="button" class="modal-tab-btn focusable ${rotSec === sec ? 'is-active' : ''}" data-modal-action="set-card-duration" data-sec="${sec}">
                كل ${sec} ث
              </button>
            `
            )
            .join('')}
        </div>
      </div>

      <div class="settings-group-block">
        <div class="settings-group-title">المذكرة والمهام وأعياد الميلاد وذكريات الرحيل</div>
        <div class="modal-tabs-strip">
          <button type="button" class="modal-tab-btn focusable ${state.showAddNoteForm ? 'is-active' : ''}" data-modal-action="toggle-add-note-form">
            + إضافة مذكرة أو مهمة جديدة (${notesList.length})
          </button>
          <button type="button" class="modal-tab-btn focusable" data-modal-action="open-target-modal" data-target="notes">
            إدارة المهام والمذكرات
          </button>
          <button type="button" class="modal-tab-btn focusable ${state.showAddBirthdayForm ? 'is-active' : ''}" data-modal-action="toggle-add-birthday-form">
            + إضافة عيد ميلاد / ذكرى رحيل (${sortedBirthdays.length})
          </button>
          <button type="button" class="modal-tab-btn focusable" data-modal-action="open-target-modal" data-target="birthdays">
            عرض وإدارة التذكيرات
          </button>
        </div>

        ${
          state.showAddNoteForm
            ? `<div class="settings-inline-form">
                <input
                  type="text"
                  id="settings-note-input"
                  class="settings-text-input"
                  placeholder="أدخل نص المذكرة أو المهمة..."
                  value="${escapeHtml(state.draftNoteText || '')}"
                />
                <select id="settings-note-kind" class="settings-select-input">
                  <option value="مهمة" ${state.draftNoteKind !== 'مذكرة' ? 'selected' : ''}>مهمة</option>
                  <option value="مذكرة" ${state.draftNoteKind === 'مذكرة' ? 'selected' : ''}>مذكرة</option>
                </select>
                <button type="button" class="modal-tab-btn focusable is-active" data-modal-action="save-new-note" data-form-prefix="settings">
                  حفظ الإضافة
                </button>
              </div>`
            : ''
        }

        ${
          state.showAddBirthdayForm
            ? `<div class="settings-inline-form" style="flex-wrap:wrap;">
                <select id="settings-bd-type" class="settings-select-input">
                  <option value="birthday" ${state.draftBdType !== 'memorial' ? 'selected' : ''}>🎂 عيد ميلاد</option>
                  <option value="memorial" ${state.draftBdType === 'memorial' ? 'selected' : ''}>🕯️ تاريخ وفاة / ذكرى رحيل</option>
                </select>
                <input
                  type="text"
                  id="settings-bd-name"
                  class="settings-text-input"
                  placeholder="الاسم أو المناسبة..."
                  value="${escapeHtml(state.draftBdName || '')}"
                />
                <select id="settings-bd-day" class="settings-select-input">${dayOpts}</select>
                <select id="settings-bd-month" class="settings-select-input">${monthOpts}</select>
                <input
                  type="number"
                  id="settings-bd-year"
                  class="settings-text-input"
                  style="max-width:110px;"
                  min="1900"
                  max="2100"
                  placeholder="السنة (اختياري)"
                  value="${escapeHtml(state.draftBdYear || '')}"
                />
                <button type="button" class="modal-tab-btn focusable is-active" data-modal-action="save-new-birthday" data-form-prefix="settings">
                  حفظ المناسبة
                </button>
              </div>`
            : ''
        }

        ${
          sortedBirthdays.length > 0
            ? `<div style="font-size:13px;color:${sortedBirthdays[0].type === 'memorial' ? 'var(--text-secondary)' : 'var(--accent-color)'};">
                ${sortedBirthdays[0].type === 'memorial' ? '🕯️ أقرب ذكرى رحيل:' : '🎂 أقرب مناسبة:'} ${escapeHtml(sortedBirthdays[0].displayTitle || sortedBirthdays[0].name)} (${sortedBirthdays[0].dateLabel} · ${sortedBirthdays[0].countdownLabel})
              </div>`
            : ''
        }
      </div>

      <div class="settings-group-block">
        <div class="settings-group-title">إظهار وإخفاء وإعادة ترتيب جميع التبويبات</div>
        <div class="settings-reorder-list">${reorderTabsHtml}</div>
      </div>

      <div class="settings-group-block">
        <div class="settings-group-title">مصادر الأخبار المختارة لتبويبات الأخبار</div>
        ${renderSourceGroup('worldNews', 'مصادر الأخبار العالمية')}
        ${renderSourceGroup('localNews', `مصادر الأخبار المحلية (مرتبطة بـ ${escapeHtml(loc.cityName)} · ${escapeHtml(loc.countryName)})`)}
        ${renderSourceGroup('techNews', 'مصادر الأخبار التقنية')}
      </div>

      <div class="settings-group-block">
        <div style="display:flex;align-items:center;justify-content:space-between;gap:10px;flex-wrap:wrap;">
          <div class="settings-group-title">الفريق المفضل والرياضة (المحلي والدولي)</div>
          <div class="settings-counter-pill">المختار: ${escapeHtml(state.favoriteTeam || 'ريال مدريد')}</div>
        </div>

        <div style="font-size:12.5px;color:var(--text-secondary);margin-top:6px;">1. المنتخب المحلي والأندية المحلية (مرتبطة بـ ${escapeHtml(loc.countryName)}):</div>
        <div class="modal-tabs-strip">
          ${(() => {
            const localSports = LOCAL_SPORTS_TEAMS_BY_COUNTRY[loc.countryCode] || LOCAL_SPORTS_TEAMS_BY_COUNTRY.PS;
            const teamsList = [localSports.national.name, ...localSports.clubs];
            return teamsList
              .map(
                (team) => `
                <button
                  type="button"
                  class="modal-tab-btn focusable ${state.favoriteTeam === team ? 'is-active' : ''}"
                  data-modal-action="set-fav-team"
                  data-team="${escapeHtml(team)}"
                >
                  ${team === localSports.national.name ? '⭐ ' : ''}${escapeHtml(team)}
                </button>
              `
              )
              .join('');
          })()}
        </div>

        <div style="font-size:12.5px;color:var(--text-secondary);margin-top:8px;">2. أشهر الأندية العالمية:</div>
        <div class="modal-tabs-strip">
          ${INTERNATIONAL_CLUBS.map(
            (team) => `
            <button
              type="button"
              class="modal-tab-btn focusable ${state.favoriteTeam === team ? 'is-active' : ''}"
              data-modal-action="set-fav-team"
              data-team="${escapeHtml(team)}"
            >
              ${escapeHtml(team)}
            </button>
          `
          ).join('')}
        </div>

        <div style="font-size:12.5px;color:var(--text-secondary);margin-top:8px;">3. منتخبات كأس العالم الشهيرة:</div>
        <div class="modal-tabs-strip">
          ${WORLD_CUP_TEAMS.map(
            (team) => `
            <button
              type="button"
              class="modal-tab-btn focusable ${state.favoriteTeam === team ? 'is-active' : ''}"
              data-modal-action="set-fav-team"
              data-team="${escapeHtml(team)}"
            >
              ${escapeHtml(team)}
            </button>
          `
          ).join('')}
        </div>

        <div style="font-size:12.5px;color:var(--text-secondary);margin-top:8px;">4. الدوريات والبطولات العالمية والمحلية:</div>
        <div class="modal-tabs-strip">
          ${FAMOUS_LEAGUES_CATALOG.map(
            (lg) => `
            <button
              type="button"
              class="modal-tab-btn focusable ${lg.id === state.leagueId ? 'is-active' : ''}"
              data-modal-action="set-league-pref"
              data-league="${lg.id}"
            >
              ${escapeHtml(lg.name)} (${escapeHtml(lg.country)})
            </button>
          `
          ).join('')}
        </div>

        <div style="font-size:13px;font-weight:700;color:var(--text-primary);margin-top:12px;">ملف وبيانات الفريق المفضل المختار (${escapeHtml(state.favoriteTeam || 'ريال مدريد')}):</div>
        ${renderTeamSpotlightCard(state.favoriteTeam || 'ريال مدريد', loc.countryCode)}
      </div>
      <div class="settings-group-block">
        <div class="settings-group-title">بطاقة الصور (تجربة)</div>
        <div style="font-size:12.5px;color:var(--text-secondary);line-height:1.9;margin-bottom:8px;">
          وضع عرض: إيقاف / تبديل (صور مكان المعلومات).
        </div>
        <div style="font-size:13px;font-weight:600;margin-bottom:4px;">الشاشة الرئيسية</div>
        <div class="modal-tabs-strip">
          <button type="button" class="modal-tab-btn focusable ${state.photoCardModeHome === 'off' ? 'is-active' : ''}" data-modal-action="set-photo-mode-home" data-mode="off">إيقاف</button>
          <button type="button" class="modal-tab-btn focusable ${state.photoCardModeHome === 'replace' ? 'is-active' : ''}" data-modal-action="set-photo-mode-home" data-mode="replace">تبديل</button>
        </div>
        <div style="font-size:13px;font-weight:600;margin:8px 0 4px;">شاشة التوقف</div>
        <div class="modal-tabs-strip">
          <button type="button" class="modal-tab-btn focusable ${state.photoCardModeSs === 'off' ? 'is-active' : ''}" data-modal-action="set-photo-mode-ss" data-mode="off">إيقاف</button>
          <button type="button" class="modal-tab-btn focusable ${state.photoCardModeSs === 'replace' ? 'is-active' : ''}" data-modal-action="set-photo-mode-ss" data-mode="replace">تبديل</button>
        </div>
        <div style="font-size:13px;font-weight:600;margin:8px 0 4px;">وقت التبديل</div>
        <div class="modal-tabs-strip">
          ${[2,3,5,8,10,15,30,60].map((s) => `<button type="button" class="modal-tab-btn focusable ${Number(state.photoCardIntervalSec) === s ? 'is-active' : ''}" data-modal-action="set-photo-interval" data-sec="${s}">${s < 60 ? s + ' ث' : '1 د'}</button>`).join('')}
        </div>
        <div class="modal-tabs-strip" style="margin-top:8px;">
          <button type="button" class="modal-tab-btn focusable ${state.photoCardShowDots !== false ? 'is-active' : ''}" data-modal-action="toggle-photo-dots">النقاط: ${state.photoCardShowDots !== false ? 'ظاهر' : 'مخفي'}</button>
          <button type="button" class="modal-tab-btn focusable ${state.photoCardShowProgress !== false ? 'is-active' : ''}" data-modal-action="toggle-photo-progress">التقدم: ${state.photoCardShowProgress !== false ? 'ظاهر' : 'مخفي'}</button>
        </div>
        <div style="font-size:13px;font-weight:600;margin:8px 0 4px;">انتقال الصور</div>
        <div class="modal-tabs-strip">
          <button type="button" class="modal-tab-btn focusable ${state.photoCardTransition === 'fade' ? 'is-active' : ''}" data-modal-action="set-photo-transition" data-transition="fade">تلاشي</button>
          <button type="button" class="modal-tab-btn focusable ${state.photoCardTransition === 'slide' ? 'is-active' : ''}" data-modal-action="set-photo-transition" data-transition="slide">انزلاق</button>
          <button type="button" class="modal-tab-btn focusable ${state.photoCardTransition === 'zoom' ? 'is-active' : ''}" data-modal-action="set-photo-transition" data-transition="zoom">تكبير</button>
          <button type="button" class="modal-tab-btn focusable ${state.photoCardTransition === 'none' ? 'is-active' : ''}" data-modal-action="set-photo-transition" data-transition="none">بلا حركة</button>
        </div>
        <div style="font-size:13px;font-weight:600;margin:8px 0 4px;">مصادر جلب الصور</div>
        <div class="modal-tabs-strip" style="margin-bottom:8px;">
          <button type="button" class="modal-tab-btn focusable" data-modal-action="fetch-card-reddit" ${wallpaperLoading ? 'disabled' : ''}>Reddit</button>
          <button type="button" class="modal-tab-btn focusable" data-modal-action="fetch-card-bing" ${wallpaperLoading ? 'disabled' : ''}>Bing</button>
          <button type="button" class="modal-tab-btn focusable" data-modal-action="fetch-card-wiki" ${wallpaperLoading ? 'disabled' : ''}>Wikipedia</button>
          <button type="button" class="modal-tab-btn focusable" data-modal-action="fetch-card-unsplash" ${wallpaperLoading ? 'disabled' : ''}>Unsplash</button>
          <button type="button" class="modal-tab-btn focusable" data-modal-action="fetch-card-nasa" ${wallpaperLoading ? 'disabled' : ''}>NASA</button>
          <button type="button" class="modal-tab-btn focusable is-active" data-modal-action="fetch-card-all" ${wallpaperLoading ? 'disabled' : ''}>${wallpaperLoading ? 'جاري الفحص...' : 'جلب من جميع'}</button>
        </div>
        <div style="font-size:13px;font-weight:600;margin:8px 0 4px;">ملاءمة الصورة</div>
        <div class="modal-tabs-strip" style="margin-bottom:8px;">
          <button type="button" class="modal-tab-btn focusable ${state.photoCardFit === 'cover' ? 'is-active' : ''}" data-modal-action="set-photo-fit" data-fit="cover">ملء</button>
          <button type="button" class="modal-tab-btn focusable ${state.photoCardFit === 'contain' ? 'is-active' : ''}" data-modal-action="set-photo-fit" data-fit="contain">احتواء</button>
        </div>
        <div style="font-size:13px;font-weight:600;margin:8px 0 4px;">صور البطاقة</div>
        <div style="display:flex;gap:6px;margin-bottom:6px;">
          <input id="photo-card-url-input" type="text" placeholder="https://... أو /صورة.jpg" style="flex:1;min-width:0;padding:6px 8px;border-radius:8px;border:1px solid var(--border);background:var(--surface);color:var(--text-primary);" />
          <button type="button" class="modal-tab-btn focusable" data-modal-action="add-photo-url">إضافة</button>
        </div>
        <div class="modal-tabs-strip" style="margin-bottom:8px;">
          <button type="button" class="modal-tab-btn focusable" data-modal-action="add-photo-urls-bulk">إضافة عدة روابط</button>
          <button type="button" class="modal-tab-btn focusable" data-modal-action="add-photo-files">اختيار ملفات</button>
          <button type="button" class="modal-tab-btn focusable" data-modal-action="reset-photo-images">استعادة تجربة</button>
        </div>
        <div style="max-height:110px;overflow:auto;font-size:12px;">
          ${(Array.isArray(state.photoCardImages) ? state.photoCardImages : []).map((u, i) => `
            <div style="display:flex;align-items:center;gap:6px;padding:4px 0;border-bottom:1px solid var(--border);">
              <span style="flex:1;min-width:0;overflow:hidden;text-overflow:ellipsis;white-space:nowrap;">${escapeHtml(String(u))}</span>
              <button type="button" class="settings-mini-btn focusable" data-modal-action="remove-photo-image" data-index="${i}">حذف</button>
            </div>
          `).join('') || '<div style="color:var(--text-secondary);">لا توجد صور</div>'}
        </div>
      </div>
    `;

  } else if (activeSec.id === 'modals') {
    const veilMode = state.modalVeilMode || 'balanced';
    const modalAutoRotate = state.modalAutoRotate !== false;
    const modalRotSec = Number(state.modalRotateSeconds || 12);
    const reorderModalsHtml = modalOrder
      .map((/** @type {string} */ mId, /** @type {number} */ idx) => {
        const isVisible = !hiddenModalIds.includes(mId);
        return `
          <div class="settings-reorder-row">
            <span style="font-size:14px;font-weight:700;">${idx + 1}. ${MODAL_WINDOW_LABELS[mId] || mId}</span>
            <div class="settings-reorder-controls">
              <button type="button" class="settings-mini-btn focusable" data-modal-action="move-modal-window" data-modal-id="${mId}" data-dir="prev" ${idx === 0 ? 'disabled' : ''}>▲</button>
              <button type="button" class="settings-mini-btn focusable" data-modal-action="move-modal-window" data-modal-id="${mId}" data-dir="next" ${idx === modalOrder.length - 1 ? 'disabled' : ''}>▼</button>
              <button type="button" class="settings-mini-btn focusable ${isVisible ? 'is-active' : ''}" data-modal-action="toggle-modal-visibility" data-modal-id="${mId}">
                ${isVisible ? 'ظاهرة' : 'مخفية'}
              </button>
              <button type="button" class="settings-mini-btn focusable" data-modal-action="open-target-modal" data-target="${mId}" ${isVisible ? '' : 'disabled'}>
                معاينة
              </button>
            </div>
          </div>
        `;
      })
      .join('');

    detailBodyHtml = `
      <div class="settings-group-block">
        <div class="settings-group-title">التقليب التلقائي لنوافذ التوسعة عند فتحها (${modalAutoRotate ? `كل ${modalRotSec} ثانية` : 'متوقف'})</div>
        <div class="modal-tabs-strip">
          <button type="button" class="modal-tab-btn focusable ${modalAutoRotate ? 'is-active' : ''}" data-modal-action="toggle-modal-autorotate">
            التقليب التلقائي: ${modalAutoRotate ? 'مُفعّل (افتراضي)' : 'متوقف'}
          </button>
          ${[5, 8, 10, 12, 15, 20, 30]
            .map(
              (sec) => `
              <button type="button" class="modal-tab-btn focusable ${modalRotSec === sec ? 'is-active' : ''}" data-modal-action="set-modal-rotate-sec" data-sec="${sec}">
                كل ${sec} ث
              </button>
            `
            )
            .join('')}
        </div>
      </div>

      <div class="settings-group-block">
        <div class="settings-group-title">تعتيم الخلفية وتلميحات التحكم في نوافذ التوسعة</div>
        <div class="modal-tabs-strip">
          <button type="button" class="modal-tab-btn focusable ${veilMode === 'light' ? 'is-active' : ''}" data-modal-action="set-modal-veil" data-veil="light">
            خلفية خفيفة 50%
          </button>
          <button type="button" class="modal-tab-btn focusable ${veilMode === 'balanced' ? 'is-active' : ''}" data-modal-action="set-modal-veil" data-veil="balanced">
            متوازنة 68%
          </button>
          <button type="button" class="modal-tab-btn focusable ${veilMode === 'deep' ? 'is-active' : ''}" data-modal-action="set-modal-veil" data-veil="deep">
            داكنة 82%
          </button>
          <button type="button" class="modal-tab-btn focusable ${showHints ? 'is-active' : ''}" data-modal-action="toggle-nav-hints">
            تلميحات الريموت: ${showHints ? 'ظاهرة' : 'مخفية'}
          </button>
        </div>
      </div>

      <div class="settings-group-block">
        <div class="settings-group-title">فتح ومعاينة نوافذ التوسعة المفعّلة (حسب الترتيب)</div>
        <div class="modal-tabs-strip">
          ${visibleModalIds
            .map(
              (/** @type {string} */ mId) => `
              <button type="button" class="modal-tab-btn focusable" data-modal-action="open-target-modal" data-target="${mId}">
                ${MODAL_WINDOW_LABELS[mId] || mId}
              </button>
            `
            )
            .join('')}
        </div>
      </div>

      <div class="settings-group-block">
        <div class="settings-group-title">إعادة ترتيب وإظهار وإخفاء كل نافذة توسعة</div>
        <div class="settings-reorder-list">${reorderModalsHtml}</div>
      </div>
    `;
  } else if (activeSec.id === 'dock') {
    const dockScalePct = Math.round(Number(state.dockScale ?? 1) * 100);
    const dockFocusPct = Math.round(Number(state.dockFocusScale ?? 1.08) * 100);
    const dockGlowVal = Number(state.dockGlow ?? 0.45);
    const dockGlowPct = Math.round(dockGlowVal * 100);
    const dockGlowColorMode = ['app', 'custom'].includes(state.dockGlowColorMode)
      ? state.dockGlowColorMode
      : 'adaptive';
    const dockGlowColorHex = state.dockGlowColorHex || '#38bdf8';
    const dockBgAlpha = Math.min(1, Math.max(0, Number(state.dockBgAlpha ?? 0)));
    const dockBgPct = Math.round(dockBgAlpha * 100);
    const dockRoundness = Math.round(Number(state.dockRoundness ?? 25));
    const dockShape = state.dockShape || 'custom';

    const dockGlowSwatches = [
      { hex: '#38bdf8', name: 'سماوي' },
      { hex: '#fbbf24', name: 'ذهبي' },
      { hex: '#34d399', name: 'زمردي' },
      { hex: '#a78bfa', name: 'بنفسجي' },
      { hex: '#fb7185', name: 'وردي' },
      { hex: '#ef4444', name: 'أحمر' },
      { hex: '#f97316', name: 'برتقالي' },
      { hex: '#e2e8f0', name: 'أبيض فضي' },
    ];
    /** @type {Record<string, string>} */
    const GLOW_MODE_LABELS = {
      adaptive: 'تكيّفي مع الخلفية',
      app: 'ديناميكي بلون التطبيقات',
      custom: 'يدوي بلون محدد',
    };

    /** @type {Record<string, string>} */
    const SHAPE_LABELS = {
      custom: `تدرج حر (${dockRoundness}%)`,
      sharp: 'مستطيل حاد',
      rounded: 'مستطيل ناعم',
      pill: 'كبسولة بيضاوية',
      circle: 'دائري كامل',
      chamfer: 'معين مشطوف',
      hexagon: 'سداسي هندسي',
      leaf: 'ورقة مائلة',
    };

    const shapePresets = [
      { id: 'sharp', label: 'مستطيل حاد' },
      { id: 'rounded', label: 'مستطيل ناعم' },
      { id: 'pill', label: 'كبسولة' },
      { id: 'circle', label: 'دائري كامل' },
      { id: 'chamfer', label: 'مشطوف' },
      { id: 'hexagon', label: 'سداسي' },
      { id: 'leaf', label: 'ورقة مائلة' },
    ];

    const appMap = new Map(tvApps.map((a) => [a.id, a]));
    const activeOrderedIds = (
      Array.isArray(state.dockOrder) && state.dockOrder.length > 0
        ? state.dockOrder
        : enabledAppIds
    ).filter((/** @type {string} */ id) => enabledAppIds.includes(id) && appMap.has(id));
    for (const id of enabledAppIds) {
      if (!activeOrderedIds.includes(id) && appMap.has(id)) activeOrderedIds.push(id);
    }

    const activeFavoriteRowsHtml = activeOrderedIds
      .map((/** @type {string} */ id, /** @type {number} */ idx) => {
        const app = appMap.get(id);
        if (!app) return '';
        return `
          <div class="settings-reorder-row">
            <div style="display:flex;align-items:center;gap:10px;min-width:0;">
              <span style="display:inline-flex;align-items:center;justify-content:center;width:28px;height:28px;border-radius:8px;background:${escapeHtml(app.bg)};color:${escapeHtml(app.color)};flex-shrink:0;">
                ${renderAppIcon(app.iconType)}
              </span>
              <span style="font-size:14px;font-weight:700;">${idx + 1}. ${escapeHtml(app.name)}</span>
              <span style="font-size:12px;color:var(--text-muted);">${escapeHtml(app.category || 'مفضلة')}</span>
            </div>
            <div class="settings-reorder-controls">
              <button type="button" class="settings-mini-btn focusable" data-modal-action="move-dock-app" data-app-id="${escapeHtml(app.id)}" data-dir="prev" ${idx === 0 ? 'disabled' : ''}>يمين ▲</button>
              <button type="button" class="settings-mini-btn focusable" data-modal-action="move-dock-app" data-app-id="${escapeHtml(app.id)}" data-dir="next" ${idx === activeOrderedIds.length - 1 ? 'disabled' : ''}>يسار ▼</button>
              <button type="button" class="settings-mini-btn focusable" data-modal-action="remove-dock-app" data-app-id="${escapeHtml(app.id)}">
                إزالة
              </button>
            </div>
          </div>
        `;
      })
      .join('');

    const availableApps = tvApps.filter((a) => !activeOrderedIds.includes(a.id));
    const availableAppsHtml =
      availableApps.length === 0
        ? '<div style="font-size:12.5px;color:var(--text-muted);">جميع التطبيقات المتوفرة مضافة حالياً إلى المفضلة.</div>'
        : `<div class="modal-tabs-strip">
            ${availableApps
              .map(
                (app) => `
                <button type="button" class="modal-tab-btn focusable" data-modal-action="add-dock-app" data-app-id="${escapeHtml(app.id)}">
                  + إضافة ${escapeHtml(app.name)}
                </button>
              `
              )
              .join('')}
          </div>`;

    detailBodyHtml = `
      <div class="settings-group-block">
        <div class="settings-group-title">عرض شريط التطبيقات المفضلة</div>
        <div class="modal-tabs-strip">
          <button type="button" class="modal-tab-btn focusable ${state.showAppDock !== false ? 'is-active' : ''}" data-modal-action="toggle-app-dock">
            شريط التطبيقات: ${state.showAppDock !== false ? 'ظاهر في الواجهة' : 'مخفي'}
          </button>
          <button type="button" class="modal-tab-btn focusable ${state.openAppsGridOnDockDown !== false ? 'is-active' : ''}" data-modal-action="toggle-apps-grid-on-dock-down">
            فتح درج التطبيقات عند النزول: ${state.openAppsGridOnDockDown !== false ? 'مُفعّل' : 'متوقف'}
          </button>
        </div>
      </div>

      <div class="settings-group-block">
        <div style="display:flex;align-items:center;justify-content:space-between;gap:10px;flex-wrap:wrap;">
          <div class="settings-group-title">حجم التطبيقات وتكبير التركيز عند التمرير</div>
          <div class="settings-counter-pill">
            الحجم: ${dockScalePct}% · التركيز: ${dockFocusPct}%
          </div>
        </div>
        <div class="modal-tabs-strip">
          <button type="button" class="modal-tab-btn focusable" data-modal-action="dock-scale-down">تصغير التطبيقات (-)</button>
          <button type="button" class="modal-tab-btn focusable ${dockScalePct === 100 ? 'is-active' : ''}" data-modal-action="dock-scale-reset">الحجم الطبيعي (100%)</button>
          <button type="button" class="modal-tab-btn focusable" data-modal-action="dock-scale-up">تكبير التطبيقات (+) · حد 130%</button>
        </div>
        <div class="modal-tabs-strip">
          <button type="button" class="modal-tab-btn focusable" data-modal-action="dock-focus-down">تقليل تكبير التركيز (-)</button>
          <button type="button" class="modal-tab-btn focusable ${dockFocusPct === 106 ? 'is-active' : ''}" data-modal-action="dock-focus-reset">تركيز قياسي (106%)</button>
          <button type="button" class="modal-tab-btn focusable" data-modal-action="dock-focus-up">زيادة تكبير التركيز (+) · حد 124%</button>
        </div>
      </div>

      <div class="settings-group-block">
        <div style="display:flex;align-items:center;justify-content:space-between;gap:10px;flex-wrap:wrap;">
          <div class="settings-group-title">ترتيب شريط التطبيقات</div>
          <div class="settings-counter-pill">${state.dockSortByUsage !== false ? 'حسب الاستعمال' : 'يدوي'}</div>
        </div>
        <div class="modal-tabs-strip">
          <button type="button" class="modal-tab-btn focusable ${state.dockSortByUsage !== false ? 'is-active' : ''}" data-modal-action="toggle-dock-sort-by-usage">
            ترتيب حسب الاستعمال (افتراضي)
          </button>
        </div>
        <p style="font-size:12px;color:var(--text-muted);margin:6px 0 0;">عند التفعيل، تُرتَّب التطبيقات حسب كثرة الفتح (الأكثر استعمالاً أولاً). عند الإيقاف، يُستخدم الترتيب اليدوي.</p>
      </div>

      <div class="settings-group-block">
        <div style="display:flex;align-items:center;justify-content:space-between;gap:10px;flex-wrap:wrap;">
          <div class="settings-group-title">شدة ولون وهج إطار التطبيقات (${GLOW_MODE_LABELS[dockGlowColorMode]})</div>
          <div class="settings-counter-pill">شدة الوهج: ${dockGlowPct}%</div>
        </div>
        <div class="modal-tabs-strip">
          <button type="button" class="modal-tab-btn focusable ${dockGlowColorMode === 'adaptive' ? 'is-active' : ''}" data-modal-action="set-dock-glow-mode" data-mode="adaptive">
            تكيّفي مع الخلفية
          </button>
          <button type="button" class="modal-tab-btn focusable ${dockGlowColorMode === 'app' ? 'is-active' : ''}" data-modal-action="set-dock-glow-mode" data-mode="app">
            ديناميكي بلون التطبيقات
          </button>
          <button type="button" class="modal-tab-btn focusable ${dockGlowColorMode === 'custom' ? 'is-active' : ''}" data-modal-action="set-dock-glow-mode" data-mode="custom">
            يدوي بلون محدد
          </button>
        </div>
        ${
          dockGlowColorMode === 'custom'
            ? `<div class="settings-color-row">
                ${dockGlowSwatches
                  .map(
                    (sw) => `
                    <button
                      type="button"
                      class="settings-color-swatch focusable ${dockGlowColorHex.toLowerCase() === sw.hex ? 'is-active' : ''}"
                      style="background:${sw.hex};"
                      title="${sw.name}"
                      aria-label="اختيار لون وهج ${sw.name}"
                      data-modal-action="set-dock-glow-color"
                      data-color-hex="${sw.hex}"
                    ></button>
                  `
                  )
                  .join('')}
                <label class="settings-color-picker-wrap">
                  <span>لون الوهج:</span>
                  <input type="color" id="dock-glow-color-picker" class="settings-color-input" value="${escapeHtml(dockGlowColorHex)}" />
                </label>
              </div>`
            : `<div style="font-size:12px;color:var(--text-muted);">${
                dockGlowColorMode === 'app'
                  ? 'يتلوّن وهج كل بطاقة تطبيق تلقائياً حسب اللون المميز للتطبيق نفسه.'
                  : 'يتناغم الوهج مع اللون المستخرج من الخلفية الحالية.'
              }</div>`
        }
        <div class="modal-tabs-strip">
          <button type="button" class="modal-tab-btn focusable" data-modal-action="dock-glow-down">تقليل الوهج (-20%)</button>
          <button type="button" class="modal-tab-btn focusable" data-modal-action="dock-glow-up">زيادة الوهج (+20%)</button>
          <button type="button" class="modal-tab-btn focusable ${dockGlowPct === 0 ? 'is-active' : ''}" data-modal-action="dock-glow-set" data-glow="0">بدون وهج</button>
          <button type="button" class="modal-tab-btn focusable ${dockGlowPct >= 40 && dockGlowPct <= 55 ? 'is-active' : ''}" data-modal-action="dock-glow-set" data-glow="0.45">خفيف 45%</button>
          <button type="button" class="modal-tab-btn focusable ${dockGlowPct >= 85 && dockGlowPct <= 100 ? 'is-active' : ''}" data-modal-action="dock-glow-set" data-glow="0.9">متوسط 90%</button>
          <button type="button" class="modal-tab-btn focusable ${dockGlowPct >= 130 && dockGlowPct <= 150 ? 'is-active' : ''}" data-modal-action="dock-glow-set" data-glow="1.4">قوي 140%</button>
          <button type="button" class="modal-tab-btn focusable ${dockGlowPct >= 170 ? 'is-active' : ''}" data-modal-action="dock-glow-set" data-glow="1.8">فائق 180%</button>
        </div>
      </div>

      <div class="settings-group-block">
        <div style="display:flex;align-items:center;justify-content:space-between;gap:10px;flex-wrap:wrap;">
          <div class="settings-group-title">شفافية خلفية شريط التطبيقات (من أقل درجة إلى أعتَم درجة)</div>
          <div class="settings-counter-pill">${
            dockBgPct === 0
              ? 'أقل درجة (شفاف 0%)'
              : dockBgPct === 100
                ? 'أعتَم درجة (100%)'
                : `عتامة الخلفية: ${dockBgPct}%`
          }</div>
        </div>
        <div class="modal-tabs-strip">
          <button type="button" class="modal-tab-btn focusable" data-modal-action="dock-bg-alpha-down">أقل عتامة (-10%)</button>
          <button type="button" class="modal-tab-btn focusable" data-modal-action="dock-bg-alpha-up">أكثر عتامة (+10%)</button>
          <button type="button" class="modal-tab-btn focusable ${dockBgPct === 0 ? 'is-active' : ''}" data-modal-action="dock-bg-alpha-set" data-alpha="0">أقل درجة (شفاف 0%)</button>
          <button type="button" class="modal-tab-btn focusable ${dockBgPct === 25 ? 'is-active' : ''}" data-modal-action="dock-bg-alpha-set" data-alpha="0.25">خفيف 25%</button>
          <button type="button" class="modal-tab-btn focusable ${dockBgPct === 50 ? 'is-active' : ''}" data-modal-action="dock-bg-alpha-set" data-alpha="0.5">متوسط 50%</button>
          <button type="button" class="modal-tab-btn focusable ${dockBgPct === 75 ? 'is-active' : ''}" data-modal-action="dock-bg-alpha-set" data-alpha="0.75">داكن 75%</button>
          <button type="button" class="modal-tab-btn focusable ${dockBgPct === 95 ? 'is-active' : ''}" data-modal-action="dock-bg-alpha-set" data-alpha="0.95">أعتم 95%</button>
          <button type="button" class="modal-tab-btn focusable ${dockBgPct === 100 ? 'is-active' : ''}" data-modal-action="dock-bg-alpha-set" data-alpha="1">أعتَم درجة 100%</button>
        </div>
      </div>

      <div class="settings-group-block">
        <div style="display:flex;align-items:center;justify-content:space-between;gap:10px;flex-wrap:wrap;">
          <div class="settings-group-title">شكل أزرار التطبيقات (تدرج من مستطيل إلى دائري + أشكال هندسية)</div>
          <div class="settings-counter-pill">${SHAPE_LABELS[dockShape] || SHAPE_LABELS.custom}</div>
        </div>
        <div class="modal-tabs-strip">
          <button type="button" class="modal-tab-btn focusable" data-modal-action="dock-round-down">أقرب للمستطيل (-)</button>
          <button type="button" class="modal-tab-btn focusable" data-modal-action="dock-round-up">أقرب للدائري (+)</button>
        </div>
        <div class="modal-tabs-strip">
          ${shapePresets
            .map(
              (sp) => `
              <button
                type="button"
                class="modal-tab-btn focusable ${dockShape === sp.id ? 'is-active' : ''}"
                data-modal-action="set-dock-shape"
                data-shape="${sp.id}"
              >
                ${sp.label}
              </button>
            `
            )
            .join('')}
        </div>
      </div>

      <div class="settings-group-block">
        <div class="settings-group-title">ترتيب وإزالة التطبيقات المفضلة (${activeOrderedIds.length})</div>
        <div class="settings-reorder-list">${activeFavoriteRowsHtml}</div>
      </div>

      <div class="settings-group-block">
        <div class="settings-group-title">إضافة إلى المفضلة أو إنشاء اختصار تطبيق جديد</div>
        ${availableAppsHtml}
        <div class="settings-inline-form">
          <input
            type="text"
            id="custom-app-name-input"
            class="settings-text-input focusable"
            placeholder="اسم التطبيق المراد إضافته (مثال: شاهد أطفال، Kodi)..."
            value="${escapeHtml(state.draftCustomAppName || '')}"
          />
          <select id="custom-app-icon-select" class="settings-select-input focusable" aria-label="أيقونة التطبيق">
            <option value="play" ${state.draftCustomAppIcon === 'play' ? 'selected' : ''}>تشغيل فيديو</option>
            <option value="tv" ${state.draftCustomAppIcon === 'tv' ? 'selected' : ''}>بث وقنوات</option>
            <option value="film" ${state.draftCustomAppIcon === 'film' ? 'selected' : ''}>أفلام وسينما</option>
            <option value="music" ${state.draftCustomAppIcon === 'music' ? 'selected' : ''}>صوتيات</option>
            <option value="trophy" ${state.draftCustomAppIcon === 'trophy' ? 'selected' : ''}>رياضة</option>
            <option value="book" ${state.draftCustomAppIcon === 'book' ? 'selected' : ''}>محتوى ديني</option>
            <option value="globe" ${state.draftCustomAppIcon === 'globe' ? 'selected' : ''}>أخبار وويب</option>
          </select>
          <select id="custom-app-color-select" class="settings-select-input focusable" aria-label="لون بطاقة التطبيق">
            <option value="blue" ${state.draftCustomAppColor === 'blue' ? 'selected' : ''}>أزرق ليلي</option>
            <option value="emerald" ${state.draftCustomAppColor === 'emerald' ? 'selected' : ''}>زمردي</option>
            <option value="crimson" ${state.draftCustomAppColor === 'crimson' ? 'selected' : ''}>ياقوتي</option>
            <option value="violet" ${state.draftCustomAppColor === 'violet' ? 'selected' : ''}>بنفسجي</option>
            <option value="amber" ${state.draftCustomAppColor === 'amber' ? 'selected' : ''}>ذهبي داكن</option>
          </select>
          <button type="button" class="modal-tab-btn focusable is-active" data-modal-action="add-custom-dock-app">
            + إضافة للمفضلة
          </button>
        </div>
      </div>
    `;
    if (state.experimentalMode === true) {
      const expFocusLabels = { none: 'بدون تأثير', shadow: 'ظل ساقط', glow: 'وهج مضيء' };
      const expGlowLabels = { static: 'ثابت', 'pulse-fast': 'نبض سريع', breathe: 'تنفس هادئ', border: 'إطار متحرك' };
      detailBodyHtml += `
      <div class="settings-group-block">
        <div class="settings-group-title">الوضع التجريبي — خيارات البطاقات</div>
        <div class="modal-tabs-strip">
          <button type="button" class="modal-tab-btn focusable ${state.expShowAppNames !== false ? 'is-active' : ''}" data-modal-action="toggle-exp-show-names">
            اسم التطبيق: ${state.expShowAppNames !== false ? 'ظاهر' : 'مخفي'}
          </button>
          <button type="button" class="modal-tab-btn focusable" data-modal-action="cycle-exp-focus-effect">
            تأثير التركيز: ${expFocusLabels[state.expFocusEffect] || 'وهج مضيء'}
          </button>
          <button type="button" class="modal-tab-btn focusable" data-modal-action="cycle-exp-glow-shape">
            شكل الوهج: ${expGlowLabels[state.expGlowShape] || 'تنفس هادئ'}
          </button>
        </div>
        <div class="modal-tabs-strip">
          <button type="button" class="modal-tab-btn focusable" data-modal-action="exp-card-scale-down">حجم -</button>
          <button type="button" class="modal-tab-btn focusable" data-modal-action="exp-card-scale-up">حجم + (${Math.round((state.expCardScale || 1.08) * 100)}%)</button>
          <button type="button" class="modal-tab-btn focusable" data-modal-action="exp-card-gap-down">مسافة -</button>
          <button type="button" class="modal-tab-btn focusable" data-modal-action="exp-card-gap-up">مسافة + (${state.expCardGap || 12}px)</button>
          <button type="button" class="modal-tab-btn focusable" data-modal-action="exp-card-radius-down">استدارة -</button>
          <button type="button" class="modal-tab-btn focusable" data-modal-action="exp-card-radius-up">استدارة + (${state.expCardRadius || 16}px)</button>
        </div>
        <div class="modal-tabs-strip">
          <button type="button" class="modal-tab-btn focusable" data-modal-action="exp-glow-spread-down">انتشار وهج -</button>
          <button type="button" class="modal-tab-btn focusable" data-modal-action="exp-glow-spread-up">انتشار وهج + (${state.expGlowSpread ?? 18}px)</button>
          <button type="button" class="modal-tab-btn focusable" data-modal-action="exp-glow-opacity-down">قوة الوهج -</button>
          <button type="button" class="modal-tab-btn focusable" data-modal-action="exp-glow-opacity-up">قوة الوهج + (${Math.round((state.expGlowOpacity ?? 0.85) * 100)}%)</button>
          <button type="button" class="modal-tab-btn focusable" data-modal-action="cycle-exp-glow-color">لون الوهج: ${state.expGlowColorMode === 'unified' ? 'موحد' : 'ديناميكي'}</button>
        </div>
      </div>
      `;
    }
  } else if (activeSec.id === 'infobar') {
    const infoOptions = [
      { id: 'prayer', label: 'الصلاة القادمة والإقامة' },
      { id: 'islamicEvents', label: 'المناسبات الدينية القادمة (رمضان والأعياد)' },
      { id: 'match', label: 'المباراة القادمة لفرقك' },
      { id: 'notes', label: 'المذكرة والمهام' },
      { id: 'birthdays', label: 'أعياد الميلاد القادمة (بالعداد)' },
      { id: 'nationalEvents', label: 'المناسبات الوطنية' },
      { id: 'globalEvents', label: 'المناسبات العالمية' },
      { id: 'weather', label: 'حالة الطقس الحالية' },
    ];
    const slotPositionNames = ['المكان الأول (يمين)', 'المكان الثاني (الوسط)', 'المكان الثالث (يسار)'];
    const slotsHtml = compactSlots
      .map((/** @type {any} */ slot, /** @type {number} */ idx) => {
        const isVisible = slot.visible !== false;
        const optsHtml = infoOptions
          .map(
            (opt) =>
              `<option value="${opt.id}" ${slot.type === opt.id ? 'selected' : ''}>${opt.label}</option>`
          )
          .join('');
        return `
          <div class="settings-slot-row">
            <span class="settings-slot-badge">${slotPositionNames[idx] || `الخانة ${idx + 1}`}</span>
            <select
              class="settings-select-input settings-slot-select info-slot-select focusable"
              data-slot-idx="${idx}"
              aria-label="${slotPositionNames[idx] || `الخانة ${idx + 1}`}"
            >
              ${optsHtml}
            </select>
            <div class="settings-reorder-controls">
              <button type="button" class="settings-mini-btn focusable" data-modal-action="move-info-slot" data-slot-idx="${idx}" data-dir="prev" ${idx === 0 ? 'disabled' : ''}>يمين ▲</button>
              <button type="button" class="settings-mini-btn focusable" data-modal-action="move-info-slot" data-slot-idx="${idx}" data-dir="next" ${idx === compactSlots.length - 1 ? 'disabled' : ''}>يسار ▼</button>
              <button type="button" class="settings-mini-btn focusable ${isVisible ? 'is-active' : ''}" data-modal-action="toggle-info-slot-visibility" data-slot-idx="${idx}">
                ${isVisible ? 'ظاهرة' : 'مخفية'}
              </button>
            </div>
          </div>
        `;
      })
      .join('');

    detailBodyHtml = `
      <div class="settings-group-block">
        <div class="settings-group-title">إظهار شريط المعلومات المختصر (فوق الشريط المتحرك)</div>
        <div class="modal-tabs-strip">
          <button type="button" class="modal-tab-btn focusable ${state.showCompactBar !== false ? 'is-active' : ''}" data-modal-action="toggle-compact-bar">
            شريط المعلومات: ${state.showCompactBar !== false ? 'ظاهر' : 'مخفي'}
          </button>
        </div>
      </div>
      <div class="settings-group-block">
        <div class="settings-group-title">شفافية شريط المعلومات (الشاشة الرئيسية)</div>
        <div class="modal-tabs-strip">
          <button type="button" class="modal-tab-btn focusable" data-modal-action="compact-bar-alpha-down">شفافية أعلى (-10%)</button>
          <button type="button" class="modal-tab-btn focusable" data-modal-action="compact-bar-alpha-up">عتامة أعلى (+10%)</button>
          <span class="settings-counter-pill">العتامة: ${state.compactBarNoBlur ? '0%' : Math.round((state.compactBarAlpha ?? 0.78) * 100) + '%'}</span>
          <button type="button" class="modal-tab-btn focusable ${state.compactBarNoBlur ? 'is-active' : ''}" data-modal-action="toggle-compact-bar-noblur">
            شفافية كاملة بدون ضبابية: ${state.compactBarNoBlur ? 'مُفعّل' : 'متوقف'}
          </button>
          <button type="button" class="modal-tab-btn focusable ${state.compactBarGlass ? 'is-active' : ''}" data-modal-action="toggle-compact-bar-glass">
            نمط زجاجي (مثل شاشة التوقف): ${state.compactBarGlass ? 'مُفعّل' : 'متوقف'}
          </button>
          <button type="button" class="modal-tab-btn focusable ${state.compactBarDividers !== false ? 'is-active' : ''}" data-modal-action="toggle-compact-bar-dividers">
            الخطوط الفاصلة بين الخانات الثلاث: ${state.compactBarDividers !== false ? 'مُفعّل' : 'متوقف'}
          </button>
        </div>
        <div class="modal-tabs-strip">
          <button type="button" class="modal-tab-btn focusable" data-modal-action="compact-bar-color-pull-down">نسبة سحب اللون (-10%)</button>
          <button type="button" class="modal-tab-btn focusable ${Math.round((state.compactBarColorPull ?? 1) * 100) === 100 ? 'is-active' : ''}" data-modal-action="compact-bar-color-pull-reset">طبيعي (100%)</button>
          <button type="button" class="modal-tab-btn focusable" data-modal-action="compact-bar-color-pull-up">نسبة سحب اللون (+10%)</button>
          <span class="settings-counter-pill">سحب لون الشريط: ${Math.round((state.compactBarColorPull ?? 1) * 100)}%</span>
        </div>
      </div>
      <div class="settings-group-block">
        <div class="settings-group-title">تبديل أماكن الخانات الـ 3 واستبدال كل معلومة وإظهارها أو إخفائها</div>
        <div class="settings-reorder-list">${slotsHtml}</div>
      </div>
    `;
  } else if (activeSec.id === 'ticker') {
    const speed = Number(state.tickerSpeed || 45);
    const tickerScalePct = Math.round(tickerScaleVal * 100);
    const tickerAlphaPct = Math.round(tickerAlphaVal * 100);
    const effectiveTickerAlphaPct = state.tickerNoBlur ? 0 : tickerAlphaPct;
    const tickerTransparencyPct = 100 - effectiveTickerAlphaPct;
    const tickerSections = state.tickerSections || {
      markets: true,
      localNews: true,
      worldNews: true,
      techNews: true,
      sportsNews: true,
    };
    const configuredForex =
      Array.isArray(state.forexItems) && state.forexItems.length > 0
        ? state.forexItems
        : TICKER_MARKETS;
    const liveMarketMap = new Map(
      (Array.isArray(markets) ? markets : []).map((/** @type {any} */ m) => [m.id || m.label, m])
    );
    const localCurrencyCode = countryCatalog.currencyCode || 'ILS';
    const localCurrencyName = countryCatalog.currencyName || 'العملة المحلية';
    const localCurrencySym = countryCatalog.currencySymbol || localCurrencyCode;
    const draftBase = state.draftForexBase || 'USD';
    const draftQuote = state.draftForexQuote || localCurrencyCode;

    const baseCurrOpts = FOREX_CURRENCIES_AR.map(
      (c) => `<option value="${c.code}" ${c.code === draftBase ? 'selected' : ''}>${escapeHtml(c.name)} (${c.code})</option>`
    ).join('');
    const quoteCurrOpts = FOREX_CURRENCIES_AR.map(
      (c) => `<option value="${c.code}" ${c.code === draftQuote ? 'selected' : ''}>${escapeHtml(c.name)} (${c.code})</option>`
    ).join('');

    const contentSectionDefs = [
      { key: 'markets', label: 'الأسواق والفوركس والعملات' },
      { key: 'localNews', label: `الأخبار المحلية (${escapeHtml(countryCatalog.name)})` },
      { key: 'worldNews', label: 'الأخبار العالمية' },
      { key: 'techNews', label: 'الأخبار التقنية' },
      { key: 'sportsNews', label: 'أخبار الرياضة' },
    ];

    const forexRowsHtml = configuredForex
      .map((/** @type {any} */ item, /** @type {number} */ idx) => {
        const liveMatch = liveMarketMap.get(item.id) || liveMarketMap.get(item.label);
        const valText = liveMatch?.value || item.value || 'مباشر';
        const deltaText = liveMatch?.delta || item.delta || '';
        return `
          <div class="settings-reorder-row">
            <div style="display:flex;align-items:center;gap:10px;min-width:0;flex-wrap:wrap;">
              <span style="font-size:14px;font-weight:700;">${idx + 1}. ${escapeHtml(item.label)}</span>
              <span style="font-size:12.5px;color:var(--accent-color);font-weight:700;">${escapeHtml(valText)}</span>
              ${deltaText ? `<span style="font-size:12px;color:var(--text-muted);">${escapeHtml(deltaText)}</span>` : ''}
            </div>
            <button type="button" class="settings-mini-btn focusable" data-modal-action="remove-forex-item" data-item-id="${escapeHtml(item.id)}">
              إزالة
            </button>
          </div>
        `;
      })
      .join('');

    detailBodyHtml = `
      <div class="settings-group-block">
        <div class="settings-group-title">إظهار الشريط المتحرك وسرعة الحركة</div>
        <div class="modal-tabs-strip">
          <button type="button" class="modal-tab-btn focusable ${state.showTickerBar !== false ? 'is-active' : ''}" data-modal-action="toggle-ticker-bar">
            الشريط المتحرك: ${state.showTickerBar !== false ? 'ظاهر' : 'مخفي'}
          </button>
          <button type="button" class="modal-tab-btn focusable ${speed === 30 ? 'is-active' : ''}" data-modal-action="set-ticker-speed" data-speed="30">هادئة</button>
          <button type="button" class="modal-tab-btn focusable ${speed === 45 ? 'is-active' : ''}" data-modal-action="set-ticker-speed" data-speed="45">قياسية</button>
          <button type="button" class="modal-tab-btn focusable ${speed === 65 ? 'is-active' : ''}" data-modal-action="set-ticker-speed" data-speed="65">سريعة</button>
        </div>
      </div>

      <div class="settings-group-block">
        <div style="display:flex;align-items:center;justify-content:space-between;gap:10px;flex-wrap:wrap;">
          <div class="settings-group-title">حجم الشريط والشفافية (${tickerScalePct}% حجم)</div>
          <div class="settings-counter-pill" id="ticker-opacity-counter">
            ${
              state.tickerNoBlur
                ? 'الشفافية: 100% · العتامة: 0% (بدون ضبابية)'
                : `العتامة: ${effectiveTickerAlphaPct}% · الشفافية: ${tickerTransparencyPct}%`
            }
          </div>
        </div>
        <div class="modal-tabs-strip">
          <button type="button" class="modal-tab-btn focusable" data-modal-action="ticker-scale-down">تصغير الشريط (-)</button>
          <button type="button" class="modal-tab-btn focusable ${tickerScalePct === 100 ? 'is-active' : ''}" data-modal-action="ticker-scale-reset">الحجم الطبيعي (100%)</button>
          <button type="button" class="modal-tab-btn focusable" data-modal-action="ticker-scale-up">تكبير الشريط (+) · حد 135%</button>
        </div>
        <div class="modal-tabs-strip">
          <button type="button" class="modal-tab-btn focusable" data-modal-action="ticker-alpha-down">شفافية أعلى (-10%)</button>
          <button type="button" class="modal-tab-btn focusable" data-modal-action="ticker-alpha-up">عتامة أعلى (+10%)</button>
          <button type="button" class="modal-tab-btn focusable ${!state.tickerNoBlur && tickerAlphaPct <= 45 ? 'is-active' : ''}" data-modal-action="ticker-alpha-set" data-alpha="0.38">زجاجي 38%</button>
          <button type="button" class="modal-tab-btn focusable ${!state.tickerNoBlur && tickerAlphaPct >= 70 && tickerAlphaPct <= 82 ? 'is-active' : ''}" data-modal-action="ticker-alpha-set" data-alpha="0.76">قياسي 76%</button>
          <button type="button" class="modal-tab-btn focusable ${!state.tickerNoBlur && tickerAlphaPct >= 88 ? 'is-active' : ''}" data-modal-action="ticker-alpha-set" data-alpha="0.92">واضح 92%</button>
          <button type="button" class="modal-tab-btn focusable ${state.tickerNoBlur ? 'is-active' : ''}" data-modal-action="toggle-ticker-noblur">
            شفافية كاملة بدون ضبابية (الخط والإطار فقط): ${state.tickerNoBlur ? 'مُفعّل' : 'متوقف'}
          </button>
          <button type="button" class="modal-tab-btn focusable ${state.tickerAdaptiveColor !== false ? 'is-active' : ''}" data-modal-action="toggle-ticker-adaptive-color">
            اللون المتكيف (من الخلفية): ${state.tickerAdaptiveColor !== false ? 'مُفعّل' : 'متوقف'}
          </button>
        </div>
        <div class="modal-tabs-strip">
          <button type="button" class="modal-tab-btn focusable" data-modal-action="ticker-color-pull-down">نسبة سحب اللون (-10%)</button>
          <button type="button" class="modal-tab-btn focusable ${Math.round((state.tickerColorPull ?? 1) * 100) === 100 ? 'is-active' : ''}" data-modal-action="ticker-color-pull-reset">طبيعي (100%)</button>
          <button type="button" class="modal-tab-btn focusable" data-modal-action="ticker-color-pull-up">نسبة سحب اللون (+10%)</button>
          <span class="settings-counter-pill">سحب لون الشريط: ${Math.round((state.tickerColorPull ?? 1) * 100)}%</span>
        </div>
        <div class="modal-tabs-strip">
          <button type="button" class="modal-tab-btn focusable" data-modal-action="color-pull-down">تقليل سحب اللون (-10%)</button>
          <button type="button" class="modal-tab-btn focusable ${Math.round((state.colorPullDegree ?? 1) * 100) === 100 ? 'is-active' : ''}" data-modal-action="color-pull-reset">طبيعي (100%)</button>
          <button type="button" class="modal-tab-btn focusable" data-modal-action="color-pull-up">زيادة سحب اللون (+10%)</button>
          <span class="settings-counter-pill">الدرجة: ${Math.round((state.colorPullDegree ?? 1) * 100)}%</span>
        </div>
      </div>

      <div class="settings-group-block">
        <div class="settings-group-title">المحتوى المعروض داخل الشريط المتحرك (اختر ما تريد دمجه)</div>
        <div class="modal-tabs-strip">
          ${contentSectionDefs
            .map(
              (sec) => `
              <button
                type="button"
                class="modal-tab-btn focusable ${tickerSections[sec.key] ? 'is-active' : ''}"
                data-modal-action="toggle-ticker-section"
                data-section="${sec.key}"
              >
                ${sec.label}
              </button>
            `
            )
            .join('')}
        </div>
      </div>

      <div class="settings-group-block">
        <div class="settings-group-title">الفوركس والعملة المحلية (${escapeHtml(localCurrencyName)} · ${escapeHtml(localCurrencyCode)} ${escapeHtml(localCurrencySym)})</div>
        <div class="modal-tabs-strip">
          <button type="button" class="modal-tab-btn focusable is-active" data-modal-action="add-local-forex-pairs">
            + إضافة أزواج ${escapeHtml(localCurrencyName)} (${escapeHtml(localCurrencyCode)}) مقابل العملات المشهورة
          </button>
        </div>
        <div class="settings-inline-form">
          <select id="forex-base-select" class="settings-select-input focusable" aria-label="العملة الأساسية">
            ${baseCurrOpts}
          </select>
          <span style="font-size:13px;color:var(--text-secondary);font-weight:700;">مقابل</span>
          <select id="forex-quote-select" class="settings-select-input focusable" aria-label="عملة المقابل">
            ${quoteCurrOpts}
          </select>
          <button type="button" class="modal-tab-btn focusable is-active" data-modal-action="add-custom-forex-pair">
            + إضافة الزوج
          </button>
        </div>
        <div style="font-size:12.5px;color:var(--text-secondary);">إضافة أو إزالة سلع ومؤشرات عالمية بالعربية:</div>
        <div class="modal-tabs-strip">
          ${FOREX_COMMODITIES_CATALOG.map((cmd) => {
            const exists = configuredForex.some((/** @type {any} */ x) => x.id === cmd.id);
            return `
              <button
                type="button"
                class="modal-tab-btn focusable ${exists ? 'is-active' : ''}"
                data-modal-action="toggle-forex-commodity"
                data-item-id="${cmd.id}"
              >
                ${exists ? '✓ ' : '+ '}${escapeHtml(cmd.label)}
              </button>
            `;
          }).join('')}
        </div>
        <div class="settings-reorder-list">${forexRowsHtml || '<div style="font-size:13px;color:var(--text-muted);padding:4px 2px;">لا توجد أزواج مضافة حالياً</div>'}</div>
      </div>
    `;
  } else if (activeSec.id === 'fonts') {
    const activeUiFontId = state.fontUi || 'tajawal';
    const activeSacredFontId = state.fontSacred || 'amiri';
    const activeClockFontId = state.fontClock || 'tajawal';
    const fontScalePct = Math.round(Number(state.fontScale ?? 1) * 100);
    const fontWeightMode = Number(state.fontWeightMode ?? 400);

    const uiFontObj = FONT_FAMILIES_UI.find((f) => f.id === activeUiFontId) || FONT_FAMILIES_UI[0];
    const sacredFontObj =
      FONT_FAMILIES_SACRED.find((f) => f.id === activeSacredFontId) || FONT_FAMILIES_SACRED[0];
    const clockFontObj =
      FONT_FAMILIES_CLOCK.find((f) => f.id === activeClockFontId) || FONT_FAMILIES_CLOCK[0];

    detailBodyHtml = `
      <div class="settings-group-block">
        <div class="settings-group-title">معاينة حيّة للخطوط المختارة</div>
        <div class="font-preview-card">
          <div style="font-family:${uiFontObj.css};font-size:${Math.round(16 * (fontScalePct / 100))}px;font-weight:${Math.max(500, fontWeightMode)};color:var(--text-primary);">
            نموذج خط الواجهة: ${escapeHtml(loc.cityName)} · مواقيت الصلاة والأخبار العاجلة
          </div>
          <div style="font-family:${sacredFontObj.css};font-size:${Math.round(20 * (fontScalePct / 100))}px;color:var(--text-primary);line-height:1.8;">
            ${formatQuranVerseHtml('﴿وَمَن يَتَوَكَّلْ عَلَى اللَّهِ فَهُوَ حَسْبُهُ﴾')}
          </div>
          <div style="display:flex;align-items:center;justify-content:space-between;gap:12px;">
            <span style="font-size:12.5px;color:var(--text-muted);">خط الساعة الرئيسية وشاشة التوقف:</span>
            <span style="font-family:${clockFontObj.css};font-size:28px;font-weight:700;color:var(--accent-color);font-variant-numeric:tabular-nums;" dir="ltr">
              ${escapeHtml(localTimeLabel || '12:45')}
            </span>
          </div>
        </div>
      </div>

      <div class="settings-group-block">
        <div class="settings-group-title">1. خط الواجهة العام (القوائم، البطاقات، الشريط العلوي والمتحرك)</div>
        <div class="font-option-grid">
          ${FONT_FAMILIES_UI.map(
            (f) => `
            <button
              type="button"
              class="font-option-btn focusable ${activeUiFontId === f.id ? 'is-active' : ''}"
              style="font-family:${f.css};"
              data-modal-action="set-font-ui"
              data-font-id="${f.id}"
            >
              <span style="font-size:14px;font-weight:700;">${escapeHtml(f.label)}</span>
              <span style="font-size:12px;color:var(--text-secondary);">${escapeHtml(f.sample)}</span>
            </button>
          `
          ).join('')}
        </div>
      </div>

      <div class="settings-group-block">
        <div class="settings-group-title">2. خط الآيات القرآنية والأحاديث والمصحف</div>
        <div class="font-option-grid">
          ${FONT_FAMILIES_SACRED.map(
            (f) => `
            <button
              type="button"
              class="font-option-btn focusable ${activeSacredFontId === f.id ? 'is-active' : ''}"
              style="font-family:${f.css};"
              data-modal-action="set-font-sacred"
              data-font-id="${f.id}"
            >
              <span style="font-size:14px;font-weight:700;">${escapeHtml(f.label)}</span>
              <span style="font-size:13.5px;color:var(--accent-color);">${escapeHtml(f.sample)}</span>
            </button>
          `
          ).join('')}
        </div>
      </div>

      <div class="settings-group-block">
        <div class="settings-group-title">3. خط الساعة الرئيسية وشاشة التوقف</div>
        <div class="modal-tabs-strip">
          ${FONT_FAMILIES_CLOCK.map(
            (f) => `
            <button
              type="button"
              class="modal-tab-btn focusable ${activeClockFontId === f.id ? 'is-active' : ''}"
              style="font-family:${f.css};"
              data-modal-action="set-font-clock"
              data-font-id="${f.id}"
            >
              ${escapeHtml(f.label)}
            </button>
          `
          ).join('')}
        </div>
      </div>

      <div class="settings-group-block">
        <div style="display:flex;align-items:center;justify-content:space-between;gap:10px;flex-wrap:wrap;">
          <div class="settings-group-title">4. حجم وسماكة الخط العام</div>
          <div class="settings-counter-pill">الحجم: ${fontScalePct}% · السماكة: ${fontWeightMode}</div>
        </div>
        <div class="modal-tabs-strip">
          <button type="button" class="modal-tab-btn focusable" data-modal-action="font-scale-down">تصغير الخط (-5%)</button>
          <button type="button" class="modal-tab-btn focusable ${fontScalePct === 100 ? 'is-active' : ''}" data-modal-action="font-scale-reset">الحجم القياسي (100%)</button>
          <button type="button" class="modal-tab-btn focusable" data-modal-action="font-scale-up">تكبير الخط (+5%) · حد 125%</button>
          <button type="button" class="modal-tab-btn focusable ${fontWeightMode === 400 ? 'is-active' : ''}" data-modal-action="set-font-weight" data-weight="400">وزن عادي</button>
          <button type="button" class="modal-tab-btn focusable ${fontWeightMode === 500 ? 'is-active' : ''}" data-modal-action="set-font-weight" data-weight="500">وزن متوسط</button>
          <button type="button" class="modal-tab-btn focusable ${fontWeightMode === 700 ? 'is-active' : ''}" data-modal-action="set-font-weight" data-weight="700">وزن سميك</button>
          <button type="button" class="modal-tab-btn focusable" data-modal-action="reset-fonts">استعادة الافتراضي</button>
        </div>
      </div>
    `;
  } else if (activeSec.id === 'radioWorship') {
    const activeStation =
      allStations.find((/** @type {any} */ st) => st.id === state.radioStationId) ||
      allStations[0] ||
      RADIO_STATIONS[0];
    const volPct = Math.round(Number(state.radioVolume ?? 0.8) * 100);
    const radioScope = state.radioPlaybackScope || 'both';
    const radioCat = state.radioCatalogTab || 'general';
    const radioSearch = String(state.radioSearchQuery || '').trim().toLowerCase();
    const favRadioIds = Array.isArray(state.favoriteRadioIds) ? state.favoriteRadioIds : [];

    const generalStations = allStations.filter((/** @type {any} */ s) => s.group === 'general');
    const localStations = allStations.filter((/** @type {any} */ s) => s.group === 'local');
    const reciterStations = allStations.filter((/** @type {any} */ s) => s.group === 'reciters');
    const customStations = allStations.filter((/** @type {any} */ s) => s.group === 'custom');
    const favoriteStations = allStations.filter((/** @type {any} */ s) => favRadioIds.includes(s.id));

    let displayedStations = generalStations;
    if (radioSearch) {
      displayedStations = allStations.filter(
        (/** @type {any} */ s) =>
          String(s.name || '').toLowerCase().includes(radioSearch) ||
          String(s.city || '').toLowerCase().includes(radioSearch) ||
          String(s.category || '').toLowerCase().includes(radioSearch)
      );
    } else if (radioCat === 'local') {
      displayedStations = localStations;
    } else if (radioCat === 'reciters') {
      displayedStations = reciterStations;
    } else if (radioCat === 'favorites') {
      displayedStations = [...favoriteStations, ...customStations.filter((/** @type {any} */ c) => !favRadioIds.includes(c.id))];
    }

    const radioScopeLabels = [
      { id: 'both', label: 'في الرئيسية وشاشة التوقف معاً' },
      { id: 'screensaver', label: 'في شاشة التوقف فقط' },
      { id: 'main', label: 'في الشاشة الرئيسية فقط' },
      { id: 'off', label: 'إيقاف الإذاعة' },
    ];

    const adhanScope = state.adhanEnabled === false ? 'off' : state.adhanScope || 'both';
    const adhanAutoPlay = state.adhanAutoPlay === 'notify' ? 'notify' : 'auto';
    const adhanPlayMode = state.adhanPlayMode === 'snippet' ? 'snippet' : 'full';
    const adhanSnippetSec = Number(state.adhanSnippetSeconds ?? 25);
    const adhanReminderOn = Boolean(state.adhanReminderEnabled);
    const adhanReminderMin = Number(state.adhanReminderMinutes ?? 10);
    const adhanReminderSound = Boolean(state.adhanReminderSound);
    const adhanDuaOn = Boolean(state.adhanDuaEnabled);
    const adhanVolPct = Math.round(Number(state.adhanVolume ?? 0.8) * 100);
    const adhanDuckPct = Math.round(Number(state.adhanDuckLevel ?? 0.1) * 100);
    const selectedAdhanId = state.selectedAdhanId || FAMOUS_ADHANS[0].id;
    const selectedAdhanObj =
      FAMOUS_ADHANS.find((a) => a.id === selectedAdhanId) || FAMOUS_ADHANS[0];
    const selectedFajrAdhanId = state.selectedFajrAdhanId || FAJR_ADHANS[0].id;
    const selectedFajrAdhanObj =
      FAJR_ADHANS.find((a) => a.id === selectedFajrAdhanId) || FAJR_ADHANS[0];
    const prayerMethodId = String(state.prayerMethod || 'auto');
    const activeCountryMeta = getCountryByCode(loc.countryCode || 'PS');
    const autoMethodObj =
      PRAYER_CALCULATION_METHODS.find((m) => m.id === String(activeCountryMeta.method || 3)) ||
      PRAYER_CALCULATION_METHODS[1];
    const activeMethodObj =
      PRAYER_CALCULATION_METHODS.find((m) => m.id === prayerMethodId) ||
      PRAYER_CALCULATION_METHODS[0];
    const activeMethodLabel =
      prayerMethodId === 'auto'
        ? `تلقائي: ${autoMethodObj.label}`
        : activeMethodObj.label;

    const adhanPrayerModes =
      state.adhanPrayerModes && typeof state.adhanPrayerModes === 'object'
        ? state.adhanPrayerModes
        : { fajr: 'full', dhuhr: 'full', asr: 'full', maghrib: 'full', isha: 'full' };
    const prayerChoices = [
      { id: 'fajr', label: 'الفجر' },
      { id: 'dhuhr', label: 'الظهر' },
      { id: 'asr', label: 'العصر' },
      { id: 'maghrib', label: 'المغرب' },
      { id: 'isha', label: 'العشاء' },
    ];
    /** @type {Record<string, string>} */
    const modeLabels = {
      full: 'كامل',
      snippet: 'مقطع',
      silent: 'صامت',
      off: 'إيقاف',
    };

    const prayerOffsets =
      state.prayerOffsets && typeof state.prayerOffsets === 'object'
        ? state.prayerOffsets
        : { fajr: 0, sunrise: 0, dhuhr: 0, asr: 0, maghrib: 0, isha: 0 };
    const offsetChoices = [
      { id: 'fajr', label: 'الفجر' },
      { id: 'sunrise', label: 'الشروق' },
      { id: 'dhuhr', label: 'الظهر' },
      { id: 'asr', label: 'العصر' },
      { id: 'maghrib', label: 'المغرب' },
      { id: 'isha', label: 'العشاء' },
    ];
    const hasCustomOffsets = offsetChoices.some((o) => Number(prayerOffsets[o.id] || 0) !== 0);
    const adhanLog = Array.isArray(state.adhanHistoryLog) ? state.adhanHistoryLog : [];
    const adhanSub = String(state.adhanSubPanel || 'main');

    const stationsListHtml =
      displayedStations.length === 0
        ? `<div style="font-size:13px;color:var(--text-muted);padding:8px 2px;">
            ${
              radioCat === 'favorites'
                ? 'لم تضف إذاعات لقائمتك المفضلة بعد — اضغط "☆ مفضلة" بجانب أي إذاعة أو قارئ لإضافته هنا.'
                : 'لا توجد محطات مطابقة لبحثك — جرّب كلمة أخرى أو اضغط جلب محطات البلد/القرّاء.'
            }
          </div>`
        : `<div class="radio-station-compact-list">
            ${displayedStations
              .map((/** @type {any} */ st) => {
                const isSelected = st.id === activeStation.id;
                const isLive = isSelected && state.radioPlaying;
                const isFav = favRadioIds.includes(st.id);
                return `
                  <div class="radio-station-compact-card ${isSelected ? 'is-active' : ''}">
                    <div style="display:flex;flex-direction:column;gap:2px;min-width:0;flex:1;">
                      <span style="font-size:13.5px;font-weight:700;overflow:hidden;text-overflow:ellipsis;white-space:nowrap;">
                        ${escapeHtml(st.name)}
                      </span>
                      <span style="font-size:11.5px;color:var(--text-muted);overflow:hidden;text-overflow:ellipsis;white-space:nowrap;">
                        ${escapeHtml(st.city)} · ${escapeHtml(st.category)}
                      </span>
                    </div>
                    <div style="display:flex;align-items:center;gap:5px;flex-shrink:0;">
                      <button
                        type="button"
                        class="settings-mini-btn focusable ${isSelected ? 'is-active' : ''}"
                        data-modal-action="select-radio-station"
                        data-station-id="${escapeHtml(st.id)}"
                      >
                        ${isLive ? 'يبث الآن' : isSelected ? 'مختارة' : 'تشغيل'}
                      </button>
                      <button
                        type="button"
                        class="settings-mini-btn focusable ${isFav ? 'is-active' : ''}"
                        data-modal-action="toggle-radio-favorite"
                        data-station-id="${escapeHtml(st.id)}"
                        title="إضافة أو إزالة من قائمتي المفضلة"
                      >
                        ${isFav ? '★' : '☆'}
                      </button>
                    </div>
                  </div>
                `;
              })
              .join('')}
          </div>`;

    detailBodyHtml = `
      <div class="settings-group-block">
        <div style="display:flex;align-items:center;justify-content:space-between;gap:10px;flex-wrap:wrap;">
          <div class="settings-group-title">1. مشغّل الإذاعة المباشرة (الزر العلوي للتشغيل والإيقاف السريع)</div>
          <div class="settings-counter-pill">${escapeHtml(activeStation.name)} · ${escapeHtml(radioStatus)} · ${volPct}%</div>
        </div>
        <div class="modal-tabs-strip">
          <button type="button" class="modal-tab-btn focusable ${state.radioPlaying ? 'is-active' : ''}" data-modal-action="toggle-radio">
            ${state.radioPlaying ? 'إيقاف البث الآن' : 'تشغيل المحطة المختارة'}
          </button>
          <button type="button" class="modal-tab-btn focusable" data-modal-action="radio-vol-down">خفض الصوت (-15%)</button>
          <button type="button" class="modal-tab-btn focusable" data-modal-action="radio-vol-up">رفع الصوت (+15%)</button>
        </div>
        <div style="font-size:12.5px;color:var(--text-secondary);">أين تعمل الإذاعة تلقائياً:</div>
        <div class="modal-tabs-strip">
          ${radioScopeLabels
            .map(
              (sc) => `
              <button
                type="button"
                class="modal-tab-btn focusable ${radioScope === sc.id ? 'is-active' : ''}"
                data-modal-action="set-radio-scope"
                data-scope="${sc.id}"
              >
                ${sc.label}
              </button>
            `
            )
            .join('')}
        </div>
      </div>

      <div class="settings-group-block">
        <div style="display:flex;align-items:center;justify-content:space-between;gap:10px;flex-wrap:wrap;">
          <div class="settings-group-title">2. الإذاعات المحلية لـ ${escapeHtml(loc.countryName)} وقرّاء القرآن المشهورون</div>
          <div class="settings-counter-pill">إجمالي المتاح: ${allStations.length} محطة وقارئ</div>
        </div>
        <div class="modal-tabs-strip">
          <button type="button" class="modal-tab-btn focusable ${radioCat === 'general' && !radioSearch ? 'is-active' : ''}" data-modal-action="set-radio-catalog-tab" data-tab="general">
            الإذاعات العامة والقرآنية (${generalStations.length})
          </button>
          <button type="button" class="modal-tab-btn focusable ${radioCat === 'local' && !radioSearch ? 'is-active' : ''}" data-modal-action="set-radio-catalog-tab" data-tab="local">
            إذاعات ${escapeHtml(loc.countryName)} (${localStations.length})
          </button>
          <button type="button" class="modal-tab-btn focusable ${radioCat === 'reciters' && !radioSearch ? 'is-active' : ''}" data-modal-action="set-radio-catalog-tab" data-tab="reciters">
            قرّاء القرآن المشهورون (${reciterStations.length})
          </button>
          <button type="button" class="modal-tab-btn focusable ${radioCat === 'favorites' && !radioSearch ? 'is-active' : ''}" data-modal-action="set-radio-catalog-tab" data-tab="favorites">
            قائمتي المفضلة (${favoriteStations.length})
          </button>
        </div>
        <div class="settings-inline-form">
          <input
            type="text"
            id="radio-search-input"
            class="settings-text-input focusable"
            placeholder="ابحث عن قارئ أو إذاعة محلية..."
            value="${escapeHtml(state.radioSearchQuery || '')}"
          />
          <button type="button" class="modal-tab-btn focusable" data-modal-action="load-more-local-radios">
            جلب محليات ${escapeHtml(loc.countryName)}
          </button>
          <button type="button" class="modal-tab-btn focusable" data-modal-action="load-all-reciters">
            توسيع قائمة القراء (177+)
          </button>
        </div>
        ${stationsListHtml}
        <div class="settings-inline-form" style="margin-top:4px;">
          <input
            type="text"
            id="custom-radio-name-input"
            class="settings-text-input focusable"
            placeholder="اسم إذاعة جديدة تريد إضافتها..."
            value="${escapeHtml(state.draftCustomRadioName || '')}"
          />
          <input
            type="text"
            id="custom-radio-url-input"
            class="settings-text-input focusable"
            placeholder="رابط البث المباشر (https://...)"
            value="${escapeHtml(state.draftCustomRadioUrl || '')}"
          />
          <button type="button" class="modal-tab-btn focusable is-active" data-modal-action="add-custom-radio">
            + إضافة إذاعة
          </button>
        </div>
      </div>

      <div class="settings-group-block">
        <div style="display:flex;align-items:center;justify-content:space-between;gap:10px;flex-wrap:wrap;">
          <div class="settings-group-title">3. الأذان والصلاة (مربوط بدقة بموقع: ${escapeHtml(loc.cityName)} · ${escapeHtml(loc.countryName)})</div>
          <div class="settings-counter-pill">
            ${adhanScope === 'off' ? 'متوقف' : `يعمل · التالي: ${nextPrayerInfo.prayer.name} ${escapeHtml(nextPrayerInfo.prayer.adhan)}`} · ${escapeHtml(localTimeLabel)} · ${audioAutoplayUnlocked ? 'الصوت التلقائي جاهز' : 'اضغط أي زر لتفعيل الصوت'}
          </div>
        </div>

        <div class="modal-tabs-strip">
          <button type="button" class="modal-tab-btn focusable ${adhanSub === 'main' ? 'is-active' : ''}" data-modal-action="set-adhan-subpanel" data-subpanel="main">
            الإعدادات الأساسية
          </button>
          <button type="button" class="modal-tab-btn focusable ${adhanSub === 'prayers' ? 'is-active' : ''}" data-modal-action="set-adhan-subpanel" data-subpanel="prayers">
            الصلوات الخمس
          </button>
          <button type="button" class="modal-tab-btn focusable ${adhanSub === 'muezzin' ? 'is-active' : ''}" data-modal-action="set-adhan-subpanel" data-subpanel="muezzin">
            صوت المؤذن (${FAMOUS_ADHANS.length})
          </button>
          <button type="button" class="modal-tab-btn focusable ${adhanSub === 'fajr' ? 'is-active' : ''}" data-modal-action="set-adhan-subpanel" data-subpanel="fajr">
            صوت أذان الفجر
          </button>
          <button type="button" class="modal-tab-btn focusable ${adhanSub === 'method' ? 'is-active' : ''}" data-modal-action="set-adhan-subpanel" data-subpanel="method">
            طريقة الحساب
          </button>
          <button type="button" class="modal-tab-btn focusable ${adhanSub === 'adjust' ? 'is-active' : ''}" data-modal-action="set-adhan-subpanel" data-subpanel="adjust">
            تعديل الأوقات${hasCustomOffsets ? ' (معدّل)' : ''}
          </button>
          <button type="button" class="modal-tab-btn focusable ${adhanSub === 'log' ? 'is-active' : ''}" data-modal-action="set-adhan-subpanel" data-subpanel="log">
            سجل الأذان (${adhanLog.length})
          </button>
        </div>

        ${
          adhanSub === 'prayers'
            ? `
            <div style="display:flex;align-items:center;justify-content:space-between;gap:8px;flex-wrap:wrap;">
              <span style="font-size:12.5px;color:var(--text-secondary);">اضغط على أي صلاة لتبديل وضعها (كامل ← مقطع ← صامت ← إيقاف):</span>
              <button type="button" class="settings-mini-btn focusable" data-modal-action="set-all-prayers-full">
                الصلوات الخمس: الأذان كاملاً
              </button>
            </div>
            <div class="modal-tabs-strip">
              ${prayerChoices
                .map((pr) => {
                  const m = adhanPrayerModes[pr.id] || 'full';
                  return `
                  <button
                    type="button"
                    class="modal-tab-btn focusable ${m !== 'off' ? 'is-active' : ''}"
                    data-modal-action="cycle-adhan-prayer-mode"
                    data-prayer-id="${pr.id}"
                  >
                    ${pr.label}: ${modeLabels[m] || 'كامل'}
                  </button>
                `;
                })
                .join('')}
            </div>
            <div style="font-size:12.5px;color:var(--text-secondary);">مدة المقطع القصير (عند اختيار مقطع):</div>
            <div class="modal-tabs-strip">
              <button type="button" class="modal-tab-btn focusable ${adhanPlayMode === 'full' ? 'is-active' : ''}" data-modal-action="set-adhan-play-mode" data-mode="full">
                الافتراضي: الأذان كاملاً
              </button>
              <button type="button" class="modal-tab-btn focusable ${adhanPlayMode === 'snippet' ? 'is-active' : ''}" data-modal-action="set-adhan-play-mode" data-mode="snippet">
                الافتراضي: مقطع (${adhanSnippetSec} ث)
              </button>
              ${[15, 25, 40]
                .map(
                  (sec) => `
                <button type="button" class="modal-tab-btn focusable ${adhanSnippetSec === sec ? 'is-active' : ''}" data-modal-action="set-adhan-snippet-sec" data-sec="${sec}">
                  ${sec} ث
                </button>
              `
                )
                .join('')}
            </div>
          `
            : adhanSub === 'muezzin'
              ? `
            <div style="font-size:12.5px;color:var(--text-secondary);">صوت المؤذن (أذان ويكيميديا كومنز والشيخ أحمد الحداد في رأس القائمة):</div>
            <div class="radio-station-compact-list" style="max-height:250px;">
              ${FAMOUS_ADHANS.map(
                (ad) => `
                <button
                  type="button"
                  class="radio-station-compact-card focusable ${selectedAdhanId === ad.id ? 'is-active' : ''}"
                  data-modal-action="select-adhan-voice"
                  data-adhan-id="${ad.id}"
                >
                  <div style="display:flex;flex-direction:column;gap:2px;min-width:0;">
                    <span style="font-size:13px;font-weight:700;">${escapeHtml(ad.name)}</span>
                    <span style="font-size:11.5px;color:var(--text-muted);">${escapeHtml(ad.muezzin)} · ${escapeHtml(ad.city)}</span>
                  </div>
                  <span class="radio-status-badge">${selectedAdhanId === ad.id ? 'مختار' : 'اختيار'}</span>
                </button>
              `
              ).join('')}
            </div>
          `
              : adhanSub === 'fajr'
                ? `
            <div style="font-size:12.5px;color:var(--text-secondary);">صوت أذان الفجر (مخصص لنداء «الصلاة خير من النوم» عند صلاة الفجر):</div>
            <div class="radio-station-compact-list" style="max-height:240px;">
              ${FAJR_ADHANS.map(
                (ad) => `
                <button
                  type="button"
                  class="radio-station-compact-card focusable ${selectedFajrAdhanId === ad.id ? 'is-active' : ''}"
                  data-modal-action="select-fajr-adhan-voice"
                  data-adhan-id="${ad.id}"
                >
                  <div style="display:flex;flex-direction:column;gap:2px;min-width:0;">
                    <span style="font-size:13px;font-weight:700;">${escapeHtml(ad.name)}</span>
                    <span style="font-size:11.5px;color:var(--text-muted);">${escapeHtml(ad.muezzin)} · ${escapeHtml(ad.city)}</span>
                  </div>
                  <span class="radio-status-badge">${selectedFajrAdhanId === ad.id ? 'مختار' : 'اختيار'}</span>
                </button>
              `
              ).join('')}
            </div>
          `
                : adhanSub === 'method'
                  ? `
            <div style="font-size:12.5px;color:var(--text-secondary);">طريقة الحساب لمواقيت الصلاة (الحالية: ${escapeHtml(activeMethodLabel)}):</div>
            <div class="radio-station-compact-list" style="max-height:250px;">
              ${PRAYER_CALCULATION_METHODS.map((pm) => {
                const labelText =
                  pm.id === 'auto' ? `تلقائي: ${autoMethodObj.label}` : pm.label;
                return `
                <button
                  type="button"
                  class="radio-station-compact-card focusable ${prayerMethodId === pm.id ? 'is-active' : ''}"
                  data-modal-action="set-prayer-method"
                  data-method-id="${pm.id}"
                >
                  <span style="font-size:13.5px;font-weight:700;">${escapeHtml(labelText)}</span>
                  <span class="radio-status-badge">${prayerMethodId === pm.id ? 'مختارة' : 'اختيار'}</span>
                </button>
              `;
              }).join('')}
            </div>
          `
                  : adhanSub === 'adjust'
                    ? `
            <div style="display:flex;align-items:center;justify-content:space-between;gap:8px;flex-wrap:wrap;">
              <span style="font-size:12.5px;color:var(--text-secondary);">تعديل الأوقات يدوياً بالدقائق (لتطابق مسجدك المحلي بدقة تامة):</span>
              <button type="button" class="settings-mini-btn focusable" data-modal-action="reset-prayer-offsets">
                بدون تعديل (تصفير الكل)
              </button>
            </div>
            <div class="radio-station-compact-list" style="max-height:245px;">
              ${offsetChoices
                .map((oc) => {
                  const val = Number(prayerOffsets[oc.id] || 0);
                  const prayerRow = (cityData?.prayers || []).find((/** @type {any} */ p) => p.id === oc.id);
                  const timeStr = prayerRow?.adhan || '';
                  const signLabel = val === 0 ? '0 د' : val > 0 ? `+${val} د` : `${val} د`;
                  return `
                  <div class="radio-station-compact-card">
                    <div style="display:flex;flex-direction:column;gap:2px;">
                      <span style="font-size:13.5px;font-weight:700;">${oc.label} (${escapeHtml(timeStr)})</span>
                      <span style="font-size:11.5px;color:var(--text-muted);">التعديل: ${signLabel}</span>
                    </div>
                    <div style="display:flex;align-items:center;gap:6px;">
                      <button type="button" class="settings-mini-btn focusable" data-modal-action="adjust-prayer-offset" data-prayer-id="${oc.id}" data-delta="-1">-1 د</button>
                      <button type="button" class="settings-mini-btn focusable" data-modal-action="adjust-prayer-offset" data-prayer-id="${oc.id}" data-delta="1">+1 د</button>
                    </div>
                  </div>
                `;
                })
                .join('')}
            </div>
          `
                    : adhanSub === 'log'
                      ? `
            <div style="display:flex;align-items:center;justify-content:space-between;gap:8px;flex-wrap:wrap;">
              <span style="font-size:12.5px;color:var(--text-secondary);">سجل الأذان (آخر عشرة أذانات وما حدث في كل منها):</span>
              <button type="button" class="settings-mini-btn focusable" data-modal-action="clear-adhan-log">مسح السجل</button>
            </div>
            ${
              adhanLog.length === 0
                ? '<div style="font-size:13px;color:var(--text-muted);padding:10px 4px;">لا توجد أذانات مسجلة بعد — يمكنك الضغط على «تجربة الأذان الآن» للتحقق والتسجيل.</div>'
                : `<div class="radio-station-compact-list" style="max-height:245px;">
                    ${adhanLog
                      .map(
                        (/** @type {any} */ entry) => `
                      <div class="radio-station-compact-card">
                        <div style="display:flex;flex-direction:column;gap:2px;min-width:0;">
                          <span style="font-size:13px;font-weight:700;">${escapeHtml(entry.prayerName)} (${escapeHtml(entry.scheduledTime)}) · ${escapeHtml(entry.cityName)}</span>
                          <span style="font-size:11.5px;color:var(--text-muted);">${escapeHtml(entry.timeLabel)} · ${escapeHtml(entry.modeLabel)} · ${escapeHtml(entry.voiceName || '')}</span>
                        </div>
                        <span class="radio-status-badge">${escapeHtml(entry.statusText)}</span>
                      </div>
                    `
                      )
                      .join('')}
                  </div>`
            }
          `
                      : `
            <div style="font-size:12.5px;color:var(--text-secondary);">موضع وحالة تشغيل الأذان عند دخول الوقت:</div>
            <div class="modal-tabs-strip">
              <button type="button" class="modal-tab-btn focusable ${adhanScope === 'both' ? 'is-active' : ''}" data-modal-action="set-adhan-scope" data-scope="both">
                في الرئيسية وشاشة التوقف معاً
              </button>
              <button type="button" class="modal-tab-btn focusable ${adhanScope === 'screensaver' ? 'is-active' : ''}" data-modal-action="set-adhan-scope" data-scope="screensaver">
                في شاشة التوقف فقط
              </button>
              <button type="button" class="modal-tab-btn focusable ${adhanScope === 'main' ? 'is-active' : ''}" data-modal-action="set-adhan-scope" data-scope="main">
                في الشاشة الرئيسية فقط
              </button>
              <button type="button" class="modal-tab-btn focusable ${adhanScope === 'off' ? 'is-active' : ''}" data-modal-action="set-adhan-scope" data-scope="off">
                إيقاف الأذان
              </button>
            </div>

            <div style="font-size:12.5px;color:var(--text-secondary);">طريقة التشغيل عند دخول الوقت (لكل الصلوات الخمس):</div>
            <div class="onboarding-hint" style="margin-bottom:4px;">
              يشغّل الأذان تلقائياً عند دخول الوقت. إذا منع المتصفح أو النظام التشغيل التلقائي قبل أي لمسة على الشاشة فسيظهر إشعار بزر تشغيل — اضغط أي زر مرة واحدة بعد التشغيل لتفعيل الصوت تلقائياً لبقية الأوقات.
            </div>

            <div style="display:flex;align-items:center;justify-content:space-between;gap:10px;flex-wrap:wrap;">
              <span style="font-size:12.5px;color:var(--text-secondary);">مستوى صوت الأذان (${adhanVolPct}%) وحد الصوت عند الأذان (${adhanDuckPct === 0 ? 'كتم الصوت' : `${adhanDuckPct}%`}):</span>
              <div style="display:flex;align-items:center;gap:6px;flex-wrap:wrap;">
                <button type="button" class="settings-mini-btn focusable" data-modal-action="adhan-vol-down">صوت الأذان -10%</button>
                <button type="button" class="settings-mini-btn focusable" data-modal-action="adhan-vol-up">صوت الأذان +10%</button>
                ${[0, 10, 20, 30]
                  .map(
                    (pct) => `
                  <button type="button" class="settings-mini-btn focusable ${adhanDuckPct === pct ? 'is-active' : ''}" data-modal-action="set-adhan-duck" data-pct="${pct}">
                    حد الصوت: ${pct === 0 ? 'كتم' : `${pct}%`}
                  </button>
                `
                  )
                  .join('')}
              </div>
            </div>

            <div style="font-size:12.5px;color:var(--text-secondary);">تذكير قبل الأذان ودعاء بعد الأذان:</div>
            <div class="modal-tabs-strip">
              <button type="button" class="modal-tab-btn focusable ${adhanReminderOn ? 'is-active' : ''}" data-modal-action="toggle-adhan-reminder">
                تذكير قبل الأذان: ${adhanReminderOn ? `قبل ${adhanReminderMin} د` : 'متوقف'}
              </button>
              ${[5, 10, 15, 20, 30]
                .map(
                  (m) => `
                <button type="button" class="modal-tab-btn focusable ${adhanReminderMin === m ? 'is-active' : ''}" data-modal-action="set-adhan-reminder-min" data-min="${m}">
                  ${m} د
                </button>
              `
                )
                .join('')}
              <button type="button" class="modal-tab-btn focusable ${!adhanReminderSound ? 'is-active' : ''}" data-modal-action="toggle-adhan-reminder-sound">
                التذكير: ${adhanReminderSound ? 'شريط + نغمة تنبيه' : 'شريط على الشاشة فقط'}
              </button>
              <button type="button" class="modal-tab-btn focusable ${adhanDuaOn ? 'is-active' : ''}" data-modal-action="toggle-adhan-dua">
                دعاء بعد الأذان: ${adhanDuaOn ? 'مُفعّل' : 'متوقف'}
              </button>
            </div>

            <div style="display:flex;align-items:center;justify-content:space-between;gap:10px;flex-wrap:wrap;margin-top:4px;">
              <span style="font-size:12.5px;color:var(--text-secondary);">
                المؤذن: ${escapeHtml(selectedAdhanObj.name)} · الفجر: ${escapeHtml(selectedFajrAdhanObj.name)} · الحساب: ${escapeHtml(activeMethodLabel)}
              </span>
              <div style="display:flex;align-items:center;gap:8px;flex-wrap:wrap;">
                <button type="button" class="modal-tab-btn focusable ${adhanPlaying ? 'is-active' : ''}" data-modal-action="${adhanPlaying ? 'stop-adhan' : 'test-adhan'}">
                  ${adhanPlaying ? `إيقاف التجربة (${escapeHtml(adhanStatus)})` : 'تجربة الأذان الآن'}
                </button>
                <button type="button" class="modal-tab-btn focusable" data-modal-action="test-fajr-adhan">
                  تجربة أذان الفجر
                </button>
                <button type="button" class="modal-tab-btn focusable" data-modal-action="test-adhan-reminder">
                  تجربة إشعار التذكير
                </button>
                <button type="button" class="modal-tab-btn focusable" data-modal-action="request-overlay-permission">
                  السماح بالعرض فوق التطبيقات
                </button>
                <button type="button" class="modal-tab-btn focusable" data-modal-action="check-overlay-permission">
                  فحص إذن النافذة
                </button>
                <button type="button" class="modal-tab-btn focusable" data-modal-action="open-app-info-settings">
                  معلومات التطبيق (الأذونات)
                </button>
              </div>
            </div>
            <div class="radio-station-compact-list" style="max-height:175px;">
              ${FAMOUS_ADHANS.map(
                (ad) => `
                <button
                  type="button"
                  class="radio-station-compact-card focusable ${selectedAdhanId === ad.id ? 'is-active' : ''}"
                  data-modal-action="select-adhan-voice"
                  data-adhan-id="${ad.id}"
                >
                  <div style="display:flex;flex-direction:column;gap:2px;min-width:0;">
                    <span style="font-size:13px;font-weight:700;">${escapeHtml(ad.name)}</span>
                    <span style="font-size:11.5px;color:var(--text-muted);">${escapeHtml(ad.muezzin)} · ${escapeHtml(ad.city)}</span>
                  </div>
                  <span class="radio-status-badge">${selectedAdhanId === ad.id ? 'مختار' : 'اختيار'}</span>
                </button>
              `
              ).join('')}
            </div>
          `
        }
      </div>
    `;
  } else if (activeSec.id === 'notifications') {
    const notifOn = state.notificationsEnabled !== false;
    const leadDays = Number(state.notifLeadDays ?? 1);
    const leadHours = Number(state.notifLeadHours ?? 0);
    const repeatCount = Number(state.notifRepeatCount ?? 2);
    const repeatGap = Number(state.notifRepeatEveryMinutes ?? 30);
    const tasksHour = Number(state.notifTasksReminderHour ?? 20);
    const quietOn = Boolean(state.notifQuietEnabled);
    const quietStart = Number(state.notifQuietStart ?? 23);
    const quietEnd = Number(state.notifQuietEnd ?? 7);
    const soundOn = state.notifSound !== false;

    const notifCategories = [
      {
        flag: 'notifTasks',
        label: '⏰ التذكيرات والمهام اليومية',
        active: state.notifTasks !== false,
      },
      {
        flag: 'notifBirthdays',
        label: '🎂 أعياد الميلاد القادمة',
        active: state.notifBirthdays !== false,
      },
      {
        flag: 'notifNational',
        label: '🏳️ المناسبات الوطنية',
        active: state.notifNational !== false,
      },
      {
        flag: 'notifGlobal',
        label: '🌍 المناسبات العالمية',
        active: state.notifGlobal !== false,
      },
      {
        flag: 'notifIslamic',
        label: '🕌 المناسبات الدينية',
        active: state.notifIslamic !== false,
      },
    ];
    const activeCatCount = notifCategories.filter((c) => c.active).length;

    /** @type {Array<{ label: string, meta: string, days: number }>} */
    const upcoming = [];
    if (state.notifBirthdays !== false) {
      getUpcomingBirthdays(state.birthdays || [], loc.timeZone)
        .slice(0, 2)
        .forEach((b) => {
          upcoming.push({
            label: b.type === 'memorial' ? `🕯️ ذكرى وفاة ${b.name}` : `عيد ميلاد ${b.name}`,
            meta: `${b.dateLabel} · ${b.countdownLabel}`,
            days: b.daysLeft,
          });
        });
    }
    if (state.notifNational !== false) {
      getUpcomingNationalEvents(loc.countryCode, loc.countryName, loc.timeZone)
        .slice(0, 2)
        .forEach((ev) => {
          upcoming.push({
            label: ev.name,
            meta: `${ev.gregDateLabel} · ${ev.countdownLabel}`,
            days: ev.daysLeft,
          });
        });
    }
    if (state.notifGlobal !== false) {
      getUpcomingGlobalEvents(loc.timeZone)
        .slice(0, 2)
        .forEach((ev) => {
          upcoming.push({
            label: ev.name,
            meta: `${ev.gregDateLabel} · ${ev.countdownLabel}`,
            days: ev.daysLeft,
          });
        });
    }
    if (state.notifIslamic !== false) {
      getUpcomingIslamicEvents(loc.timeZone)
        .slice(0, 2)
        .forEach((ev) => {
          upcoming.push({
            label: ev.name,
            meta: `${ev.gregDateLabel} · ${ev.countdownLabel}`,
            days: ev.daysLeft,
          });
        });
    }
    upcoming.sort((a, b) => a.days - b.days);
    const nearestNotifications = upcoming.slice(0, 4);

    const hourText = (/** @type {number} */ h) => `${String(h).padStart(2, '0')}:00`;
    const daysWord = (/** @type {number} */ d) =>
      d === 0
        ? 'يوم الحدث'
        : d === 1
          ? 'يوم واحد'
          : d === 2
            ? 'يومان'
            : d <= 10
              ? `${d} أيام`
              : `${d} يوماً`;
    const hoursWord = (/** @type {number} */ h) =>
      h === 0
        ? 'بدون ساعات'
        : h === 1
          ? 'ساعة واحدة'
          : h === 2
            ? 'ساعتان'
            : h <= 10
              ? `${h} ساعات`
              : `${h} ساعة`;
    const repeatWord = (/** @type {number} */ c) =>
      c === 1 ? 'مرة واحدة' : c === 2 ? 'مرتان' : c <= 10 ? `${c} مرات` : `${c} مرة`;
    const gapWord = (/** @type {number} */ g) =>
      g >= 60
        ? g === 60
          ? 'ساعة واحدة'
          : g === 120
            ? 'ساعتان'
            : `${g / 60} ساعات`
        : `${g} دقيقة`;
    const notifChip = (
      /** @type {string} */ key,
      /** @type {number} */ value,
      /** @type {boolean} */ isActive,
      /** @type {string} */ label
    ) =>
      `<button type="button" class="modal-tab-btn focusable ${isActive ? 'is-active' : ''}" data-modal-action="set-notif-option" data-key="${key}" data-value="${value}">${label}</button>`;

    detailBodyHtml = `
      <div class="settings-group-block">
        <div style="display:flex;align-items:center;justify-content:space-between;gap:10px;flex-wrap:wrap;">
          <div class="settings-group-title">التشغيل العام للإشعارات</div>
          <div class="settings-counter-pill">${notifOn ? `مُشغّلة · ${activeCatCount} فئات` : 'ملغاة بالكامل'}</div>
        </div>
        <div class="modal-tabs-strip">
          <button
            type="button"
            class="modal-tab-btn focusable ${notifOn ? 'is-active' : ''}"
            data-modal-action="toggle-notif-flag"
            data-flag="notificationsEnabled"
          >
            ${notifOn ? '✓ الإشعارات مفعّلة (اضغط للإلغاء)' : 'الإشعارات ملغاة (اضغط للتفعيل)'}
          </button>
          <button
            type="button"
            class="modal-tab-btn focusable ${soundOn ? 'is-active' : ''}"
            data-modal-action="toggle-notif-flag"
            data-flag="notifSound"
          >
            نغمة التنبيه: ${soundOn ? 'مُفعّلة' : 'صامتة'}
          </button>
          <button type="button" class="modal-tab-btn focusable" data-modal-action="test-notification">
            إرسال إشعار تجريبي الآن
          </button>
        </div>
        <div style="font-size:12.5px;color:var(--text-secondary);">
          تظهر الإشعارات في شريط التنبيه العلوي مع نغمة اختيارية، ويُحترم وقت ساعات الهدوء أدناه. الإلغاء العام يوقف كل الفئات فوراً.
        </div>
      </div>

      <div class="settings-group-block">
        <div class="settings-group-title">فئات الإشعارات (تفعيل أو إلغاء منفرد لكل فئة)</div>
        <div class="modal-tabs-strip">
          ${notifCategories
            .map(
              (cat) => `
              <button
                type="button"
                class="modal-tab-btn focusable ${cat.active ? 'is-active' : ''}"
                data-modal-action="toggle-notif-flag"
                data-flag="${cat.flag}"
              >
                ${cat.label}: ${cat.active ? 'مفعّلة' : 'ملغاة'}
              </button>
            `
            )
            .join('')}
        </div>
        <div style="font-size:12.5px;color:var(--text-secondary);">ساعة التذكير اليومي بالمهام والمذكرات المعلّقة:</div>
        <div class="modal-tabs-strip">
          ${[6, 8, 12, 15, 18, 20, 21, 22]
            .map((h) =>
              notifChip('notifTasksReminderHour', h, tasksHour === h, hourText(h))
            )
            .join('')}
        </div>
      </div>

      <div class="settings-group-block">
        <div class="settings-group-title">وقت ظهور الإشعار قبل الحدث (بالأيام والساعات)</div>
        <div style="font-size:12.5px;color:var(--text-secondary);">عدد الأيام قبل الحدث:</div>
        <div class="modal-tabs-strip">
          ${[0, 1, 2, 3, 5, 7, 14]
            .map((d) =>
              notifChip('notifLeadDays', d, leadDays === d, daysWord(d))
            )
            .join('')}
        </div>
        <div style="font-size:12.5px;color:var(--text-secondary);">عدد الساعات الإضافية قبل الحدث:</div>
        <div class="modal-tabs-strip">
          ${[0, 1, 2, 3, 6, 12]
            .map((h) =>
              notifChip('notifLeadHours', h, leadHours === h, hoursWord(h))
            )
            .join('')}
        </div>
        <div class="settings-counter-pill">
          يبدأ التنبيه قبل الموعد بـ ${daysWord(leadDays)} و ${hoursWord(leadHours)} (الموعد المرجعي 9:00 صباحاً من يوم الحدث)
        </div>
      </div>

      <div class="settings-group-block">
        <div class="settings-group-title">عدد مرات التكرار والفاصل بين التنبيهات</div>
        <div style="font-size:12.5px;color:var(--text-secondary);">عدد مرات ظهور الإشعار للحدث نفسه:</div>
        <div class="modal-tabs-strip">
          ${[1, 2, 3, 4, 5]
            .map((c) =>
              notifChip('notifRepeatCount', c, repeatCount === c, repeatWord(c))
            )
            .join('')}
        </div>
        <div style="font-size:12.5px;color:var(--text-secondary);">الفاصل الزمني بين كل تكرار:</div>
        <div class="modal-tabs-strip">
          ${[10, 15, 30, 60, 120]
            .map((g) =>
              notifChip('notifRepeatEveryMinutes', g, repeatGap === g, gapWord(g))
            )
            .join('')}
        </div>
        <div style="font-size:12.5px;color:var(--text-secondary);">
          يتوقف التكرار تلقائياً بعد بلوغ العدد المحدد، ويعود من جديد عند بداية نافذة الحدث التالي.
        </div>
      </div>

      <div class="settings-group-block">
        <div class="settings-group-title">ساعات الهدوء (إيقاف الإشعارات مؤقتاً)</div>
        <div class="modal-tabs-strip">
          <button
            type="button"
            class="modal-tab-btn focusable ${quietOn ? 'is-active' : ''}"
            data-modal-action="toggle-notif-flag"
            data-flag="notifQuietEnabled"
          >
            ساعات الهدوء: ${quietOn ? `مفعّلة (${hourText(quietStart)} — ${hourText(quietEnd)})` : 'متوقفة'}
          </button>
        </div>
        <div style="font-size:12.5px;color:var(--text-secondary);">تبدأ من الساعة:</div>
        <div class="modal-tabs-strip">
          ${[20, 21, 22, 23, 0]
            .map((h) =>
              notifChip('notifQuietStart', h, quietStart === h, hourText(h))
            )
            .join('')}
        </div>
        <div style="font-size:12.5px;color:var(--text-secondary);">وتنتهي عند الساعة:</div>
        <div class="modal-tabs-strip">
          ${[5, 6, 7, 8, 9]
            .map((h) =>
              notifChip('notifQuietEnd', h, quietEnd === h, hourText(h))
            )
            .join('')}
        </div>
      </div>

      <div class="settings-group-block">
        <div class="settings-group-title">أقرب الإشعارات القادمة حسب إعداداتك</div>
        <div class="settings-reorder-list">
          ${
            nearestNotifications.length === 0
              ? `<div style="font-size:13px;color:var(--text-muted);">لا توجد مناسبات مفعّلة قريبة حالياً — فعّل فئة من الأعلى أو أضف عيد ميلاد من قسم البطاقة.</div>`
              : nearestNotifications
                  .map(
                    (item) => `
                    <div class="settings-reorder-row">
                      <div style="display:flex;flex-direction:column;gap:2px;min-width:0;">
                        <span style="font-size:14px;font-weight:600;">${escapeHtml(item.label)}</span>
                        <span style="font-size:12px;color:var(--text-muted);">${escapeHtml(item.meta)}</span>
                      </div>
                      <span class="settings-counter-pill">${daysWord(item.days)}</span>
                    </div>
                  `
                  )
                  .join('')
          }
        </div>
      </div>
    `;
  } else if (activeSec.id === 'screensaver') {
    const ssTimeout = Number(state.screensaverTimeout ?? 5);
    const ssSleep = Number(state.screensaverSleepTimeout ?? 0);
    const ssOled = Boolean(state.screensaverOledProtection ?? true);
    const ssRotSec = Number(state.screensaverRotateSeconds ?? 10);
    const ssFontScale = Number(state.screensaverFontSize ?? 1);
    const ssCardAlpha = Number(state.screensaverCardAlpha ?? 0.8);
    const ssClockStyle = state.screensaverClockStyle || 'analog-simple';
    const ssClockScale = Number(state.screensaverClockScale ?? 1.1);
    const ssClockAlpha = Number(state.screensaverClockAlpha ?? 0);
    const ssTickerMode = state.screensaverTickerMode || 'all';
    const ssShowInfobar = state.screensaverShowInfobar !== false;
    const ssSwapLayout = Boolean(state.screensaverSwapLayout);

    const clockStyleOptions = [
      { id: 'analog-simple', label: 'عقارب بسيطة (سهم ناعم)' },
      { id: 'analog-classic', label: 'عقارب كلاسيكية (أرقام عربية)' },
      { id: 'ruqaa', label: 'خط الرقعة المزخرف' },
      { id: 'kufi', label: 'كوفي ريم الحديث' },
      { id: 'amiri', label: 'أميري نسخي فاخر' },
      { id: 'diwani', label: 'ثلث / ديواني مزخرف' },
      { id: 'arabic-thin', label: 'عربي رفيع أنيق' },
      { id: 'digital-bold', label: 'رقمي عريض عصري' },
      { id: 'classic-balanced', label: 'كلاسيكي متوازن' },
      { id: 'digital-modern', label: 'رقمية حديثة' },
      { id: 'digital-wide', label: 'رقمية عريضة' },
      { id: 'digital-arabic', label: 'رقمية بأرقام عربية' },
    ];

    const tabOptions = [
      { id: 'prayer', label: 'مواقيت الصلاة' },
      { id: 'weather', label: 'الطقس' },
      { id: 'sacred', label: 'آية وحديث' },
      { id: 'standings', label: 'ترتيب الدوري' },
      { id: 'matches', label: 'جدول المباريات' },
      { id: 'worldNews', label: 'الأخبار العالمية' },
      { id: 'localNews', label: 'الأخبار المحلية' },
      { id: 'techNews', label: 'الأخبار التقنية' },
      { id: 'notes', label: 'المذكرة والمهام' },
      { id: 'birthdays', label: 'أعياد الميلاد' },
    ];
    const activeSsTabs = Array.isArray(state.screensaverTabs) ? state.screensaverTabs : [...state.enabledTabs];

    detailBodyHtml = `
      <div class="settings-group-block">
        <div style="display:flex;align-items:center;justify-content:space-between;gap:10px;flex-wrap:wrap;">
          <div>
            <div class="settings-group-title">1. معاينة شاشة التوقف الآن</div>
            <div style="font-size:12px;color:var(--text-secondary);margin-top:2px;">
              شاهد شاشة التوقف فوراً بتنسيقها المحيطي (مع استثناء شريط التطبيقات) لاختبار المظهر وحركة العناصر.
            </div>
          </div>
          <button type="button" class="modal-tab-btn focusable is-active" data-modal-action="start-screensaver-preview">
            ▶ شاهد شاشة التوقف الآن
          </button>
        </div>
      </div>

      <div class="settings-group-block">
        <div style="display:flex;align-items:center;justify-content:space-between;gap:10px;flex-wrap:wrap;">
          <div class="settings-group-title">2. بدء شاشة التوقف تلقائياً عند عدم الاستخدام بعد</div>
          <div class="settings-counter-pill">${ssTimeout === 0 ? 'متوقفة' : `${ssTimeout} دقيقة`}</div>
        </div>
        <div class="modal-tabs-strip">
          ${[1, 2, 5, 10, 15, 30]
            .map(
              (m) => `
            <button
              type="button"
              class="modal-tab-btn focusable ${ssTimeout === m ? 'is-active' : ''}"
              data-modal-action="set-screensaver-timeout"
              data-val="${m}"
            >
              ${m} د
            </button>
          `
            )
            .join('')}
          <button
            type="button"
            class="modal-tab-btn focusable ${ssTimeout === 0 ? 'is-active' : ''}"
            data-modal-action="set-screensaver-timeout"
            data-val="0"
          >
            إيقاف
          </button>
        </div>
      </div>

      <div class="settings-group-block">
        <div style="display:flex;align-items:center;justify-content:space-between;gap:10px;flex-wrap:wrap;">
          <div class="settings-group-title">3. إيقاف التلفاز / السكون التام بعد</div>
          <div class="settings-counter-pill">${ssSleep === 0 ? 'متوقف' : ssSleep >= 60 ? `${ssSleep / 60} ساعة` : `${ssSleep} دقيقة`}</div>
        </div>
        <div class="modal-tabs-strip">
          ${[30, 60, 120, 240]
            .map(
              (m) => `
            <button
              type="button"
              class="modal-tab-btn focusable ${ssSleep === m ? 'is-active' : ''}"
              data-modal-action="set-screensaver-sleep"
              data-val="${m}"
            >
              ${m >= 60 ? `${m / 60} ساعة` : `${m} د`}
            </button>
          `
            )
            .join('')}
          <button
            type="button"
            class="modal-tab-btn focusable ${ssSleep === 0 ? 'is-active' : ''}"
            data-modal-action="set-screensaver-sleep"
            data-val="0"
          >
            إيقاف
          </button>
        </div>
      </div>

      <div class="settings-group-block">
        <div style="display:flex;align-items:center;justify-content:space-between;gap:10px;flex-wrap:wrap;">
          <div>
            <div class="settings-group-title">4. تبديل أماكن العناصر كل ساعة (حماية شاشات OLED)</div>
            <div style="font-size:12px;color:var(--text-secondary);margin-top:2px;">
              لشاشات OLED: يبدّل مكان الساعة والبطاقة كل ساعة لمنع ثبات البكسلات والتطبيع نهائياً.
            </div>
          </div>
          <button
            type="button"
            class="modal-tab-btn focusable ${ssOled ? 'is-active' : ''}"
            data-modal-action="toggle-screensaver-oled"
          >
            ${ssOled ? 'مُفعّل (حماية OLED نشطة)' : 'متوقف'}
          </button>
        </div>
      </div>

      <div class="settings-group-block">
        <div class="settings-group-title">5. البطاقات المعروضة في شاشة التوقف ومدة التبديل</div>
        <div style="font-size:12.5px;color:var(--text-secondary);margin-bottom:6px;">مدة كل بطاقة عند التقليب:</div>
        <div class="modal-tabs-strip">
          ${[5, 8, 10, 15, 20, 30]
            .map(
              (sec) => `
            <button
              type="button"
              class="modal-tab-btn focusable ${ssRotSec === sec ? 'is-active' : ''}"
              data-modal-action="set-screensaver-rotate-seconds"
              data-sec="${sec}"
            >
              ${sec} ثوانٍ
            </button>
          `
            )
            .join('')}
        </div>
        <div style="font-size:12.5px;color:var(--text-secondary);margin-top:8px;margin-bottom:6px;">التبويبات المسموح بتقليبها في شاشة التوقف:</div>
        <div class="modal-tabs-strip">
          ${tabOptions
            .map((tb) => {
              const isOn = activeSsTabs.includes(tb.id);
              return `
              <button
                type="button"
                class="modal-tab-btn focusable ${isOn ? 'is-active' : ''}"
                data-modal-action="toggle-screensaver-tab"
                data-tab-id="${tb.id}"
              >
                ${isOn ? '✓ ' : '✕ '}${tb.label}
              </button>
            `;
            })
            .join('')}
        </div>
      </div>

      <div class="settings-group-block">
        <div style="display:flex;align-items:center;justify-content:space-between;gap:10px;flex-wrap:wrap;">
          <div class="settings-group-title">6. حجم خط البطاقات وشفافيتها في شاشة التوقف</div>
          <div class="settings-counter-pill">حجم الخط: ${Math.round(ssFontScale * 100)}% · عتامة: ${Math.round(ssCardAlpha * 100)}%</div>
        </div>
        <div style="font-size:12.5px;color:var(--text-secondary);margin-top:4px;">حجم خط البطاقات:</div>
        <div class="modal-tabs-strip">
          ${[0.85, 1, 1.15, 1.3]
            .map(
              (sc) => `
            <button
              type="button"
              class="modal-tab-btn focusable ${Math.abs(ssFontScale - sc) < 0.05 ? 'is-active' : ''}"
              data-modal-action="set-screensaver-font-scale"
              data-scale="${sc}"
            >
              ${Math.round(sc * 100)}%
            </button>
          `
            )
            .join('')}
        </div>
        <div style="font-size:12.5px;color:var(--text-secondary);margin-top:6px;">شفافية البطاقات:</div>
        <div class="modal-tabs-strip">
          ${[0.35, 0.5, 0.65, 0.8, 0.95]
            .map(
              (al) => `
            <button
              type="button"
              class="modal-tab-btn focusable ${Math.abs(ssCardAlpha - al) < 0.05 ? 'is-active' : ''}"
              data-modal-action="set-screensaver-card-alpha"
              data-alpha="${al}"
            >
              ${Math.round(al * 100)}%
            </button>
          `
            )
            .join('')}
          <button
            type="button"
            class="modal-tab-btn focusable ${ssCardAlpha === 0 ? 'is-active' : ''}"
            data-modal-action="set-screensaver-card-alpha"
            data-alpha="0"
          >
            بدون ضبابية (إطارات فقط)
          </button>
        </div>
      </div>

      <div class="settings-group-block">
        <div style="display:flex;align-items:center;justify-content:space-between;gap:10px;flex-wrap:wrap;">
          <div class="settings-group-title">7. شكل وحجم وشفافية الساعة في شاشة التوقف</div>
          <div class="settings-counter-pill">${clockStyleOptions.find((c) => c.id === ssClockStyle)?.label || 'عقارب'}</div>
        </div>
        <div style="font-size:12.5px;color:var(--text-secondary);margin-top:4px;">شكل الساعة:</div>
        <div class="modal-tabs-strip">
          ${clockStyleOptions
            .map(
              (cs) => `
            <button
              type="button"
              class="modal-tab-btn focusable ${ssClockStyle === cs.id ? 'is-active' : ''}"
              data-modal-action="set-screensaver-clock-style"
              data-style="${cs.id}"
            >
              ${cs.label}
            </button>
          `
            )
            .join('')}
        </div>
        <div style="font-size:12.5px;color:var(--text-secondary);margin-top:6px;">حجم الساعة:</div>
        <div class="modal-tabs-strip">
          ${[0.8, 1, 1.2, 1.4]
            .map(
              (sc) => `
            <button
              type="button"
              class="modal-tab-btn focusable ${Math.abs(ssClockScale - sc) < 0.05 ? 'is-active' : ''}"
              data-modal-action="set-screensaver-clock-scale"
              data-scale="${sc}"
            >
              ${Math.round(sc * 100)}%
            </button>
          `
            )
            .join('')}
        </div>
        <div style="font-size:12.5px;color:var(--text-secondary);margin-top:6px;">شفافية الساعة:</div>
        <div class="modal-tabs-strip">
          ${[0, 0.2, 0.4, 0.6]
            .map(
              (al) => `
            <button
              type="button"
              class="modal-tab-btn focusable ${Math.abs(ssClockAlpha - al) < 0.05 ? 'is-active' : ''}"
              data-modal-action="set-screensaver-clock-alpha"
              data-alpha="${al}"
            >
              ${al === 0 ? 'افتراضي (0%)' : `${Math.round(al * 100)}%`}
            </button>
          `
            )
            .join('')}
        </div>
      </div>

      <div class="settings-group-block">
        <div class="settings-group-title">8. مكان البطاقة والساعة في شاشة التوقف</div>
        <div style="font-size:12.5px;color:var(--text-secondary);line-height:1.9;">
          الافتراضي: الساعة يسار الشاشة والبطاقة يمينها. استخدم الزر لعكس المكانين.
        </div>
        <div class="modal-tabs-strip" style="margin-top:8px;">
          <button
            type="button"
            class="modal-tab-btn focusable ${ssSwapLayout ? 'is-active' : ''}"
            data-modal-action="toggle-screensaver-layout"
          >
            تبديل مكان البطاقة والساعة: ${ssSwapLayout ? 'البطاقة يسار · الساعة يمين' : 'الساعة يسار · البطاقة يمين'}
          </button>
        </div>
      </div>

      <div class="settings-group-block">
        <div class="settings-group-title">9. الشريط السفلي وشريط المعلومات والخلفية في شاشة التوقف</div>
        <div style="font-size:12.5px;color:var(--text-secondary);">الشريط السفلي المتحرك في شاشة التوقف:</div>
        <div class="modal-tabs-strip">
          ${[
            { id: 'markets', label: 'الأسواق فقط' },
            { id: 'news', label: 'الأخبار فقط' },
            { id: 'all', label: 'الكل (الأسواق والأخبار)' },
            { id: 'hidden', label: 'إخفاء' },
          ]
            .map(
              (tm) => `
            <button
              type="button"
              class="modal-tab-btn focusable ${ssTickerMode === tm.id ? 'is-active' : ''}"
              data-modal-action="set-screensaver-ticker-mode"
              data-mode="${tm.id}"
            >
              ${tm.label}
            </button>
          `
            )
            .join('')}
        </div>
        <div style="display:flex;align-items:center;justify-content:space-between;gap:8px;flex-wrap:wrap;margin-top:8px;">
          <span style="font-size:12.5px;color:var(--text-secondary);">شريط المعلومات المختصر (المواقيت والمهام):</span>
          <button
            type="button"
            class="modal-tab-btn focusable ${ssShowInfobar ? 'is-active' : ''}"
            data-modal-action="toggle-screensaver-infobar"
          >
            شريط المعلومات في شاشة التوقف: ${ssShowInfobar ? 'مُفعّل' : 'مخفي'}
          </button>
          <button
            type="button"
            class="modal-tab-btn focusable ${state.screensaverInfoBarDividers !== false ? 'is-active' : ''}"
            data-modal-action="toggle-screensaver-dividers"
          >
            الخطوط الفاصلة في شريط شاشة التوقف: ${state.screensaverInfoBarDividers !== false ? 'مُفعّل' : 'متوقف'}
          </button>
        </div>
        <div style="display:flex;align-items:center;justify-content:space-between;gap:8px;flex-wrap:wrap;margin-top:8px;">
          <span style="font-size:12.5px;color:var(--text-secondary);">صوت الأذان في شاشة التوقف:</span>
          <span class="settings-counter-pill" style="color:var(--accent-color);">
            مربوط بإعدادات العبادة والأذان · يُرفع الأذان تلقائياً مع خفض الصوت المحيطي
          </span>
        </div>
      </div>

      <div class="settings-group-block">
        <div style="display:flex;align-items:center;justify-content:space-between;gap:10px;flex-wrap:wrap;">
          <div class="settings-group-title">إطار وشفافية كبسولة الطقس في شاشة التوقف</div>
          <div class="settings-counter-pill">سمك الإطار: ${state.weatherBorderThickness ?? 1.5}px · شفافية: ${Math.round((state.weatherBgAlpha ?? 0.62) * 100)}%</div>
        </div>
                  <div style="font-size:12.5px;color:var(--text-secondary);margin-top:8px;margin-bottom:6px;">سمك إطار كبسولة الطقس (0 - 3px):</div>
          <div class="modal-tabs-strip">
            ${[0, 0.5, 1, 1.5, 2, 2.5, 3]
              .map(
                (t) => `
              <button
                type="button"
                class="modal-tab-btn focusable ${Math.abs((state.weatherBorderThickness ?? 1.5) - t) < 0.26 ? 'is-active' : ''}"
                data-modal-action="set-weather-border-thickness"
                data-thickness="${t}"
              >
                ${t === 0 ? '0' : t + 'px'}
              </button>
            `
              )
              .join('')}
          </div>
        <div style="font-size:12.5px;color:var(--text-secondary);margin-top:8px;margin-bottom:6px;">شفافية خلفية كبسولة الطقس (0% - 100%):</div>
        <div class="modal-tabs-strip">
          ${[0, 0.25, 0.5, 0.75, 1]
            .map(
              (al) => `
            <button
              type="button"
              class="modal-tab-btn focusable ${Math.abs((state.weatherBgAlpha ?? 0.62) - al) < 0.13 ? 'is-active' : ''}"
              data-modal-action="set-weather-bg-alpha"
              data-alpha="${al}"
            >
              ${Math.round(al * 100)}%
            </button>
          `
            )
            .join('')}
        </div>
      </div>

      <div class="settings-group-block">
        <div class="settings-group-title">10. مصدر المعلومات في شاشة التوقف</div>
        <div style="font-size:12.5px;color:var(--text-secondary);margin-bottom:8px;">اختر «مثل الرئيسية» لتستخدم نفس الخانات، أو «مخصص» لاختيار أنواع خاصة.</div>
        <div class="modal-tabs-strip">
          <button type="button" class="modal-tab-btn focusable ${state.screensaverInfoSource !== 'custom' ? 'is-active' : ''}" data-modal-action="set-screensaver-info-source" data-source="main">
            مثل الرئيسية
          </button>
          <button type="button" class="modal-tab-btn focusable ${state.screensaverInfoSource === 'custom' ? 'is-active' : ''}" data-modal-action="set-screensaver-info-source" data-source="custom">
            مخصص
          </button>
        </div>
        ${state.screensaverInfoSource === 'custom' ? `
          <div style="margin-top:8px;">
            ${(() => {
              const opts = [
                { id: 'prayer', label: 'الصلاة القادمة' },
                { id: 'islamicEvents', label: 'المناسبات الدينية' },
                { id: 'match', label: 'المباريات' },
                { id: 'notes', label: 'المهام' },
                { id: 'birthdays', label: 'أعياد الميلاد' },
                { id: 'nationalEvents', label: 'الوطنية' },
                { id: 'globalEvents', label: 'العالمية' },
                { id: 'weather', label: 'الطقس' },
              ];
              const posNames = ['المكان الأول', 'المكان الثاني', 'المكان الثالث'];
              const slots = Array.isArray(state.screensaverSlots) ? state.screensaverSlots : [];
              return slots
                .map((/** @type {any} */ s, /** @type {number} */ idx) => `
                <div class="settings-slot-row">
                  <span class="settings-slot-badge">${posNames[idx] || `خانة ${idx + 1}`}</span>
                  <select class="settings-select-input settings-slot-select focusable" data-ss-slot-idx="${idx}" aria-label="${posNames[idx]}">
                    ${opts.map((o) => `<option value="${o.id}" ${s.type === o.id ? 'selected' : ''}>${o.label}</option>`).join('')}
                  </select>
                  <div class="settings-reorder-controls">
                    <button type="button" class="settings-mini-btn focusable" data-modal-action="set-screensaver-slot" data-slot-idx="${idx}">تطبيق</button>
                    <button type="button" class="settings-mini-btn focusable ${s.visible !== false ? 'is-active' : ''}" data-modal-action="toggle-screensaver-slot-vis" data-slot-idx="${idx}">
                      ${s.visible !== false ? 'ظاهرة' : 'مخفية'}
                    </button>
                  </div>
                </div>
              `)
                .join('');
            })()}
          </div>
        ` : ''}
      </div>

      <div class="settings-group-block">
        <div style="display:flex;align-items:center;justify-content:space-between;gap:10px;flex-wrap:wrap;">
          <span style="font-size:12.5px;color:var(--text-secondary);">سطر الصلاة القادمة بجانب الساعة في شاشة التوقف:</span>
          <button type="button" class="modal-tab-btn focusable ${state.screensaverShowPrayerLine !== false ? 'is-active' : ''}" data-modal-action="toggle-screensaver-prayer-line">
            ${state.screensaverShowPrayerLine !== false ? 'مُفعّل' : 'مخفي'}
          </button>
        </div>
      </div>
    `;
  } else if (activeSec.id === 'backup') {
    const sc = Array.isArray(state.selfCheckResults) ? state.selfCheckResults : [];
    const scHtml = sc.length
      ? sc
          .map(
            (/** @type {any} */ r) => `
        <div style="display:flex;justify-content:space-between;gap:10px;padding:6px 0;border-bottom:1px solid rgba(255,255,255,.06);">
          <span>${r.ok ? '✅' : '❌'} ${escapeHtml(r.label)}</span>
          <span style="color:var(--text-secondary);font-size:12px;">${escapeHtml(r.detail)}</span>
        </div>`
          )
          .join('')
      : '<div style="font-size:12.5px;color:var(--text-secondary);">اضغط «تشغيل الفحص» لعرض النتائج.</div>';
    detailBodyHtml = `
      <div class="settings-group-block">
        <div class="settings-group-title">نسخة احتياطية للإعدادات</div>
        <div style="font-size:12.5px;color:var(--text-secondary);margin-bottom:8px;">
          تنزيل ملف JSON يحتوي كل إعداداتك. استخدمه لنقلها إلى جهاز آخر أو للحفظ.
        </div>
        <div class="modal-tabs-strip">
          <button type="button" class="modal-tab-btn focusable is-active" data-modal-action="download-settings-backup">تنزيل نسخة</button>
          <button type="button" class="modal-tab-btn focusable" data-modal-action="restore-settings-backup">استعادة من ملف</button>
        </div>
      </div>
      <div class="settings-group-block">
        <div class="settings-group-title">إعادة ضبط</div>
        <div style="font-size:12.5px;color:var(--text-secondary);margin-bottom:8px;">
          يمسح التفضيلات ويعيد التطبيق إلى حالتها الأولى. اضغط مرتين للتأكيد.
        </div>
        <div class="modal-tabs-strip">
          <button type="button" class="modal-tab-btn focusable" data-modal-action="reset-all-settings">إعادة ضبط كل الإعدادات</button>
        </div>
      </div>
      <div class="settings-group-block">
        <div class="settings-group-title">فحص داخلي</div>
        <div style="font-size:12.5px;color:var(--text-secondary);margin-bottom:8px;">
          يفحص التخزين، العناصر، الأذان، والجهاز، ويعرض النتيجة.
        </div>
        <div class="modal-tabs-strip">
          <button type="button" class="modal-tab-btn focusable is-active" data-modal-action="run-self-check">تشغيل الفحص</button>
        </div>
        <div style="margin-top:10px;">${scHtml}</div>
      </div>
    `;
  } else if (activeSec.id === 'setup') {
    detailBodyHtml = `
      <div class="settings-group-block">
        <div class="settings-group-title">الإعداد الكامل (Full Setup عبر ADB المحلي)</div>
        <div style="font-size:12.5px;color:var(--text-secondary);margin-bottom:8px;">
          يتطلب تفعيل تصحيح USB (USB debugging) على التلفاز. يُنفّذ تلقائياً ويُتيح التراجع ومؤقت أمان 300 ثانية.
        </div>
        <div class="modal-tabs-strip">
          <button type="button" class="modal-tab-btn focusable is-active" data-modal-action="run-full-setup">جهّز كل شي</button>
          <button type="button" class="modal-tab-btn focusable" data-modal-action="undo-full-setup">تراجع</button>
          <button type="button" class="modal-tab-btn focusable" data-modal-action="set-default-screensaver">تعيين شاشة التوقف</button>
          <button type="button" class="modal-tab-btn focusable" data-modal-action="set-default-launcher">تعيين كواجهة أساسية</button>
          <button type="button" class="modal-tab-btn focusable" data-modal-action="grant-overlay-permission">منح إذن الأذان فوق التطبيقات</button>
        </div>
      </div>
    `;
  } else if (activeSec.id === 'device') {
    // Clicking the "device settings" entry opens the real device settings directly;
    // no inner content is rendered here on purpose.
    detailBodyHtml = '';
  }

  // Pro mode: restore the original split layout (nav pane + detail pane).
  if (state.proListMode === true) {
    const deviceBtnHtml = activeSec.id === 'device'
      ? `<button type="button" class="modal-tab-btn focusable is-active" data-modal-action="open-real-device-settings">فتح إعدادات الجهاز</button>`
      : '';
    return `
      ${renderModalHeader('الإعدادات · تخصيص الواجهة الرئيسية', -1, 6, showHints)}
      <div class="settings-split-layout">
        <aside class="settings-nav-pane" aria-label="أقسام الإعدادات الرئيسية">
          ${navItemsHtml}
        </aside>
        <section class="settings-detail-pane" aria-live="polite">
          <div class="settings-detail-header">
            <div>
              <div class="settings-detail-title">${activeSec.label}</div>
              <div class="settings-detail-link-note">مرتبط بـ: ${activeSec.linkedArea}</div>
            </div>
            <button
              type="button"
              class="settings-link-jump-btn focusable"
              data-modal-action="focus-linked-section"
              data-section-id="${activeSec.id}"
            >
              ${activeSec.jumpLabel}
            </button>
          </div>
          ${detailBodyHtml}${deviceBtnHtml}
        </section>
      </div>
    `;
  }

  // Drill-down list (simple/medium variants).
  const isDetailView = state.settingsView === 'detail' && activeSec.id !== 'device';
  // Three levels: settings list -> the section's headings -> one heading's contents.
  // Splitting the finished body keeps every section's own markup untouched.
  const drillGroups = isDetailView && detailBodyHtml ? splitSettingsGroups(detailBodyHtml) : [];
  const storedGroupIdx =
    isDetailView && state.settingsGroupSec === activeSec.id && Number.isInteger(state.settingsGroupIdx)
      ? Number(state.settingsGroupIdx)
      : null;
  const activeGroupIdx =
    storedGroupIdx !== null && drillGroups[storedGroupIdx] ? storedGroupIdx : null;
  // A single heading needs no middle level: show its contents straight away.
  const showGroupList =
    isDetailView && drillGroups.length > 1 && activeGroupIdx === null;

  if (!isDetailView) {
    // Main list view.
    const settingsListHtml = sections
      .map((sec, idx) => `
        <button
          type="button"
          class="settings-nav-item focusable"
          data-modal-action="${sec.id === 'device' ? 'open-real-device-settings' : 'select-settings-section'}"
          ${sec.id === 'device' ? '' : `data-idx="${idx}"`}
        >
          <span class="settings-nav-label"><span class="settings-nav-icon">${settingsSectionIcon[sec.id] || '⚙️'}</span>${sec.label}</span>
        </button>
      `)
      .join('') + `
        <button
          type="button"
          class="settings-nav-item focusable"
          data-modal-action="onboarding-open-wizard"
        >
          <span class="settings-nav-label">✨ معالج الترحيب ${state.onboardingDone === false ? '(لم يكتمل)' : '(إعادة)'}</span>
        </button>
      `;

    return `
      ${renderModalHeader('الإعدادات', -1, 6, showHints)}
      <div class="settings-accordion-list ${state.gridListMode === true ? 'is-grid-list' : (state.simpleListMode === true ? 'is-simple-list' : 'is-pro-list')}" aria-label="أقسام الإعدادات">
        ${settingsListHtml}
      </div>
    `;
  }

  // Detail view header, shared by the titles level and the contents level.
  const deviceBtnHtml = activeSec.id === 'device'
    ? `<button type="button" class="modal-tab-btn focusable is-active" data-modal-action="open-real-device-settings">فتح إعدادات الجهاز</button>`
    : '';
  const sectionHeadingHtml = `<span class="settings-nav-icon">${settingsSectionIcon[activeSec.id] || '⚙️'}</span> ${activeSec.label}`;

  // Second level: the section's headings replace the settings list.
  if (showGroupList) {
    return `
      ${renderModalHeader('الإعدادات', -1, 6, showHints)}
      <div class="settings-detail-view">
        <button type="button" class="settings-back-btn focusable" data-modal-action="settings-back">◀ رجوع</button>
        <div class="settings-detail-title">${sectionHeadingHtml}</div>
        <div class="settings-group-list ${state.gridListMode === true ? 'is-grid' : ''}" aria-label="عناوين ${escapeHtml(activeSec.label)}">
          ${drillGroups
            .map(
              (group, idx) => `
            <button
              type="button"
              class="settings-group-item focusable ${idx === state.settingsLastGroup ? 'is-last' : ''}"
              data-modal-action="select-settings-group"
              data-group="${idx}"
              data-section-id="${activeSec.id}"
            >
              <span class="settings-group-item-label">${escapeHtml(group.title)}</span>
              <span class="settings-group-item-count">${group.count > 0 ? `${group.count} خيار` : 'معلومات'}</span>
            </button>
          `
            )
            .join('')}
        </div>
      </div>
    `;
  }

  // Third level: only the chosen heading's contents.
  const activeGroup = activeGroupIdx === null ? null : drillGroups[activeGroupIdx];
  const bodyHtml = activeGroup ? activeGroup.html : detailBodyHtml;

  return `
    ${renderModalHeader('الإعدادات', -1, 6, showHints)}
    <div class="settings-detail-view">
      <button type="button" class="settings-back-btn focusable" data-modal-action="settings-back">◀ رجوع</button>
      <div class="settings-detail-title">${sectionHeadingHtml}</div>
      ${activeGroup ? `<div class="settings-group-crumb">${escapeHtml(activeGroup.title)}</div>` : ''}
      <div class="settings-inline-body${activeGroup ? ' is-single-group' : ''}${activeGroup && activeGroup.dense ? ' is-dense-grid' : ''}">${bodyHtml}${deviceBtnHtml}</div>
    </div>
  `;
}

/**
 * Split a finished settings section body into its titled blocks, so simple and grid
 * list modes can show one level per block: settings list -> headings -> contents.
 * A block is kept when it holds a control or readable text; empty blocks are dropped.
 * @param {string} bodyHtml
 * @returns {{ title: string, count: number, html: string, dense: boolean }[]}
 */
function splitSettingsGroups(bodyHtml) {
  if (!bodyHtml || typeof document === 'undefined') return [];
  const probe = document.createElement('div');
  probe.innerHTML = bodyHtml;
  /** @type {{ title: string, count: number, html: string, dense: boolean }[]} */
  const groups = [];
  /** @type {HTMLElement[]} */
  let loose = [];

  const pushGroup = (/** @type {HTMLElement} */ el, /** @type {string} */ title) => {
    const count = el.querySelectorAll('.focusable').length;
    const readable = (el.textContent || '').trim().length >= 12;
    if (count === 0 && !readable) return;
    // Compact, input-free button lists read better in two columns on a TV.
    const dense =
      count >= 10 &&
      !el.querySelector('input, select, textarea') &&
      Boolean(el.querySelector('.settings-reorder-list'));
    groups.push({ title, count, html: el.outerHTML, dense });
  };

  const flushLoose = () => {
    if (loose.length === 0) return;
    const wrap = document.createElement('div');
    wrap.className = 'settings-group-block';
    loose.forEach((node) => wrap.appendChild(node));
    loose = [];
    pushGroup(wrap, 'الخيارات العامة');
  };

  Array.from(probe.children).forEach((child) => {
    const el = /** @type {HTMLElement} */ (child);
    if (!el.classList.contains('settings-group-block')) {
      loose.push(el);
      return;
    }
    flushLoose();
    const titleEl = el.querySelector('.settings-group-title');
    const title = titleEl ? (titleEl.textContent || '').trim() : '';
    // The heading name already shows above the controls, so drop the inner copy.
    if (titleEl && title) titleEl.remove();
    pushGroup(el, title || 'الخيارات العامة');
  });
  flushLoose();

  // Two untitled blocks in one section would show the same label twice.
  const seen = new Map();
  groups.forEach((group) => {
    const times = (seen.get(group.title) || 0) + 1;
    seen.set(group.title, times);
    if (times > 1) group.title = `${group.title} (${times})`;
  });
  return groups;
}
