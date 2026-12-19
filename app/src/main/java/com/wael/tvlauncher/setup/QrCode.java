package com.wael.tvlauncher.setup;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Color;

import java.net.Inet4Address;
import java.net.InetAddress;
import java.net.NetworkInterface;
import java.nio.charset.StandardCharsets;
import java.util.Enumeration;

/**
 * Pure-Java QR Code generator (Byte mode, ECC-L, Version 1–4 up to 78 bytes)
 * producing crisp black/white Bitmap images for phone-browser Wireless ADB pairing.
 */
public final class QrCode {

    private static final class Bits {
        private final byte[] buf;
        private int bitLen;

        Bits(int maxBytes) {
            this.buf = new byte[maxBytes];
        }

        void append(int val, int numBits) {
            for (int i = numBits - 1; i >= 0; i--) {
                if (((val >>> i) & 1) != 0) {
                    buf[bitLen >>> 3] |= (byte) (1 << (7 - (bitLen & 7)));
                }
                bitLen++;
            }
        }

        int bitLength() {
            return bitLen;
        }

        byte[] bytes(int count) {
            byte[] out = new byte[count];
            System.arraycopy(buf, 0, out, 0, Math.min(count, buf.length));
            return out;
        }
    }

    private static final class Grid {
        final int size;
        final boolean[][] dark;
        final boolean[][] reserved;

        Grid(int size) {
            this.size = size;
            this.dark = new boolean[size][size];
            this.reserved = new boolean[size][size];
        }

        void setFunction(int r, int c, boolean isDark) {
            if (r >= 0 && r < size && c >= 0 && c < size) {
                dark[r][c] = isDark;
                reserved[r][c] = true;
            }
        }
    }

    private static final int[] VER_DATA = {0, 19, 34, 55, 80};
    private static final int[] VER_ECC = {0, 7, 10, 15, 20};
    private static final int[] ALIGN_POS = {0, 0, 18, 22, 26};

    private QrCode() {}

    public static Bitmap render(String text, int pixelSize) {
        if (text == null) text = "";
        byte[] utf8 = text.getBytes(StandardCharsets.UTF_8);
        int ver = 1;
        while (ver <= 4 && (utf8.length + 2) > VER_DATA[ver]) ver++;
        if (ver > 4) ver = 4;

        int dataCap = VER_DATA[ver];
        int eccCap = VER_ECC[ver];
        Bits bits = new Bits(dataCap + 4);
        bits.append(0x4, 4); // Byte mode
        int maxPayload = Math.min(utf8.length, dataCap - 2);
        bits.append(maxPayload, 8);
        for (int i = 0; i < maxPayload; i++) {
            bits.append(utf8[i] & 0xFF, 8);
        }
        int capBits = dataCap * 8;
        int term = Math.min(4, capBits - bits.bitLength());
        if (term > 0) bits.append(0, term);
        while ((bits.bitLength() & 7) != 0) bits.append(0, 1);
        int padIdx = 0;
        while (bits.bitLength() < capBits) {
            bits.append((padIdx++ & 1) == 0 ? 0xEC : 0x11, 8);
        }

        byte[] dataBytes = bits.bytes(dataCap);
        byte[] eccBytes = reedSolomonEcc(dataBytes, eccCap);
        byte[] codewords = new byte[dataCap + eccCap];
        System.arraycopy(dataBytes, 0, codewords, 0, dataCap);
        System.arraycopy(eccBytes, 0, codewords, dataCap, eccCap);

        int dim = 17 + 4 * ver;
        Grid grid = new Grid(dim);
        placeFinder(grid, 0, 0);
        placeFinder(grid, 0, dim - 7);
        placeFinder(grid, dim - 7, 0);
        placeTiming(grid);
        if (ver >= 2) placeAlignment(grid, ALIGN_POS[ver], ALIGN_POS[ver]);
        grid.setFunction(dim - 8, 8, true);
        reserveFormatAreas(grid);
        placeDataBits(grid, codewords);

        // Mask 0: (r + c) % 2 == 0
        for (int r = 0; r < dim; r++) {
            for (int c = 0; c < dim; c++) {
                if (!grid.reserved[r][c] && ((r + c) % 2 == 0)) {
                    grid.dark[r][c] = !grid.dark[r][c];
                }
            }
        }
        placeFormatInfo(grid, 0x77C4); // ECC-L + Mask 0

        int quiet = 2;
        int totalModules = dim + quiet * 2;
        int scale = Math.max(1, pixelSize / totalModules);
        int imgPx = totalModules * scale;
        Bitmap bmp = Bitmap.createBitmap(imgPx, imgPx, Bitmap.Config.ARGB_8888);
        bmp.eraseColor(Color.WHITE);
        for (int r = 0; r < dim; r++) {
            for (int c = 0; c < dim; c++) {
                if (grid.dark[r][c]) {
                    int x0 = (c + quiet) * scale;
                    int y0 = (r + quiet) * scale;
                    for (int dy = 0; dy < scale; dy++) {
                        for (int dx = 0; dx < scale; dx++) {
                            bmp.setPixel(x0 + dx, y0 + dy, Color.BLACK);
                        }
                    }
                }
            }
        }
        return bmp;
    }

