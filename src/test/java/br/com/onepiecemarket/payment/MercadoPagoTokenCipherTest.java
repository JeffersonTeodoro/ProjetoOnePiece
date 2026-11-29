package br.com.onepiecemarket.payment;

import org.junit.jupiter.api.Test;

import java.util.Base64;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class MercadoPagoTokenCipherTest {

    private final MercadoPagoTokenCipher cipher = new MercadoPagoTokenCipher(
            new MercadoPagoProperties(
                    "", "", "", "", Base64.getEncoder().encodeToString(new byte[32]), "", ""));

    @Test
    void encryptsTokensAndDecryptsOnlyWithAuthenticatedCiphertext() {
        String encrypted = cipher.encrypt("seller-access-token");

        assertThat(encrypted).isNotEqualTo("seller-access-token");
        assertThat(cipher.decrypt(encrypted)).isEqualTo("seller-access-token");
        assertThatThrownBy(() -> cipher.decrypt(encrypted.substring(0, encrypted.length() - 2) + "AA"))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    void rejectsEncryptionKeyThatIsNotAes256() {
        MercadoPagoTokenCipher invalidCipher = new MercadoPagoTokenCipher(
                new MercadoPagoProperties("", "", "", "", Base64.getEncoder().encodeToString(new byte[16]),
                        "", ""));

        assertThatThrownBy(() -> invalidCipher.encrypt("token"))
                .isInstanceOf(IllegalStateException.class);
    }
}
