package br.com.onepiecemarket.payment;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;
import org.springframework.web.client.RestClient;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@Component
public class MercadoPagoClient {

    private static final String API_BASE = "https://api.mercadopago.com";
    private final RestClient restClient;
    private final MercadoPagoProperties properties;
    private final ObjectMapper objectMapper;

    public MercadoPagoClient(
            RestClient.Builder builder,
            MercadoPagoProperties properties,
            ObjectMapper objectMapper) {
        this.restClient = builder.build();
        this.properties = properties;
        this.objectMapper = objectMapper;
    }

    public String authorizationUrl(String state) {
        requireOAuthConfiguration();
        return "https://auth.mercadopago.com/authorization?client_id="
                + encode(properties.clientId())
                + "&response_type=code&platform_id=mp&state=" + encode(state)
                + "&redirect_uri=" + encode(properties.redirectUri());
    }

    public OAuthToken exchangeCode(String code) {
        MultiValueMap<String, String> form = new LinkedMultiValueMap<>();
        form.add("client_id", properties.clientId());
        form.add("client_secret", properties.clientSecret());
        form.add("grant_type", "authorization_code");
        form.add("code", code);
        form.add("redirect_uri", properties.redirectUri());
        return tokenRequest(form);
    }

    public OAuthToken refreshToken(String refreshToken) {
        MultiValueMap<String, String> form = new LinkedMultiValueMap<>();
        form.add("client_id", properties.clientId());
        form.add("client_secret", properties.clientSecret());
        form.add("grant_type", "refresh_token");
        form.add("refresh_token", refreshToken);
        return tokenRequest(form);
    }

    public Preference createPreference(
            String accessToken,
            UUID sellerOrderId,
            UUID paymentId,
            BigDecimal amount,
            BigDecimal marketplaceFee,
            String currency,
            String buyerEmail,
            String idempotencyKey) {
        if (!properties.endpointsConfigured()) {
            throw new IllegalStateException("Mercado Pago public API and web URLs must use HTTPS");
        }
        Map<String, Object> body = Map.of(
                "items", List.of(Map.of(
                        "id", sellerOrderId.toString(),
                        "title", "Pedido One Piece Market " + sellerOrderId,
                        "quantity", 1,
                        "unit_price", amount,
                        "currency_id", currency)),
                "payer", Map.of("email", buyerEmail),
                "external_reference", paymentId.toString(),
                "notification_url", trimSlash(properties.publicApiUrl())
                        + "/api/v1/payments/webhooks/mercadopago",
                "back_urls", Map.of(
                        "success", trimSlash(properties.publicWebUrl()) + "/payment/result",
                        "failure", trimSlash(properties.publicWebUrl()) + "/payment/result",
                        "pending", trimSlash(properties.publicWebUrl()) + "/payment/result"),
                "marketplace_fee", marketplaceFee);
        JsonNode response = restClient.post()
                .uri(API_BASE + "/checkout/preferences")
                .headers(headers -> {
                    headers.setBearerAuth(accessToken);
                    headers.set("X-Idempotency-Key", idempotencyKey);
                })
                .contentType(MediaType.APPLICATION_JSON)
                .body(body)
                .retrieve()
                .body(JsonNode.class);
        String id = text(response, "id");
        String checkoutUrl = text(response, "init_point");
        if (id == null || checkoutUrl == null || !checkoutUrl.startsWith("https://")) {
            throw new IllegalStateException("Mercado Pago returned an invalid checkout preference");
        }
        return new Preference(id, checkoutUrl);
    }

    public ProviderPayment getPayment(String accessToken, String paymentId) {
        JsonNode response = restClient.get()
                .uri(API_BASE + "/v1/payments/{id}", paymentId)
                .headers(headers -> headers.setBearerAuth(accessToken))
                .retrieve()
                .body(JsonNode.class);
        return new ProviderPayment(
                text(response, "id"),
                text(response, "external_reference"),
                text(response, "status"),
                decimal(response, "transaction_amount"),
                text(response, "currency_id"),
                text(response, "collector_id"));
    }

    private OAuthToken tokenRequest(MultiValueMap<String, String> form) {
        JsonNode response = restClient.post()
                .uri(API_BASE + "/oauth/token")
                .contentType(MediaType.APPLICATION_FORM_URLENCODED)
                .body(form)
                .retrieve()
                .body(JsonNode.class);
        String accessToken = text(response, "access_token");
        String refreshToken = text(response, "refresh_token");
        String userId = text(response, "user_id");
        long expiresIn = response == null ? 0 : response.path("expires_in").asLong();
        if (accessToken == null || refreshToken == null || userId == null || expiresIn <= 0) {
            throw new IllegalStateException("Mercado Pago returned an invalid OAuth token response");
        }
        return new OAuthToken(
                accessToken,
                refreshToken,
                userId,
                expiresIn,
                text(response, "scope"));
    }

    private void requireOAuthConfiguration() {
        if (!properties.oauthConfigured()) {
            throw new IllegalStateException("Mercado Pago OAuth is not configured");
        }
    }

    private String text(JsonNode node, String name) {
        if (node == null || node.path(name).isMissingNode() || node.path(name).isNull()) {
            return null;
        }
        return node.path(name).asText();
    }

    private BigDecimal decimal(JsonNode node, String name) {
        if (node == null || !node.path(name).isNumber()) {
            return null;
        }
        return node.path(name).decimalValue();
    }

    private static String encode(String value) {
        return java.net.URLEncoder.encode(value, java.nio.charset.StandardCharsets.UTF_8);
    }

    private static String trimSlash(String url) {
        return url.replaceAll("/+$", "");
    }

    public record OAuthToken(
            String accessToken,
            String refreshToken,
            String userId,
            long expiresIn,
            String scope) {
    }

    public record Preference(String id, String checkoutUrl) {
    }

    public record ProviderPayment(
            String id,
            String externalReference,
            String status,
            BigDecimal amount,
            String currency,
            String collectorId) {
    }
}
