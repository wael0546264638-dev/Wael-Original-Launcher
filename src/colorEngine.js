// @ts-check

/**
 * Convert RGB [0..255] to HSL [h: 0..1, s: 0..1, l: 0..1].
 * @param {number} r
 * @param {number} g
 * @param {number} b
 * @returns {[number, number, number]}
 */
function rgbToHsl(r, g, b) {
  const rn = r / 255;
  const gn = g / 255;
  const bn = b / 255;
  const max = Math.max(rn, gn, bn);
  const min = Math.min(rn, gn, bn);
  const l = (max + min) / 2;
  let h = 0;
  let s = 0;

  if (max !== min) {
    const d = max - min;
    s = l > 0.5 ? d / (2 - max - min) : d / (max + min);
    switch (max) {
      case rn:
        h = (gn - bn) / d + (gn < bn ? 6 : 0);
        break;
      case gn:
        h = (bn - rn) / d + 2;
        break;
      default:
        h = (rn - gn) / d + 4;
        break;
    }
    h /= 6;
  }
  return [h, s, l];
}

/**
 * Convert HSL [0..1] back to RGB [0..255].
 * @param {number} h
 * @param {number} s
 * @param {number} l
 * @returns {[number, number, number]}
 */
function hslToRgb(h, s, l) {
  if (s === 0) {
    const v = Math.round(l * 255);
    return [v, v, v];
  }
  /**
   * @param {number} p
   * @param {number} q
   * @param {number} t
   * @returns {number}
   */
  const hue2rgb = (p, q, t) => {
    let tn = t;
    if (tn < 0) tn += 1;
    if (tn > 1) tn -= 1;
    if (tn < 1 / 6) return p + (q - p) * 6 * tn;
    if (tn < 1 / 2) return q;
    if (tn < 2 / 3) return p + (q - p) * (2 / 3 - tn) * 6;
    return p;
  };
  const q = l < 0.5 ? l * (1 + s) : l + s - l * s;
  const p = 2 * l - q;
  return [
    Math.round(hue2rgb(p, q, h + 1 / 3) * 255),
    Math.round(hue2rgb(p, q, h) * 255),
    Math.round(hue2rgb(p, q, h - 1 / 3) * 255),
  ];
}

/**
 * Clamp and lift an extracted color so it has crisp contrast on dark glass
 * without becoming neon or garish.
 * @param {[number, number, number]} rawRgb
 * @returns {[number, number, number]}
 */
export function normalizeAccentForDarkGlass(rawRgb) {
  const [h, s, l] = rgbToHsl(rawRgb[0], rawRgb[1], rawRgb[2]);
  const tunedS = Math.min(0.84, Math.max(0.56, s * 1.15));
  const tunedL = Math.min(0.74, Math.max(0.62, l));
  return hslToRgb(h, tunedS, tunedL);
}

/**
 * Convert #RRGGBB hex string to [r, g, b].
 * @param {string} hex
 * @returns {[number, number, number]}
 */
export function hexToRgb(hex) {
  const clean = String(hex || '').replace('#', '').trim();
  if (clean.length !== 6) return [56, 189, 248];
  const r = parseInt(clean.slice(0, 2), 16);
  const g = parseInt(clean.slice(2, 4), 16);
  const b = parseInt(clean.slice(4, 6), 16);
  if ([r, g, b].some((n) => Number.isNaN(n))) return [56, 189, 248];
  return [r, g, b];
}

/**
 * Convert [r, g, b] to #rrggbb hex string.
 * @param {[number, number, number]} rgb
 * @returns {string}
 */
export function rgbToHex(rgb) {
  return (
    '#' +
    rgb
      .map((n) => Math.max(0, Math.min(255, Math.round(n))).toString(16).padStart(2, '0'))
      .join('')
  );
}

/**
 * Extract the dominant vibrant accent RGB color from an HTMLImageElement via HTML5 Canvas.
 * Falls back gracefully to the wallpaper's curated fallback RGB if Canvas fails.
 * @param {HTMLImageElement} imgEl
 * @param {[number, number, number]} fallbackRgb
 * @returns {{ dominantRgb: [number, number, number], accentRgb: [number, number, number] }}
 */
