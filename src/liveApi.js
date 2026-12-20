
import { FOREX_COMMODITIES_CATALOG, FOREX_CURRENCIES_AR, TICKER_MARKETS } from './data.js';
import { ARAB_COUNTRIES, findCountryAndCityById, getCountryByCode } from './locationsData.js';

/**
 * Normalize either a legacy cityId string or a full location object.
 * @param {string | { lat?: number, lon?: number, name?: string, cityName?: string, countryName?: string, countryCode?: string, timeZone?: string, method?: number }} locOrId
 */
function resolveLocParams(locOrId) {
  if (typeof locOrId === 'string') {
    const found = findCountryAndCityById(locOrId);
    return {
      lat: found.city.lat,
      lon: found.city.lon,
      name: found.city.name,
      countryName: found.country.name,
      countryCode: found.country.code,
      timeZone: found.city.timeZone || found.country.timeZone || 'auto',
      method: found.country.method || 4,
      gl: found.country.gl || 'PS',
      ceid: found.country.ceid || 'PS:ar',
    };
  }
  const cMeta = getCountryByCode(locOrId?.countryCode || 'PS');
  return {
    lat: Number(locOrId?.lat ?? 31.8611),
    lon: Number(locOrId?.lon ?? 35.4618),
    name: locOrId?.cityName || locOrId?.name || 'أريحا',
    countryName: locOrId?.countryName || cMeta.name,
    countryCode: (locOrId?.countryCode || cMeta.code || 'PS').toUpperCase(),
    timeZone: locOrId?.timeZone || cMeta.timeZone || 'auto',
    method: Number(locOrId?.method ?? cMeta.method ?? 4),
    gl: cMeta.gl || 'PS',
    ceid: cMeta.ceid || 'PS:ar',
  };
}

/** @type {Record<string, string>} */
const TEAM_ARABIC = {
  'Real Madrid': 'ريال مدريد',
  Barcelona: 'برشلونة',
  'Atletico Madrid': 'أتلتيكو مدريد',
  'Atlético Madrid': 'أتلتيكو مدريد',
  'Athletic Club': 'أتلتيك بلباو',
  'Real Betis': 'ريال بيتيس',
  Sevilla: 'إشبيلية',
  Villarreal: 'فياريال',
  'Real Sociedad': 'ريال سوسيداد',
  Girona: 'جيرونا',
  Osasuna: 'أوساسونا',
  Mallorca: 'مايوركا',
  'Celta Vigo': 'سيلتا فيغو',
  Valencia: 'فالنسيا',
  Getafe: 'خيتافي',
  'Rayo Vallecano': 'رايو فاييكانو',
  Espanyol: 'إسبانيول',
  Alaves: 'ألافيس',
  Leganes: 'ليغانيس',
  'Las Palmas': 'لاس بالماس',
  Valladolid: 'بلد الوليد',
  Liverpool: 'ليفربول',
  Chelsea: 'تشيلسي',
  Arsenal: 'أرسنال',
  'Manchester City': 'مانشستر سيتي',
  'Manchester United': 'مانشستر يونايتد',
  Brighton: 'برايتون',
  'Brighton & Hove Albion': 'برايتون',
  'Nottingham Forest': 'نوتينغهام فورست',
  'Aston Villa': 'أستون فيلا',
  'Newcastle United': 'نيوكاسل يونايتد',
  'Tottenham Hotspur': 'توتنهام',
  Tottenham: 'توتنهام',
  Bournemouth: 'بورنموث',
  Fulham: 'فولهام',
  Brentford: 'برينتفورد',
  'West Ham United': 'وست هام',
  Everton: 'إيفرتون',
  'Crystal Palace': 'كريستال بالاس',
  Wolverhampton: 'وولفرهامبتون',
  Wolves: 'وولفرهامبتون',
  'Bayern Munich': 'بايرن ميونخ',
  'Paris Saint-Germain': 'باريس سان جيرمان',
  Inter: 'إنتر ميلان',
  'Internazionale': 'إنتر ميلان',
  'AC Milan': 'ميلان',
  Juventus: 'يوفنتوس',
  'Bayer Leverkusen': 'باير ليفركوزن',
  'Borussia Dortmund': 'بوروسيا دورتموند',
};

/** @param {string} name */
function localizeTeam(name) {
  return TEAM_ARABIC[name] || name;
}

/**
 * Fetch JSON with timeout so offline/slow endpoints fail fast and cleanly.
 * @param {string} url
 * @param {number} [timeoutMs]
 */
async function fetchJson(url, timeoutMs = 8000) {
  const controller = new AbortController();
  const timer = globalThis.setTimeout(() => controller.abort(), timeoutMs);
  try {
    const res = await fetch(url, { signal: controller.signal });
    if (!res.ok) throw new Error(`HTTP ${res.status}`);
    return await res.json();
  } finally {
    globalThis.clearTimeout(timer);
  }
}

/**
 * Format 24-hour "HH:MM" or ISO timestamp to Arabic 12-hour format ("2:15 م" / "5:04 ص").
 * @param {number} hour24
 * @param {number} minute
 */
export function formatArabic12h(hour24, minute) {
  const period = hour24 >= 12 ? 'م' : 'ص';
  const h12 = hour24 % 12 || 12;
  const mm = String(minute).padStart(2, '0');
  return `${h12}:${mm} ${period}`;
}

/** @param {number} hour24 */
function formatHourOnlyArabic(hour24) {
  const period = hour24 >= 12 ? 'م' : 'ص';
  const h12 = hour24 % 12 || 12;
  return `${h12} ${period}`;
}

/**
 * Map WMO weather code to Arabic condition & local SVG icon key.
 * @param {number} code
 * @param {number} [isDay]
 * @returns {{ condition: string, icon: string }}
 */
function mapWmoCode(code, isDay = 1) {
  if (code === 0) {
    return { condition: isDay ? 'صافٍ ومشمس' : 'صافٍ', icon: isDay ? 'sun' : 'night' };
  }
  if (code === 1 || code === 2) {
    return { condition: 'غائم جزئياً', icon: isDay ? 'partly' : 'night' };
  }
  if (code === 3) {
    return { condition: 'غائم', icon: 'cloudy' };
  }
  if (code === 45 || code === 48) {
    return { condition: 'ضباب خفيف', icon: 'cloudy' };
  }
  if (code >= 51 && code <= 57) {
    return { condition: 'رذاذ خفيف', icon: 'rain' };
  }
  if ((code >= 61 && code <= 67) || (code >= 80 && code <= 82)) {
    return { condition: code === 61 || code === 80 ? 'مطر خفيف' : 'أمطار متفرقة', icon: 'rain' };
  }
  if (code >= 95) {
    return { condition: 'عاصفة رعدية', icon: 'rain' };
  }
  return { condition: 'غائم', icon: 'cloudy' };
}

/**
 * 1. Open-Meteo Live Weather tied to exact coordinates & timezone
 * @param {string | any} locOrId
 */
export async function fetchLiveWeather(locOrId) {
  const loc = resolveLocParams(locOrId);
  const tzParam = loc.timeZone && loc.timeZone !== 'auto' ? encodeURIComponent(loc.timeZone) : 'auto';
  const url =
    `https://api.open-meteo.com/v1/forecast?latitude=${loc.lat}&longitude=${loc.lon}` +
    `&current=temperature_2m,apparent_temperature,relative_humidity_2m,weather_code,wind_speed_10m,is_day` +
    `&hourly=temperature_2m,precipitation_probability,weather_code,is_day` +
    `&daily=weather_code,temperature_2m_max,temperature_2m_min,precipitation_probability_max,sunrise,sunset` +
    `&timezone=${tzParam}&forecast_days=5`;

  const data = await fetchJson(url);
  if (!data?.current || !data?.hourly || !data?.daily) throw new Error('Invalid weather data');

  const resolvedTz = String(data.timezone || loc.timeZone || 'Asia/Hebron');
  const curMeta = mapWmoCode(Number(data.current.weather_code), Number(data.current.is_day ?? 1));

  // Build "YYYY-MM-DDTHH" in the location's resolved timezone so hourly starts cleanly from location's current hour
  let nowHourIso = '';
  try {
    const parts = new Intl.DateTimeFormat('en-CA', {
      timeZone: resolvedTz,
      year: 'numeric',
      month: '2-digit',
      day: '2-digit',
      hour: '2-digit',
      hour12: false,
    }).formatToParts(new Date());
    const y = parts.find((p) => p.type === 'year')?.value;
    const m = parts.find((p) => p.type === 'month')?.value;
    const d = parts.find((p) => p.type === 'day')?.value;
    const h = parts.find((p) => p.type === 'hour')?.value;
    nowHourIso = `${y}-${m}-${d}T${h === '24' ? '00' : h}`;
  } catch {
    nowHourIso = String(data.current.time || '').slice(0, 13);
  }

  let startIdx = data.hourly.time.findIndex((/** @type {string} */ t) => t.slice(0, 13) >= nowHourIso);
  if (startIdx < 0) startIdx = 0;

  const hourly = [];
  for (let i = startIdx; i < Math.min(data.hourly.time.length, startIdx + 12); i++) {
    const timeStr = String(data.hourly.time[i] || '');
    const hh = Number(timeStr.slice(11, 13) || 0);
    const wMeta = mapWmoCode(Number(data.hourly.weather_code[i]), Number(data.hourly.is_day?.[i] ?? 1));
    hourly.push({
      time: formatHourOnlyArabic(hh),
      temp: Math.round(Number(data.hourly.temperature_2m[i])),
      rain: Math.round(Number(data.hourly.precipitation_probability?.[i] ?? 0)),
      icon: wMeta.icon,
    });
  }

  const fiveDay = data.daily.time.slice(0, 5).map((/** @type {string} */ dateStr, /** @type {number} */ idx) => {
    const dt = new Date(`${dateStr}T12:00:00Z`);
    let dayLabel = 'اليوم';
    if (idx === 1) dayLabel = 'غداً';
    else if (idx > 1) {
      try {
        dayLabel = new Intl.DateTimeFormat('ar-EG', { weekday: 'long', timeZone: 'UTC' }).format(dt);
      } catch {
        dayLabel = dateStr;
      }
    }

    const dMeta = mapWmoCode(Number(data.daily.weather_code[idx]), 1);
    const srStr = String(data.daily.sunrise[idx] || '');
    const ssStr = String(data.daily.sunset[idx] || '');
    const srH = Number(srStr.slice(11, 13) || 6);
    const srM = Number(srStr.slice(14, 16) || 0);
    const ssH = Number(ssStr.slice(11, 13) || 17);
    const ssM = Number(ssStr.slice(14, 16) || 0);
    const sunLabel = `${formatArabic12h(srH, srM)} / ${formatArabic12h(ssH, ssM)}`;

    return {
      day: dayLabel,
      condition: dMeta.condition,
      icon: dMeta.icon,
      high: Math.round(Number(data.daily.temperature_2m_max[idx])),
      low: Math.round(Number(data.daily.temperature_2m_min[idx])),
      rain: `${Math.round(Number(data.daily.precipitation_probability_max?.[idx] ?? 0))}%`,
      sun: sunLabel,
    };
  });

  return {
    resolvedTimeZone: resolvedTz,
    currentTemp: Math.round(Number(data.current.temperature_2m)),
    feelsLike: Math.round(Number(data.current.apparent_temperature)),
    condition: curMeta.condition,
    icon: curMeta.icon,
    high: fiveDay[0]?.high ?? Math.round(Number(data.current.temperature_2m)),
    low: fiveDay[0]?.low ?? Math.round(Number(data.current.temperature_2m)) - 5,
    humidity: Math.round(Number(data.current.relative_humidity_2m)),
    windSpeed: Math.round(Number(data.current.wind_speed_10m)),
    hourly,
    fiveDay,
  };
}

