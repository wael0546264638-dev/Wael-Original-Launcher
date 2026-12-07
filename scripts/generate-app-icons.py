#!/usr/bin/env python3
"""Generate the مِحور TV app icons (favicon, PWA, Android launcher, TV banner).

No third-party modules: the mark is rasterised with plain maths and the PNG is
encoded with zlib, so this runs anywhere Python 3 is available.

The mark is a gold crescent and sparkle on a deep navy/teal glass tile.

Usage: python3 scripts/generate-app-icons.py
Output:
  public/icons/{favicon-32,icon-192,apple-touch-icon,icon-512,icon-maskable-512}.png
  android-res/mipmap-*/ic_launcher.png                       (legacy launcher icon)
  android-res/mipmap-anydpi-v26/ic_launcher.xml              (adaptive icon)
  android-res/drawable-*/ic_launcher_foreground.png          (adaptive foreground)
  android-res/drawable/tv_banner.png                         (Android TV home banner)
  android-res/values/colors.xml                              (adaptive background)
"""

import math
import os
import struct
import zlib

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
WEB_DIR = os.path.join(ROOT, "public", "icons")
ANDROID_DIR = os.path.join(ROOT, "android-res")

# Deep navy glass tile.
BG_TOP = (7, 12, 26)
BG_BOTTOM = (12, 40, 52)
BG_EDGE = (4, 7, 16)
TEAL = (56, 189, 248)
GOLD_LIGHT = (255, 232, 168)
GOLD_MID = (247, 186, 74)
GOLD_DARK = (226, 138, 34)

DESIGN = 512.0


def clamp(value, low=0.0, high=1.0):
    return max(low, min(high, value))


def mix(c1, c2, t):
    t = clamp(t)
    return tuple(a + (b - a) * t for a, b in zip(c1, c2))


def coverage(distance, pixel):
    """Antialiased coverage of a signed-distance field for one sample."""
    return clamp(0.5 - distance / pixel)


def over(base, alpha, color, add_alpha):
    """Alpha-composite `color` with `add_alpha` over an (rgb, alpha) stack."""
    if add_alpha <= 0.0:
        return base, alpha
    out_alpha = add_alpha + alpha * (1.0 - add_alpha)
    if out_alpha <= 0.0:
        return base, 0.0
    rgb = tuple(
        (color[i] * add_alpha + base[i] * alpha * (1.0 - add_alpha)) / out_alpha
        for i in range(3)
    )
    return rgb, out_alpha


def rounded_rect_sdf(x, y, cx, cy, hw, hh, r):
    dx = abs(x - cx) - (hw - r)
    dy = abs(y - cy) - (hh - r)
    outside = math.hypot(max(dx, 0.0), max(dy, 0.0)) - r
    inside = min(max(dx, dy), 0.0)
    return outside + inside


def sparkle(x, y, cx, cy, points, r_out, r_in, rot=-math.pi / 2):
    """Concave n-point sparkle (a simple radial star)."""
    dx, dy = x - cx, y - cy
    radius = math.hypot(dx, dy)
    if radius > r_out:
        return False
    angle = (math.atan2(dy, dx) - rot) % (2.0 * math.pi)
    segment = 2.0 * math.pi / points
    half = segment / 2.0
    offset = angle % segment
    k = abs((offset - half) / half)  # 0 at the valley, 1 at a point
    return radius <= r_in + (r_out - r_in) * k


def emblem(x, y, pixel):
    """Colour + alpha of the crescent/sparkle mark at one point."""
    rgb = (0.0, 0.0, 0.0)
    alpha = 0.0

    # Soft gold halo behind the mark.
    glow_d = math.hypot(x - 250.0, y - 250.0) - 210.0
    glow = coverage(glow_d, pixel * 3.2) * 0.20 * clamp(1.0 - math.hypot(x - 250.0, y - 250.0) / 260.0)
    rgb, alpha = over(rgb, alpha, GOLD_MID, glow)

    # Thin teal orbit ring.
    ring_d = abs(math.hypot(x - 256.0, y - 256.0) - 198.0) - 2.6
    rgb, alpha = over(rgb, alpha, TEAL, coverage(ring_d, pixel) * 0.42)

    # Crescent: a big disc with a smaller disc bitten out of its upper right.
    outer_d = math.hypot(x - 236.0, y - 258.0) - 126.0
    bite_d = math.hypot(x - 288.0, y - 226.0) - 102.0
    crescent_a = coverage(max(outer_d, -bite_d), pixel)
    if crescent_a > 0.0:
        gold = mix(GOLD_LIGHT, GOLD_MID, (y - 130.0) / 190.0)
        gold = mix(gold, GOLD_DARK, clamp((y - 300.0) / 120.0))
        rgb, alpha = over(rgb, alpha, gold, crescent_a)

    # Gold sparkle in the crescent's opening.
    if sparkle(x, y, 352.0, 168.0, 4, 46.0, 11.0):
        rgb, alpha = over(rgb, alpha, GOLD_LIGHT, 1.0)
    elif sparkle(x, y, 352.0, 168.0, 4, 52.0, 14.0):
        rgb, alpha = over(rgb, alpha, GOLD_LIGHT, 0.28)

    return rgb, alpha


