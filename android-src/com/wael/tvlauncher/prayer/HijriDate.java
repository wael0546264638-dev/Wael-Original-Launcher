package com.wael.tvlauncher.prayer;

public class HijriDate {
    private static final String[] MONTHS = {
        "محرم", "صفر", "ربيع الأول", "ربيع الثاني", "جمادى الأولى", "جمادى الآخرة",
        "رجب", "شعبان", "رمضان", "شوال", "ذو القعدة", "ذو الحجة"
    };

    public static String formatToday() {
        return format(System.currentTimeMillis());
    }

    public static String format(long millis) {
        java.util.Calendar c = java.util.Calendar.getInstance();
        c.setTimeInMillis(millis);
        int y = c.get(java.util.Calendar.YEAR);
        int m = c.get(java.util.Calendar.MONTH) + 1;
        int d = c.get(java.util.Calendar.DAY_OF_MONTH);
        int[] h = gregorianToHijri(y, m, d);
        int hi = h[0], hm = h[1], hd = h[2];
        if (hm < 1) hm = 1;
        if (hm > 12) hm = 12;
        return hd + " " + MONTHS[hm - 1] + " " + hi + " هـ";
    }

    public static int[] gregorianToHijri(int gy, int gm, int gd) {
        long jd = gregorianToJulian(gy, gm, gd);
        long l = jd - 1948440L + 10632L;
        long n = (l - 1) / 10631L;
        l = l - 10631L * n + 354L;
        long j = ((10985L - l) / 5316L) * ((50L * l) / 17719L)
                + (l / 5670L) * ((43L * l) / 1440L);
        l = l - ((30L - j) / 15L) * ((17719L * j) / 50L)
                - (j / 16L) * ((1440L * j) / 43L) + 29L;
        long m = (24L * l) / 709L;
        long d = l - (709L * m) / 24L;
        long y = 30L * n + j - 30L;
        return new int[] { (int) y, (int) m, (int) d };
    }

    private static long gregorianToJulian(int y, int m, int d) {
        long a = (14 - m) / 12;
        long yy = y + 4800 - a;
        long mm = m + 12 * a - 3;
        return d + (153 * mm + 2) / 5 + 365 * yy + yy / 4 - yy / 100 + yy / 400 - 32045;
    }
}