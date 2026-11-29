package br.com.onepiecemarket.shipping;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;
import java.util.UUID;

public final class StoreShippingRateDtos {
    private StoreShippingRateDtos() {
    }

    public record RateRequest(
            @NotBlank @Size(max = 120) String label,
            @NotBlank @Pattern(regexp = "^\\d{5}-?\\d{3}$") String postalCodeStart,
            @NotBlank @Pattern(regexp = "^\\d{5}-?\\d{3}$") String postalCodeEnd,
            @NotNull @DecimalMin("0.00") @Digits(integer = 10, fraction = 2) BigDecimal amount,
            @Min(0) Integer estimatedDeliveryDays) {
    }

    public record RateResponse(
            UUID id,
            String label,
            String postalCodeStart,
            String postalCodeEnd,
            BigDecimal amount,
            Integer estimatedDeliveryDays,
            boolean active) {
        static RateResponse from(StoreShippingRate rate) {
            return new RateResponse(
                    rate.getId(),
                    rate.getLabel(),
                    rate.getPostalCodeStart(),
                    rate.getPostalCodeEnd(),
                    rate.getAmount(),
                    rate.getEstimatedDeliveryDays(),
                    rate.isActive());
        }
    }
}
