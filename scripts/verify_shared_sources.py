#!/usr/bin/env python3
"""Verify bundled shared sources (JSON, TSV/TXT, fonts, wallpapers, raw audio, www)."""
import json
import os
import sys

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
SHARED = os.path.join(ROOT, "shared")
ASSETS = os.path.join(SHARED, "assets")
DATA = os.path.join(ASSETS, "data")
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


def check_asset(rel):
    path = os.path.join(ASSETS, rel)
    check(os.path.isfile(path) and os.path.getsize(path) > 0, f"missing or empty asset: {rel}")


def main():
    idx = load("index.json")
    check(idx is not None, "index.json missing")

    # WebView bundle must exist and use relative paths
    www_index = os.path.join(ASSETS, "www", "index.html")
    check(os.path.isfile(www_index), "shared/assets/www/index.html missing")
    if os.path.isfile(www_index):
        with open(www_index, encoding="utf-8") as f:
            html = f.read()
        check("./assets/" in html, "www/index.html does not use relative ./assets/ paths")
        check('src="/assets/' not in html and 'href="/assets/' not in html, "www/index.html has broken root-absolute /assets/ URLs")

    # Quran JSON + Mushaf txt/pages
    surahs = load("quran/quran_surahs.json")
    if surahs:
        check(len(surahs.get("surahs", [])) == 114, "quran_surahs: expected 114 surahs")
    uth = load("quran/quran_uthmani.json")
    if uth:
        s_list = uth.get("surahs", [])
        check(len(s_list) == 114, f"quran_uthmani: expected 114 surahs, got {len(s_list)}")
        ayahs = sum(len(s.get("ayahs", [])) for s in s_list)
        check(ayahs == 6236, f"quran_uthmani: expected 6236 ayahs, got {ayahs}")
    taf = load("quran/tafsir_muyassar.json")
    if taf:
        s_list = taf.get("surahs", [])
        check(len(s_list) == 114, f"tafsir_muyassar: expected 114 surahs, got {len(s_list)}")
        check(all(len(s.get("entries", [])) > 0 for s in s_list), "tafsir_muyassar: empty surah")

    jalalayn = load("quran/tafsir_jalalayn.json")
    if jalalayn:
        s_list = jalalayn.get("surahs", [])
        check(len(s_list) == 114, f"tafsir_jalalayn: expected 114 surahs, got {len(s_list)}")
    check(
        not os.path.exists(os.path.join(DATA, "quran", "tafsir_saadi.json")),
        "tafsir_saadi.json must be removed (only Muyassar and Jalalayn are bundled)",
    )

    hadith_dir = os.path.join(DATA, "hadith")
    expected_hadith = {
        "nawawi_40.json",
        "riyad_as_salihin.json",
        "sahih_bukhari.json",
        "sahih_muslim.json",
    }
    actual_hadith = set(os.listdir(hadith_dir)) if os.path.isdir(hadith_dir) else set()
    check(
        actual_hadith == expected_hadith,
        f"hadith books mismatch: expected {sorted(expected_hadith)}, got {sorted(actual_hadith)}",
    )

    for rel in (
        "quran/quran-uthmani.txt",
        "quran/tafsir-muyassar.txt",
        "quran/pages.txt",
        "hadith/index.txt",
        "hadith/sharh.txt",
        "adhkar/adhkar.txt",
        "geo/countries.tsv",
        "fonts/AmiriQuran-Regular.ttf",
        "setup/deadman.sh",
    ):
        check_asset(rel)

    countries = load("cities/countries.json")
    if countries:
        c_list = countries.get("countries", [])
        check(len(c_list) == 22, f"cities/countries: expected 22 countries, got {len(c_list)}")
        check(all(c.get("currency", {}).get("code") for c in c_list), "cities/countries: missing currency")

    cities_doc = load("cities/cities.json")
    if cities_doc and countries:
        places = cities_doc.get("cities", [])
        arab_codes = {c.get("code") for c in countries.get("countries", [])}
        present_codes = {p.get("countryCode") for p in places}
        check(arab_codes <= present_codes, f"cities: missing Arab countries {sorted(arab_codes - present_codes)}")
        ps_places = [p for p in places if p.get("countryCode") == "PS"]
        jo_places = [p for p in places if p.get("countryCode") == "JO"]
        check(len(ps_places) >= 1000, f"cities: expected all Palestine places, got {len(ps_places)}")
        check(len(jo_places) >= 1700, f"cities: expected all Jordan places, got {len(jo_places)}")
        check(any(p.get("name") == "أريحا" for p in ps_places), "cities: Jericho missing from Palestine places")
        check(any(p.get("name") == "الزبيدات" for p in ps_places), "cities: Az Zubaydat missing from Palestine places")
        world = {p.get("name") for p in places if p.get("source") == "world-capitals"}
        for cap in ("London", "Paris", "Tokyo", "Washington"):
            check(cap in world, f"cities: famous world capital missing: {cap}")
        check(cities_doc.get("count") == len(places), "cities: count does not match places length")

    geo_cities = os.path.join(ASSETS, "geo", "cities")
    if os.path.isdir(geo_cities):
        geo_files = [f for f in os.listdir(geo_cities) if f.endswith(".tsv")]
        check(len(geo_files) == 22, f"geo/cities: expected 22 Arab country files, got {len(geo_files)}")

    radios = load("radio/radios.json")
    if radios:
        check(len(radios.get("stations", [])) >= 1000, "radios: expected >= 1000 stations")

    adhans = load("adhan/adhans.json")
    raw_dir = os.path.join(SHARED, "res", "raw")
    raw_files = sorted(os.listdir(raw_dir)) if os.path.isdir(raw_dir) else []
    if adhans:
        check(len(raw_files) == 15, f"adhan raw files: expected 15 audio files, got {len(raw_files)}")
        for item in adhans.get("famous", []) + adhans.get("fajr", []):
            if item.get("id") == "fajr-same":
                continue
            raw = item.get("localRaw")
            check(bool(raw) and raw in raw_files, f"adhan missing raw file for {item.get('id')}: {raw}")
        for item in adhans.get("extras", []):
            check(item.get("raw") in raw_files, f"adhan extra missing raw file: {item.get('raw')}")
        dua_raw = adhans.get("dua", {}).get("localRaw")
        check(dua_raw is None or dua_raw in raw_files, "adhan dua raw file missing")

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
    print(f"  fonts: {len(font_files)} ttf + AmiriQuran-Regular.ttf")
    print(f"  radio stations: {len(radios['stations'])}")
    return 0


if __name__ == "__main__":
    sys.exit(main())
