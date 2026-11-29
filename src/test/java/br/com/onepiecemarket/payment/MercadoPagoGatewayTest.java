package br.com.onepiecemarket.payment;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.util.HexFormat;
import java.util.Map;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class MercadoPagoGatewayTest {

    @Mock private MercadoPagoClient client;
    @Mock private MercadoPagoStoreAccountService accountService;

    private final String secret = "test-webhook-secret";
    private final String body = """
            {"id": 789, "user_id": 456, "action": "payment.updated",
             "data": {"id": "123"}}
            """;

    @Test
    void validatesSignatureAndUsesCanonicalPaymentLookup() throws Exception {
        MercadoPagoGateway gateway = new MercadoPagoGateway(
                client,
                accountService,
                new MercadoPagoProperties("", "", "", secret, "", "", ""),
                new ObjectMapper());
        UUID localPaymentId = UUID.randomUUID();
        String signature = signature(secret, "123", "request-1", "1700000000");
        when(accountService.accessTokenByProviderUserId("456")).thenReturn("access-token");
        when(client.getPayment("access-token", "123")).thenReturn(
                new MercadoPagoClient.ProviderPayment(
                        "123", localPaymentId.toString(), "approved",
                        new BigDecimal("25.50"), "BRL", "456"));

        PaymentGateway.VerifiedPaymentEvent event = gateway.verifyWebhook(
                Map.of("x-signature", signature, "x-request-id", "request-1"), body);

        assertThat(event.localPaymentId()).isEqualTo(localPaymentId);
        assertThat(event.providerPaymentId()).isEqualTo("123");
        assertThat(event.status()).isEqualTo(PaymentGateway.PaymentEventStatus.PAID);
        assertThat(event.amount()).isEqualByComparingTo("25.50");
        verify(accountService).accessTokenByProviderUserId("456");
    }

    @Test
    void rejectsInvalidSignatureBeforeCallingProvider() {
        MercadoPagoGateway gateway = new MercadoPagoGateway(
                client,
                accountService,
                new MercadoPagoProperties("", "", "", secret, "", "", ""),
                new ObjectMapper());

        assertThatThrownBy(() -> gateway.verifyWebhook(
                Map.of("x-signature", "ts=1700000000,v1=00", "x-request-id", "request-1"), body))
                .isInstanceOf(PaymentGateway.WebhookVerificationException.class);
        verifyNoInteractions(accountService, client);
    }

    @Test
    void rejectsProviderAccountMismatchAfterCanonicalLookup() throws Exception {
        MercadoPagoGateway gateway = new MercadoPagoGateway(
                client,
                accountService,
                new MercadoPagoProperties("", "", "", secret, "", "", ""),
                new ObjectMapper());
        String signature = signature(secret, "123", "request-1", "1700000000");
        when(accountService.accessTokenByProviderUserId("456")).thenReturn("access-token");
        when(client.getPayment("access-token", "123")).thenReturn(
                new MercadoPagoClient.ProviderPayment(
                        "123", UUID.randomUUID().toString(), "approved",
                        new BigDecimal("25.50"), "BRL", "999"));

        assertThatThrownBy(() -> gateway.verifyWebhook(
                Map.of("x-signature", signature, "x-request-id", "request-1"), body))
                .isInstanceOf(PaymentGateway.WebhookVerificationException.class);
    }

    private static String signature(String secret, String paymentId, String requestId, String timestamp)
            throws Exception {
        String manifest = "id:" + paymentId + ";request-id:" + requestId + ";ts:" + timestamp + ";";
        Mac mac = Mac.getInstance("HmacSHA256");
        mac.init(new SecretKeySpec(secret.getBytes(StandardCharsets.UTF_8), "HmacSHA256"));
        return "ts=" + timestamp + ",v1=" + HexFormat.of().formatHex(mac.doFinal(
                manifest.getBytes(StandardCharsets.UTF_8)));
    }
}
