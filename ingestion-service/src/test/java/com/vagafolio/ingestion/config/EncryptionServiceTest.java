package com.vagafolio.ingestion.config;

import org.junit.jupiter.api.Test;

import javax.crypto.Cipher;
import javax.crypto.spec.GCMParameterSpec;
import javax.crypto.spec.SecretKeySpec;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.Base64;

import static org.junit.jupiter.api.Assertions.*;

class EncryptionServiceTest {

    @Test
    void shouldEncryptAndDecryptRoundTripWith32ByteKey() {
        EncryptionService service = new EncryptionService("12345678901234567890123456789012");
        String secret = "super-secret-api-key";
        String encrypted = service.encrypt(secret);

        assertNotNull(encrypted);
        assertNotEquals(secret, encrypted);
        assertEquals(secret, service.decrypt(encrypted));
    }

    @Test
    void shouldEncryptAndDecryptWithArbitraryLengthKey() {
        EncryptionService service = new EncryptionService("change_this_32_byte_aes_key_here!");
        String secret = "oauth2-refresh-token-xyz";
        String encrypted = service.encrypt(secret);

        assertEquals(secret, service.decrypt(encrypted));
    }

    @Test
    void shouldDecryptCiphertextFromCoreServiceWhenKeyHas32Characters() throws Exception {
        String rawKey = "12345678901234567890123456789012";
        String secret = "jooble-api-key";
        byte[] keyBytes = MessageDigest.getInstance("SHA-256")
                .digest(rawKey.getBytes(StandardCharsets.UTF_8));
        byte[] iv = new byte[12];

        Cipher cipher = Cipher.getInstance("AES/GCM/NoPadding");
        cipher.init(Cipher.ENCRYPT_MODE, new SecretKeySpec(keyBytes, "AES"), new GCMParameterSpec(128, iv));
        byte[] ciphertext = cipher.doFinal(secret.getBytes(StandardCharsets.UTF_8));

        ByteBuffer payload = ByteBuffer.allocate(iv.length + ciphertext.length);
        payload.put(iv);
        payload.put(ciphertext);

        EncryptionService service = new EncryptionService(rawKey);
        assertEquals(secret, service.decrypt(Base64.getEncoder().encodeToString(payload.array())));
    }
}
