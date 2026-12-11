/*
 * A small TLS 1.3 client, only for adbd's wireless debugging port. Java's SSLSocket cannot hand the app the TLS
 * exporter key, and ADB pairing is built on that key, so the handshake is done here: TLS_AES_128_GCM_SHA256 with
 * X25519, a self-signed client certificate, and RSA-PSS for CertificateVerify.
 * No Android classes.
 */
package com.wael.tvlauncher.setup;

import java.io.ByteArrayOutputStream;
import java.io.EOFException;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.math.BigInteger;
import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.security.interfaces.RSAPrivateKey;
import java.util.Arrays;

import javax.crypto.Cipher;
import javax.crypto.Mac;
import javax.crypto.spec.GCMParameterSpec;
import javax.crypto.spec.SecretKeySpec;

final class AdbTls {

    private static final int HANDSHAKE = 22, ALERT = 21, APPLICATION_DATA = 23, CHANGE_CIPHER_SPEC = 20;
    private static final int CLIENT_HELLO = 1, SERVER_HELLO = 2, NEW_SESSION_TICKET = 4, ENCRYPTED_EXTENSIONS = 8,
            CERTIFICATE = 11, CERTIFICATE_REQUEST = 13, CERTIFICATE_VERIFY = 15, FINISHED = 20;
    private static final int EXT_SUPPORTED_GROUPS = 10, EXT_SIGNATURE_ALGORITHMS = 13,
            EXT_SUPPORTED_VERSIONS = 43, EXT_KEY_SHARE = 51;
    private static final int TLS13 = 772, TLS_AES_128_GCM_SHA256 = 4865, X25519 = 29,
            RSA_PSS_RSAE_SHA256 = 2052;
    private static final int KEY = 16, IV = 12, HASH = 32, MAX_PLAIN = 16384, MAX_RECORD = 16640,
            MAX_HANDSHAKE = 65536;

    private static final BigInteger A24 = BigInteger.valueOf(121665);
    private static final byte[] X25519_BASE = new byte[32];

    static {
        X25519_BASE[0] = 9;
    }

    /** The TV answered with a TLS alert (for example, it does not know our key). */
    static final class Alert extends IOException {
        final int alert;

        Alert(int alert) {
            super("TLS alert " + alert);
            this.alert = alert;
        }
    }

    private final InputStream in;
    private final OutputStream out;
    private final ByteArrayOutputStream transcript = new ByteArrayOutputStream();
    private byte[] handshakeBytes = new byte[0];
    private byte[] exporterSecret;
    private Protection reading;
    private Protection writing;
    private int recordType;

    private final InputStream plainIn = new Plain();
    private final OutputStream plainOut = new Sealed();

    private AdbTls(InputStream in, OutputStream out) {
        this.in = in;
        this.out = out;
    }

    /** Runs the handshake as the client and returns the encrypted channel. */
    static AdbTls handshake(InputStream in, OutputStream out, byte[] certificate, RSAPrivateKey key,
                            SecureRandom random) throws IOException {
        AdbTls tls = new AdbTls(in, out);
        try {
            tls.run(certificate, key, random);
            return tls;
        } catch (GeneralSecurityException e) {
            throw new IOException("TLS: " + e.getMessage());
        }
    }

    InputStream input() {
        return plainIn;
    }

    OutputStream output() {
        return plainOut;
    }

    /** TLS exporter (RFC 5705 style as adbd uses it for pairing). */
    byte[] export(byte[] label, int length) {
        byte[] raw = expandLabelRaw(exporterSecret, label, sha256(new byte[0]), HASH);
        return expandLabel(raw, "exporter", sha256(new byte[0]), length);
    }

