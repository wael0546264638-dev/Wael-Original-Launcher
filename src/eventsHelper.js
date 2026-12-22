// @ts-check
import { GLOBAL_OCCASIONS, ISLAMIC_OCCASIONS } from './data.js';
import { getCountryByCode, NATIONAL_OCCASIONS_BY_COUNTRY } from './locationsData.js';

const AR_GREG_MONTHS = [
  'يناير',
  'فبراير',
  'مارس',
  'أبريل',
  'مايو',
  'يونيو',
  'يوليو',
  'أغسطس',
  'سبتمبر',
  'أكتوبر',
  'نوفمبر',
  'ديسمبر',
];

const HIJRI_MONTH_NAMES = [
  'محرم',
  'صفر',
  'ربيع الأول',
  'ربيع الآخر',
  'جمادى الأولى',
  'جمادى الآخرة',
  'رجب',
  'شعبان',
  'رمضان',
  'شوال',
  'ذو القعدة',
  'ذو الحجة',
];

/** @type {{ dayKey: string, lookup: Map<string, { year: number, gregDate: Date, daysLeft: number }> } | null} */
let hijriScanCache = null;

/**
 * Resolve midnight Date matching the current wall-clock calendar date in the active IANA timeZone.
 * @param {string} [timeZone]
 * @returns {Date}
 */
export function getTodayMidnightInTimeZone(timeZone) {
  const now = new Date();
  if (!timeZone || timeZone === 'auto') {
    return new Date(now.getFullYear(), now.getMonth(), now.getDate());
  }
  try {
    const parts = new Intl.DateTimeFormat('en-CA', {
      timeZone,
      year: 'numeric',
      month: '2-digit',
      day: '2-digit',
    }).formatToParts(now);
    const y = Number(parts.find((p) => p.type === 'year')?.value || now.getFullYear());
    const m = Number(parts.find((p) => p.type === 'month')?.value || now.getMonth() + 1);
    const d = Number(parts.find((p) => p.type === 'day')?.value || now.getDate());
    return new Date(y, m - 1, d);
  } catch {
    return new Date(now.getFullYear(), now.getMonth(), now.getDate());
  }
}

/**
 * Format remaining days in clear Arabic countdown phrasing.
 * @param {number} daysLeft
 * @returns {string}
 */
export function formatDaysRemaining(daysLeft) {
  if (daysLeft <= 0) return 'اليوم';
  if (daysLeft === 1) return 'غداً';
  if (daysLeft === 2) return 'بعد يومين';
  if (daysLeft <= 10) return `بعد ${daysLeft} أيام`;
  return `بعد ${daysLeft} يوماً`;
}

/**
 * Build a 360-day forward lookup of Hijri (month-day) -> Gregorian date using Intl Islamic Umm al-Qura calendar.
 * Cached once per Gregorian calendar day so repeated tab switches are instantaneous.
 * @param {string} [timeZone]
 */
function getHijriYearLookup(timeZone) {
  const midnight = getTodayMidnightInTimeZone(timeZone);
  const dayKey = `${midnight.getFullYear()}-${midnight.getMonth() + 1}-${midnight.getDate()}`;
  if (hijriScanCache && hijriScanCache.dayKey === dayKey) {
    return hijriScanCache.lookup;
  }

  /** @type {Map<string, { year: number, gregDate: Date, daysLeft: number }>} */
  const lookup = new Map();

  try {
    const fmt = new Intl.DateTimeFormat('en-u-ca-islamic-umalqura', {
      day: 'numeric',
      month: 'numeric',
      year: 'numeric',
    });

    for (let d = 0; d <= 360; d++) {
      const target = new Date(midnight.getTime() + d * 86400000);
      const parts = fmt.formatToParts(target);
      const m = Number(parts.find((p) => p.type === 'month')?.value || 0);
      const day = Number(parts.find((p) => p.type === 'day')?.value || 0);
      const yr = Number(parts.find((p) => p.type === 'year')?.value || 0);
      if (m > 0 && day > 0) {
        const key = `${m}-${day}`;
        if (!lookup.has(key)) {
          lookup.set(key, { year: yr, gregDate: target, daysLeft: d });
        }
      }
    }
  } catch {
    // Fallback handled below if runtime lacks islamic-umalqura locale
  }

  hijriScanCache = { dayKey, lookup };
  return lookup;
}

/**
 * Compute upcoming Islamic religious occasions linked dynamically to the Hijri calendar.
 * @param {string} [timeZone]
 */
export function getUpcomingIslamicEvents(timeZone) {
  const lookup = getHijriYearLookup(timeZone);
  const list = ISLAMIC_OCCASIONS.map((ev, idx) => {
    const key = `${ev.hMonth}-${ev.hDay}`;
    const match = lookup.get(key);
    const daysLeft = match ? match.daysLeft : 30 + idx * 28;
    const hYear = match?.year || 1448;
    const gregLabel = match
      ? `${match.gregDate.getDate()} ${AR_GREG_MONTHS[match.gregDate.getMonth()]} ${match.gregDate.getFullYear()}`
      : 'قريباً';

    return {
      ...ev,
      hijriDateLabel: `${ev.hDay} ${HIJRI_MONTH_NAMES[ev.hMonth - 1] || ''} ${hYear} هـ`,
      gregDateLabel: gregLabel,
      daysLeft,
      countdownLabel: formatDaysRemaining(daysLeft),
    };
  });

  list.sort((a, b) => a.daysLeft - b.daysLeft);
  return list;
}