def shade(x, y, pixel, emblem_only, emblem_scale):
    """One supersampled point in the 512x512 design space."""
    if emblem_only:
        ex = (x - 256.0) / emblem_scale + 256.0
        ey = (y - 256.0) / emblem_scale + 256.0
        return emblem(ex, ey, pixel / emblem_scale)

    rgb = (0.0, 0.0, 0.0)
    alpha = 0.0

    body = rounded_rect_sdf(x, y, 256.0, 256.0, 256.0, 256.0, 118.0)
    body_a = coverage(body, pixel)
    if body_a > 0.0:
        base = mix(BG_TOP, BG_BOTTOM, y / DESIGN)
        teal_glow = clamp(1.0 - math.hypot(x - 210.0, y - 330.0) / 330.0)
        base = mix(base, (18, 78, 88), 0.45 * teal_glow * teal_glow)
        sheen = clamp(1.0 - math.hypot(x - 150.0, y - 120.0) / 340.0)
        base = mix(base, (60, 82, 120), 0.16 * sheen * sheen)
        base = mix(base, BG_EDGE, clamp((body + 26.0) / 26.0) * 0.55)
        rgb = base
        alpha = body_a

    mark_rgb, mark_a = emblem((x - 256.0) / emblem_scale + 256.0,
                              (y - 256.0) / emblem_scale + 256.0,
                              pixel / emblem_scale)
    rgb, alpha = over(rgb, alpha, mark_rgb, mark_a * alpha)
    return rgb, alpha


def render_square(size, emblem_only=False, emblem_scale=1.0):
    supersample = 4 if size <= 96 else 3 if size <= 256 else 2
    hi = size * supersample
    pixel = DESIGN / hi
    rows = []
    for py in range(hi):
        y = (py + 0.5) * pixel
        row = []
        for px in range(hi):
            x = (px + 0.5) * pixel
            row.append(shade(x, y, pixel, emblem_only, emblem_scale))
        rows.append(row)

    pixels = bytearray()
    n = supersample * supersample
    for oy in range(size):
        pixels.append(0)  # PNG filter type: none
        for ox in range(size):
            r = g = b = a = 0.0
            for sy in range(supersample):
                src = rows[oy * supersample + sy]
                for sx in range(supersample):
                    (cr, cg, cb), ca = src[ox * supersample + sx]
                    r += cr * ca
                    g += cg * ca
                    b += cb * ca
                    a += ca
            if a <= 0.0001:
                pixels.extend((0, 0, 0, 0))
                continue
            pixels.extend((
                int(round(r / a)),
                int(round(g / a)),
                int(round(b / a)),
                int(round(a / n * 255.0)),
            ))
    return bytes(pixels)


def render_banner(width=320, height=180):
    """TV leanback banner: dark glass, emblem on the right (RTL), gold baseline."""
    pixels = bytearray()
    for oy in range(height):
        pixels.append(0)
        for ox in range(width):
            y = (oy + 0.5) / height * DESIGN
            x = (ox + 0.5) / width * DESIGN
            base = mix((10, 18, 36), (16, 56, 70), oy / float(height))
            teal_glow = clamp(1.0 - math.hypot(ox - width * 0.35, oy - height * 0.75) / (width * 0.75))
            base = mix(base, (24, 104, 118), 0.65 * teal_glow * teal_glow)
            rim = clamp(1.0 - math.hypot(ox - width * 0.5, oy - height * 0.5) / (width * 0.62))
            base = mix(base, (40, 62, 96), 0.22 * rim * rim)
            # Emblem, right-hand side.
            cx, cy, scale = width * 0.80, height * 0.46, 0.30
            ex = (ox - cx) / (height * scale) * (DESIGN / 2.0) + 256.0
            ey = (oy - cy) / (height * scale) * (DESIGN / 2.0) + 256.0
            mark_rgb, mark_a = emblem(ex, ey, DESIGN / (height * scale))
            if mark_a > 0.0:
                base = mix(base, mark_rgb, mark_a)
            # Gold baseline.
            if height - 16 <= oy <= height - 12:
                base = mix(base, GOLD_MID, 0.85)
            # Solid RGB (no alpha channel): the banner is drawn by the TV launcher on its
            # own backdrop.
            pixels.extend((int(base[0]), int(base[1]), int(base[2])))
    return bytes(pixels)