    private void run(byte[] certificate, RSAPrivateKey key, SecureRandom random)
            throws IOException, GeneralSecurityException {
        byte[] privateKey = new byte[HASH];
        random.nextBytes(privateKey);
        byte[] hello = clientHello(random, x25519(privateKey, X25519_BASE));
        writeRecord(HANDSHAKE, hello, 0, hello.length);
        transcript.write(hello);

        byte[] serverHello = nextMessage();
        if ((serverHello[0] & 0xff) != SERVER_HELLO) throw new IOException("TLS: expected ServerHello");
        transcript.write(serverHello);
        byte[] shared = x25519(privateKey, serverKeyShare(serverHello));
        if (Arrays.equals(shared, new byte[HASH])) throw new IOException("TLS: a low-order key share");

        byte[] early = hkdfExtract(new byte[0], new byte[HASH]);
        byte[] handshakeSecret = hkdfExtract(deriveSecret(early, "derived", sha256(new byte[0])), shared);
        byte[] hash = sha256(transcript.toByteArray());
        byte[] clientHandshake = deriveSecret(handshakeSecret, "c hs traffic", hash);
        byte[] serverHandshake = deriveSecret(handshakeSecret, "s hs traffic", hash);
        reading = new Protection(serverHandshake);
        Protection clientHsKeys = new Protection(clientHandshake);

        byte[] certRequest = null;
        while (true) {
            byte[] message = nextMessage();
            int type = message[0] & 0xff;
            if (type == FINISHED) {
                byte[] expected = hmac(expandLabel(serverHandshake, "finished", new byte[0], HASH),
                        sha256(transcript.toByteArray()));
                if (!MessageDigest.isEqual(expected, Arrays.copyOfRange(message, 4, message.length))) {
                    throw new IOException("TLS: bad server Finished");
                }
                transcript.write(message);
                byte[] master = hkdfExtract(
                        deriveSecret(handshakeSecret, "derived", sha256(new byte[0])), new byte[HASH]);
                byte[] appHash = sha256(transcript.toByteArray());
                byte[] clientApp = deriveSecret(master, "c ap traffic", appHash);
                byte[] serverApp = deriveSecret(master, "s ap traffic", appHash);
                exporterSecret = deriveSecret(master, "exp master", appHash);
                if (handshakeBytes.length != 0) {
                    throw new IOException("TLS: data after the server's Finished in the same record");
                }
                reading = new Protection(serverApp);
                writing = clientHsKeys;
                if (certRequest != null) {
                    send(certificate(certRequest, certificate));
                    send(certificateVerify(key, sha256(transcript.toByteArray()), random));
                }
                send(message(FINISHED, hmac(expandLabel(clientHandshake, "finished", new byte[0], HASH),
                        sha256(transcript.toByteArray()))));
                writing = new Protection(clientApp);
                return;
            }
            if (type == CERTIFICATE_REQUEST) {
                certRequest = Arrays.copyOfRange(message, 5, (message[4] & 0xff) + 5);
            } else if (type != ENCRYPTED_EXTENSIONS && type != CERTIFICATE && type != CERTIFICATE_VERIFY) {
                throw new IOException("TLS: unexpected message " + type);
            }
            transcript.write(message);
        }
    }

    private void send(byte[] message) throws IOException {
        transcript.write(message);
        writeRecord(HANDSHAKE, message, 0, message.length);
    }

    private static byte[] clientHello(SecureRandom random, byte[] keyShare) {
        byte[] sessionId = new byte[HASH];
        random.nextBytes(sessionId);
        byte[] extensions = join(
                extension(EXT_SUPPORTED_VERSIONS, join(new byte[]{2}, u16(TLS13))),
                extension(EXT_SUPPORTED_GROUPS, join(u16(2), u16(X25519))),
                extension(EXT_SIGNATURE_ALGORITHMS, join(u16(14), u16(RSA_PSS_RSAE_SHA256), u16(2053),
                        u16(2054), u16(1027), u16(2055), u16(1025), u16(RSA_PSS_RSAE_SHA256))),
                extension(EXT_KEY_SHARE, join(u16(36), u16(X25519), u16(HASH), keyShare)));
        return message(CLIENT_HELLO, join(
                u16(771), sessionId, new byte[]{0},
                u16(2), u16(TLS_AES_128_GCM_SHA256),
                new byte[]{1, 0},
                u16(extensions.length), extensions));
    }

