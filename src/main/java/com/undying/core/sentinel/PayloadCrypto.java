package com.undying.core.sentinel;

import javax.crypto.Cipher;
import javax.crypto.spec.GCMParameterSpec;
import javax.crypto.spec.SecretKeySpec;
import java.io.ByteArrayOutputStream;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.SecureRandom;

/**
 * Seals and opens the sentinel payload.
 *
 * <h3>Be honest about what this is</h3>
 * The key is compiled into the mod. Anyone who wants to read the payload can find it and decrypt
 * the blob in a few minutes. This is <b>obfuscation</b>, not encryption-as-a-security-property: it
 * raises the cost of "unzip the jar and edit a line" from trivial to "write a small tool", and no
 * further. The real protection comes from where the code runs (a class loader the Mixin pipeline
 * does not transform), not from the seal.
 *
 * <p>That is also why there is no key derivation, no per-build salt, and no attempt to hide the
 * key in native code: all three would cost days and buy nothing against an attacker who can read
 * the jar, while making the build fragile for everyone else.
 *
 * <h3>Format</h3>
 * {@code [12-byte IV][ciphertext with 128-bit GCM tag]}. Everything the opener needs is in the
 * blob, so a rebuild never has to carry two files that could drift apart.
 */
public final class PayloadCrypto {

    private PayloadCrypto() {}

    /**
     * 32-byte AES key. Obfuscation only — see the class comment. It must match the value in
     * {@code build.gradle}; the build task encrypts with the same constant.
     */
    private static final byte[] KEY = {
            (byte) 0x8f, 0x21, 0x5c, (byte) 0xd4, 0x6a, 0x03, (byte) 0x9e, 0x47,
            0x11, (byte) 0xb8, 0x2d, 0x76, (byte) 0xfa, 0x35, (byte) 0x84, 0x59,
            0x0c, (byte) 0xe7, 0x42, (byte) 0x91, 0x68, 0x3b, (byte) 0xcd, 0x25,
            0x7a, 0x30, 0x14, (byte) 0x8e, 0x53, (byte) 0xa9, 0x6c, 0x0b
    };

    private static final int IV_LEN = 12;
    private static final int TAG_BITS = 128;

    /**
     * @throws GeneralSecurityException when the blob is not ours, truncated, or was tampered with
     */
    public static byte[] open(byte[] sealed) throws Exception {
        if (sealed == null || sealed.length <= IV_LEN) throw new IllegalArgumentException("payload too short");

        byte[] iv = new byte[IV_LEN];
        System.arraycopy(sealed, 0, iv, 0, IV_LEN);
        byte[] body = new byte[sealed.length - IV_LEN];
        System.arraycopy(sealed, IV_LEN, body, 0, body.length);

        Cipher cipher = Cipher.getInstance("AES/GCM/NoPadding");
        cipher.init(Cipher.DECRYPT_MODE, new SecretKeySpec(KEY, "AES"), new GCMParameterSpec(TAG_BITS, iv));
        return cipher.doFinal(body);
    }

    /** Used by tests and by the build-side check; not called at runtime. */
    public static byte[] seal(byte[] plain, byte[] iv) throws Exception {
        Cipher cipher = Cipher.getInstance("AES/GCM/NoPadding");
        cipher.init(Cipher.ENCRYPT_MODE, new SecretKeySpec(KEY, "AES"), new GCMParameterSpec(TAG_BITS, iv));
        byte[] body = cipher.doFinal(plain);
        ByteArrayOutputStream out = new ByteArrayOutputStream(IV_LEN + body.length);
        out.write(iv);
        out.write(body);
        return out.toByteArray();
    }

    public static byte[] randomIv() {
        byte[] iv = new byte[IV_LEN];
        new SecureRandom().nextBytes(iv);
        return iv;
    }

    /** Lowercase hex SHA-256, for the L1 payload check. */
    public static String sha256(byte[] data) {
        try {
            byte[] d = MessageDigest.getInstance("SHA-256").digest(data);
            StringBuilder sb = new StringBuilder(d.length * 2);
            for (byte b : d) sb.append(String.format("%02x", b));
            return sb.toString();
        } catch (Exception e) {
            return "";
        }
    }

    public static byte[] utf8(String s) {
        return s.getBytes(StandardCharsets.UTF_8);
    }
}