/**
 * 2. Aladhan API Live Prayer Times + Hijri Date + Timezone synced to exact coordinates, date & calculation method
 * @param {string | any} locOrId
 * @param {string | number} [prayerMethodOverride]
 */
export async function fetchLivePrayers(locOrId, prayerMethodOverride = 'auto', dateOffset = 0) {
  const loc = resolveLocParams(locOrId);
  const resolvedTz =
    loc.timeZone && loc.timeZone !== 'auto'
      ? loc.timeZone
      : (() => {
          try {
            return Intl.DateTimeFormat().resolvedOptions().timeZone || '';
          } catch {
            return '';
          }
        })();
  const tzPart = resolvedTz ? `&timezonestring=${encodeURIComponent(resolvedTz)}` : '';
  let localDdMmYyyy = '';
  try {
    const targetDate = new Date();
    targetDate.setDate(targetDate.getDate() + (Number(dateOffset) || 0));
    const parts = new Intl.DateTimeFormat('en-GB', {
      timeZone: loc.timeZone && loc.timeZone !== 'auto' ? loc.timeZone : undefined,
      day: '2-digit',
      month: '2-digit',
      year: 'numeric',
    }).formatToParts(targetDate);
    const dd = parts.find((p) => p.type === 'day')?.value;
    const mm = parts.find((p) => p.type === 'month')?.value;
    const yyyy = parts.find((p) => p.type === 'year')?.value;
    if (dd && mm && yyyy) localDdMmYyyy = `/${dd}-${mm}-${yyyy}`;
  } catch {
    localDdMmYyyy = '';
  }

  const effectiveMethod =
    prayerMethodOverride && String(prayerMethodOverride) !== 'auto'
      ? Number(prayerMethodOverride) || (loc.method || 4)
      : loc.method || 4;
  const offlineDate = new Date();
  offlineDate.setDate(offlineDate.getDate() + (Number(dateOffset) || 0));

  const tunePart = loc.tune ? `&tune=${encodeURIComponent(loc.tune)}` : '';
  const url = `https://api.aladhan.com/v1/timings${localDdMmYyyy}?latitude=${loc.lat}&longitude=${loc.lon}&method=${effectiveMethod}${tzPart}${tunePart}`;
  let json = null;
  try {
    json = await fetchJson(url);
  } catch (e) {
    // Offline fallback (SaudiTV parity): compute locally when API is unavailable.
    const _r = calcPrayerTimesOffline(loc, effectiveMethod, offlineDate);
    _r.dateOffset = Number(dateOffset) || 0;
    return _r;
  }
  const timings = json?.data?.timings;
  if (!timings) return calcPrayerTimesOffline(loc, effectiveMethod, offlineDate);

  const specs = [
    { id: 'fajr', key: 'Fajr', name: 'الفجر', iqamaDelay: 20 },
    { id: 'sunrise', key: 'Sunrise', name: 'الشروق', iqamaDelay: 0 },
    { id: 'dhuhr', key: 'Dhuhr', name: 'الظهر', iqamaDelay: 15 },
    { id: 'asr', key: 'Asr', name: 'العصر', iqamaDelay: 20 },
    { id: 'maghrib', key: 'Maghrib', name: 'المغرب', iqamaDelay: 10 },
    { id: 'isha', key: 'Isha', name: 'العشاء', iqamaDelay: 15 },
  ];

  const prayers = specs.map((s) => {
    const raw = String(timings[s.key] || '00:00').split(' ')[0];
    const [hh, mm] = raw.split(':').map((n) => parseInt(n, 10) || 0);
    const totalMinutes = hh * 60 + mm;
    const adhan = formatArabic12h(hh, mm);
    let iqama = '—';
    if (s.iqamaDelay > 0) {
      const iqTotal = (totalMinutes + s.iqamaDelay) % (24 * 60);
      iqama = formatArabic12h(Math.floor(iqTotal / 60), iqTotal % 60);
    }
    return {
      id: s.id,
      name: s.name,
      adhan,
      iqama,
      baseMinutes: totalMinutes,
      minutes: totalMinutes,
      iqamaDelay: s.iqamaDelay,
    };
  });

  let hijriFormatted = '';
  const h = json?.data?.date?.hijri;
  if (h?.day && h?.month?.ar && h?.year) {
    const weekday = h.weekday?.ar ? `${h.weekday.ar} · ` : '';
    hijriFormatted = `${weekday}${Number(h.day)} ${h.month.ar} ${h.year} هـ`;
  }

  return {
    prayers,
    hijriFormatted,
    metaTimezone: String(json?.data?.meta?.timezone || ''),
    effectiveMethod,
    dateOffset: Number(dateOffset) || 0,
  };
}

/**
 * Format a numeric Forex rate cleanly according to magnitude.
 * @param {number} val
 */
function formatForexRate(val) {
  if (!Number.isFinite(val)) return '—';
  if (val >= 1000) return Math.round(val).toLocaleString('en-US');
  if (val >= 100) return val.toFixed(1);
  if (val >= 10) return val.toFixed(2);
  return val.toFixed(2);
}

/**
 * 3. ExchangeRate + CoinGecko Live Ticker Markets (Supports any custom Arabic Forex pairs & commodities)
 * @param {any[]} [configuredItems]
 */
export async function fetchLiveMarkets(configuredItems) {
  const items = Array.isArray(configuredItems) && configuredItems.length > 0
    ? configuredItems
    : TICKER_MARKETS;

  const [fxRes, cgRes] = await Promise.allSettled([
    fetchJson('https://open.er-api.com/v6/latest/USD'),
    fetchJson(
      'https://api.coingecko.com/api/v3/simple/price?ids=bitcoin,ethereum,tether-gold,pax-gold,kinesis-silver&vs_currencies=usd&include_24hr_change=true'
    ),
  ]);

  const rates = fxRes.status === 'fulfilled' && fxRes.value?.rates ? fxRes.value.rates : null;
  const cg = cgRes.status === 'fulfilled' && cgRes.value ? cgRes.value : null;

  /** @type {any[]} */
  const results = [];

  for (const item of items) {
    if (item.kind === 'forex' && item.base && item.quote) {
      const bMeta = FOREX_CURRENCIES_AR.find((c) => c.code === item.base);
      const qMeta = FOREX_CURRENCIES_AR.find((c) => c.code === item.quote);
      const sym = item.symbol || qMeta?.symbol || item.quote;
      const arabicLabel =
        item.label || `${bMeta?.shortName || item.base} / ${qMeta?.shortName || item.quote}`;

      if (rates && typeof rates[item.base] === 'number' && typeof rates[item.quote] === 'number') {
        const cross = Number(rates[item.quote]) / Number(rates[item.base]);
        results.push({
          ...item,
          label: arabicLabel,
          value: `${formatForexRate(cross)} ${sym}`,
          delta: 'مباشر',
          trend: cross >= 1 ? 'up' : 'down',
        });
      } else if (item.value) {
        results.push({ ...item, label: arabicLabel });
      }
      continue;
    }

    const basePreset = FOREX_COMMODITIES_CATALOG.find(
      (c) => c.id === item.id || c.symbolKey === item.symbolKey
    );
    const label = item.label || basePreset?.label || '';

    if (item.symbolKey === 'silver' && cg?.['kinesis-silver']?.usd) {
      const sv = cg['kinesis-silver'];
      const chg = Number(sv.usd_24h_change ?? 0);
      results.push({
        ...item,
        label,
        value: `$${Number(sv.usd).toFixed(2)}`,
        delta: `${chg >= 0 ? '+' : ''}${chg.toFixed(2)}%`,
        trend: chg >= 0 ? 'up' : 'down',
      });
      continue;
    }
    if (item.symbolKey === 'gold' && cg) {
      const gold = cg['tether-gold'] || cg['pax-gold'];
      if (gold?.usd) {
        const chg = Number(gold.usd_24h_change ?? 0);
        results.push({
          ...item,
          label,
          value: `$${Math.round(Number(gold.usd)).toLocaleString('en-US')}`,
          delta: `${chg >= 0 ? '+' : ''}${chg.toFixed(2)}%`,
          trend: chg >= 0 ? 'up' : 'down',
        });
        continue;
      }
    }
    if (item.symbolKey === 'bitcoin' && cg?.bitcoin?.usd) {
      const chg = Number(cg.bitcoin.usd_24h_change ?? 0);
      results.push({
        ...item,
        label,
        value: `$${Math.round(Number(cg.bitcoin.usd)).toLocaleString('en-US')}`,
        delta: `${chg >= 0 ? '+' : ''}${chg.toFixed(2)}%`,
        trend: chg >= 0 ? 'up' : 'down',
      });
      continue;
    }
    if (item.symbolKey === 'ethereum' && cg?.ethereum?.usd) {
      const chg = Number(cg.ethereum.usd_24h_change ?? 0);
      results.push({
        ...item,
        label,
        value: `$${Math.round(Number(cg.ethereum.usd)).toLocaleString('en-US')}`,
        delta: `${chg >= 0 ? '+' : ''}${chg.toFixed(2)}%`,
        trend: chg >= 0 ? 'up' : 'down',
      });
      continue;
    }

    if (basePreset) {
      results.push({
        ...basePreset,
        ...item,
        label,
        value: item.value || basePreset.value,
        delta: item.delta || basePreset.delta,
        trend: item.trend || basePreset.trend,
      });
    }
  }

  return results;
}

/**
 * 4. ESPN Public API Standings (La Liga & EPL) + Matches Scoreboard
 */