    private static byte[] serverKeyShare(byte[] hello) throws IOException {
        try {
            if (Arrays.equals(Arrays.copyOfRange(hello, 6, 38),
                    sha256("HelloRetryRequest".getBytes(StandardCharsets.US_ASCII)))) {
                throw new IOException("TLS: HelloRetryRequest");
            }
            int sessionIdLength = hello[38] & 0xff;
            if (u16(hello, sessionIdLength + 39) != TLS_AES_128_GCM_SHA256) {
                throw new IOException("TLS: unexpected cipher suite");
            }
            int extensionsLengthAt = sessionIdLength + 42;
            int at = sessionIdLength + 44;
            int end = u16(hello, extensionsLengthAt) + at;
            byte[] share = null;
            boolean tls13 = false;
            while (at < end) {
                int type = u16(hello, at);
                int length = u16(hello, at + 2);
                int data = at + 4;
                if (type == EXT_SUPPORTED_VERSIONS) {
                    tls13 = u16(hello, data) == TLS13;
                } else if (type == EXT_KEY_SHARE) {
                    if (u16(hello, data) != X25519 || u16(hello, at + 6) != HASH) {
                        throw new IOException("TLS: unexpected key share");
                    }
                    share = Arrays.copyOfRange(hello, data + 4, data + 4 + HASH);
                }
                at = data + length;
            }
            if (!tls13 || share == null) throw new IOException("TLS: not TLS 1.3");
            return share;
        } catch (ArrayIndexOutOfBoundsException e) {
            throw new IOException("TLS: broken ServerHello");
        }
    }

    private static byte[] certificate(byte[] context, byte[] der) {
        byte[] list = join(u24(der.length), der, u16(0));
        return message(CERTIFICATE, join(new byte[]{(byte) context.length}, context,
                u24(list.length), list));
    }

    private static byte[] certificateVerify(RSAPrivateKey key, byte[] transcriptHash, SecureRandom random) {
        byte[] padding = new byte[64];
        Arrays.fill(padding, (byte) 32);
        byte[] salt = new byte[HASH];
        random.nextBytes(salt);
        byte[] signed = pssSign(key, join(padding,
                "TLS 1.3, client CertificateVerify\u0000".getBytes(StandardCharsets.US_ASCII),
                transcriptHash), salt);
        return message(CERTIFICATE_VERIFY, join(u16(RSA_PSS_RSAE_SHA256), u16(signed.length), signed));
    }

    // --- record layer ---

    private static final class Protection {
        private final SecretKeySpec key;
        private final byte[] iv;
        private long sequence;

        Protection(byte[] secret) {
            key = new SecretKeySpec(expandLabel(secret, "key", new byte[0], KEY), "AES");
            iv = expandLabel(secret, "iv", new byte[0], IV);
        }

        byte[] crypt(int mode, byte[] aad, byte[] data) throws IOException {
            byte[] nonce = iv.clone();
            for (int i = 0; i < 8; i++) {
                int at = 11 - i;
                nonce[at] = (byte) (nonce[at] ^ ((byte) (sequence >>> (i * 8))));
            }
            sequence++;
            try {
                Cipher cipher = Cipher.getInstance("AES/GCM/NoPadding");
                cipher.init(mode, key, new GCMParameterSpec(128, nonce));
                cipher.updateAAD(aad);
                return cipher.doFinal(data);
            } catch (GeneralSecurityException e) {
                throw new IOException("TLS: a record failed: " + e.getMessage());
            }
        }
    }

