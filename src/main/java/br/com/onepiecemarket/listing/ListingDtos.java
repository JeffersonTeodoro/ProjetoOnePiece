package br.com.onepiecemarket.listing;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

public final class ListingDtos {

    private ListingDtos() {
    }

    public record CreateListingRequest(
            @NotNull UUID storeId,
            @NotNull UUID printingId,
            @NotBlank @Size(max = 240) String title,
            @Size(max = 2000) String description,
            @NotNull CardCondition condition,
            @NotBlank @Size(max = 16) String language,
            @NotBlank @Size(max = 100) String variant,
            @NotBlank @Size(max = 40) String finish,
            @NotNull @DecimalMin(value = "0.01") BigDecimal unitPrice,
            @Positive int quantity,
            @Size(max = 8) List<@NotBlank @Size(max = 2000) String> imageUrls) {
    }

    public record UpdateListingRequest(
            @NotBlank @Size(max = 240) String title,
            @Size(max = 2000) String description,
            @NotNull CardCondition condition,
            @NotBlank @Size(max = 16) String language,
            @NotBlank @Size(max = 100) String variant,
            @NotBlank @Size(max = 40) String finish,
            @NotNull @DecimalMin(value = "0.01") BigDecimal unitPrice,
            @Positive int quantity,
            @Size(max = 8) List<@NotBlank @Size(max = 2000) String> imageUrls) {
    }

    public record StatusRequest(@NotNull ListingStatus status) {
    }

    public record ListingResponse(
            UUID id,
            UUID storeId,
            String storeName,
            UUID printingId,
            String cardName,
            String cardCode,
            String editionCode,
            String collectorNumber,
            String title,
            String description,
            CardCondition condition,
            String language,
            String variant,
            String finish,
            BigDecimal unitPrice,
            String currency,
            ListingStatus status,
            int available,
            int reserved,
            List<String> imageUrls) {
    }
}
