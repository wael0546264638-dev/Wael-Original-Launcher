/*
 * Runs the pairing crypto on a plain JVM, without a TV: SPAKE2 must give both sides the same key,
 * X25519 must match the RFC 7748 vectors, the certificate must parse as X.509, and the PSS signature must verify.
 *   javac -d out app/src/main/java/com/wael/tvlauncher/setup/*.java tests/PairingCryptoTest.java
 *   java -cp out com.wael.tvlauncher.setup.PairingCryptoTest
 */
package com.wael.tvlauncher.setup;

import java.io.ByteArrayInputStream;
import java.nio.charset.StandardCharsets;
import java.security.KeyPair;
import java.security.KeyPairGenerator;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.security.Signature;
import java.security.cert.CertificateFactory;
import java.security.cert.X509Certificate;
import java.security.spec.MGF1ParameterSpec;
import java.security.spec.PSSParameterSpec;

public final class PairingCryptoTest {

    private static int failures;

    private static void check(boolean ok, String what) {
        System.out.println((ok ? "ok   " : "FAIL ") + what);
        if (!ok) failures++;
    }

    private static byte[] unhex(String s) {
        byte[] out = new byte[s.length() / 2];
        for (int i = 0; i < out.length; i++) out[i] = (byte) Integer.parseInt(s.substring(i * 2, i * 2 + 2), 16);
        return out;
    }

    private static String hex(byte[] data) {
        StringBuilder sb = new StringBuilder();
        for (byte b : data) sb.append(String.format("%02x", b));
        return sb.toString();
    }

    public static void main(String[] args) throws Exception {
        SecureRandom random = new SecureRandom();

        // 1. X25519, RFC 7748 section 5.2.
        String shared = hex(AdbTls.x25519(
                unhex("a546e36bf0527c9d3b16154b82465edd62144c0ac1fc5a18506a2244ba449ac4"),
                unhex("e6db6867583030db3594c1a424b15f7c726624ec26b3353b10a903a6d0ab1c4c")));
        check(shared.equals("c3da55379de9c6908e94ea4df28d084f32eccf03491c71f754b4075577a28552"),
                "X25519 RFC 7748 vector 1");

        String base = hex(AdbTls.x25519(
                unhex("77076d0a7318a57d3c16c17251b26645df4c2f87ebc0992ab177fba51db92c2a"),
                unhex("0900000000000000000000000000000000000000000000000000000000000000")));
        check(base.equals("8520f0098930a754748b7ddcb43ef75a0dbf3a0d26381af4eba4a98eaa9b4e6a"),
                "X25519 RFC 7748 base point");

        // 2. SPAKE2: both sides must compute the same key from the same code.
        byte[] password = "123456".getBytes(StandardCharsets.UTF_8);
        Spake2 client = new Spake2(true, AdbPair.CLIENT_NAME, AdbPair.SERVER_NAME, password, random);
        Spake2 server = new Spake2(false, AdbPair.SERVER_NAME, AdbPair.CLIENT_NAME, password, random);
        byte[] clientKey = client.key(server.msg());
        byte[] serverKey = server.key(client.msg());
        check(clientKey != null && clientKey.length == Spake2.KEY_SIZE, "SPAKE2 client key is 64 bytes");
        check(clientKey != null && MessageDigest.isEqual(clientKey, serverKey), "SPAKE2 both sides agree");

        // 3. A different code must not agree.
        Spake2 other = new Spake2(false, AdbPair.SERVER_NAME, AdbPair.CLIENT_NAME,
                "123457".getBytes(StandardCharsets.UTF_8), random);
        byte[] wrong = other.key(client.msg());
        check(wrong != null && !MessageDigest.isEqual(wrong, clientKey), "SPAKE2 rejects a wrong code");

        // 4. The self-signed certificate must parse and carry our key.
        KeyPairGenerator generator = KeyPairGenerator.getInstance("RSA");
        generator.initialize(2048);
        KeyPair keys = generator.generateKeyPair();
        byte[] der = AdbCert.selfSigned(keys);
        X509Certificate certificate = (X509Certificate) CertificateFactory.getInstance("X.509")
                .generateCertificate(new ByteArrayInputStream(der));
        certificate.checkValidity();
        check(certificate.getPublicKey().getEncoded().length > 0, "AdbCert parses as X.509");
        check(certificate.getPublicKey().equals(keys.getPublic()), "AdbCert carries our public key");

        // 5. The CertificateVerify signature must verify with RSA-PSS, SHA-256, salt 32.
        byte[] message = AdbTls.join(new byte[64], "TLS 1.3, client CertificateVerify\0"
                .getBytes(StandardCharsets.US_ASCII), AdbTls.sha256("transcript".getBytes(StandardCharsets.UTF_8)));
        byte[] salt = new byte[32];
        random.nextBytes(salt);
        byte[] signature = AdbTls.pssSign((java.security.interfaces.RSAPrivateKey) keys.getPrivate(), message, salt);
        Signature verifier = Signature.getInstance("RSASSA-PSS");
        verifier.setParameter(new PSSParameterSpec("SHA-256", "MGF1", MGF1ParameterSpec.SHA256, 32, 1));
        verifier.initVerify(keys.getPublic());
        verifier.update(message);
        check(verifier.verify(signature), "PSS signature verifies");

        // 6. The ADB key blob must start with the base64 of a 524-byte struct.
        byte[] blob = AdbClient.publicKeyBlob(keys.getPublic(), new AdbClient.Base64Coder() {
            @Override
            public String encode(byte[] bytes) {
                return java.util.Base64.getEncoder().encodeToString(bytes);
            }
        }, "wael-tv");
        String text = new String(blob, StandardCharsets.US_ASCII);
        byte[] decoded = java.util.Base64.getDecoder().decode(text.substring(0, text.indexOf(' ')));
        check(decoded.length == 524, "ADB key blob is 524 bytes");
        check(text.endsWith(" wael-tv\0"), "ADB key blob carries the name");

        // 7. The pairing packet header and PeerInfo layout.
        byte[] info = AdbPair.peerInfo(0, blob);
        check(info.length == AdbPair.PEER_INFO_SIZE && info[0] == 0, "PeerInfo is 8192 bytes");
        check(AdbPair.peerInfoText(info).endsWith(" wael-tv"), "PeerInfo text carries the key and the name");
        check(AdbPair.validCode("123456") && !AdbPair.validCode("12345a") && !AdbPair.validCode("12345"),
                "code must be six digits");

        // 8. HKDF must match RFC 5869 test case 1.
        byte[] ikm = unhex("0b0b0b0b0b0b0b0b0b0b0b0b0b0b0b0b0b0b0b0b0b0b");
        byte[] salt2 = unhex("000102030405060708090a0b0c");
        byte[] info2 = unhex("f0f1f2f3f4f5f6f7f8f9");
        byte[] prk = AdbTls.hkdfExtract(salt2, ikm);
        byte[] okm = AdbTls.hkdfExpand(prk, info2, 42);
        check(hex(prk).equals("077709362c2e32df0ddc3f0dc47bba6390b6c73bb50f9c3122ec844ad7c2b3e5"),
                "HKDF-Extract matches RFC 5869");
        check(hex(okm).equals("3cb25f25faacd57a90434f64d0362f2a2d2d0a90cf1a5a4c5db02d56ecc4c5bf34007208d5b887185865"),
                "HKDF-Expand matches RFC 5869");

        System.out.println(failures == 0 ? "all checks passed" : failures + " check(s) failed");
        if (failures != 0) System.exit(1);
    }
}
