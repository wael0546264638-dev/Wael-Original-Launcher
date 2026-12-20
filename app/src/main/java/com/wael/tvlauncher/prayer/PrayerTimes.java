package com.wael.tvlauncher.prayer;

public class PrayerTimes {
    public int method = 4;
    public int fajrTune = 0, dhuhrTune = 0, asrTune = 0, maghribTune = 0, ishaTune = 0, sunriseTune = 0;

    public PrayerTimes(int method) { this.method = method; }

    public void tuned(int fajr, int sunrise, int dhuhr, int asr, int maghrib, int isha) {
        this.fajrTune = clamp(fajr);
        this.sunriseTune = clamp(sunrise);
        this.dhuhrTune = clamp(dhuhr);
        this.asrTune = clamp(asr);
        this.maghribTune = clamp(maghrib);
        this.ishaTune = clamp(isha);
    }

    private int clamp(int v) {
        if (v < -90) return -90;
        if (v > 90) return 90;
        return v;
    }

    public int applyTune(String prayer, int minutes) {
        int t = 0;
        if ("fajr".equals(prayer)) t = fajrTune;
        else if ("sunrise".equals(prayer)) t = sunriseTune;
        else if ("dhuhr".equals(prayer)) t = dhuhrTune;
        else if ("asr".equals(prayer)) t = asrTune;
        else if ("maghrib".equals(prayer)) t = maghribTune;
        else if ("isha".equals(prayer)) t = ishaTune;
        return minutes + t;
    }
}