export async function fetchLiveSports() {
  const [laligaSt, eplSt, laligaSb, eplSb, uclSb] = await Promise.allSettled([
    fetchJson('https://site.api.espn.com/apis/v2/sports/soccer/esp.1/standings'),
    fetchJson('https://site.api.espn.com/apis/v2/sports/soccer/eng.1/standings'),
    fetchJson('https://site.api.espn.com/apis/v2/sports/soccer/esp.1/scoreboard'),
    fetchJson('https://site.api.espn.com/apis/v2/sports/soccer/eng.1/scoreboard'),
    fetchJson('https://site.api.espn.com/apis/v2/sports/soccer/uefa.champions/scoreboard'),
  ]);

  /** @param {any} data */
  const parseStandings = (data) => {
    const entries = data?.children?.[0]?.standings?.entries;
    if (!Array.isArray(entries) || entries.length === 0) return null;

    /** @param {any[]} stats @param {string} name */
    const getStat = (stats, name) => {
      const found = stats.find((s) => s.name === name);
      return found ? Number(found.value ?? 0) : 0;
    };

    return entries.slice(0, 10).map((entry, idx) => {
      const stats = entry.stats || [];
      const gd = getStat(stats, 'pointDifferential');
      return {
        rank: getStat(stats, 'rank') || idx + 1,
        team: localizeTeam(entry.team?.displayName || entry.team?.shortDisplayName || ''),
        played: getStat(stats, 'gamesPlayed'),
        won: getStat(stats, 'wins'),
        draw: getStat(stats, 'ties'),
        lost: getStat(stats, 'losses'),
        gd: `${gd > 0 ? '+' : ''}${gd}`,
        points: getStat(stats, 'points'),
      };
    });
  };

  /** @type {Record<string, any>} */
  const standings = {};
  if (laligaSt.status === 'fulfilled') {
    const parsed = parseStandings(laligaSt.value);
    if (parsed) standings.laliga = parsed;
  }
  if (eplSt.status === 'fulfilled') {
    const parsed = parseStandings(eplSt.value);
    if (parsed) standings.epl = parsed;
  }

  /** @type {any[]} */
  const matches = [];
  const boards = [
    { res: laligaSb, league: 'الدوري الإسباني', channel: 'beIN Sports 1', comm: 'حفيظ دراجي' },
    { res: eplSb, league: 'الدوري الإنجليزي', channel: 'beIN Sports 2', comm: 'عصام الشوالي' },
    { res: uclSb, league: 'دوري أبطال أوروبا', channel: 'beIN Sports 3', comm: 'خليل البلوشي' },
  ];

  for (const b of boards) {
    if (b.res.status !== 'fulfilled' || !Array.isArray(b.res.value?.events)) continue;
    for (const ev of b.res.value.events) {
      const comp = ev.competitions?.[0];
      const competitors = comp?.competitors || [];
      const home = competitors.find((/** @type {any} */ c) => c.homeAway === 'home') || competitors[0];
      const away = competitors.find((/** @type {any} */ c) => c.homeAway === 'away') || competitors[1];
      if (!home || !away) continue;

      const stateType = ev.status?.type?.state || 'pre';
      const dt = new Date(ev.date);
      const dayLabel = new Intl.DateTimeFormat('ar-EG', { weekday: 'long' }).format(dt);
      const timeLabel = formatArabic12h(dt.getHours(), dt.getMinutes());

      let status = 'قادمة';
      let scoreOrTime = `${dayLabel} ${timeLabel}`;
      let displayTime = `${dayLabel} · ${timeLabel}`;

      if (stateType === 'in') {
        status = 'مباشر';
        scoreOrTime = `${home.score ?? 0} - ${away.score ?? 0}`;
        displayTime = `مباشر · ${ev.status?.type?.shortDetail || ''}`;
      } else if (stateType === 'post') {
        status = 'انتهت';
        scoreOrTime = `${home.score ?? 0} - ${away.score ?? 0}`;
        displayTime = `انتهت · ${dayLabel}`;
      }

      matches.push({
        id: ev.id,
        home: localizeTeam(home.team?.displayName || ''),
        away: localizeTeam(away.team?.displayName || ''),
        league: b.league,
        status,
        priority: stateType === 'in' ? 0 : stateType === 'pre' ? 1 : 2,
        timestamp: dt.getTime(),
        displayTime,
        scoreOrTime,
        channel: b.channel,
        commentator: b.comm,
        stadium: comp?.venue?.fullName || b.league,
      });
    }
  }

  matches.sort((a, b) => a.priority - b.priority || a.timestamp - b.timestamp);
  return {
    standings,
    matches: matches.slice(0, 8),
  };
}

/**
 * 5. AlQuran Cloud + HadeethEnc Live Daily Verse & Hadith
 */
export async function fetchLiveSacred() {
  /** @type {{ verse?: string, surah?: string, tafsir?: string, hadith?: string, hadithSource?: string, hadithSharh?: string }} */
  const out = {};

  const [quranStep, hadithStep] = await Promise.allSettled([
    (async () => {
      // Request random ayah via AlQuran Cloud (ar.asad), then load Arabic Uthmani text + ar.muyassar tafsir
      const rand = await fetchJson('https://api.alquran.cloud/v1/ayah/random/ar.asad');
      const ayahNum = rand?.data?.number;
      if (!ayahNum) throw new Error('Missing ayah number');
      const editions = await fetchJson(
        `https://api.alquran.cloud/v1/ayah/${ayahNum}/editions/quran-uthmani,ar.muyassar`
      );
      const list = editions?.data;
      if (!Array.isArray(list) || list.length < 2) throw new Error('Missing editions');
      const uthmani = list[0];
      const muyassar = list[1];
      return {
        verse: `﴿${uthmani.text}﴾`,
        surah: `${uthmani.surah?.name || ''} · الآية ${uthmani.numberInSurah || ''}`,
        tafsir: muyassar.text || '',
      };
    })(),
    (async () => {
      const listRes = await fetchJson(
        'https://hadeethenc.com/api/v1/hadeeths/list/?language=ar&category_id=1&page=1&per_page=20'
      );
      const items = listRes?.data;
      if (!Array.isArray(items) || items.length === 0) throw new Error('Empty HadeethEnc list');
      const picked = items[Math.floor(Math.random() * items.length)];
      const detail = await fetchJson(
        `https://hadeethenc.com/api/v1/hadeeths/one/?language=ar&id=${picked.id}`
      );
      if (!detail?.hadeeth) throw new Error('Invalid Hadeeth detail');
      const hints = Array.isArray(detail.hints) && detail.hints.length > 0
        ? ` — فوائد الحديث: ${detail.hints.slice(0, 2).join(' · ')}`
        : '';
      return {
        hadith: `«${detail.hadeeth}»`,
        hadithSource: detail.attribution || 'الموسوعة الحديثية',
        hadithSharh: `${detail.explanation || ''}${hints}`,
      };
    })(),
  ]);

  if (quranStep.status === 'fulfilled') {
    Object.assign(out, quranStep.value);
  }
  if (hadithStep.status === 'fulfilled') {
    Object.assign(out, hadithStep.value);
  }

  return out;
}

/**
 * Load a full Surah (Uthmani script + Al-Tafsir Al-Muyassar) from the bundled offline assets.
 * @param {number} surahNumber
 */
async function fetchLocalDataJson(relPath) {
  const candidates = [`../data/${relPath}`, `/assets/data/${relPath}`, `./data/${relPath}`];
  for (const url of candidates) {
    try {
      const res = await fetch(url);
      if (res.ok) return await res.json();
    } catch {
      // try next path
    }
  }
  throw new Error(`local asset unavailable: ${relPath}`);
}

export async function fetchLocalSurah(surahNumber) {
  const clamped = Math.max(1, Math.min(114, Number(surahNumber) || 1));
  const [surahsJson, uthmaniJson, tafsirJson] = await Promise.all([
    fetchLocalDataJson('quran/quran_surahs.json'),
    fetchLocalDataJson('quran/quran_uthmani.json'),
    fetchLocalDataJson('quran/tafsir_muyassar.json'),
  ]);
  const meta = (surahsJson.surahs || []).find((s) => s.number === clamped);
  const uthmaniSurah = (uthmaniJson.surahs || []).find((s) => s.number === clamped);
  const tafsirSurah = (tafsirJson.surahs || []).find((s) => s.number === clamped);
  if (!meta || !uthmaniSurah || !Array.isArray(uthmaniSurah.ayahs)) throw new Error('surah not found');
  const ayahs = uthmaniSurah.ayahs.map((text, idx) => {
    let t = String(text || '').trim();
    if (clamped !== 1 && idx === 0) {
      t = t.replace(/^بِسْمِ ٱللَّهِ ٱلرَّحْمَٰنِ ٱلرَّحِيمِ\s*/, '').trim();
    }
    const tafsirEntry = Array.isArray(tafsirSurah?.entries)
      ? tafsirSurah.entries.find((e) => Number(e.ayah) === idx + 1)
      : null;
    return {
      n: idx + 1,
      juz: Number(meta.juz || 1),
      text: t,
      tafsir: String(tafsirEntry?.text || '').trim(),
    };
  });
  return {
    number: meta.number,
    name: meta.name,
    revelation: meta.revelation === 'مكية' ? 'مكية' : 'مدنية',
    ayahCount: Number(meta.ayahCount || ayahs.length),
    juz: Number(meta.juz || 1),
    type: `${meta.revelation} · ${meta.ayahCount} آية`,
    bismillah: clamped !== 1 && clamped !== 9,
    ayahs,
  };
}

/**
 * 5b. Fetch full Surah ayahs (Uthmani script + Al-Tafsir Al-Muyassar) from AlQuran Cloud API.
 * @param {number} surahNumber
 */
export async function fetchLiveSurah(surahNumber) {
  const json = await fetchJson(
    `https://api.alquran.cloud/v1/surah/${surahNumber}/editions/quran-uthmani,ar.muyassar`,
    10500
  );
  const editions = Array.isArray(json?.data) ? json.data : [];
  const uthmani = editions[0];
  const muyassar = editions[1];
  if (!uthmani || !Array.isArray(uthmani.ayahs) || uthmani.ayahs.length === 0) {
    throw new Error('Invalid surah response');
  }
  const num = Number(uthmani.number);
  const revelation = uthmani.revelationType === 'Meccan' ? 'مكية' : 'مدنية';
  const juzNum = Number(uthmani.ayahs[0]?.juz || 1);
  return {
    number: num,
    name: uthmani.name,
    revelation,
    ayahCount: Number(uthmani.numberOfAyahs || uthmani.ayahs.length),
    juz: juzNum,
    type: `${revelation} · ${uthmani.numberOfAyahs} آية`,
    bismillah: num !== 1 && num !== 9,
    ayahs: uthmani.ayahs.map((/** @type {any} */ a, /** @type {number} */ idx) => {
      let text = String(a.text || '').trim();
      if (num !== 1 && Number(a.numberInSurah) === 1) {
        text = text.replace(/^بِسْمِ ٱللَّهِ ٱلرَّحْمَٰنِ ٱلرَّحِيمِ\s*/, '').trim();
      }
      return {
        n: Number(a.numberInSurah),
        juz: Number(a.juz || juzNum),
        text,
        tafsir: String(muyassar?.ayahs?.[idx]?.text || '').trim(),
      };
    }),
  };
}