/**
 * Compute upcoming Global occasions linked dynamically to the Gregorian calendar.
 * @param {string} [timeZone]
 */
export function getUpcomingGlobalEvents(timeZone) {
  const today = getTodayMidnightInTimeZone(timeZone);

  const list = GLOBAL_OCCASIONS.map((ev) => {
    let target = new Date(today.getFullYear(), ev.gMonth - 1, ev.gDay);
    if (target.getTime() < today.getTime()) {
      target = new Date(today.getFullYear() + 1, ev.gMonth - 1, ev.gDay);
    }
    const daysLeft = Math.round((target.getTime() - today.getTime()) / 86400000);
    return {
      ...ev,
      gregDateLabel: `${ev.gDay} ${AR_GREG_MONTHS[ev.gMonth - 1]} ${target.getFullYear()}`,
      daysLeft,
      countdownLabel: formatDaysRemaining(daysLeft),
    };
  });

  list.sort((a, b) => a.daysLeft - b.daysLeft);
  return list;
}

/**
 * Compute upcoming National Occasions dynamically for the selected country.
 * @param {string} [countryCode]
 * @param {string} [countryName]
 * @param {string} [timeZone]
 */
export function getUpcomingNationalEvents(countryCode = 'PS', countryName, timeZone) {
  const upper = String(countryCode || 'PS').toUpperCase();
  const countryMeta = getCountryByCode(upper);
  const items = NATIONAL_OCCASIONS_BY_COUNTRY[upper] || NATIONAL_OCCASIONS_BY_COUNTRY.PS;
  const resolvedCountryName = countryName || countryMeta?.name || 'فلسطين';
  const today = getTodayMidnightInTimeZone(timeZone);

  const list = items.map((ev) => {
    let target = new Date(today.getFullYear(), ev.gMonth - 1, ev.gDay);
    if (target.getTime() < today.getTime()) {
      target = new Date(today.getFullYear() + 1, ev.gMonth - 1, ev.gDay);
    }
    const daysLeft = Math.round((target.getTime() - today.getTime()) / 86400000);
    return {
      ...ev,
      countryName: resolvedCountryName,
      gregDateLabel: `${ev.gDay} ${AR_GREG_MONTHS[ev.gMonth - 1]} ${target.getFullYear()}`,
      daysLeft,
      countdownLabel: daysLeft === 0 ? 'اليوم 🎉' : formatDaysRemaining(daysLeft),
    };
  });

  list.sort((a, b) => a.daysLeft - b.daysLeft);
  return list;
}

/**
 * Format elapsed years in clear, respectful Arabic phrasing.
 * @param {number} years
 * @returns {string}
 */
export function formatYearsPassed(years) {
  if (!Number.isFinite(years) || years <= 0) return '';
  if (years === 1) return 'مضت سنة واحدة';
  if (years === 2) return 'مضت سنتان';
  if (years <= 10) return `مضى ${years} سنوات`;
  return `مضى ${years} سنة`;
}

/**
 * Compute upcoming family occasions (birthdays and memorial/death anniversaries) sorted by closest remaining days.
 * @param {Array<{ id: string, name: string, day: number, month: number, type?: string, year?: number }>} birthdays
 * @param {string} [timeZone]
 */
export function getUpcomingBirthdays(birthdays, timeZone) {
  const today = getTodayMidnightInTimeZone(timeZone);
  const list = (Array.isArray(birthdays) ? birthdays : []).map((b) => {
    const day = Math.min(31, Math.max(1, Number(b.day || 1)));
    const month = Math.min(12, Math.max(1, Number(b.month || 1)));
    const type = b.type === 'memorial' ? 'memorial' : 'birthday';
    const rawYear = Number(b.year || 0);
    const validYear =
      Number.isFinite(rawYear) && rawYear >= 1900 && rawYear <= today.getFullYear()
        ? Math.floor(rawYear)
        : 0;
    let target = new Date(today.getFullYear(), month - 1, day);
    if (target.getTime() < today.getTime()) {
      target = new Date(today.getFullYear() + 1, month - 1, day);
    }
    const daysLeft = Math.round((target.getTime() - today.getTime()) / 86400000);
    const yearsPassed = validYear > 0 ? Math.max(0, target.getFullYear() - validYear) : 0;
    const yearsLabel = type === 'memorial' && yearsPassed > 0 ? formatYearsPassed(yearsPassed) : '';
    const dateLabel =
      validYear > 0
        ? `${day} ${AR_GREG_MONTHS[month - 1]} ${validYear}`
        : `${day} ${AR_GREG_MONTHS[month - 1]}`;
    const displayTitle = type === 'memorial' ? `ذكرى وفاة ${b.name}` : b.name;
    const countdownShort =
      type === 'memorial'
        ? daysLeft === 0
          ? 'اليوم'
          : formatDaysRemaining(daysLeft)
        : daysLeft === 0
          ? 'اليوم 🎉'
          : formatDaysRemaining(daysLeft);
    const countdownLabel =
      type === 'memorial' && yearsLabel
        ? `${yearsLabel} · ${countdownShort}`
        : countdownShort;

    return {
      ...b,
      type,
      year: validYear || undefined,
      day,
      month,
      yearsPassed,
      yearsLabel,
      displayTitle,
      dateLabel,
      daysLeft,
      countdownShort,
      countdownLabel,
    };
  });

  list.sort((a, b) => a.daysLeft - b.daysLeft);
  return list;
}

export { AR_GREG_MONTHS };
