/*
 * SPAKE2 over edwards25519, the password-authenticated key exchange that adbd uses for wireless pairing.
 * Field and point arithmetic follow the same formulas as the reference (ref10 style extended coordinates).
 * This file has no Android classes, so it can run on a plain JVM.
 */
package com.wael.tvlauncher.setup;

import java.math.BigInteger;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;

final class Spake2 {

    static final int MSG_SIZE = 32;
    static final int KEY_SIZE = 64;

    static final BigInteger P = BigInteger.ONE.shiftLeft(255).subtract(BigInteger.valueOf(19));
    static final BigInteger L = BigInteger.ONE.shiftLeft(252)
            .add(new BigInteger("27742317777372353535851937790883648493"));

    private static final String M_HEX = "5ada7e4bf6ddd9adb6626d32131c6b5c51a1e347a3478f53cfcf441b88eed12e";
    private static final String N_HEX = "10e3df0ae37d8e7a99b5fe74b44672103dbddcbd06af680d71329a11693bc778";

    private static final BigInteger D;
    private static final BigInteger D2;
    private static final BigInteger SQRT_M1;
    private static final Point IDENTITY;
    static final Point BASE;
    private static final Point M;
    private static final Point N;

    static {
        BigInteger d = BigInteger.valueOf(-121665L)
                .multiply(BigInteger.valueOf(121666).modInverse(P)).mod(P);
        D = d;
        D2 = d.shiftLeft(1).mod(P);
        SQRT_M1 = BigInteger.valueOf(2).modPow(P.subtract(BigInteger.ONE).shiftRight(2), P);
        IDENTITY = new Point(BigInteger.ZERO, BigInteger.ONE, BigInteger.ONE, BigInteger.ZERO);
        BASE = decode(littleEndian(BigInteger.valueOf(4)
                .multiply(BigInteger.valueOf(5).modInverse(P)).mod(P), MSG_SIZE));
        M = decode(unhex(M_HEX));
        N = decode(unhex(N_HEX));
    }

    static final class Point {
        final BigInteger x, y, z, t;

        Point(BigInteger x, BigInteger y, BigInteger z, BigInteger t) {
            this.x = x;
            this.y = y;
            this.z = z;
            this.t = t;
        }
    }

    private final boolean alice;
    private final byte[] myMsg;
    private final byte[] myName;
    private final byte[] theirName;
    private final byte[] passwordHash;
    private final BigInteger passwordScalar;
    private final BigInteger privateKey;

    Spake2(boolean alice, byte[] myName, byte[] theirName, byte[] password, SecureRandom random) {
        this.alice = alice;
        this.myName = myName.clone();
        this.theirName = theirName.clone();
        byte[] seed = new byte[KEY_SIZE];
        random.nextBytes(seed);
        this.privateKey = fromLittleEndian(seed).mod(L).shiftLeft(3);
        this.passwordHash = sha512(password);
        this.passwordScalar = passwordScalar(passwordHash);
        this.myMsg = encode(add(multiply(privateKey, BASE),
                multiply(passwordScalar, alice ? M : N)));
    }

    byte[] msg() {
        return myMsg.clone();
    }

    /** The shared key, or null when the TV's message is not a point on the curve. */
    byte[] key(byte[] theirMsg) {
        if (theirMsg == null || theirMsg.length != MSG_SIZE) return null;
        Point p = decode(theirMsg);
        if (p == null) return null;
        byte[] k = encode(multiply(privateKey,
                add(p, negate(multiply(passwordScalar, alice ? N : M)))));
        MessageDigest md = sha512();
        if (alice) {
            prefixed(md, myName);
            prefixed(md, theirName);
            prefixed(md, myMsg);
            prefixed(md, theirMsg);
        } else {
            prefixed(md, theirName);
            prefixed(md, myName);
            prefixed(md, theirMsg);
            prefixed(md, myMsg);
            }
        prefixed(md, k);
        prefixed(md, passwordHash);
        return md.digest();
    }

    static BigInteger passwordScalar(byte[] hash) {
        BigInteger l = L;
        BigInteger s = fromLittleEndian(hash).mod(l);
        for (int i = 0; i < 3; i++) {
            if (s.testBit(i)) s = s.add(l);
            l = l.shiftLeft(1);
        }
        return s;
    }

