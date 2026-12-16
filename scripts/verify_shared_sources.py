#!/usr/bin/env python3
"""Phase 1 guard: verify bundled shared sources are complete and consistent."""
import json
import os
import sys

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
SHARED = os.path.join(ROOT, "shared")
DATA = os.path.join(SHARED, "assets", "data")
ERRORS = []


def load(rel):
    path = os.path.join(DATA, rel)
    try:
        with open(path, encoding="utf-8") as f:
            return json.load(f)
    except Exception as exc:  # noqa: BLE001
        ERRORS.append(f"cannot read {rel}: {exc}")
        return None


def check(condition, message):
    if not condition:
        ERRORS.append(message)


def main():
    idx = load("index.json")
    check(idx is not None, "index.json missing")

    for script in ("uthmani", "imlai"):
        q = load(f"quran/quran_{script}.json")
        if q:
            surahs = q.get("surahs", [])
            check(len(surahs) == 114, f"quran_{script}: expected 114 surahs, got {len(surahs)}")
            ayahs = sum(len(s.get("ayahs", [])) for s in surahs)
            check(ayahs == 6236, f"quran_{script}: expected 6236 ayahs, got {ayahs}")

    for ed in ("muyassar", "jalalayn", "saadi"):
        t = load(f"quran/tafsir_{ed}.json")
        if t:
            check(len(t.get("surahs", [])) == 114, f"tafsir_{ed}: expected 114 surahs")
            check(all(len(s.get("entries", [])) > 0 for s in t["surahs"]), f"tafsir_{ed}: empty surah")

    for book, minimum in (
        ("nawawi_40", 40),
        ("riyad_as_salihin", 1800),
        ("sahih_bukhari", 7000),
        ("sahih_muslim", 7000),
    ):
        h = load(f"hadith/{book}.json")
        if h:
            count = len(h.get("hadiths", []))
            check(count >= minimum, f"{book}: expected >= {minimum} hadiths, got {count}")
            check(all(str(x.get("arabic", "")).strip() for x in h["hadiths"]), f"{book}: empty arabic text")

    hisn = load("hadith/hisn_al_muslim.json")
    if hisn:
        check(len(hisn.get("sections", [])) >= 100, "hisn_al_muslim: fewer sections than expected")

    countries = load("cities/countries.json")
    cities = load("cities/cities.json")
    if countries:
        check(len(countries.get("countries", [])) == 22, "cities/countries: expected 22 countries")
        check(all(c.get("currency", {}).get("code") for c in countries["countries"]), "cities/countries: missing currency")
    if cities:
        check(cities.get("count") == len(cities.get("cities", [])), "cities: count mismatch")
        check(cities.get("count", 0) > 20000, "cities: expansion looks too small")

    radios = load("radio/radios.json")
    if radios:
        check(len(radios.get("stations", [])) >= 1000, "radios: expected >= 1000 stations")

    adhans = load("adhan/adhans.json")
    raw_dir = os.path.join(SHARED, "res", "raw")
    raw_files = sorted(os.listdir(raw_dir)) if os.path.isdir(raw_dir) else []
    if adhans:
        check(len(raw_files) >= 60, f"adhan raw files: expected >= 60, got {len(raw_files)}")
        for item in adhans.get("famous", []) + adhans.get("fajr", []):
            # fajr-same has no audio of its own: it means "use the selected muezzin".
            if item.get("id") == "fajr-same":
                continue
            raw = item.get("localRaw")
            check(bool(raw) and raw in raw_files, f"adhan missing raw file for {item.get('id')}")
        for item in adhans.get("extras", []):
            check(item.get("raw") in raw_files, f"adhan extra missing raw file: {item.get('raw')}")
        check((adhans.get("dua", {}).get("localRaw")) in raw_files, "adhan dua raw file missing")

    font_dir = os.path.join(SHARED, "res", "font")
    font_files = sorted(os.listdir(font_dir)) if os.path.isdir(font_dir) else []
    fonts = load("fonts/fonts.json")
    if fonts:
        check(len(fonts.get("families", [])) == 9, "fonts: expected 9 families")
        check(len(font_files) == 28, f"fonts: expected 28 ttf files, got {len(font_files)}")
        for fam in fonts["families"]:
            for f in fam["files"]:
                check(f["rawFile"] in font_files, f"font file missing: {f['rawFile']}")

    images = load("config/image_sources.json")
    if images:
        ids = {p["id"] for p in images.get("providers", [])}
        check({"bing", "reddit", "wikipedia", "wallhaven", "nasa"} <= ids, "image_sources: provider missing")
        for w in images.get("localWallpapers", []):
            p = os.path.join(ROOT, w["assetPath"])
            check(os.path.exists(p), f"image_sources: wallpaper missing {w['assetPath']}")

    for group in ("apps.json", "countries.json", "news.json", "sports.json", "radio_main.json", "quran_hadith_main.json"):
        check(load(f"main/{group}") is not None, f"main export missing: {group}")

    if ERRORS:
        print("SHARED SOURCES VERIFY: FAILED")
        for err in ERRORS:
            print(" - " + err)
        return 1
    print("SHARED SOURCES VERIFY: OK")
    print(f"  raw audio: {len(raw_files)} files")
    print(f"  fonts: {len(font_files)} ttf files")
    print(f"  cities: {cities['count']} places in 22 countries")
    print(f"  radio stations: {len(radios['stations'])}")
    return 0


if __name__ == "__main__":
    sys.exit(main())
