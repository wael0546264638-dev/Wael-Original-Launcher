/*
 * ADB pairing: SPAKE2 over the TLS channel, then the two sides swap their public keys so the TV trusts ours.
 * Protocol: https://android.googlesource.com/platform/packages/modules/adb/+/refs/heads/main/protocol.txt
 * No Android classes (base64 is passed in), so this can run on a plain JVM.
 */
package com.wael.tvlauncher.setup;

import java.io.DataInputStream;
import java.io.EOFException;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.net.Socket;
import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.KeyPair;
import java.security.SecureRandom;
import java.security.interfaces.RSAPrivateKey;
import java.util.Arrays;

import javax.crypto.Cipher;
import javax.crypto.spec.GCMParameterSpec;
import javax.crypto.spec.SecretKeySpec;

final class AdbPair {

    static final int SPAKE2_MSG = 0, PEER_INFO = 1;
    static final int MAX_PAYLOAD = 16384, PEER_INFO_SIZE = 8192, HEADER_SIZE = 6;
    static final byte[] CLIENT_NAME = "adb pair client\u0000".getBytes(StandardCharsets.UTF_8);
    static final byte[] SERVER_NAME = "adb pair server\u0000".getBytes(StandardCharsets.UTF_8);
    static final byte[] EXPORT_LABEL = "adb-label\u0000".getBytes(StandardCharsets.UTF_8);
    private static final byte[] KEY_INFO = "adb pairing_auth aes-128-gcm key".getBytes(StandardCharsets.UTF_8);
    private static final int GCM_NONCE = 12;

    private AdbPair() {
    }

    /** The six-digit code did not open the same key on both sides. */
    static final class WrongCode extends IOException {
        WrongCode() {
            super("the pairing code is wrong");
        }
    }

    static boolean validCode(String code) {
        return code != null && code.matches("[0-9]{6}");
    }

    static final class Aes128Gcm {
        private final SecretKeySpec key;
        private long encrypted, decrypted;

        Aes128Gcm(byte[] secret) {
            key = new SecretKeySpec(AdbTls.hkdfExpand(AdbTls.hkdfExtract(new byte[0], secret),
                    KEY_INFO, 16), "AES");
        }

        byte[] encrypt(byte[] plain) throws GeneralSecurityException {
            return crypt(Cipher.ENCRYPT_MODE, encrypted++, plain);
        }

        byte[] decrypt(byte[] sealed) throws GeneralSecurityException {
            return crypt(Cipher.DECRYPT_MODE, decrypted++, sealed);
        }

        private byte[] crypt(int mode, long sequence, byte[] data) throws GeneralSecurityException {
            byte[] nonce = new byte[GCM_NONCE];
            for (int i = 0; i < 8; i++) nonce[i] = (byte) (sequence >>> (i * 8));
            Cipher cipher = Cipher.getInstance("AES/GCM/NoPadding");
            cipher.init(mode, key, new GCMParameterSpec(128, nonce));
            return cipher.doFinal(data);
        }
    }

    private static byte[] header(int type, int length) {
        return new byte[]{1, (byte) type, (byte) (length >>> 24), (byte) (length >>> 16),
                (byte) (length >>> 8), (byte) length};
    }

    static byte[] peerInfo(int type, byte[] data) {
        if (data.length > PEER_INFO_SIZE - 2) throw new IllegalArgumentException("peer info too long");
        byte[] out = new byte[PEER_INFO_SIZE];
        out[0] = (byte) type;
        System.arraycopy(data, 0, out, 1, data.length);
        return out;
    }

    /** The text the TV sent: "<base64 key> <name>". */
    static String peerInfoText(byte[] info) {
        int end = 1;
        while (end < info.length && info[end] != 0) end++;
        return new String(info, 1, end - 1, StandardCharsets.UTF_8);
    }

    private static void write(OutputStream out, int type, byte[] data) throws IOException {
        out.write(header(type, data.length));
        out.write(data);
        out.flush();
    }

    private static byte[] read(InputStream in, int expected) throws IOException {
        DataInputStream stream = new DataInputStream(in);
        byte[] head = new byte[HEADER_SIZE];
        stream.readFully(head);
        int length = ((head[2] & 0xff) << 24) | ((head[3] & 0xff) << 16)
                | ((head[4] & 0xff) << 8) | (head[5] & 0xff);
        if (head[0] != 1 || (head[1] & 0xff) != expected) {
            throw new IOException("bad pairing packet " + head[0] + "/" + head[1]);
        }
        if (length <= 0 || length > MAX_PAYLOAD) throw new IOException("bad pairing packet size " + length);
        byte[] body = new byte[length];
        stream.readFully(body);
        return body;
    }

    /** One SPAKE2 exchange plus the encrypted PeerInfo swap. */
    static byte[] run(InputStream in, OutputStream out, byte[] password, byte[] ourPeerInfo,
                      SecureRandom random) throws IOException {
        Spake2 spake = new Spake2(true, CLIENT_NAME, SERVER_NAME, password, random);
        write(out, SPAKE2_MSG, spake.msg());
        byte[] key = spake.key(read(in, SPAKE2_MSG));
        if (key == null) throw new IOException("the TV's SPAKE2 message is not a point");
        Aes128Gcm gcm = new Aes128Gcm(key);
        try {
            write(out, PEER_INFO, gcm.encrypt(ourPeerInfo));
            try {
                byte[] info = gcm.decrypt(read(in, PEER_INFO));
                if (info.length != PEER_INFO_SIZE) throw new IOException("bad PeerInfo size " + info.length);
                return info;
            } catch (EOFException e) {
                throw new WrongCode();
            }
        } catch (GeneralSecurityException e) {
            throw new WrongCode();
        }
    }

    /**
     * Pairs with the TV on {@code host:port} using its six-digit code. Returns the TV's PeerInfo text.
     * The TLS exporter is mixed into the password, so a sniffer cannot replay the exchange.
     */
    static String pair(String host, int port, String code, KeyPair keys, String name,
                       int connectMs, int readMs, AdbClient.Base64Coder base64) throws IOException {
        if (!validCode(code)) throw new IllegalArgumentException("a pairing code is six digits");
        Socket socket = new Socket();
        try {
            socket.setTcpNoDelay(true);
            socket.connect(new InetSocketAddress(host, port), connectMs > 0 ? connectMs : 5000);
            socket.setSoTimeout(readMs > 0 ? readMs : 15000);
            AdbTls tls = AdbTls.handshake(socket.getInputStream(), socket.getOutputStream(),
                    AdbCert.selfSigned(keys), (RSAPrivateKey) keys.getPrivate(), new SecureRandom());
            byte[] password = code.getBytes(StandardCharsets.UTF_8);
            byte[] export = tls.export(EXPORT_LABEL, Spake2.KEY_SIZE);
            byte[] withExport = Arrays.copyOf(password, password.length + export.length);
            System.arraycopy(export, 0, withExport, password.length, export.length);
            byte[] ours = peerInfo(0, AdbClient.publicKeyBlob(keys.getPublic(), base64, name));
            byte[] theirs = run(tls.input(), tls.output(), withExport, ours, new SecureRandom());
            return peerInfoText(theirs);
        } catch (GeneralSecurityException e) {
            throw new IOException("certificate: " + e.getMessage());
        } finally {
            try {
                socket.close();
            } catch (IOException ignored) {
            }
        }
    }
}
