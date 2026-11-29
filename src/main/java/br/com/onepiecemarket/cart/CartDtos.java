package br.com.onepiecemarket.cart;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

public final class CartDtos {
    private CartDtos() {
    }

    public record AddCartItemRequest(@NotNull UUID listingId, @Positive int quantity) {
    }

    public record UpdateCartItemRequest(@Positive int quantity) {
    }

    public record CartItemResponse(
            UUID id,
            UUID listingId,
            UUID storeId,
            String storeName,
            String cardName,
            String editionCode,
            String collectorNumber,
            int quantity,
            BigDecimal unitPrice,
            BigDecimal subtotal) {
    }

    public record CartResponse(List<CartItemResponse> items, BigDecimal subtotal, String currency) {
    }
}
