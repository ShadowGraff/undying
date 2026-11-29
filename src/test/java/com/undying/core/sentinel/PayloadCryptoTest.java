package com.undying.core.sentinel;

import org.junit.jupiter.api.Test;

import java.nio.charset.StandardCharsets;
import java.util.Arrays;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * The seal has to round-trip, and it has to refuse anything that is not exactly what it wrote.
 *
 * <p>No game in these tests, and none is needed: the payload is bytes and the seal is AES-GCM.
 * That is the reason this logic lives in plain Java outside the loader — the one part of the
 * sentinel that can be tested without launching Minecraft should be tested without launching it.
 */
class PayloadCryptoTest {

    @Test
    void sealingAndOpeningRoundTrips() throws Exception {
        byte[] plain = "the watcher".getBytes(StandardCharsets.UTF_8);
        byte[] sealed = PayloadCrypto.seal(plain, PayloadCrypto.randomIv());

        // The sealed form must not contain the plaintext: a jar with readable strings in it would
        // invite exactly the "edit one line" attack this exists to make less convenient.
        assertFalse(indexOf(sealed, plain) >= 0, "plaintext must not survive into the blob");
        assertArrayEquals(plain, PayloadCrypto.open(sealed));
    }

    @Test
    void theSamePlaintextSealsDifferentlyEveryTime() throws Exception {
        // A fresh IV per run, so two builds with the same payload do not produce identical bytes.
        byte[] plain = "same".getBytes(StandardCharsets.UTF_8);
        byte[] a = PayloadCrypto.seal(plain, PayloadCrypto.randomIv());
        byte[] b = PayloadCrypto.seal(plain, PayloadCrypto.randomIv());
        assertFalse(Arrays.equals(a, b), "reusing an IV would leak that two builds share a payload");
    }

    @Test
    void aFlippedBitIsRefused() throws Exception {
        byte[] sealed = PayloadCrypto.seal("payload".getBytes(StandardCharsets.UTF_8), PayloadCrypto.randomIv());
        sealed[sealed.length - 1] ^= 0x01;   // break the GCM tag
        assertThrows(Exception.class, () -> PayloadCrypto.open(sealed),
                "GCM must reject a modified blob instead of returning garbage");
    }

    @Test
    void aTruncatedOrEmptyBlobIsRefused() {
        assertThrows(Exception.class, () -> PayloadCrypto.open(new byte[4]));
        assertThrows(Exception.class, () -> PayloadCrypto.open(null));
    }

    @Test
    void theFingerprintIsStableHex() {
        String hash = PayloadCrypto.sha256("abc".getBytes(StandardCharsets.UTF_8));
        assertTrue(hash.matches("[0-9a-f]{64}"), "sha256 must be 64 lowercase hex chars, got " + hash);
        assertEquals("ba7816bf8f01cfea414140de5dae2223b00361a396177a9cb410ff61f20015ad", hash,
                "must be the real SHA-256 of 'abc', not just any 64 hex characters");
    }

    /** Plain substring search; avoids depending on a library for one assertion. */
    private static int indexOf(byte[] haystack, byte[] needle) {
        outer:
        for (int i = 0; i + needle.length <= haystack.length; i++) {
            for (int j = 0; j < needle.length; j++) {
                if (haystack[i + j] != needle[j]) continue outer;
            }
            return i;
        }
        return -1;
    }
}
