package br.com.onepiecemarket.shipping;

import com.fasterxml.jackson.databind.JsonNode;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientResponseException;
import org.springframework.web.util.UriBuilder;

import java.net.http.HttpClient;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.function.Consumer;

import static br.com.onepiecemarket.shipping.ShippingExceptions.ShippingIntegrationUnavailableException;
import static br.com.onepiecemarket.shipping.ShippingExceptions.ShippingQuoteException;

@Component
public class CorreiosClient {

    private static final Logger log = LoggerFactory.getLogger(CorreiosClient.class);
    private static final String BEARER_PREFIX = "Bearer ";

    private final RestClient restClient;
    private final CorreiosProperties properties;
    private volatile AccessToken cachedToken;

    public CorreiosClient(
            RestClient.Builder builder,
            CorreiosProperties properties) {
        HttpClient httpClient = HttpClient.newBuilder()
                .connectTimeout(properties.getConnectTimeout())
                .build();
        JdkClientHttpRequestFactory requestFactory = new JdkClientHttpRequestFactory(httpClient);
        requestFactory.setReadTimeout(properties.getReadTimeout());
        this.restClient = builder
                .baseUrl(properties.apiBaseUrl())
                .requestFactory(requestFactory)
                .build();
        this.properties = properties;
    }

    public PriceAndDeliveryQuote quote(
            String originPostalCode,
            String destinationPostalCode,
            int objectWeightGrams) {
        String token = getAccessToken();
        JsonNode price = getJson(
                token,
                uri -> {
                    uri.path("/preco/v1/nacional/{serviceCode}");
                    addCommonParameters(uri, originPostalCode, destinationPostalCode, objectWeightGrams);
                });
        JsonNode delivery = getJson(
                token,
                uri -> uri.path("/prazo/v1/nacional/{serviceCode}")
                        .queryParam("cepOrigem", originPostalCode)
                        .queryParam("cepDestino", destinationPostalCode));

        JsonNode amountNode = price.get("pcFinal");
        JsonNode daysNode = delivery.get("prazoEntrega");
        if (amountNode == null || amountNode.isNull() || daysNode == null || !daysNode.canConvertToInt()) {
            throw new ShippingQuoteException("Correios returned an incomplete shipping quote");
        }
        return new PriceAndDeliveryQuote(parseAmount(amountNode.asText()), daysNode.intValue());
    }

    private void addCommonParameters(
            UriBuilder uri,
            String originPostalCode,
            String destinationPostalCode,
            int objectWeightGrams) {
        uri.queryParam("cepOrigem", originPostalCode)
                .queryParam("cepDestino", destinationPostalCode)
                .queryParam("psObjeto", objectWeightGrams)
                .queryParam("tpObjeto", "2")
                .queryParam("comprimento", properties.getPackageLengthCm())
                .queryParam("largura", properties.getPackageWidthCm())
                .queryParam("altura", properties.getPackageHeightCm());
        if (properties.getContractNumber() != null && !properties.getContractNumber().isBlank()) {
            uri.queryParam("nuContrato", properties.getContractNumber())
                    .queryParam("nuDR", properties.getRegionalOffice());
        }
    }

    private JsonNode getJson(
            String token,
            Consumer<UriBuilder> uriCustomizer) {
        try {
            JsonNode result = restClient.get()
                    .uri(uriBuilder -> {
                        uriCustomizer.accept(uriBuilder);
                        return uriBuilder.build(properties.getServiceCode());
                    })
                    .header("Authorization", BEARER_PREFIX + token)
                    .accept(MediaType.APPLICATION_JSON)
                    .retrieve()
                    .body(JsonNode.class);
            if (result == null) {
                throw new ShippingQuoteException("Correios returned an empty response");
            }
            return result;
        } catch (RestClientResponseException exception) {
            log.warn("Correios quote request failed with HTTP status {}", exception.getStatusCode().value());
            throw new ShippingIntegrationUnavailableException();
        } catch (ResourceAccessException exception) {
            log.warn("Correios quote request could not reach the provider");
            throw new ShippingIntegrationUnavailableException();
        }
    }

    private String getAccessToken() {
        AccessToken token = cachedToken;
        if (token != null && token.expiresAt().isAfter(Instant.now().plusSeconds(60))) {
            return token.value();
        }
        synchronized (this) {
            token = cachedToken;
            if (token != null && token.expiresAt().isAfter(Instant.now().plusSeconds(60))) {
                return token.value();
            }
            cachedToken = requestAccessToken();
            return cachedToken.value();
        }
    }

    private AccessToken requestAccessToken() {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("numero", properties.getPostingCardNumber());
        if (properties.getContractNumber() != null && !properties.getContractNumber().isBlank()) {
            body.put("contrato", properties.getContractNumber());
            body.put("dr", properties.getRegionalOffice());
        }
        try {
            JsonNode response = restClient.post()
                    .uri("/token/v1/autentica/cartaopostagem")
                    .headers(headers -> headers.setBasicAuth(properties.getUsername(), properties.getAccessCode()))
                    .contentType(MediaType.APPLICATION_JSON)
                    .accept(MediaType.APPLICATION_JSON)
                    .body(body)
                    .retrieve()
                    .body(JsonNode.class);
            if (response == null
                    || !response.path("token").isTextual()
                    || response.path("token").asText().isBlank()
                    || !response.path("expiraEm").isTextual()) {
                throw new ShippingQuoteException("Correios returned an incomplete access token");
            }
            Instant expiresAt = parseExpiration(response.path("expiraEm").asText());
            if (!expiresAt.isAfter(Instant.now())) {
                throw new ShippingQuoteException("Correios returned an expired access token");
            }
            return new AccessToken(response.path("token").asText(), expiresAt);
        } catch (RestClientResponseException exception) {
            log.warn("Correios token request failed with HTTP status {}", exception.getStatusCode().value());
            throw new ShippingIntegrationUnavailableException();
        } catch (ResourceAccessException exception) {
            log.warn("Correios token request could not reach the provider");
            throw new ShippingIntegrationUnavailableException();
        }
    }

    private static Instant parseExpiration(String value) {
        try {
            return OffsetDateTime.parse(value).toInstant();
        } catch (java.time.format.DateTimeParseException ignored) {
            return LocalDateTime.parse(value).toInstant(ZoneOffset.UTC);
        }
    }

    private static BigDecimal parseAmount(String value) {
        String normalized = value.contains(",")
                ? value.replace(".", "").replace(',', '.')
                : value;
        try {
            return new BigDecimal(normalized);
        } catch (NumberFormatException exception) {
            throw new ShippingQuoteException("Correios returned an invalid shipping price");
        }
    }

    public record PriceAndDeliveryQuote(BigDecimal amount, int deliveryDays) {
    }

    private record AccessToken(String value, Instant expiresAt) {
    }
}
