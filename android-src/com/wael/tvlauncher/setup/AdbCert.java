/*
 * A self-signed X.509 certificate made from the app's own ADB key: adbd asks for a client certificate during the
 * pairing handshake, and takes the public key inside it as the identity to trust. No Android classes.
 */
package com.wael.tvlauncher.setup;

import java.io.ByteArrayOutputStream;
import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.KeyPair;
import java.security.MessageDigest;
import java.security.Signature;

final class AdbCert {

    private static final byte[] SHA256_WITH_RSA = oid(new int[]{1, 2, 840, 113549, 1, 1, 11});

    private AdbCert() {
    }

    static byte[] selfSigned(KeyPair keys) throws GeneralSecurityException {
        byte[] algorithm = tlv(48, join(SHA256_WITH_RSA, tlv(5, new byte[0])));
        byte[] name = name();
        byte[] pub = keys.getPublic().getEncoded();
        byte[] extensions = tlv(163, tlv(48, join(
                extension(new int[]{2, 5, 29, 19}, true, tlv(48, tlv(1, new byte[]{(byte) -1}))),
                extension(new int[]{2, 5, 29, 15}, true, tlv(3, new byte[]{1, (byte) 0x86})),
                extension(new int[]{2, 5, 29, 14}, false, tlv(4, keyId(pub))))));
        byte[] body = tlv(48, join(
                tlv(160, tlv(2, new byte[]{2})),
                tlv(2, new byte[]{1}),
                algorithm,
                name,
                tlv(48, join(time("200101000000Z"), time("491231235959Z"))),
                name,
                pub,
                extensions));
        Signature signature = Signature.getInstance("SHA256withRSA");
        signature.initSign(keys.getPrivate());
        signature.update(body);
        return tlv(48, join(body, algorithm, tlv(3, join(new byte[]{0}, signature.sign()))));
    }

    private static byte[] name() {
        return tlv(48, join(
                attribute(new int[]{2, 5, 4, 6}, "US"),
                attribute(new int[]{2, 5, 4, 10}, "Android"),
                attribute(new int[]{2, 5, 4, 3}, "Adb")));
    }

    private static byte[] attribute(int[] oid, String value) {
        return tlv(49, tlv(48, join(oid(oid), tlv(19, value.getBytes(StandardCharsets.US_ASCII)))));
    }

    private static byte[] time(String text) {
        return tlv(23, text.getBytes(StandardCharsets.US_ASCII));
    }

    private static byte[] extension(int[] oid, boolean critical, byte[] value) {
        return tlv(48, join(oid(oid), critical ? tlv(1, new byte[]{(byte) -1}) : new byte[0],
                tlv(4, value)));
    }

    /** SHA-1 of the subjectPublicKey bit string: the key identifier extension. */
    private static byte[] keyId(byte[] der) throws GeneralSecurityException {
        int a = lengthSize(der, 1);
        int i = a + 1;
        int j = i + lengthSize(der, i + 1) + 1 + bodySize(der, i + 1) + 1;
        int start = j + lengthSize(der, j) + 1;
        MessageDigest md = MessageDigest.getInstance("SHA-1");
        md.update(der, start, der.length - start);
        return md.digest();
    }

    private static int lengthSize(byte[] der, int at) {
        int b = der[at] & 0xff;
        return b < 128 ? 1 : 1 + (b & 0x7f);
    }

    private static int bodySize(byte[] der, int at) {
        int b = der[at] & 0xff;
        if (b < 128) return b;
        int size = 0;
        for (int i = 1; i <= (b & 0x7f); i++) size = (size << 8) | (der[at + i] & 0xff);
        return size;
    }

    private static byte[] oid(int[] parts) {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        out.write(parts[0] * 40 + parts[1]);
        for (int i = 2; i < parts.length; i++) {
            int value = parts[i];
            int shift = 28;
            while (shift > 0 && (value >>> shift) == 0) shift -= 7;
            while (shift > 0) {
                out.write(((value >>> shift) & 0x7f) | 0x80);
                shift -= 7;
            }
            out.write(value & 0x7f);
        }
        return tlv(6, out.toByteArray());
    }

    private static byte[] tlv(int tag, byte[]... parts) {
        byte[] body = join(parts);
        ByteArrayOutputStream out = new ByteArrayOutputStream(body.length + 5);
        out.write(tag);
        if (body.length < 128) {
            out.write(body.length);
        } else {
            int bytes = body.length < 256 ? 1 : body.length < 65536 ? 2 : 3;
            out.write(bytes | 0x80);
            for (int i = bytes - 1; i >= 0; i--) out.write((body.length >>> (i * 8)) & 0xff);
        }
        out.write(body, 0, body.length);
        return out.toByteArray();
    }

    private static byte[] join(byte[]... parts) {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        for (byte[] part : parts) out.write(part, 0, part.length);
        return out.toByteArray();
    }
}
