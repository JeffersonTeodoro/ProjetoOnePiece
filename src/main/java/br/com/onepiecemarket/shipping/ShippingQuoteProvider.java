package br.com.onepiecemarket.shipping;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

public interface ShippingQuoteProvider {

    boolean supports(String providerCode);

    ShippingQuote quote(ShippingRequest request);

    record ShippingRequest(
            UUID storeId,
            String postalCode,
            String countryCode,
            List<ShippingItem> items) {
    }

    record ShippingItem(
            UUID printingId,
            int quantity,
            String title,
            BigDecimal unitPrice) {
    }

    record ShippingQuote(
            String provider,
            String serviceCode,
            String serviceName,
            BigDecimal amount,
            String currency,
            Integer estimatedDeliveryDays,
            Instant expiresAt) {
    }
}