export function extractDominantColors(imgEl, fallbackRgb) {
  try {
    const width = 72;
    const height = 40;
    const canvas = document.createElement('canvas');
    canvas.width = width;
    canvas.height = height;
    const ctx = canvas.getContext('2d', { willReadFrequently: true });
    if (!ctx) {
      return {
        dominantRgb: fallbackRgb,
        accentRgb: normalizeAccentForDarkGlass(fallbackRgb),
      };
    }

    ctx.drawImage(imgEl, 0, 0, width, height);
    const { data } = ctx.getImageData(0, 0, width, height);

    const BINS = 24;
    const bins = Array.from({ length: BINS }, () => ({
      weight: 0,
      rSum: 0,
      gSum: 0,
      bSum: 0,
    }));

    for (let i = 0; i < data.length; i += 4) {
      const r = data[i];
      const g = data[i + 1];
      const b = data[i + 2];
      const a = data[i + 3];
      if (a < 200) continue;

      const [h, s, l] = rgbToHsl(r, g, b);
      // Skip washed-out highlights and deep shadows so scenic color shines through
      if (l < 0.16 || l > 0.85 || s < 0.14) continue;

      const binIdx = Math.min(BINS - 1, Math.floor(h * BINS));
      const vibrancyWeight = (0.4 + s * 1.6) * (1 - Math.abs(l - 0.52));
      bins[binIdx].weight += vibrancyWeight;
      bins[binIdx].rSum += r * vibrancyWeight;
      bins[binIdx].gSum += g * vibrancyWeight;
      bins[binIdx].bSum += b * vibrancyWeight;
    }

    let bestBin = bins[0];
    for (const bin of bins) {
      if (bin.weight > bestBin.weight) {
        bestBin = bin;
      }
    }

    if (bestBin.weight <= 0) {
      return {
        dominantRgb: fallbackRgb,
        accentRgb: normalizeAccentForDarkGlass(fallbackRgb),
      };
    }

    /** @type {[number, number, number]} */
    const dominantRgb = [
      Math.round(bestBin.rSum / bestBin.weight),
      Math.round(bestBin.gSum / bestBin.weight),
      Math.round(bestBin.bSum / bestBin.weight),
    ];

    return {
      dominantRgb,
      accentRgb: normalizeAccentForDarkGlass(dominantRgb),
    };
  } catch {
    return {
      dominantRgb: fallbackRgb,
      accentRgb: normalizeAccentForDarkGlass(fallbackRgb),
    };
  }
}

/**
 * Mix base dark glass RGB (22, 28, 42) with ratio of dominant wallpaper RGB.
 * @param {[number, number, number]} dominantRgb
 * @param {number} ratio
 * @returns {[number, number, number]}
 */
function tintDarkGlass(dominantRgb, ratio) {
  const base = [22, 28, 42];
  return [
    Math.round(base[0] * (1 - ratio) + dominantRgb[0] * ratio),
    Math.round(base[1] * (1 - ratio) + dominantRgb[1] * ratio),
    Math.round(base[2] * (1 - ratio) + dominantRgb[2] * ratio),
  ];
}

/**
 * Apply extracted colors to CSS custom properties on :root so every surface,
 * focus ring, pagination dot, progress bar, and highlighted row adapts live.
 * @param {[number, number, number]} dominantRgb
 * @param {[number, number, number]} accentRgb
 */
export function applyAdaptiveTheme(dominantRgb, accentRgb, tintStrength = 1) {
  const root = document.documentElement;
  const rawTint = Number(tintStrength);
  const ts = Math.max(0, Math.min(2, Number.isFinite(rawTint) ? rawTint : 1));
  const cardGlass = tintDarkGlass(dominantRgb, 0.12 * ts);
  const tickerGlass = tintDarkGlass(dominantRgb, 0.15 * ts);
  const dividerTint = tintDarkGlass(dominantRgb, 0.18 * ts);

  root.style.setProperty('--accent-rgb', `${accentRgb[0]}, ${accentRgb[1]}, ${accentRgb[2]}`);
  root.style.setProperty('--accent-color', `rgb(${accentRgb[0]}, ${accentRgb[1]}, ${accentRgb[2]})`);
  root.style.setProperty('--dominant-rgb', `${dominantRgb[0]}, ${dominantRgb[1]}, ${dominantRgb[2]}`);

  // Main Info Card: rgba(..., var(--card-bg-alpha, 0.78)) tinted with 12% dominant wallpaper color
  root.style.setProperty(
    '--card-glass-rgb',
    `${cardGlass[0]}, ${cardGlass[1]}, ${cardGlass[2]}`
  );
  root.style.setProperty(
    '--card-glass-bg',
    `rgba(${cardGlass[0]}, ${cardGlass[1]}, ${cardGlass[2]}, var(--card-bg-alpha, 0.78))`
  );
  root.style.setProperty(
    '--ticker-glass-rgb',
    `${tickerGlass[0]}, ${tickerGlass[1]}, ${tickerGlass[2]}`
  );
  // Subtle tinted hairline divider at alpha 0.65
  root.style.setProperty(
    '--row-divider',
    `rgba(${Math.min(255, dividerTint[0] + 68)}, ${Math.min(255, dividerTint[1] + 74)}, ${Math.min(255, dividerTint[2] + 84)}, 0.65)`
  );
}