    private static void placeFinder(Grid g, int r0, int c0) {
        for (int r = -1; r <= 7; r++) {
            for (int c = -1; c <= 7; c++) {
                int rr = r0 + r;
                int cc = c0 + c;
                if (rr < 0 || rr >= g.size || cc < 0 || cc >= g.size) continue;
                boolean onEdge = r == 0 || r == 6 || c == 0 || c == 6;
                boolean inCenter = r >= 2 && r <= 4 && c >= 2 && c <= 4;
                boolean inBox = r >= 0 && r <= 6 && c >= 0 && c <= 6;
                g.setFunction(rr, cc, inBox && (onEdge || inCenter));
            }
        }
    }

    private static void placeTiming(Grid g) {
        for (int i = 8; i < g.size - 8; i++) {
            boolean d = (i % 2 == 0);
            if (!g.reserved[6][i]) g.setFunction(6, i, d);
            if (!g.reserved[i][6]) g.setFunction(i, 6, d);
        }
    }

    private static void placeAlignment(Grid g, int rc, int cc) {
        for (int r = -2; r <= 2; r++) {
            for (int c = -2; c <= 2; c++) {
                boolean d = Math.abs(r) == 2 || Math.abs(c) == 2 || (r == 0 && c == 0);
                g.setFunction(rc + r, cc + c, d);
            }
        }
    }

    private static void reserveFormatAreas(Grid g) {
        for (int i = 0; i < 9; i++) {
            if (i != 6) {
                g.reserved[8][i] = true;
                g.reserved[i][8] = true;
            }
        }
        for (int i = 0; i < 8; i++) {
            g.reserved[8][g.size - 1 - i] = true;
            if (i < 7) g.reserved[g.size - 1 - i][8] = true;
        }
    }

    private static void placeFormatInfo(Grid g, int bits15) {
        for (int i = 0; i <= 5; i++) {
            boolean d = ((bits15 >>> i) & 1) != 0;
            g.dark[8][i] = ((bits15 >>> (14 - i)) & 1) != 0;
            g.dark[g.size - 1 - i][8] = d;
        }
        g.dark[8][7] = ((bits15 >>> 8) & 1) != 0;
        g.dark[8][8] = ((bits15 >>> 7) & 1) != 0;
        g.dark[7][8] = ((bits15 >>> 6) & 1) != 0;
        g.dark[g.size - 7][8] = ((bits15 >>> 6) & 1) != 0;
        for (int i = 9; i < 15; i++) {
            g.dark[14 - i][8] = ((bits15 >>> (14 - i)) & 1) != 0;
        }
        for (int i = 0; i < 8; i++) {
            g.dark[8][g.size - 8 + i] = ((bits15 >>> (7 - i)) & 1) != 0;
        }
    }

    private static void placeDataBits(Grid g, byte[] codewords) {
        int bitIdx = 0;
        int totalBits = codewords.length * 8;
        boolean up = true;
        for (int right = g.size - 1; right >= 1; right -= 2) {
            if (right == 6) right = 5;
            for (int step = 0; step < g.size; step++) {
                int r = up ? (g.size - 1 - step) : step;
                for (int dx = 0; dx < 2; dx++) {
                    int c = right - dx;
                    if (!g.reserved[r][c]) {
                        boolean isDark = false;
                        if (bitIdx < totalBits) {
                            isDark = (((codewords[bitIdx >>> 3] >>> (7 - (bitIdx & 7))) & 1) != 0);
                            bitIdx++;
                        }
                        g.dark[r][c] = isDark;
                    }
                }
            }
            up = !up;
        }
    }

    private static byte[] reedSolomonEcc(byte[] data, int eccCount) {
        int[] gen = rsGenerator(eccCount);
        int[] rem = new int[eccCount];
        for (byte b : data) {
            int factor = (b & 0xFF) ^ rem[0];
            System.arraycopy(rem, 1, rem, 0, eccCount - 1);
            rem[eccCount - 1] = 0;
            if (factor != 0) {
                for (int i = 0; i < eccCount; i++) {
                    rem[i] ^= gfMul(gen[i], factor);
                }
            }
        }
        byte[] out = new byte[eccCount];
        for (int i = 0; i < eccCount; i++) out[i] = (byte) rem[i];
        return out;
    }

    private static int[] rsGenerator(int degree) {
        int[] poly = new int[degree];
        poly[degree - 1] = 1;
        int root = 1;
        for (int i = 0; i < degree; i++) {
            for (int j = 0; j < degree; j++) {
                poly[j] = gfMul(poly[j], root);
                if (j + 1 < degree) poly[j] ^= poly[j + 1];
            }
            root = gfMul(root, 2);
        }
        return poly;
    }

    private static int gfMul(int x, int y) {
        int r = 0;
        for (int i = 7; i >= 0; i--) {
            r = (r << 1) ^ ((r >>> 7) * 0x11D);
            if (((y >>> i) & 1) != 0) r ^= x;
        }
        return r & 0xFF;
    }

    public static String localWifiIpv4(Context context) {
        try {
            Enumeration<NetworkInterface> en = NetworkInterface.getNetworkInterfaces();
            while (en != null && en.hasMoreElements()) {
                NetworkInterface nif = en.nextElement();
                if (!nif.isUp() || nif.isLoopback()) continue;
                Enumeration<InetAddress> addrs = nif.getInetAddresses();
                while (addrs.hasMoreElements()) {
                    InetAddress addr = addrs.nextElement();
                    if (addr instanceof Inet4Address && !addr.isLoopbackAddress()) {
                        return addr.getHostAddress();
                    }
                }
            }
        } catch (Exception ignored) {
        }
        return "127.0.0.1";
    }
}