    private void writeRecord(int type, byte[] data, int offset, int length) throws IOException {
        byte[] body = Arrays.copyOfRange(data, offset, offset + length);
        byte[] record;
        if (writing == null) {
            record = join(new byte[]{(byte) type, 3, 1}, u16(body.length), body);
        } else {
            byte[] header = join(new byte[]{APPLICATION_DATA, 3, 3}, u16(body.length + 17));
            record = join(header, writing.crypt(Cipher.ENCRYPT_MODE, header,
                    join(body, new byte[]{(byte) type})));
        }
        out.write(record);
        out.flush();
    }

    private byte[] readRecord() throws IOException {
        int type;
        byte[] record;
        do {
            byte[] header = new byte[5];
            readFully(header);
            type = header[0] & 0xff;
            int length = u16(header, 3);
            if (length > MAX_RECORD) throw new IOException("TLS: record too long");
            record = new byte[length];
            readFully(record);
        } while (type == CHANGE_CIPHER_SPEC);

        Protection protection = reading;
        if (protection == null) {
            recordType = type;
            return record;
        }
        if (type == ALERT) {
            recordType = ALERT;
            return record;
        }
        if (type != APPLICATION_DATA) throw new IOException("TLS: a plaintext record after the keys");
        byte[] plain = protection.crypt(Cipher.DECRYPT_MODE, headerOf(type, record.length), record);
        int end = plain.length;
        while (end > 0 && plain[end - 1] == 0) end--;
        if (end == 0) throw new IOException("TLS: an empty record");
        recordType = plain[end - 1] & 0xff;
        return Arrays.copyOf(plain, end - 1);
    }

    /** The 5-byte record header of the record being read (it is the GCM additional data). */
    private static byte[] headerOf(int type, int length) {
        return join(new byte[]{(byte) type, 3, 3}, u16(length));
    }

    private void readFully(byte[] buffer) throws IOException {
        int at = 0;
        while (at < buffer.length) {
            int n = in.read(buffer, at, buffer.length - at);
            if (n < 0) throw new EOFException("TLS: connection closed");
            at += n;
        }
    }

    private byte[] nextMessage() throws IOException {
        while (true) {
            byte[] message = takeMessage();
            if (message != null) return message;
            byte[] record = readRecord();
            int type = recordType;
            if (type == ALERT) throw alert(record);
            if (type != HANDSHAKE) throw new IOException("TLS: expected a handshake message, got " + type);
            handshakeBytes = join(handshakeBytes, record);
        }
    }

    private byte[] takeMessage() throws IOException {
        if (handshakeBytes.length < 4) return null;
        int length = ((handshakeBytes[1] & 0xff) << 16) | ((handshakeBytes[2] & 0xff) << 8)
                | (handshakeBytes[3] & 0xff);
        if (length > MAX_HANDSHAKE) throw new IOException("TLS: handshake message too long");
        int total = length + 4;
        if (handshakeBytes.length < total) return null;
        byte[] message = Arrays.copyOf(handshakeBytes, total);
        handshakeBytes = Arrays.copyOfRange(handshakeBytes, total, handshakeBytes.length);
        return message;
    }

    private static IOException alert(byte[] body) {
        int code = body.length >= 2 ? body[1] & 0xff : -1;
        return code == 0 || code == 90 ? new EOFException("TLS: closed by the peer") : new Alert(code);
    }

    private final class Plain extends InputStream {
        private byte[] data = new byte[0];
        private int at;

        private boolean fill() throws IOException {
            while (true) {
                if (at < data.length) return true;
                data = readRecord();
                at = 0;
                int type = recordType;
                if (type == APPLICATION_DATA) return data.length > 0;
                if (type == ALERT) {
                    IOException e = alert(data);
                    if (e instanceof EOFException) return false;
                    throw e;
                }
                if (type == HANDSHAKE) {
                    handshakeBytes = join(handshakeBytes, data);
                    data = new byte[0];
                    byte[] message;
                    while ((message = takeMessage()) != null) {
                        int kind = message[0] & 0xff;
                        if (kind != NEW_SESSION_TICKET) {
                            throw new IOException("TLS: unexpected message " + kind);
                        }
                    }
                    continue;
                }
                throw new IOException("TLS: unexpected record " + type);
            }
        }

