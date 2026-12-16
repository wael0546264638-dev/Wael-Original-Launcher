# shared — مصادر Wael TV Launcher المشتركة (المرحلة الأولى)

هذا المجلد هو المصدر الوحيد للموارد بين وحدات الأندرويد والويب. لا يعتمد على أي فرع تجريبي.

## الهيكل

- `assets/data/main/`: كل بيانات `src/data.js` و`src/locationsData.js` من فرع main محوّلة إلى JSON.
- `assets/data/quran/`: المصحف كاملاً بالرسم العثماني والإملائي (114 سورة، 6236 آية)، وثلاثة تفاسير: الميسر، الجلالين، السعدي.
- `assets/data/hadith/`: الأربعون النووية، رياض الصالحين، صحيح البخاري، صحيح مسلم، حصن المسلم.
- `assets/data/cities/`: 22 دولة عربية مع العملات، و228,799 مدينة وقرية بإحداثياتها.
- `assets/data/radio/`: 1286 إذاعة (من main + mp3quran + radio-browser).
- `assets/data/adhan/`: فهرس الأذانات وربطه بملفات `res/raw`.
- `assets/data/fonts/`: فهرس الخطوط التسعة وربطها بملفات `res/font`.
- `assets/data/config/image_sources.json`: إعدادات مصادر الخلفيات (Bing، Reddit، Wikipedia، Wallhaven، NASA) والخلفيات المحلية.
- `assets/data/index.json`: فهرس كامل بالأحجام والأعداد.
- `assets/data/meta/sources.json`: مصادر البيانات وعناوينها.
- `res/raw/`: 64 ملف أذان وتكبيرات ودعاء (ogg/mp3).
- `res/font/`: 28 ملف TTF للخطوط العربية التسعة.
- `assets/images/`: 4 خلفيات، أيقونات الموقع، ونسخة من موارد أندرويد.

## ربط Gradle

يقرأ `shared/build.gradle` المجلدين `assets` و`res` مباشرة. تعتمد عليه الوحدات `home` و`screensaver` و`app`.

## التحقق

```bash
python3 scripts/verify_shared_sources.py
```

## المصادر

- main commit `bec5b8f`
- Quran: fawazahmed0/quran-api (ara-quranuthmanihaf, ara-quransimple)
- Tafsir: spa5k/tafsir_api (ar-tafsir-muyassar, ar-tafsir-al-jalalayn, ar-tafsir-as-saadi)
- Hadith: fawazahmed0/hadith-api (nawawi), CheeseWithSauce/HadithsJSONFormat (bukhari, muslim, riyadussalihin), rn0x/hisn_almuslim_json
- Cities: GeoNames country dumps
- Radio: mp3quran.net + radio-browser.info
- Adhan: archive.org (Athan_Mawsoa_mp3, azaan-of-world-mosques-english, adhan.notifications) + Wikimedia Commons
- Fonts: Google Fonts (9 families, 28 weights)
