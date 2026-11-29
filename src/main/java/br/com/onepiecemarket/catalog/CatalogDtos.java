package br.com.onepiecemarket.catalog;

import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;
import java.io.Serializable;

public final class CatalogDtos {

    private CatalogDtos() {
    }

    public record PrintingSummary(
            UUID id,
            String editionCode,
            String editionName,
            String collectorNumber,
            String rarity,
            String variant,
            boolean alternateArt,
            String language,
            String finish,
            String imageUrl,
            LocalDate releaseDate) implements Serializable {
    }

    public record CardSummary(
            UUID id,
            String name,
            String nameAlt,
            String cardCode,
            String rarity,
            String characterName,
            List<PrintingSummary> printings) implements Serializable {
    }

    public record PriceSummary(
            String priceKind,
            String finish,
            String currency,
            java.math.BigDecimal minimum,
            java.math.BigDecimal average,
            java.math.BigDecimal maximum,
            String source,
            Instant observedAt) implements Serializable {
    }

    public record CardDetails(
            UUID id,
            String name,
            String nameAlt,
            String characterName,
            String cardCode,
            String rarity,
            String cardType,
            String artist,
            List<PrintingSummary> printings,
            List<PriceSummary> latestPrices) implements Serializable {
    }

    public record PriceHistory(
            UUID printingId,
            String editionCode,
            String collectorNumber,
            String priceKind,
            List<PriceSummary> snapshots) implements Serializable {
    }
}
