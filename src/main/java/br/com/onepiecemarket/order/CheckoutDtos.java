package br.com.onepiecemarket.order;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

public final class CheckoutDtos {
    private CheckoutDtos() {
    }

    public record CheckoutRequest(
            @NotNull UUID addressId,
            @NotBlank @Size(max = 160) @Pattern(regexp = "^[A-Za-z0-9._:-]+$") String idempotencyKey) {
    }

    public record OrderItemResponse(
            UUID listingId,
            String title,
            String cardName,
            String editionCode,
            String collectorNumber,
            int quantity,
            BigDecimal unitPrice,
            BigDecimal lineTotal) {
    }

    public record SellerOrderResponse(
            UUID id,
            UUID storeId,
            String storeName,
            OrderStatus status,
            BigDecimal itemsSubtotal,
            BigDecimal shippingAmount,
            String shippingServiceName,
            Integer estimatedDeliveryDays,
            BigDecimal commissionAmount,
            BigDecimal sellerAmount,
            List<OrderItemResponse> items) {
    }

    public record OrderResponse(
            UUID id,
            OrderStatus status,
            String currency,
            BigDecimal itemsSubtotal,
            BigDecimal shippingTotal,
            BigDecimal grandTotal,
            Instant createdAt,
            List<SellerOrderResponse> sellerOrders) {
    }
}
