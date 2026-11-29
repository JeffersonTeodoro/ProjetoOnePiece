package br.com.onepiecemarket.payment;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;
import java.util.UUID;
import java.util.List;

public final class PaymentDtos {
    private PaymentDtos() {
    }

    public record PaymentRequest(
            @NotBlank @Size(max = 160) @Pattern(regexp = "^[A-Za-z0-9._:-]+$") String idempotencyKey) {
    }

    public record PaymentResponse(
            UUID orderId,
            String provider,
            String status,
            BigDecimal amount,
            String currency,
            List<SellerPaymentResponse> sellerPayments) {
    }

    public record SellerPaymentResponse(
            UUID sellerOrderId,
            String status,
            BigDecimal amount,
            String currency,
            String checkoutUrl) {
    }
}