/**
 * Strip HTML tags cleanly without unsafe DOM injection.
 * @param {string} htmlStr
 */
function cleanPlainText(htmlStr) {
  if (!htmlStr) return '';
  const doc = new DOMParser().parseFromString(htmlStr, 'text/html');
  return (doc.body.textContent || '').replace(/\s+/g, ' ').trim();
}

/**
 * Parse RSS / Atom / Arab48 pubDate strings accurately into epoch milliseconds.
 * @param {string} pubDate
 * @returns {number}
 */
function parseRssPubDate(pubDate) {
  const raw = String(pubDate || '').trim();
  if (!raw) return 0;

  // Handle "DD/MM/YYYY - HH:MM" (e.g. Arab48 "06/12/2026 - 06:50")
  const dmyMatch = raw.match(/^(\d{2})\/(\d{2})\/(\d{4})(?:\s*[-–]\s*(\d{2}):(\d{2}))?/);
  if (dmyMatch) {
    const [, dd, mm, yyyy, hh = '00', min = '00'] = dmyMatch;
    const ts = Date.parse(`${yyyy}-${mm}-${dd}T${hh}:${min}:00+02:00`);
    if (!Number.isNaN(ts)) return ts;
  }

  // Handle rss2json UTC "YYYY-MM-DD HH:MM:SS"
  if (/^\d{4}-\d{2}-\d{2} \d{2}:\d{2}:\d{2}$/.test(raw)) {
    const ts = Date.parse(`${raw.replace(' ', 'T')}Z`);
    if (!Number.isNaN(ts)) return ts;
  }

  const ts = Date.parse(raw);
  return Number.isNaN(ts) ? 0 : ts;
}

/**
 * Compute Arabic relative time string ("الآن", "منذ 20 دقيقة", "منذ 3 ساعات").
 * @param {string | number} pubDateOrTs
 */
function formatRelativeArabic(pubDateOrTs) {
  const ts = typeof pubDateOrTs === 'number' ? pubDateOrTs : parseRssPubDate(pubDateOrTs);
  if (!ts) return 'اليوم';
  const diffSec = Math.max(0, Math.floor((Date.now() - ts) / 1000));
  if (diffSec < 60) return 'الآن';
  const diffMin = Math.floor(diffSec / 60);
  if (diffMin === 1) return 'منذ دقيقة';
  if (diffMin === 2) return 'منذ دقيقتين';
  if (diffMin <= 10) return `منذ ${diffMin} دقائق`;
  if (diffMin < 60) return `منذ ${diffMin} دقيقة`;
  const diffHr = Math.floor(diffMin / 60);
  if (diffHr === 1) return 'منذ ساعة';
  if (diffHr === 2) return 'منذ ساعتين';
  if (diffHr <= 10) return `منذ ${diffHr} ساعات`;
  if (diffHr < 24) return `منذ ${diffHr} ساعة`;
  const diffDay = Math.floor(diffHr / 24);
  if (diffDay === 1) return 'أمس';
  if (diffDay === 2) return 'منذ يومين';
  return `منذ ${diffDay} أيام`;
}

/** @type {Map<string, { items: any[], ts: number }>} */
const rssClientCache = new Map();
/** @type {Map<string, Promise<any[]>>} */
const rssInFlight = new Map();
const RSS_CACHE_TTL_MS = 90 * 1000;

export function clearLiveNewsCache() {
  rssClientCache.clear();
}

/**
 * Fetch text with timeout.
 * @param {string} url
 * @param {number} [timeoutMs]
 */
async function fetchText(url, timeoutMs = 8500) {
  const controller = new AbortController();
  const timer = globalThis.setTimeout(() => controller.abort(), timeoutMs);
  try {
    const res = await fetch(url, { signal: controller.signal });
    if (!res.ok) throw new Error(`HTTP ${res.status}`);
    return await res.text();
  } finally {
    globalThis.clearTimeout(timer);
  }
}

/**
 * Convert raw parsed RSS items to normalized, chronologically sorted items (newest first).
 * @param {Array<{ rawTitle: string, rawSource?: string, rawDate: string, rawSummary?: string }>} rawItems
 * @param {string} defaultSource
 */
function normalizeAndSortRssItems(rawItems, defaultSource) {
  const now = Date.now();
  const maxFreshAgeMs = 14 * 24 * 60 * 60 * 1000;

  const mapped = rawItems
    .map((entry) => {
      const rawTitle = cleanPlainText(entry.rawTitle || '');
      if (!rawTitle) return null;
      const parts = rawTitle.split(' - ');
      const parsedSource = cleanPlainText(entry.rawSource || '');
      const inferredSource =
        parsedSource || (parts.length > 1 ? parts.pop() : defaultSource) || defaultSource;
      const headline = (parts.length > 0 ? parts.join(' - ') : rawTitle) || rawTitle;
      const pubTs = parseRssPubDate(entry.rawDate);
      const timeLabel = formatRelativeArabic(pubTs);
      const summary = cleanPlainText(entry.rawSummary || '') || headline;
      return {
        headline,
        source: inferredSource,
        time: timeLabel,
        pubTs,
        readTime: 'دقيقتان',
        summary,
        bullets: [
          `المصدر: ${inferredSource} · نُشر ${timeLabel}`,
          summary.slice(0, 140) + (summary.length > 140 ? '...' : ''),
        ],
      };
    })
    .filter(Boolean);

  // Strictly sort newest first
  mapped.sort((a, b) => (b?.pubTs || 0) - (a?.pubTs || 0));

  // Drop items older than 14 days when recent items exist
  const recentOnly = mapped.filter((item) => item && item.pubTs > 0 && now - item.pubTs <= maxFreshAgeMs);
  const chosen = recentOnly.length >= 2 ? recentOnly : mapped;
  return chosen.slice(0, 10);
}

/**
 * Parse RSS 2.0 / RDF / Atom XML document into normalized newest-first items.
 * @param {string} xmlText
 * @param {string} defaultSource
 */
function parseRssXmlText(xmlText, defaultSource) {
  const xml = new DOMParser().parseFromString(xmlText, 'text/xml');
  const itemNodes = Array.from(xml.querySelectorAll('item, entry'));
  if (itemNodes.length === 0) throw new Error('No RSS items parsed');

  const rawItems = itemNodes.map((node) => {
    const rawTitle = node.querySelector('title')?.textContent || '';
    const xmlSource = node.querySelector('source')?.textContent || '';
    const pubDate =
      node.querySelector('pubDate')?.textContent ||
      node.querySelector('updated')?.textContent ||
      node.querySelector('published')?.textContent ||
      node.getElementsByTagName('dc:date')[0]?.textContent ||
      '';
    const desc =
      node.querySelector('description')?.textContent ||
      node.querySelector('summary')?.textContent ||
      node.querySelector('content')?.textContent ||
      '';
    return {
      rawTitle,
      rawSource: xmlSource,
      rawDate: pubDate,
      rawSummary: desc,
    };
  });

  return normalizeAndSortRssItems(rawItems, defaultSource);
}

/**
 * Fetch an RSS feed via our fast server /api/rss proxy first (zero 429 limits, full breaking XML),
 * with automatic fallback to rss2json.com when running statically.
 * @param {string} rssUrl
 * @param {string} defaultSource
 * @param {boolean} [forceRefresh]
 */
async function fetchRssFeed(rssUrl, defaultSource, forceRefresh = false) {
  const cacheKey = `${rssUrl}::${defaultSource}`;
  if (!forceRefresh) {
    const cached = rssClientCache.get(cacheKey);
    if (cached && Date.now() - cached.ts < RSS_CACHE_TTL_MS) {
      return cached.items;
    }
    const existingPromise = rssInFlight.get(cacheKey);
    if (existingPromise) return existingPromise;
  }

  const job = (async () => {
    // 1. Try local Express /api/rss proxy first (instant live XML, no 3rd-party rate limits or stale cache)
    try {
      const apiUrl = `/api/rss?url=${encodeURIComponent(rssUrl)}${forceRefresh ? '&refresh=1' : ''}`;
      const xmlText = await fetchText(apiUrl, 8500);
      const parsed = parseRssXmlText(xmlText, defaultSource);
      if (parsed.length > 0) {
        rssClientCache.set(cacheKey, { items: parsed, ts: Date.now() });
        return parsed;
      }
    } catch {
      // Fall through to rss2json if running static preview or upstream Cloudflare blocks server
    }

    // 2. Fallback to rss2json (sort all returned items chronologically before slicing!)
    const proxyUrl = `https://api.rss2json.com/v1/api.json?rss_url=${encodeURIComponent(rssUrl)}`;
    const data = await fetchJson(proxyUrl, 8500);
    if (data?.status === 'ok' && Array.isArray(data.items) && data.items.length > 0) {
      const normalized = normalizeAndSortRssItems(
        data.items.map((/** @type {any} */ item) => ({
          rawTitle: item.title || '',
          rawSource: item.author || '',
          rawDate: item.pubDate || '',
          rawSummary: item.description || item.content || '',
        })),
        defaultSource
      );
      if (normalized.length > 0) {
        rssClientCache.set(cacheKey, { items: normalized, ts: Date.now() });
        return normalized;
      }
    }

    throw new Error('Empty RSS response');
  })();

  rssInFlight.set(cacheKey, job);
  try {
    return await job;
  } finally {
    rssInFlight.delete(cacheKey);
  }
}

/**
 * 6. Live Arabic News Categories (always sorted newest-first with real breaking RSS feeds)
 * @param {boolean} [forceRefresh]
 */
