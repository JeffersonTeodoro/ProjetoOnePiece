package br.com.onepiecemarket.payment;

import org.springframework.stereotype.Component;

import javax.crypto.Cipher;
import javax.crypto.spec.GCMParameterSpec;
import javax.crypto.spec.SecretKeySpec;
import java.security.SecureRandom;
import java.util.Base64;

@Component
public class MercadoPagoTokenCipher {

    private static final int NONCE_LENGTH = 12;
    private static final int TAG_LENGTH_BITS = 128;
    private final MercadoPagoProperties properties;
    private final SecureRandom secureRandom = new SecureRandom();

    public MercadoPagoTokenCipher(MercadoPagoProperties properties) {
        this.properties = properties;
    }

    public String encrypt(String plaintext) {
        try {
            byte[] nonce = new byte[NONCE_LENGTH];
            secureRandom.nextBytes(nonce);
            Cipher cipher = Cipher.getInstance("AES/GCM/NoPadding");
            cipher.init(Cipher.ENCRYPT_MODE, key(), new GCMParameterSpec(TAG_LENGTH_BITS, nonce));
            byte[] ciphertext = cipher.doFinal(plaintext.getBytes(java.nio.charset.StandardCharsets.UTF_8));
            byte[] result = new byte[nonce.length + ciphertext.length];
            System.arraycopy(nonce, 0, result, 0, nonce.length);
            System.arraycopy(ciphertext, 0, result, nonce.length, ciphertext.length);
            return Base64.getEncoder().encodeToString(result);
        } catch (Exception exception) {
            throw new IllegalStateException("Mercado Pago token encryption is not configured", exception);
        }
    }

    public void validateConfiguration() {
        key();
    }

    public String decrypt(String encrypted) {
        try {
            byte[] bytes = Base64.getDecoder().decode(encrypted);
            if (bytes.length <= NONCE_LENGTH) {
                throw new IllegalArgumentException("Invalid encrypted token");
            }
            byte[] nonce = java.util.Arrays.copyOfRange(bytes, 0, NONCE_LENGTH);
            byte[] ciphertext = java.util.Arrays.copyOfRange(bytes, NONCE_LENGTH, bytes.length);
            Cipher cipher = Cipher.getInstance("AES/GCM/NoPadding");
            cipher.init(Cipher.DECRYPT_MODE, key(), new GCMParameterSpec(TAG_LENGTH_BITS, nonce));
            return new String(cipher.doFinal(ciphertext), java.nio.charset.StandardCharsets.UTF_8);
        } catch (Exception exception) {
            throw new IllegalStateException("Mercado Pago token decryption failed", exception);
        }
    }

    private SecretKeySpec key() {
        try {
            byte[] key = Base64.getDecoder().decode(properties.encryptionKeyBase64());
            if (key.length != 32) {
                throw new IllegalArgumentException("AES-256 key must be 32 bytes");
            }
            return new SecretKeySpec(key, "AES");
        } catch (RuntimeException exception) {
            throw new IllegalStateException("MP_ENCRYPTION_KEY_BASE64 must contain a 32-byte key", exception);
        }
    }
}
