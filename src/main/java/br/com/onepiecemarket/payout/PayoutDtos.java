package br.com.onepiecemarket.payout;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

public final class PayoutDtos {
    private PayoutDtos() {
    }

    public record PayoutResponse(
            UUID id, UUID sellerOrderId, String status, BigDecimal amount, String currency, Instant createdAt) {
    }
}