export async function fetchLiveNewsCategories(forceRefresh = false) {
  const feeds = [
    {
      id: 'sports',
      label: 'أخبار الرياضة',
      rss: 'https://news.google.com/rss/headlines/section/topic/SPORTS?hl=ar&gl=SA&ceid=SA:ar',
      defaultSource: 'أخبار الرياضة',
    },
    {
      id: 'palestine',
      label: 'أخبار فلسطين',
      rss: 'https://news.google.com/rss/search?q=%D9%81%D9%84%D8%B3%D8%B7%D9%8A%D9%86+when:2d&hl=ar&gl=PS&ceid=PS:ar',
      defaultSource: 'أخبار فلسطين',
    },
    {
      id: 'tech',
      label: 'أخبار التقنية',
      rss: 'https://aitnews.com/feed/',
      defaultSource: 'البوابة العربية للتقنية',
    },
    {
      id: 'world',
      label: 'أخبار العالم',
      rss: 'https://www.aljazeera.net/aljazeerarss/a7c186be-1baa-4bd4-9d80-a84db769f779/73d0e1b4-532f-45ef-b135-bfdff8b8cab9',
      defaultSource: 'الجزيرة نت',
    },
  ];

  const settled = await Promise.allSettled(
    feeds.map((f) => fetchRssFeed(f.rss, f.defaultSource, forceRefresh))
  );

  /** @type {Record<string, any[]>} */
  const updates = {};
  feeds.forEach((f, idx) => {
    const r = settled[idx];
    if (r.status === 'fulfilled' && r.value.length > 0) {
      updates[f.id] = r.value.slice(0, 6);
    }
  });
  return updates;
}

/**
 * 7. Fetch live RSS items per selected news source for World, Local (linked dynamically to active city & country), and Tech tabs.
 * Always queries fresh breaking windows and sorts combined results strictly newest-first.
 * @param {'worldNews' | 'localNews' | 'techNews'} group
 * @param {string[]} sourceIds
 * @param {string | { cityName?: string, countryName?: string, countryCode?: string, gl?: string, ceid?: string }} locOrCityName
 * @param {boolean} [forceRefresh]
 */
export async function fetchLiveNewsBySources(group, sourceIds, locOrCityName, forceRefresh = false) {
  const cityName =
    typeof locOrCityName === 'string'
      ? locOrCityName
      : locOrCityName?.cityName || 'أريحا';
  const countryCode =
    typeof locOrCityName === 'string'
      ? 'PS'
      : String(locOrCityName?.countryCode || 'PS').toUpperCase();
  const cMeta = getCountryByCode(countryCode);
  const countryName =
    typeof locOrCityName === 'string'
      ? cMeta.name
      : locOrCityName?.countryName || cMeta.name;
  const gl = typeof locOrCityName === 'string' ? 'PS' : locOrCityName?.gl || cMeta.gl || 'PS';
  const ceid = typeof locOrCityName === 'string' ? 'PS:ar' : locOrCityName?.ceid || cMeta.ceid || 'PS:ar';

  const safeCity = encodeURIComponent(cityName);
  const safeCountry = encodeURIComponent(countryName);
  const isPalestine = countryCode === 'PS';

  /** @type {Record<string, { rss: string, fallbackRss?: string, name: string }>} */
  const feedDefs = {
    // World News
    aljazeera: {
      name: 'الجزيرة نت',
      rss: 'https://www.aljazeera.net/aljazeerarss/a7c186be-1baa-4bd4-9d80-a84db769f779/73d0e1b4-532f-45ef-b135-bfdff8b8cab9',
    },
    bbc: {
      name: 'بي بي سي عربي',
      rss: 'https://feeds.bbci.co.uk/arabic/rss.xml',
    },
    alarabiya: {
      name: 'العربية نت',
      rss: 'https://news.google.com/rss/search?q=site:alarabiya.net+when:2d&hl=ar&gl=SA&ceid=SA:ar',
    },
    skynews: {
      name: 'سكاي نيوز عربية',
      rss: 'https://www.skynewsarabia.com/rss.xml',
    },
    alsharq: {
      name: 'الشرق',
      rss: 'https://al-sharq.com/rss/latestNews',
    },
    almarsad: {
      name: 'المرصد',
      rss: 'https://almarsad.co/feed/',
    },
    alroya: {
      name: 'الروية',
      rss: 'https://alroya.om/rss',
    },
    alwatansy: {
      name: 'الوطن (سوريا)',
      rss: 'https://alwatan.sy/feed',
    },
    alyaoum24: {
      name: 'اليوم 24',
      rss: 'https://alyaoum24.com/feed',
    },
    baghdadtoday: {
      name: 'بغداد اليوم',
      rss: 'https://baghdadtoday.news/rss',
    },
    eanlibya: {
      name: 'عن Libya',
      rss: 'https://www.eanlibya.com/feed/',
    },
    echorouk: {
      name: 'الشروق (الجزائر)',
      rss: 'https://www.echoroukonline.com/feed',
    },
    ennahar: {
      name: 'النهار',
      rss: 'https://www.ennaharonline.com/feed/',
    },
    lbcgroup: {
      name: 'LBC',
      rss: 'https://www.lbcgroup.tv/Rss/News/ar',
    },
    mosaiquefm: {
      name: 'موزاييك',
      rss: 'https://www.mosaiquefm.net/ar/rss',
    },
    palinfo: {
      name: 'فلسطين أونلاين',
      rss: 'https://palinfo.com/feed/',
    },
    raya: {
      name: 'الراية',
      rss: 'https://www.raya.com/rssFeed/0',
    },
    sanasy: {
      name: 'سانا',
      rss: 'https://sana.sy/feed/',
    },
    shafaq: {
      name: 'شفق',
      rss: 'https://shafaq.com/ar?rss=1',
    },
    almasryalyoum: {
      name: 'المصري اليوم',
      rss: 'https://www.almasryalyoum.com/rss/rssfeed',
    },
    almodon: {
      name: 'المدن',
      rss: 'https://www.almodon.com/rss',
    },
    alquds: {
      name: 'القدس',
      rss: 'https://www.alquds.com/feed',
    },
    altaghyeer: {
      name: 'التغيير',
      rss: 'https://www.altaghyeer.info/ar/feed/',
    },
    alwatansa: {
      name: 'الوطن (السعودية)',
      rss: 'https://www.alwatan.com.sa/rssFeed/1',
    },
    alwatan_kw: {
      name: 'الوطن (الكويت)',
      rss: 'https://www.al-watan.com/rssFeed/0',
    },
    aljarida: {
      name: 'الجريدة',
      rss: 'https://www.aljarida.com/rssFeed/1',
    },
    alraimedia: {
      name: 'الراي',
      rss: 'https://www.alraimedia.com/rssFeed/0',
    },
    omandaily: {
      name: 'عمان',
      rss: 'https://www.omandaily.om/rssFeed/0',
    },
    okaz: {
      name: 'عكاظ',
      rss: 'https://www.okaz.com.sa/rssFeed/1',
    },
    yemenmonitor: {
      name: 'يمن مونيتور',
      rss: 'https://www.yemenmonitor.com/feed',
    },
    alchourouk: {
      name: 'الشروق (تونس)',
      rss: 'https://www.alchourouk.com/rss',
    },
    hespress: {
      name: 'هسبريس',
      rss: 'https://www.hespress.com/feed',
    },
    aawsat: {
      name: 'الشرق الأوسط',
      rss: 'https://news.google.com/rss/search?q=site:aawsat.com+when:2d&hl=ar&gl=SA&ceid=SA:ar',
    },
    world_google: {
      name: 'العالم (Google)',
      rss: 'https://news.google.com/rss/headlines/section/topic/WORLD?hl=ar&gl=SA&ceid=SA:ar',
    },
    // Local News (dynamically bound to active city & country, strictly fresh)
    city_local: {
      name: `أخبار ${cityName}`,
      rss: `https://news.google.com/rss/search?q=${safeCity}+when:5d&hl=ar&gl=${gl}&ceid=${ceid}`,
      fallbackRss: `https://news.google.com/rss/search?q=${safeCountry}+when:2d&hl=ar&gl=${gl}&ceid=${ceid}`,
    },
    wafa: isPalestine
      ? {
          name: 'وكالة وفا',
          rss: 'https://news.google.com/rss/search?q=(%D9%88%D9%83%D8%A7%D9%84%D8%A9+%D9%88%D9%81%D8%A7+OR+site:wafa.ps)+when:3d&hl=ar&gl=PS&ceid=PS:ar',
        }
      : {
          name: `أخبار ${countryName}`,
          rss: `https://news.google.com/rss/search?q=${safeCountry}+when:2d&hl=ar&gl=${gl}&ceid=${ceid}`,
        },
    maan: isPalestine
      ? {
          name: 'وكالة معاً',
          rss: 'https://news.google.com/rss/search?q=(%D9%88%D9%83%D8%A7%D9%84%D8%A9+%D9%85%D8%B9%D8%A7+OR+site:maannews.net)+when:3d&hl=ar&gl=PS&ceid=PS:ar',
        }
      : {
          name: `صحافة ${countryName}`,
          rss: `https://news.google.com/rss/search?q=${safeCountry}+%D8%A3%D8%AE%D8%A8%D8%A7%D8%B1+when:2d&hl=ar&gl=${gl}&ceid=${ceid}`,
        },
    arab48: isPalestine
      ? {
          name: 'عرب 48 · المحليات',
          rss: 'https://www.arab48.com/rss',
        }
      : {
          name: `محليات ${cityName}`,
          rss: `https://news.google.com/rss/search?q=${safeCity}+${safeCountry}+when:4d&hl=ar&gl=${gl}&ceid=${ceid}`,
        },
    // Tech News (live breaking tech feeds)
    aitnews: {
      name: 'البوابة العربية للتقنية',
      rss: 'https://aitnews.com/feed/',
    },
    techworld: {
      name: 'عالم التقنية',
      rss: 'https://www.tech-wd.com/wd/feed/',
    },
    unlimit: {
      name: 'التقنية بلا حدود',
      rss: 'https://www.unlimit-tech.com/feed/',
      fallbackRss: 'https://news.google.com/rss/search?q=site:unlimit-tech.com+when:7d&hl=ar&gl=SA&ceid=SA:ar',
    },
    arageek: {
      name: 'أراجيك تك',
      rss: 'https://news.google.com/rss/headlines/section/topic/TECHNOLOGY?hl=ar&gl=SA&ceid=SA:ar',
    },
  };

  const activeIds = (Array.isArray(sourceIds) ? sourceIds : []).filter((id) => feedDefs[id]);
  if (activeIds.length === 0) return [];

  const settled = await Promise.allSettled(
    activeIds.map(async (id) => {
      const def = feedDefs[id];
      try {
        const items = await fetchRssFeed(def.rss, def.name, forceRefresh);
        if (items.length > 0) return items;
      } catch {
        // Try fallback RSS if configured
      }
      if (def.fallbackRss) {
        return fetchRssFeed(def.fallbackRss, def.name, forceRefresh);
      }
      return [];
    })
  );

  /** @type {any[]} */
  const combined = [];
  const seenTitles = new Set();
  activeIds.forEach((id, idx) => {
    const res = settled[idx];
    if (res.status === 'fulfilled' && Array.isArray(res.value)) {
      for (const item of res.value.slice(0, 5)) {
        const key = String(item.headline || '').slice(0, 48);
        if (seenTitles.has(key)) continue;
        seenTitles.add(key);
        combined.push({ ...item, sourceId: id, group });
      }
    }
  });

  // Sort combined items strictly newest-first so breaking headlines always lead
  combined.sort((a, b) => (b.pubTs || 0) - (a.pubTs || 0));
  return combined;
}

