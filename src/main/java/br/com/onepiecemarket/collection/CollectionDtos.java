package br.com.onepiecemarket.collection;

import br.com.onepiecemarket.listing.CardCondition;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

public final class CollectionDtos {

    private CollectionDtos() {
    }

    public record CollectionItemRequest(
            @NotNull UUID printingId,
            @Positive int quantity,
            @NotNull CardCondition condition,
            @NotBlank @Size(max = 16) String language,
            @NotBlank @Size(max = 100) String variant,
            @DecimalMin("0.00") BigDecimal paidUnitPrice,
            LocalDate acquiredAt,
            boolean favorite,
            @Size(max = 1000) String notes,
            UUID categoryId) {
    }

    public record CategoryRequest(@NotBlank @Size(max = 100) String name) {
    }

    public record CategoryResponse(UUID id, String name) {
    }

    public record CollectionItemResponse(
            UUID id,
            UUID printingId,
            String cardName,
            String cardCode,
            String editionCode,
            String editionName,
            String collectorNumber,
            String rarity,
            String variant,
            int quantity,
            CardCondition condition,
            String language,
            BigDecimal paidUnitPrice,
            LocalDate acquiredAt,
            boolean favorite,
            String notes,
            CategoryResponse category) {
    }

    public record CollectionSummary(
            UUID collectionId,
            int uniquePrintings,
            long totalCards,
            BigDecimal estimatedMarketValue,
            String priceSource,
            Instant priceObservedAt,
            BigDecimal totalInvested,
            List<CollectionItemResponse> mostValuableCards) {
    }

    public record ItemHistoryResponse(
            UUID itemId,
            String eventType,
            Integer oldQuantity,
            Integer newQuantity,
            Instant createdAt) {
    }

    public record CollectionValueHistoryResponse(
            BigDecimal estimatedValue,
            String source,
            Instant capturedAt) {
    }
}
