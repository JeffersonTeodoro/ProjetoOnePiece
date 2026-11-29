package br.com.onepiecemarket.subscription;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.Map;
import java.util.UUID;

public final class PlanDtos {
    private PlanDtos() {
    }

    public record PlanRequest(
            @NotBlank @Pattern(regexp = "^[a-z0-9][a-z0-9_-]{1,79}$") String code,
            @NotBlank @Size(max = 160) String name,
            @NotNull PlanType type,
            @NotNull @DecimalMin("0.00") BigDecimal price,
            @DecimalMin("0.00") @DecimalMax("100.00") BigDecimal commissionPercent,
            Map<String, String> benefits) {
    }

    public record PlanResponse(
            UUID id, String code, String name, PlanType type, BigDecimal price, String currency,
            BigDecimal commissionPercent, Map<String, String> benefits, boolean active) {
    }

    public record SubscribeRequest(@NotNull UUID planId, UUID storeId) {
    }

    public record SubscriptionResponse(
            UUID id, UUID planId, String planName, String status, Instant startsAt, Instant endsAt) {
    }
}