    // --- curve arithmetic (extended coordinates, dbl-2008-hwcd) ---

    static Point add(Point p, Point q) {
        BigInteger a = p.y.subtract(p.x).multiply(q.y.subtract(q.x)).mod(P);
        BigInteger b = p.y.add(p.x).multiply(q.y.add(q.x)).mod(P);
        BigInteger c = p.t.multiply(q.t).multiply(D2).mod(P);
        BigInteger d = p.z.multiply(q.z).shiftLeft(1).mod(P);
        BigInteger e = b.subtract(a);
        BigInteger f = d.subtract(c);
        BigInteger g = d.add(c);
        BigInteger h = b.add(a);
        return new Point(e.multiply(f).mod(P), g.multiply(h).mod(P),
                f.multiply(g).mod(P), e.multiply(h).mod(P));
    }

    static Point negate(Point p) {
        return new Point(P.subtract(p.x).mod(P), p.y, p.z, P.subtract(p.t).mod(P));
    }

    static Point multiply(BigInteger scalar, Point p) {
        Point r = IDENTITY;
        for (int i = scalar.bitLength() - 1; i >= 0; i--) {
            r = add(r, r);
            if (scalar.testBit(i)) r = add(r, p);
        }
        return r;
    }

    static byte[] encode(Point p) {
        BigInteger zi = p.z.modInverse(P);
        BigInteger x = p.x.multiply(zi).mod(P);
        byte[] out = littleEndian(p.y.multiply(zi).mod(P), MSG_SIZE);
        if (x.testBit(0)) out[31] |= (byte) 0x80;
        return out;
    }

    static Point decode(byte[] in) {
        if (in == null || in.length != MSG_SIZE) return null;
        byte[] b = in.clone();
        boolean sign = (b[31] & 0x80) != 0;
        b[31] &= 0x7f;
        BigInteger y = fromLittleEndian(b).mod(P);
        BigInteger y2 = y.multiply(y).mod(P);
        BigInteger num = y2.subtract(BigInteger.ONE).mod(P);
        BigInteger den = D.multiply(y2).add(BigInteger.ONE).mod(P);
        BigInteger x2 = num.multiply(den.modInverse(P)).mod(P);
        BigInteger x = x2.modPow(P.add(BigInteger.valueOf(3)).shiftRight(3), P);
        if (!x.multiply(x).mod(P).equals(x2)) {
            x = x.multiply(SQRT_M1).mod(P);
            if (!x.multiply(x).mod(P).equals(x2)) return null;
        }
        if (x.testBit(0) != sign) x = P.subtract(x).mod(P);
        return new Point(x, y, BigInteger.ONE, x.multiply(y).mod(P));
    }

    // --- helpers ---

    private static void prefixed(MessageDigest md, byte[] data) {
        long n = data.length;
        for (int i = 0; i < 8; i++) {
            md.update((byte) n);
            n >>>= 8;
        }
        md.update(data);
    }

    private static MessageDigest sha512() {
        try {
            return MessageDigest.getInstance("SHA-512");
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
    }

    private static byte[] sha512(byte[] data) {
        return sha512().digest(data);
    }

    static BigInteger fromLittleEndian(byte[] in) {
        byte[] be = new byte[in.length];
        for (int i = 0; i < in.length; i++) be[i] = in[in.length - 1 - i];
        return new BigInteger(1, be);
    }

    static byte[] littleEndian(BigInteger value, int size) {
        byte[] be = fixed(value, size);
        byte[] out = new byte[size];
        for (int i = 0; i < size; i++) out[i] = be[size - 1 - i];
        return out;
    }

    static byte[] fixed(BigInteger value, int size) {
        byte[] raw = value.toByteArray();
        byte[] out = new byte[size];
        if (raw.length > size) {
            System.arraycopy(raw, raw.length - size, out, 0, size);
        } else {
            System.arraycopy(raw, 0, out, size - raw.length, raw.length);
        }
        return out;
    }

    static byte[] unhex(String s) {
        byte[] out = new byte[s.length() / 2];
        for (int i = 0; i < out.length; i++) {
            out[i] = (byte) Integer.parseInt(s.substring(i * 2, i * 2 + 2), 16);
        }
        return out;
    }
}