/**
 * @typedef {{ id: string, name: string, location: string, url: string, source: string, fallbackAccent: [number, number, number] }} WallpaperItem
 */

/**
 * Shuffle an array cleanly (Fisher-Yates) so repeated fetches stay fresh & varied.
 * @template T
 * @param {T[]} arr
 * @returns {T[]}
 */
function shuffleList(arr) {
  const copy = [...arr];
  for (let i = copy.length - 1; i > 0; i--) {
    const j = Math.floor(Math.random() * (i + 1));
    [copy[i], copy[j]] = [copy[j], copy[i]];
  }
  return copy;
}

/**
 * 8a. Fetch crisp HD+ landscape wallpapers from Reddit via Arctic Shift API (CORS *),
 * enforcing direct image URLs, landscape dimensions, and rejecting deleted/removed placeholders.
 * @returns {Promise<WallpaperItem[]>}
 */
export async function fetchRedditWallpapers() {
  const subreddits = ['EarthPorn', 'SkyPorn', 'wallpaper', 'CityPorn'];
  const settled = await Promise.allSettled(
    subreddits.map((sub) =>
      fetchJson(
        `https://arctic-shift.photon-reddit.com/api/posts/search?subreddit=${sub}&limit=35`,
        9000
      )
    )
  );

  /** @type {WallpaperItem[]} */
  const list = [];
  const seenUrls = new Set();

  for (const res of settled) {
    if (res.status !== 'fulfilled') continue;
    const rows = Array.isArray(res.value?.data) ? res.value.data : [];

    for (const p of rows) {
      if (!p || p.over_18 || p.is_video || p.removed_by_category) continue;

      const srcPreview = p.preview?.images?.[0]?.source;
      const width = Number(srcPreview?.width || 0);
      const height = Number(srcPreview?.height || 0);
      // Require verified landscape HD+ dimensions (>= 1280x720 and wider than tall)
      if (!width || !height || width < 1280 || height < 720 || width <= height * 1.15) {
        continue;
      }

      const rawUrl = String(p.url_overridden_by_dest || p.url || '')
        .replace(/&amp;/g, '&')
        .replace(/^http:\/\//i, 'https://');
      if (!/^https:\/\/.*\.(jpg|jpeg|png)(\?.*)?$/i.test(rawUrl)) continue;
      if (/reddit\.com\/gallery|imgur\.com\/removed/i.test(rawUrl)) continue;
      if (seenUrls.has(rawUrl)) continue;
      seenUrls.add(rawUrl);

      const title = String(p.title || 'منظر طبيعي عالي الدقة').replace(/\[.*?\]/g, '').trim();
      list.push({
        id: `reddit-${p.id}`,
        name: title.length > 34 ? `${title.slice(0, 34)}...` : title || 'خلفية عالية الدقة',
        location: `Reddit · r/${p.subreddit || 'HD'}`,
        url: rawUrl,
        source: 'Reddit',
        fallbackAccent: [76, 166, 224],
      });
      if (list.length >= 22) return shuffleList(list);
    }
  }
  return shuffleList(list);
}

/**
 * 8b. Fetch 4K UHD Bing Photo of the Day archive across multiple indices & regional markets (CORS *).
 * @returns {Promise<WallpaperItem[]>}
 */
export async function fetchBingWallpapers() {
  const markets = ['en-US', 'en-GB', 'de-DE', 'fr-FR', 'ja-JP'];
  /** @type {Array<{ mkt: string, idx: number }>} */
  const requests = [];
  for (const mkt of markets) {
    for (let idx = 0; idx < 8; idx++) {
      requests.push({ mkt, idx });
    }
  }

  const settled = await Promise.allSettled(
    requests.map(({ mkt, idx }) =>
      fetchJson(
        `https://bing.biturl.top/?resolution=1920&format=json&index=${idx}&mkt=${mkt}`,
        7500
      )
    )
  );

  /** @type {WallpaperItem[]} */
  const list = [];
  const seen = new Set();

  for (const res of settled) {
    if (res.status !== 'fulfilled') continue;
    const item = res.value;
    const imgUrl = String(item?.url || '').trim();
    if (!imgUrl || seen.has(imgUrl)) continue;
    seen.add(imgUrl);

    const rawTitle = String(item.copyright || 'خلفية Bing عالية الدقة').split('(')[0].trim();
    list.push({
      id: `bing-${item.start_date || 'hd'}-${list.length}`,
      name: rawTitle.length > 34 ? `${rawTitle.slice(0, 34)}...` : rawTitle || 'مختارات Bing HD',
      location: 'Bing · Full HD',
      url: imgUrl,
      source: 'Bing',
      fallbackAccent: [92, 168, 214],
    });
    if (list.length >= 22) break;
  }

  return list;
}

/**
 * 8c. Fetch crisp 1920px landscape photos from Wikimedia Commons Featured galleries & Wikipedia Daily Featured Image.
 * @returns {Promise<WallpaperItem[]>}
 */
export async function fetchWikipediaWallpapers() {
  const allCategories = [
    'Category:Featured_pictures_of_landscapes',
    'Category:Featured_pictures_of_mountains',
    'Category:Featured_pictures_of_sunsets',
    'Category:Featured_pictures_of_waterfalls',
    'Category:Featured_pictures_of_nature',
    'Category:Featured_pictures_of_architecture',
    'Category:Featured_pictures_of_astronomy',
  ];
  const chosenCategories = shuffleList(allCategories).slice(0, 4);

  const today = new Date();
  const yest = new Date(Date.now() - 86400000);
  /** @param {Date} d */
  const restUrlFor = (d) =>
    `https://en.wikipedia.org/api/rest_v1/feed/featured/${d.getUTCFullYear()}/${String(
      d.getUTCMonth() + 1
    ).padStart(2, '0')}/${String(d.getUTCDate()).padStart(2, '0')}`;

  const [commonsSettled, dailySettled] = await Promise.all([
    Promise.allSettled(
      chosenCategories.map((cat) =>
        fetchJson(
          'https://commons.wikimedia.org/w/api.php?action=query' +
            `&generator=categorymembers&gcmtitle=${encodeURIComponent(cat)}` +
            '&gcmtype=file&gcmlimit=30&prop=imageinfo&iiprop=url|mime|size&iiurlwidth=1280&format=json&origin=*',
          8500
        )
      )
    ),
    Promise.allSettled([fetchJson(restUrlFor(today), 7000), fetchJson(restUrlFor(yest), 7000)]),
  ]);

  /** @type {WallpaperItem[]} */
  const pool = [];
  const seen = new Set();

  for (const res of dailySettled) {
    if (res.status !== 'fulfilled') continue;
    const potd = res.value?.image;
    const orig = potd?.image;
    const w = Number(orig?.width || 0);
    const h = Number(orig?.height || 0);
    const url = String(orig?.source || potd?.thumbnail?.source || '');
    if (url && w >= 1400 && h >= 780 && w > h * 1.2 && !seen.has(url)) {
      seen.add(url);
      const rawTitle = String(potd?.title || potd?.description?.text || 'صورة اليوم من ويكيبيديا')
        .replace(/^File:/i, '')
        .replace(/\.[^.]+$/, '')
        .replace(/_/g, ' ')
        .trim();
      pool.push({
        id: `wiki-potd-${pool.length}`,
        name: rawTitle.length > 34 ? `${rawTitle.slice(0, 34)}...` : rawTitle,
        location: 'Wikipedia · صورة اليوم',
        url,
        source: 'Wikipedia',
        fallbackAccent: [110, 178, 168],
      });
    }
  }

  for (const res of commonsSettled) {
    if (res.status !== 'fulfilled') continue;
    const pages = res.value?.query?.pages ? Object.values(res.value.query.pages) : [];

    for (const page of pages) {
      const info = page?.imageinfo?.[0];
      if (!info) continue;
      const w = Number(info.width || 0);
      const h = Number(info.height || 0);
      if (w < 1600 || h < 900 || w <= h * 1.2) continue;
      if (!/^image\/(jpeg|png|webp)/i.test(String(info.mime || 'image/jpeg'))) continue;

      const imgUrl = info.thumburl || (w <= 1920 ? info.url : '');
      if (!imgUrl || seen.has(imgUrl)) continue;
      seen.add(imgUrl);

      const rawTitle = String(page.title || '')
        .replace(/^File:/i, '')
        .replace(/\.[^.]+$/, '')
        .replace(/_/g, ' ')
        .trim();
      pool.push({
        id: `wiki-${page.pageid}`,
        name: rawTitle.length > 34 ? `${rawTitle.slice(0, 34)}...` : rawTitle || 'مختارات ويكيبيديا',
        location: 'Wikipedia · HD 1280',
        url: imgUrl,
        source: 'Wikipedia',
        fallbackAccent: [110, 178, 168],
      });
    }
  }
  return shuffleList(pool).slice(0, 22);
}

/**
 * 8d. Fetch crisp 1920x1080+ photography wallpapers from Wallhaven 4K proxy (strictly sharp landscape HD+/4K).
 * @returns {Promise<WallpaperItem[]>}
 */
export async function fetchUnsplashWallpapers() {
  /** @type {[number, number, number][]} */
  const accents = [
    [82, 164, 224],
    [212, 148, 86],
    [94, 184, 142],
    [164, 134, 222],
  ];

  /** @type {WallpaperItem[]} */
  const pool = [];
  const seen = new Set();

  try {
    const whData = await fetchJson('/api/wallpapers/wallhaven', 9000);
    const items = Array.isArray(whData?.items) ? whData.items : [];
    for (const item of items) {
      const url = String(item?.url || '').trim();
      if (!url || seen.has(url)) continue;
      seen.add(url);
      pool.push({
        id: String(item.id || `wh-${pool.length}`),
        name: String(item.name || 'خلفية طبيعية فائقة الدقة').slice(0, 34),
        location: String(item.location || 'Wallhaven · 4K UHD'),
        url,
        source: 'Wallhaven',
        fallbackAccent: accents[pool.length % accents.length],
      });
    }
  } catch {
    // Fall through cleanly if proxy unavailable
  }

  return shuffleList(pool).slice(0, 22);
}

/**
 * 8e. Fetch breathtaking space, nebula, aurora & Earth photos from NASA Image Library,
 * resolving each asset's real collection.json URLs so zero broken 403 XML links are emitted.
 * @returns {Promise<WallpaperItem[]>}
 */
export async function fetchNasaWallpapers() {
  const topics = shuffleList(['nebula', 'aurora', 'galaxy', 'earth']).slice(0, 2);
  const settled = await Promise.allSettled(
    topics.map((q) =>
      fetchJson(
        `https://images-api.nasa.gov/search?q=${encodeURIComponent(q)}&media_type=image&page_size=24`,
        8500
      )
    )
  );

  /** @type {Array<{ nasaId: string, title: string, collectionHref: string }>} */
  const candidates = [];
  const seenIds = new Set();

  for (const res of settled) {
    if (res.status !== 'fulfilled') continue;
    const items = Array.isArray(res.value?.collection?.items) ? res.value.collection.items : [];
    for (const entry of items) {
      const meta = entry?.data?.[0];
      const nasaId = String(meta?.nasa_id || '');
      const collectionHref = String(entry?.href || '').replace(/^http:\/\//i, 'https://');
      const thumbHref = String(entry?.links?.[0]?.href || '');
      if (!meta || !nasaId || !collectionHref || !/\.(jpg|jpeg|png)$/i.test(thumbHref)) continue;
      if (seenIds.has(nasaId)) continue;
      seenIds.add(nasaId);
      candidates.push({
        nasaId,
        title: String(meta.title || 'صورة فضائية من ناسا').trim(),
        collectionHref,
      });
    }
  }

  const picked = shuffleList(candidates).slice(0, 18);
  const resolvedSettled = await Promise.allSettled(
    picked.map(async (c) => {
      const manifest = await fetchJson(c.collectionHref, 7000);
      if (!Array.isArray(manifest)) return null;
      const urls = manifest
        .map((/** @type {any} */ u) => String(u || '').replace(/^http:\/\//i, 'https://'))
        .filter((u) => /\.(jpg|jpeg|png)$/i.test(u));
      const bestUrl =
        urls.find((u) => /~large\.(jpg|jpeg|png)$/i.test(u)) ||
        urls.find((u) => /~orig\.(jpg|jpeg|png)$/i.test(u)) ||
        urls.find((u) => /~medium\.(jpg|jpeg|png)$/i.test(u)) ||
        '';
      if (!bestUrl) return null;
      return {
        id: `nasa-${c.nasaId}`,
        name: c.title.length > 34 ? `${c.title.slice(0, 34)}...` : c.title,
        location: 'NASA · الفضاء والأرض',
        url: bestUrl,
        source: 'NASA',
        fallbackAccent: /** @type {[number, number, number]} */ ([118, 152, 232]),
      };
    })
  );

  /** @type {WallpaperItem[]} */
  const pool = [];
  const seenUrls = new Set();
  for (const res of resolvedSettled) {
    if (res.status !== 'fulfilled' || !res.value) continue;
    if (seenUrls.has(res.value.url)) continue;
    seenUrls.add(res.value.url);
    pool.push(res.value);
  }
  return pool.slice(0, 16);
}

/**
 * Fetch high-resolution online wallpapers from a specific site or all 5 curated sources combined.
 * @param {'reddit' | 'bing' | 'wikipedia' | 'unsplash' | 'nasa' | 'all'} source
 * @returns {Promise<WallpaperItem[]>}
 */
export async function fetchOnlineWallpapers(source) {
  if (source === 'reddit') return fetchRedditWallpapers();
  if (source === 'bing') return fetchBingWallpapers();
  if (source === 'wikipedia') return fetchWikipediaWallpapers();
  if (source === 'unsplash') return fetchUnsplashWallpapers();
  if (source === 'nasa') return fetchNasaWallpapers();

  const settled = await Promise.allSettled([
    fetchBingWallpapers(),
    fetchUnsplashWallpapers(),
    fetchWikipediaWallpapers(),
    fetchRedditWallpapers(),
    fetchNasaWallpapers(),
  ]);

  /** @type {WallpaperItem[][]} */
  const buckets = settled
    .filter((r) => r.status === 'fulfilled' && Array.isArray(r.value) && r.value.length > 0)
    .map((r) => /** @type {PromiseFulfilledResult<WallpaperItem[]>} */ (r).value.slice(0, 9));

  // Interleave sources so every website contributes a rich mix of photos
  /** @type {WallpaperItem[]} */
  const combined = [];
  const seen = new Set();
  for (let i = 0; i < 9; i++) {
    for (const bucket of buckets) {
      const wp = bucket[i];
      if (!wp || seen.has(wp.url)) continue;
      seen.add(wp.url);
      combined.push(wp);
    }
  }
  return combined;
}

/**
 * 9. Manual Location Search combining Arab countries catalog + Open-Meteo Geocoding API (Arabic & English).
 * @param {string} query
 */
export async function searchLocationsOnline(query) {
  const trimmed = String(query || '').trim();
  if (!trimmed) return [];
  const qLower = trimmed.toLowerCase();

  /** @type {Array<{ id: string, cityName: string, countryName: string, countryCode: string, admin1: string, lat: number, lon: number, timeZone: string, method: number, gl: string, ceid: string }>} */
  const localMatches = [];
  for (const c of ARAB_COUNTRIES) {
    for (const city of c.cities) {
      if (
        city.name.toLowerCase().includes(qLower) ||
        city.id.toLowerCase().includes(qLower) ||
        c.name.toLowerCase().includes(qLower)
      ) {
        localMatches.push({
          id: city.id,
          cityName: city.name,
          countryName: c.name,
          countryCode: c.code,
          admin1: c.name,
          lat: city.lat,
          lon: city.lon,
          timeZone: city.timeZone || c.timeZone,
          method: c.method,
          gl: c.gl,
          ceid: c.ceid,
        });
      }
    }
  }

  /** @type {typeof localMatches} */
  const remoteMatches = [];
  try {
    let geoRes = await fetchJson(
      `https://geocoding-api.open-meteo.com/v1/search?name=${encodeURIComponent(trimmed)}&count=8&language=ar&format=json`,
      7500
    );
    if (!geoRes?.results || geoRes.results.length === 0) {
      geoRes = await fetchJson(
        `https://geocoding-api.open-meteo.com/v1/search?name=${encodeURIComponent(trimmed)}&count=8&language=en&format=json`,
        7500
      );
    }
    const items = Array.isArray(geoRes?.results) ? geoRes.results : [];
    for (const item of items) {
      const code = String(item.country_code || 'PS').toUpperCase();
      const arabMeta = ARAB_COUNTRIES.find((ac) => ac.code === code);
      remoteMatches.push({
        id: `geo-${item.id}`,
        cityName: String(item.name || trimmed),
        countryName: arabMeta ? arabMeta.name : String(item.country || code),
        countryCode: code,
        admin1: String(item.admin1 || item.country || ''),
        lat: Number(item.latitude),
        lon: Number(item.longitude),
        timeZone: String(item.timezone || arabMeta?.timeZone || 'auto'),
        method: arabMeta ? arabMeta.method : 3,
        gl: arabMeta ? arabMeta.gl : code,
        ceid: arabMeta ? arabMeta.ceid : `${code}:ar`,
      });
    }
  } catch {
    // Keep local matches smoothly if offline
  }

  const seen = new Set();
  const merged = [];
  for (const r of [...localMatches.slice(0, 6), ...remoteMatches]) {
    const key = `${r.cityName}-${r.lat.toFixed(1)}-${r.lon.toFixed(1)}`;
    if (seen.has(key)) continue;
    seen.add(key);
    merged.push(r);
    if (merged.length >= 10) break;
  }
  return merged;
}

/**
 * 10. High-precision Reverse Geocoding + Timezone Detection from exact GPS/device coordinates.
 * Combines OpenStreetMap Nominatim (Arabic), BigDataCloud fallback, and Open-Meteo exact IANA timezone.
 * @param {number} lat
 * @param {number} lon
 */
export async function reverseGeocodeLocation(lat, lon) {
  const [nomRes, bdcRes, tzRes] = await Promise.allSettled([
    fetchJson(
      `https://nominatim.openstreetmap.org/reverse?format=jsonv2&lat=${lat}&lon=${lon}&accept-language=ar&addressdetails=1`,
      7500
    ),
    fetchJson(
      `https://api.bigdatacloud.net/data/reverse-geocode-client?latitude=${lat}&longitude=${lon}&localityLanguage=ar`,
      7500
    ),
    fetchJson(
      `https://api.open-meteo.com/v1/forecast?latitude=${lat}&longitude=${lon}&current=temperature_2m&timezone=auto&forecast_days=1`,
      7500
    ),
  ]);

  let cityName = '';
  let countryCode = 'PS';
  let countryName = '';
  let timeZone = 'auto';

  if (tzRes.status === 'fulfilled' && tzRes.value?.timezone) {
    timeZone = String(tzRes.value.timezone);
  }

  if (nomRes.status === 'fulfilled' && nomRes.value?.address) {
    const addr = nomRes.value.address;
    cityName =
      addr.city ||
      addr.town ||
      addr.village ||
      addr.municipality ||
      addr.suburb ||
      addr.state_district ||
      addr.state ||
      '';
    if (addr.country_code) countryCode = String(addr.country_code).toUpperCase();
    if (addr.country) countryName = String(addr.country);
  }

  if (!cityName && bdcRes.status === 'fulfilled' && bdcRes.value) {
    const b = bdcRes.value;
    cityName = b.city || b.locality || b.principalSubdivision || '';
    if (b.countryCode) countryCode = String(b.countryCode).toUpperCase();
    if (!countryName && b.countryName) countryName = String(b.countryName);
  }

  // Match closest known Arab catalog city within ~12 km for cleanest local naming & method alignment
  let matchedCatalogCity = null;
  let matchedCatalogCountry = null;
  let bestDist = Infinity;
  for (const country of ARAB_COUNTRIES) {
    for (const c of country.cities) {
      const dLat = c.lat - lat;
      const dLon = c.lon - lon;
      const dist = Math.hypot(dLat, dLon);
      if (dist < bestDist) {
        bestDist = dist;
        matchedCatalogCity = c;
        matchedCatalogCountry = country;
      }
    }
  }

  if (matchedCatalogCity && matchedCatalogCountry && bestDist < 0.11) {
    cityName = cityName || matchedCatalogCity.name;
    if (countryCode === 'PS' || matchedCatalogCountry.code === 'PS') {
      countryCode = matchedCatalogCountry.code;
      countryName = matchedCatalogCountry.name;
    }
  }

  const arabCountry = ARAB_COUNTRIES.find((ac) => ac.code === countryCode);
  const resolvedCountryName = arabCountry ? arabCountry.name : countryName || countryCode;
  const resolvedTimeZone =
    timeZone && timeZone !== 'auto'
      ? timeZone
      : arabCountry?.timeZone || Intl.DateTimeFormat().resolvedOptions().timeZone || 'Asia/Hebron';

  return {
    cityId: matchedCatalogCity && bestDist < 0.08 ? matchedCatalogCity.id : `gps-${lat.toFixed(3)}-${lon.toFixed(3)}`,
    cityName: cityName || matchedCatalogCity?.name || 'الموقع الحالي',
    countryCode,
    countryName: resolvedCountryName,
    lat,
    lon,
    timeZone: resolvedTimeZone,
    method: arabCountry ? arabCountry.method : 3,
    gl: arabCountry ? arabCountry.gl : countryCode,
    ceid: arabCountry ? arabCountry.ceid : `${countryCode}:ar`,
    source: 'gps',
  };
}

/**
 * Fetch live local radio stations for any selected country via Radio Browser API.
 * Filters for direct HTTPS streams playable directly inside HTML5 <audio>.
 * @param {string} countryCode
 */
export async function fetchLiveLocalRadios(countryCode) {
  const code = String(countryCode || 'PS').trim().toUpperCase();
  const url = `https://de1.api.radio-browser.info/json/stations/bycountrycodeexact/${encodeURIComponent(
    code
  )}?limit=24&hidebroken=true&order=votes&reverse=true`;
  try {
    const data = await fetchJson(url, 6500);
    if (!Array.isArray(data)) return [];
    const seen = new Set();
    /** @type {Array<{ id: string, name: string, city: string, category: string, group: string, streamUrl: string }>} */
    const out = [];
    for (const s of data) {
      const streamUrl = String(s?.url_resolved || s?.url || '').trim();
      if (!/^https:\/\//i.test(streamUrl)) continue;
      if (Number(s?.hls) === 1 || /\.m3u8(\?|$)/i.test(streamUrl)) continue;
      if (seen.has(streamUrl)) continue;
      seen.add(streamUrl);
      const rawName = String(s?.name || '').trim();
      if (!rawName) continue;
      const stateName = String(s?.state || s?.country || '').trim();
      const tags = String(s?.tags || '')
        .split(',')
        .map((/** @type {string} */ t) => t.trim())
        .filter(Boolean)
        .slice(0, 2)
        .join(' · ');
      out.push({
        id: `rb-${code.toLowerCase()}-${s.stationuuid || out.length}`,
        name: rawName,
        city: stateName || code,
        category: tags || 'إذاعة محلية مباشرة',
        group: 'local',
        streamUrl,
      });
      if (out.length >= 16) break;
    }
    return out;
  } catch {
    return [];
  }
}

/**
 * Fetch the full live catalog of famous Arabic Quran reciters from MP3Quran API.
 */
export async function fetchLiveQuranReciters() {
  try {
    const data = await fetchJson('https://mp3quran.net/api/v3/radios?language=ar', 6500);
    const radios = Array.isArray(data?.radios) ? data.radios : [];
    const seen = new Set();
    /** @type {Array<{ id: string, name: string, city: string, category: string, group: string, streamUrl: string }>} */
    const out = [];
    for (const r of radios) {
      const streamUrl = String(r?.url || '').trim().replace(/^http:\/\//i, 'https://');
      const name = String(r?.name || '').trim();
      if (!streamUrl || !name || seen.has(streamUrl)) continue;
      seen.add(streamUrl);
      out.push({
        id: `mp3q-${r.id || out.length}`,
        name: name.startsWith('الشيخ') || name.startsWith('إذاعة') || name.startsWith('تلاوة') ? name : `القارئ ${name}`,
        city: 'بث قرآني مباشر (MP3Quran)',
        category: 'تلاوة متواصلة 24 ساعة',
        group: 'reciters',
        streamUrl,
      });
    }
    return out;
  } catch {
    return [];
  }
}





/**
 * Offline prayer times calculation (SaudiTV parity).
 * Uses a compact PrayTimes-style solar algorithm.
 */
export function calcPrayerTimesOffline(loc, method, date = null) {
  const lat = Number(loc?.lat) || 0;
  const lng = Number(loc?.lon) || 0;
  const tz = loc?.timeZone && loc.timeZone !== 'auto' ? loc.timeZone : 'UTC';
  const baseDate = date ? new Date(date) : new Date();

  const getTzOffsetHours = (at) => {
    try {
      const parts = new Intl.DateTimeFormat('en-US', {
        timeZone: tz,
        timeZoneName: 'longOffset',
      }).formatToParts(at);
      const name = parts.find((p) => p.type === 'timeZoneName')?.value || '';
      const match = name.match(/GMT([+-])(\d{1,2})(?::(\d{2}))?/);
      if (match) {
        const sign = match[1] === '-' ? -1 : 1;
        return sign * (Number(match[2]) + Number(match[3] || 0) / 60);
      }
    } catch (e) {
      // Older WebViews may not support longOffset.
    }
    try {
      const parts = new Intl.DateTimeFormat('en-US', {
        timeZone: tz,
        year: 'numeric',
        month: '2-digit',
        day: '2-digit',
        hour: '2-digit',
        minute: '2-digit',
        second: '2-digit',
        hour12: false,
      }).formatToParts(at);
      const get = (type) => Number(parts.find((p) => p.type === type)?.value || 0);
      const asUtc = Date.UTC(get('year'), get('month') - 1, get('day'), get('hour') % 24, get('minute'), get('second'));
      return (asUtc - at.getTime()) / 3600000;
    } catch (e) {
      return -at.getTimezoneOffset() / 60;
    }
  };

  const tzOffset = getTzOffsetHours(baseDate);

  let y = baseDate.getFullYear();
  let m = baseDate.getMonth() + 1;
  let d = baseDate.getDate();
  try {
    const parts = new Intl.DateTimeFormat('en-CA', {
      timeZone: tz,
      year: 'numeric',
      month: '2-digit',
      day: '2-digit',
    }).formatToParts(baseDate);
    y = Number(parts.find((p) => p.type === 'year')?.value || y);
    m = Number(parts.find((p) => p.type === 'month')?.value || m);
    d = Number(parts.find((p) => p.type === 'day')?.value || d);
  } catch (e) {
    // Keep local date when the time zone is not available.
  }

  // Method params
  const methods = {
    0: { fajr: 16, isha: 14, ishaMin: 0 },
    1: { fajr: 18, isha: 18, ishaMin: 0 },
    2: { fajr: 15, isha: 15, ishaMin: 0 },
    3: { fajr: 18, isha: 17, ishaMin: 0 },
    4: { fajr: 18.5, isha: 0, ishaMin: 90 },
    5: { fajr: 19.5, isha: 17.5, ishaMin: 0 },
  };
  const mp = methods[method] || methods[4];

  const rad = Math.PI / 180;
  // Julian date
  const a = Math.floor((14 - m) / 12);
  const yy = y + 4800 - a;
  const mm = m + 12 * a - 3;
  const jd = d + Math.floor((153 * mm + 2) / 5) + 365 * yy + Math.floor(yy / 4) - Math.floor(yy / 100) + Math.floor(yy / 400) - 32045;

  const D = jd - 2451545.0;
  const g = 357.529 + 0.98560028 * D;
  const q = 280.459 + 0.98564736 * D;
  const L = q + 1.915 * Math.sin(g * rad) + 0.020 * Math.sin(2 * g * rad);
  const e = 23.439 - 0.00000036 * D;
  const sinD = Math.sin(e * rad) * Math.sin(L * rad);
  const decl = Math.asin(sinD) / rad;
  const eqt = q / 15 - Math.atan2(Math.cos(e * rad) * Math.sin(L * rad), Math.cos(L * rad)) / rad / 15; // hours

  const noon = 12 + tzOffset - lng / 15 - eqt; // hours local

  function hourAngle(angle) {
    const cosH = (Math.sin(angle * rad) - Math.sin(lat * rad) * Math.sin(decl * rad)) /
      (Math.cos(lat * rad) * Math.cos(decl * rad));
    const clamped = Math.max(-1, Math.min(1, cosH));
    return Math.acos(clamped) / rad / 15; // hours
  }

  const fajr = noon - hourAngle(-mp.fajr);
  const sunrise = noon - hourAngle(-0.833);
  // Asr: Shafi (shadow factor 1). The sun altitude is positive after noon.
  const asrAlt = Math.atan(1 / (1 + Math.tan(Math.abs(lat - decl) * rad))) / rad;
  const asr = noon + hourAngle(asrAlt);
  const maghrib = noon + hourAngle(-0.833);
  let isha;
  if (mp.ishaMin > 0) {
    isha = maghrib + mp.ishaMin / 60;
  } else {
    isha = noon + hourAngle(-mp.isha);
  }
  const dhuhrAdj = noon + (2 / 60);

  function toMinutes(h) {
    let total = h * 60;
    // normalize to 0..1440
    while (total < 0) total += 1440;
    while (total >= 1440) total -= 1440;
    return Math.round(total);
  }

  const specs = [
    { id: 'fajr', name: 'الفجر', total: toMinutes(fajr), iqamaDelay: 20 },
    { id: 'sunrise', name: 'الشروق', total: toMinutes(sunrise), iqamaDelay: 0 },
    { id: 'dhuhr', name: 'الظهر', total: toMinutes(dhuhrAdj), iqamaDelay: 15 },
    { id: 'asr', name: 'العصر', total: toMinutes(asr), iqamaDelay: 20 },
    { id: 'maghrib', name: 'المغرب', total: toMinutes(maghrib), iqamaDelay: 10 },
    { id: 'isha', name: 'العشاء', total: toMinutes(isha), iqamaDelay: 15 },
  ];

  const prayers = specs.map((s) => {
    const hh = Math.floor(s.total / 60);
    const mm = s.total % 60;
    const adhan = formatArabic12h(hh, mm);
    // formatArabic12h not available here; keep 24h-ish by reusing simple
    let iqama = '—';
    if (s.iqamaDelay > 0) {
      const iqTotal = (s.total + s.iqamaDelay) % (24 * 60);
      const ih = Math.floor(iqTotal / 60);
      const im = iqTotal % 60;
      iqama = formatArabic12h(ih, im);
    }
    return {
      id: s.id,
      name: s.name,
      adhan,
      iqama,
      baseMinutes: s.total,
      minutes: s.total,
      iqamaDelay: s.iqamaDelay,
    };
  });

  // hijri fallback via native? leave empty; web native bridge may fill later
  return {
    prayers,
    hijriFormatted: '',
    metaTimezone: tz,
    effectiveMethod: method,
    dateOffset: 0,
  };
}
