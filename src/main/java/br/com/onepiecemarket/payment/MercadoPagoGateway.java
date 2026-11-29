package br.com.onepiecemarket.payment;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.stereotype.Component;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.HexFormat;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;

@Component
public class MercadoPagoGateway implements PaymentGateway {

    private final MercadoPagoClient client;
    private final MercadoPagoStoreAccountService accountService;
    private final MercadoPagoProperties properties;
    private final ObjectMapper objectMapper;

    public MercadoPagoGateway(
            MercadoPagoClient client,
            MercadoPagoStoreAccountService accountService,
            MercadoPagoProperties properties,
            ObjectMapper objectMapper) {
        this.client = client;
        this.accountService = accountService;
        this.properties = properties;
        this.objectMapper = objectMapper;
    }

    @Override
    public boolean supports(String providerCode) {
        return "mercadopago".equalsIgnoreCase(providerCode);
    }

    @Override
    public PaymentSession createPayment(CreatePaymentRequest request) {
        if (!properties.webhookConfigured()) {
            throw new IllegalStateException("Mercado Pago webhook signing secret is not configured");
        }
        MercadoPagoClient.Preference preference = client.createPreference(
                accountService.accessToken(request.storeId()),
                request.sellerOrderId(),
                request.paymentId(),
                request.amount(),
                request.marketplaceFee(),
                request.currency(),
                request.buyerEmail(),
                request.idempotencyKey());
        return new PaymentSession("mercadopago", preference.id(), preference.checkoutUrl(), "PENDING");
    }

    @Override
    public VerifiedPaymentEvent verifyWebhook(Map<String, String> headers, String rawBody) {
        if (!properties.webhookConfigured()) {
            throw new IllegalStateException("Mercado Pago webhook secret is not configured");
        }
        JsonNode notification;
        try {
            notification = objectMapper.readTree(rawBody);
        } catch (Exception exception) {
            throw new WebhookVerificationException();
        }
        Map<String, String> normalizedHeaders = headers.entrySet().stream()
                .collect(java.util.stream.Collectors.toMap(
                        entry -> entry.getKey().toLowerCase(Locale.ROOT),
                        Map.Entry::getValue,
                        (first, ignored) -> first));
        String paymentId = notification.path("data").path("id").asText(null);
        String requestId = normalizedHeaders.get("x-request-id");
        String signatureHeader = normalizedHeaders.get("x-signature");
        String notificationId = notification.path("id").asText(requestId);
        String action = notification.path("action").asText(
                notification.path("type").asText("payment"));
        String providerUserId = notification.path("user_id").asText(null);
        if (paymentId == null || requestId == null || signatureHeader == null
                || providerUserId == null || notificationId == null
                || !isValidSignature(signatureHeader, requestId, paymentId)) {
            throw new WebhookVerificationException();
        }

        String token = accountService.accessTokenByProviderUserId(providerUserId);
        MercadoPagoClient.ProviderPayment payment = client.getPayment(token, paymentId);
        if (payment.id() == null || payment.externalReference() == null
                || !providerUserId.equals(payment.collectorId())) {
            throw new WebhookVerificationException();
        }
        UUID localPaymentId;
        try {
            localPaymentId = UUID.fromString(payment.externalReference());
        } catch (IllegalArgumentException exception) {
            throw new WebhookVerificationException();
        }
        PaymentEventStatus status = switch (payment.status()) {
            case "approved" -> PaymentEventStatus.PAID;
            case "refunded", "charged_back" -> PaymentEventStatus.REFUNDED;
            case "rejected", "cancelled" -> PaymentEventStatus.FAILED;
            default -> PaymentEventStatus.IGNORED;
        };
        return new VerifiedPaymentEvent(
                "mercadopago",
                notificationId,
                action,
                payment.id(),
                localPaymentId,
                status,
                payment.amount(),
                payment.currency(),
                rawBody);
    }

    private boolean isValidSignature(String signatureHeader, String requestId, String paymentId) {
        String timestamp = null;
        String receivedSignature = null;
        for (String part : signatureHeader.split(",")) {
            String[] pair = part.trim().split("=", 2);
            if (pair.length == 2 && pair[0].equals("ts")) {
                timestamp = pair[1];
            } else if (pair.length == 2 && pair[0].equals("v1")) {
                receivedSignature = pair[1];
            }
        }
        if (timestamp == null || receivedSignature == null) {
            return false;
        }
        String manifest = "id:" + paymentId.toLowerCase(Locale.ROOT)
                + ";request-id:" + requestId + ";ts:" + timestamp + ";";
        byte[] expected;
        try {
            Mac mac = Mac.getInstance("HmacSHA256");
            mac.init(new SecretKeySpec(properties.webhookSecret().getBytes(StandardCharsets.UTF_8), "HmacSHA256"));
            expected = mac.doFinal(manifest.getBytes(StandardCharsets.UTF_8));
        } catch (java.security.GeneralSecurityException exception) {
            throw new IllegalStateException("HMAC-SHA256 is unavailable", exception);
        }
        byte[] received;
        try {
            received = HexFormat.of().parseHex(receivedSignature);
        } catch (IllegalArgumentException exception) {
            return false;
        }
        return MessageDigest.isEqual(expected, received);
    }
}