def write_png(path, width, height, raw, has_alpha):
    def chunk(tag, data):
        out = struct.pack(">I", len(data)) + tag + data
        return out + struct.pack(">I", zlib.crc32(tag + data) & 0xFFFFFFFF)

    color_type = 6 if has_alpha else 2
    header = struct.pack(">IIBBBBB", width, height, 8, color_type, 0, 0, 0)
    png = (
        b"\x89PNG\r\n\x1a\n"
        + chunk(b"IHDR", header)
        + chunk(b"IDAT", zlib.compress(raw, 9))
        + chunk(b"IEND", b"")
    )
    os.makedirs(os.path.dirname(path), exist_ok=True)
    with open(path, "wb") as handle:
        handle.write(png)
    print("wrote", os.path.relpath(path))


ADAPTIVE_BACKGROUND = "#0A0E1C"

ADAPTIVE_XML = """<?xml version="1.0" encoding="utf-8"?>
<adaptive-icon xmlns:android="http://schemas.android.com/apk/res/android">
    <background android:drawable="@color/ic_launcher_background" />
    <foreground android:drawable="@drawable/ic_launcher_foreground" />
</adaptive-icon>
"""

COLORS_XML = """<?xml version="1.0" encoding="utf-8"?>
<resources>
    <color name="ic_launcher_background">%s</color>
</resources>
""" % ADAPTIVE_BACKGROUND

# Legacy launcher icon densities.
LEGACY = {
    "mdpi": 48,
    "hdpi": 72,
    "xhdpi": 96,
    "xxhdpi": 144,
    "xxxhdpi": 192,
}

# Adaptive foreground densities (108dp canvas, mark inside the 66dp safe zone).
FOREGROUND = {
    "mdpi": 108,
    "hdpi": 162,
    "xhdpi": 216,
    "xxhdpi": 324,
    "xxxhdpi": 432,
}


def main():
    os.makedirs(WEB_DIR, exist_ok=True)

    for name, size, only, scale in [
        ("favicon-32.png", 32, False, 1.0),
        ("icon-192.png", 192, False, 1.0),
        ("apple-touch-icon.png", 180, False, 1.0),
        ("icon-512.png", 512, False, 1.0),
        ("icon-maskable-512.png", 512, False, 0.78),
    ]:
        write_png(os.path.join(WEB_DIR, name), size, size, render_square(size, only, scale), True)

    for density, size in LEGACY.items():
        write_png(
            os.path.join(ANDROID_DIR, "mipmap-%s" % density, "ic_launcher.png"),
            size, size, render_square(size), True,
        )

    for density, size in FOREGROUND.items():
        write_png(
            os.path.join(ANDROID_DIR, "drawable-%s" % density, "ic_launcher_foreground.png"),
            size, size, render_square(size, True, 0.84), True,
        )

    write_png(
        os.path.join(ANDROID_DIR, "drawable", "tv_banner.png"),
        320, 180, render_banner(), False,
    )

    adaptive_dir = os.path.join(ANDROID_DIR, "mipmap-anydpi-v26")
    os.makedirs(adaptive_dir, exist_ok=True)
    with open(os.path.join(adaptive_dir, "ic_launcher.xml"), "w", encoding="utf-8") as handle:
        handle.write(ADAPTIVE_XML)
    print("wrote", os.path.relpath(os.path.join(adaptive_dir, "ic_launcher.xml")))

    os.makedirs(os.path.join(ANDROID_DIR, "values"), exist_ok=True)
    with open(os.path.join(ANDROID_DIR, "values", "colors.xml"), "w", encoding="utf-8") as handle:
        handle.write(COLORS_XML)
    print("wrote", os.path.relpath(os.path.join(ANDROID_DIR, "values", "colors.xml")))


if __name__ == "__main__":
    main()
