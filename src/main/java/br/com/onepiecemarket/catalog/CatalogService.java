package br.com.onepiecemarket.catalog;

import br.com.onepiecemarket.catalog.CatalogDtos.CardDetails;
import br.com.onepiecemarket.catalog.CatalogDtos.CardSummary;
import br.com.onepiecemarket.catalog.CatalogDtos.PrintingSummary;
import br.com.onepiecemarket.pricing.PriceSnapshot;
import br.com.onepiecemarket.pricing.PriceSnapshotRepository;
import br.com.onepiecemarket.pricing.PricingService;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.cache.annotation.Cacheable;

import java.util.List;
import java.util.UUID;

import static br.com.onepiecemarket.pricing.PricingService.CatalogItemNotFoundException;

@Service
public class CatalogService {

    private final CardRepository cardRepository;
    private final CardPrintingRepository printingRepository;
    private final CardImageRepository imageRepository;
    private final PriceSnapshotRepository priceSnapshotRepository;

    public CatalogService(
            CardRepository cardRepository,
            CardPrintingRepository printingRepository,
            CardImageRepository imageRepository,
            PriceSnapshotRepository priceSnapshotRepository) {
        this.cardRepository = cardRepository;
        this.printingRepository = printingRepository;
        this.imageRepository = imageRepository;
        this.priceSnapshotRepository = priceSnapshotRepository;
    }

    @Transactional(readOnly = true)
    public Page<CardSummary> search(
            String name,
            String code,
            String character,
            String rarity,
            String edition,
            Pageable pageable) {
        Page<Card> cards = cardRepository.search(
                normalize(name),
                normalize(code),
                normalize(character),
                normalize(rarity),
                normalize(edition),
                pageable);
        return cards.map(card -> new CardSummary(
                card.getId(),
                card.getName(),
                card.getNameAlt(),
                card.getCardCode(),
                card.getRarity(),
                card.getCharacterName(),
                printingRepository.findByCardId(card.getId()).stream()
                        .map(this::toPrintingSummary)
                        .toList()));
    }

    @Transactional(readOnly = true)
    @Cacheable(cacheNames = "catalog-card-details", key = "#id")
    public CardDetails getDetails(UUID id) {
        Card card = cardRepository.findById(id).orElseThrow(CatalogItemNotFoundException::new);
        List<CardPrinting> printings = printingRepository.findByCardId(id);
        List<UUID> printingIds = printings.stream().map(CardPrinting::getId).toList();
        List<PriceSnapshot> latestPrices = printingIds.isEmpty()
                ? List.of()
                : priceSnapshotRepository.findLatestReferencePrices(printingIds, "STANDARD");
        return new CardDetails(
                card.getId(),
                card.getName(),
                card.getNameAlt(),
                card.getCharacterName(),
                card.getCardCode(),
                card.getRarity(),
                card.getCardType(),
                card.getArtist(),
                printings.stream().map(this::toPrintingSummary).toList(),
                latestPrices.stream().map(PricingService::toSummary).toList());
    }

    private PrintingSummary toPrintingSummary(CardPrinting printing) {
        String imageUrl = imageRepository.findByPrinting_Id(printing.getId()).stream()
                .map(CardImage::getImageUrl)
                .findFirst()
                .orElse(null);
        return PricingService.printingSummary(printing, imageUrl);
    }

    private static String normalize(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        return value.trim();
    }
}
