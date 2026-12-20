package com.wael.tvlauncher.prayer;

import org.json.JSONObject;
import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URL;
import java.net.URLEncoder;

public class AladhanTimes {
    public static class Result {
        public String fajr, dhuhr, asr, maghrib, isha, sunrise;
        public String timezone;
        public int method;
    }

    public static Result fetch(double lat, double lon, int method, String tz) throws Exception {
        return fetch(lat, lon, method, tz, "");
    }

    public static Result fetch(double lat, double lon, int method, String tz, String tune) throws Exception {
        StringBuilder url = new StringBuilder("https://api.aladhan.com/v1/timings");
        // today in the resolved timezone (not UTC) to avoid day-boundary mismatch
        java.util.TimeZone tzObj = (tz == null || tz.trim().isEmpty() || "auto".equals(tz))
            ? java.util.TimeZone.getDefault() : java.util.TimeZone.getTimeZone(tz);
        java.text.SimpleDateFormat sdf = new java.text.SimpleDateFormat("dd-MM-yyyy");
        sdf.setTimeZone(tzObj);
        url.append("/").append(sdf.format(new java.util.Date()));
        url.append("?latitude=").append(lat);
        url.append("&longitude=").append(lon);
        url.append("&method=").append(method > 0 ? method : 4);
        // Native tz fallback: if tz missing/auto/blank, use device default timezone.
        if (tz == null || tz.trim().isEmpty() || "auto".equals(tz)) {
            try { tz = java.util.TimeZone.getDefault().getID(); } catch (Throwable t) { tz = ""; }
        }
        if (tz != null && !tz.trim().isEmpty() && !"auto".equals(tz)) {
            url.append("&timezonestring=").append(URLEncoder.encode(tz, "UTF-8"));
        }
        if (tune != null && !tune.trim().isEmpty()) {
            url.append("&tune=").append(URLEncoder.encode(tune, "UTF-8"));
        }
        HttpURLConnection c = (HttpURLConnection) new URL(url.toString()).openConnection();
        c.setConnectTimeout(15000);
        c.setReadTimeout(15000);
        BufferedReader r = new BufferedReader(new InputStreamReader(c.getInputStream()));
        StringBuilder sb = new StringBuilder();
        String line;
        while ((line = r.readLine()) != null) sb.append(line);
        r.close();
        JSONObject json = new JSONObject(sb.toString());
        JSONObject timings = json.getJSONObject("data").getJSONObject("timings");
        JSONObject meta = json.getJSONObject("data").getJSONObject("meta");
        Result res = new Result();
        res.fajr = timings.optString("Fajr");
        res.dhuhr = timings.optString("Dhuhr");
        res.asr = timings.optString("Asr");
        res.maghrib = timings.optString("Maghrib");
        res.isha = timings.optString("Isha");
        res.sunrise = timings.optString("Sunrise");
        res.timezone = meta.optString("timezone");
        res.method = method > 0 ? method : 4;
        return res;
    }
}