        @Override
        public int read() throws IOException {
            if (!fill()) return -1;
            return data[at++] & 0xff;
        }

        @Override
        public int read(byte[] buffer, int offset, int length) throws IOException {
            if (length == 0) return 0;
            if (!fill()) return -1;
            int n = Math.min(length, data.length - at);
            System.arraycopy(data, at, buffer, offset, n);
            at += n;
            return n;
        }
    }

    private final class Sealed extends OutputStream {
        @Override
        public void write(int b) throws IOException {
            write(new byte[]{(byte) b}, 0, 1);
        }

        @Override
        public synchronized void write(byte[] buffer, int offset, int length) throws IOException {
            int at = offset;
            while (at < offset + length) {
                writeRecord(APPLICATION_DATA, buffer, at, Math.min(MAX_PLAIN, offset + length - at));
                at += MAX_PLAIN;
            }
        }

        @Override
        public void flush() throws IOException {
            out.flush();
        }
    }

    // --- crypto helpers ---

    static byte[] sha256(byte[] data) {
        try {
            return MessageDigest.getInstance("SHA-256").digest(data);
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
    }

    static byte[] hmac(byte[] key, byte[] data) {
        try {
            Mac mac = Mac.getInstance("HmacSHA256");
            mac.init(new SecretKeySpec(key, "HmacSHA256"));
            return mac.doFinal(data);
        } catch (GeneralSecurityException e) {
            throw new IllegalStateException(e);
        }
    }

    static byte[] hkdfExtract(byte[] salt, byte[] ikm) {
        if (salt.length == 0) salt = new byte[HASH];
        return hmac(salt, ikm);
    }

    static byte[] hkdfExpand(byte[] secret, byte[] info, int length) {
        byte[] out = new byte[length];
        byte[] block = new byte[0];
        int at = 0;
        int counter = 1;
        while (at < length) {
            block = hmac(secret, join(block, info, new byte[]{(byte) counter}));
            int n = Math.min(HASH, length - at);
            System.arraycopy(block, 0, out, at, n);
            at += n;
            counter++;
        }
        return out;
    }

    static byte[] expandLabel(byte[] secret, String label, byte[] context, int length) {
        return expandLabelRaw(secret, label.getBytes(StandardCharsets.US_ASCII), context, length);
    }

    private static byte[] expandLabelRaw(byte[] secret, byte[] label, byte[] context, int length) {
        byte[] full = join("tls13 ".getBytes(StandardCharsets.US_ASCII), label);
        return hkdfExpand(secret, join(u16(length), new byte[]{(byte) full.length}, full,
                new byte[]{(byte) context.length}, context), length);
    }

    static byte[] deriveSecret(byte[] secret, String label, byte[] transcriptHash) {
        return expandLabel(secret, label, transcriptHash, HASH);
    }

    /** X25519 (RFC 7748) over BigInteger, as the reference implementation does it. */
    static byte[] x25519(byte[] scalarBytes, byte[] pointBytes) {
        byte[] k = scalarBytes.clone();
        byte[] u = pointBytes.clone();
        k[0] = (byte) (k[0] & -8);
        k[31] = (byte) ((k[31] & 0x7f) | 64);
        u[31] = (byte) (u[31] & 0x7f);
        BigInteger scalar = Spake2.fromLittleEndian(k);
        BigInteger x1 = Spake2.fromLittleEndian(u).mod(Spake2.P);
        BigInteger x2 = BigInteger.ONE, z2 = BigInteger.ZERO, x3 = x1, z3 = BigInteger.ONE;
        boolean swap = false;
        for (int t = 254; t >= 0; t--) {
            boolean bit = scalar.testBit(t);
            if (swap != bit) {
                BigInteger tmp = x2; x2 = x3; x3 = tmp;
                tmp = z2; z2 = z3; z3 = tmp;
            }
            BigInteger a = x2.add(z2).mod(Spake2.P);
            BigInteger aa = a.multiply(a).mod(Spake2.P);
            BigInteger b = x2.subtract(z2);
            BigInteger bb = b.multiply(b).mod(Spake2.P);
            BigInteger e = aa.subtract(bb);
            BigInteger c = x3.add(z3);
            BigInteger d = x3.subtract(z3);
            BigInteger da = d.multiply(a).mod(Spake2.P);
            BigInteger cb = c.multiply(b).mod(Spake2.P);
            BigInteger sum = da.add(cb);
            BigInteger diff = da.subtract(cb);
            x3 = sum.multiply(sum).mod(Spake2.P);
            z3 = x1.multiply(diff).multiply(diff).mod(Spake2.P);
            x2 = aa.multiply(bb).mod(Spake2.P);
            z2 = e.multiply(aa.add(A24.multiply(e))).mod(Spake2.P);
            swap = bit;
        }
        if (swap) {
            BigInteger tmp = x2; x2 = x3; x3 = tmp;
            tmp = z2; z2 = z3; z3 = tmp;
        }
        BigInteger result = x2.multiply(z2.modPow(Spake2.P.subtract(BigInteger.valueOf(2)),
                Spake2.P)).mod(Spake2.P);
        return Spake2.littleEndian(result, HASH);
    }

    /** RSA-PSS with SHA-256 and a 32-byte salt, which is what TLS 1.3 CertificateVerify needs. */
    static byte[] pssSign(RSAPrivateKey key, byte[] message, byte[] salt) {
        int bits = key.getModulus().bitLength();
        int emBits = bits - 1;
        int emLength = (emBits + 7) / 8;
        int saltLength = salt.length;
        int dataLength = emLength - HASH - 1;
        byte[] hash = sha256(join(new byte[8], sha256(message), salt));
        byte[] data = new byte[dataLength];
        data[dataLength - saltLength - 1] = 1;
        System.arraycopy(salt, 0, data, dataLength - saltLength, saltLength);
        byte[] mask = mgf1(hash, dataLength);
        for (int i = 0; i < dataLength; i++) data[i] = (byte) (data[i] ^ mask[i]);
        data[0] = (byte) (data[0] & ((byte) (255 >>> (emLength * 8 - emBits))));
        BigInteger value = new BigInteger(1, join(data, hash, new byte[]{(byte) 0xbc}));
        return Spake2.fixed(value.modPow(key.getPrivateExponent(), key.getModulus()), (bits + 7) / 8);
    }

    private static byte[] mgf1(byte[] seed, int length) {
        ByteArrayOutputStream out = new ByteArrayOutputStream(length + HASH);
        int counter = 0;
        while (out.size() < length) {
            byte[] block = sha256(join(seed, new byte[]{
                    (byte) (counter >>> 24), (byte) (counter >>> 16),
                    (byte) (counter >>> 8), (byte) counter}));
            out.write(block, 0, block.length);
            counter++;
        }
        return Arrays.copyOf(out.toByteArray(), length);
    }

    private static byte[] message(int type, byte[] body) {
        return join(new byte[]{(byte) type}, u24(body.length), body);
    }

    private static byte[] extension(int type, byte[] body) {
        return join(u16(type), u16(body.length), body);
    }

    static byte[] u16(int value) {
        return new byte[]{(byte) (value >>> 8), (byte) value};
    }

    private static byte[] u24(int value) {
        return new byte[]{(byte) (value >>> 16), (byte) (value >>> 8), (byte) value};
    }

    private static int u16(byte[] data, int at) {
        return (data[at] & 0xff) << 8 | (data[at + 1] & 0xff);
    }

    static byte[] join(byte[]... parts) {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        for (byte[] part : parts) out.write(part, 0, part.length);
        return out.toByteArray();
    }
}
