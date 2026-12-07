#!/usr/bin/env python3
"""Generate the مِحور TV app icons (favicon, PWA, apple-touch-icon).

No third-party modules: the mark is rasterised with plain maths and the PNG is
encoded with zlib, so this runs anywhere Python 3 is available.

Usage: python3 scripts/generate-app-icons.py
Output: public/icons/{favicon-32,icon-192,apple-touch-icon,icon-512}.png
"""

import math
import os
import struct
import zlib

OUT_DIR = os.path.join(os.path.dirname(os.path.dirname(os.path.abspath(__file__))), "public", "icons")

BG_TOP = (10, 16, 32)
BG_BOTTOM = (17, 32, 52)
ACCENT = (56, 189, 248)
GOLD = (251, 191, 36)


def mix(c1, c2, t):
    return tuple(int(round(a + (b - a) * t)) for a, b in zip(c1, c2))


def rounded_rect_sdf(x, y, cx, cy, hw, hh, r):
    dx = abs(x - cx) - (hw - r)
    dy = abs(y - cy) - (hh - r)
    outside = math.hypot(max(dx, 0.0), max(dy, 0.0)) - r
    inside = min(max(dx, dy), 0.0)
    return outside + inside


def point_in_triangle(x, y, a, b, c):
    def sign(p1, p2, p3):
        return (p1[0] - p3[0]) * (p2[1] - p3[1]) - (p2[0] - p3[0]) * (p1[1] - p3[1])

    d1 = sign((x, y), a, b)
    d2 = sign((x, y), b, c)
    d3 = sign((x, y), c, a)
    has_neg = d1 < 0 or d2 < 0 or d3 < 0
    has_pos = d1 > 0 or d2 > 0 or d3 > 0
    return not (has_neg and has_pos)


TRI_A = (238, 200)
TRI_B = (238, 288)
TRI_C = (304, 244)


def shade(x, y):
    """Colour of one point in the 512x512 design space."""
    t = max(0.0, min(1.0, y / 512.0))
    color = mix(BG_TOP, BG_BOTTOM, t)

    # Soft accent glow behind the screen.
    glow = max(0.0, 1.0 - math.hypot(x - 256, y - 246) / 300.0)
    color = mix(color, ACCENT, 0.22 * glow * glow)

    body = rounded_rect_sdf(x, y, 256, 244, 150, 104, 30)
    if body < 0:
        color = mix(color, ACCENT, 0.12)

    # Screen outline.
    if abs(body) <= 9.0:
        color = mix(color, ACCENT, 0.95)

    if point_in_triangle(x, y, TRI_A, TRI_B, TRI_C):
        color = GOLD

    # Stand and base.
    if rounded_rect_sdf(x, y, 256, 362, 40, 10, 6) < 0:
        color = mix(color, ACCENT, 0.9)
    if rounded_rect_sdf(x, y, 256, 386, 66, 8, 6) < 0:
        color = mix(color, ACCENT, 0.9)

    return color


def render(size, supersample=3):
    hi = size * supersample
    scale = 512.0 / hi
    rows = []
    for py in range(hi):
        y = (py + 0.5) * scale
        row = []
        for px in range(hi):
            x = (px + 0.5) * scale
            row.append(shade(x, y))
        rows.append(row)

    pixels = bytearray()
    for oy in range(size):
        pixels.append(0)  # PNG filter type: none
        for ox in range(size):
            acc = [0, 0, 0]
            for sy in range(supersample):
                src = rows[oy * supersample + sy]
                for sx in range(supersample):
                    c = src[ox * supersample + sx]
                    acc[0] += c[0]
                    acc[1] += c[1]
                    acc[2] += c[2]
            n = supersample * supersample
            pixels.extend((acc[0] // n, acc[1] // n, acc[2] // n))
    return bytes(pixels)


def write_png(path, size, raw):
    def chunk(tag, data):
        out = struct.pack(">I", len(data)) + tag + data
        return out + struct.pack(">I", zlib.crc32(tag + data) & 0xFFFFFFFF)

    header = struct.pack(">IIBBBBB", size, size, 8, 2, 0, 0, 0)
    png = (
        b"\x89PNG\r\n\x1a\n"
        + chunk(b"IHDR", header)
        + chunk(b"IDAT", zlib.compress(raw, 9))
        + chunk(b"IEND", b"")
    )
    with open(path, "wb") as handle:
        handle.write(png)


def main():
    os.makedirs(OUT_DIR, exist_ok=True)
    targets = [
        ("favicon-32.png", 32),
        ("icon-192.png", 192),
        ("apple-touch-icon.png", 180),
        ("icon-512.png", 512),
    ]
    for name, size in targets:
        path = os.path.join(OUT_DIR, name)
        write_png(path, size, render(size))
        print("wrote", os.path.relpath(path))


if __name__ == "__main__":
    main()
