package br.com.onepiecemarket.pricing;

import br.com.onepiecemarket.catalog.CardPrinting;
import br.com.onepiecemarket.catalog.CardPrintingRepository;
import br.com.onepiecemarket.catalog.CatalogDtos.PriceHistory;
import br.com.onepiecemarket.catalog.CatalogDtos.PriceSummary;
import br.com.onepiecemarket.catalog.CatalogDtos.PrintingSummary;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

@Service
public class PricingService {

    private final CardPrintingRepository printingRepository;
    private final PriceSnapshotRepository priceSnapshotRepository;

    public PricingService(
            CardPrintingRepository printingRepository,
            PriceSnapshotRepository priceSnapshotRepository) {
        this.printingRepository = printingRepository;
        this.priceSnapshotRepository = priceSnapshotRepository;
    }

    @Transactional(readOnly = true)
    public List<PriceHistory> getCardHistory(UUID cardId, String priceKind) {
        if (!"REFERENCE".equals(priceKind) && !"BUYLIST".equals(priceKind)) {
            throw new IllegalArgumentException("Price kind must be REFERENCE or BUYLIST");
        }
        return printingRepository.findByCardId(cardId).stream()
                .map(printing -> new PriceHistory(
                        printing.getId(),
                        printing.getEdition().getCode(),
                        printing.getCollectorNumber(),
                        priceKind,
                        priceSnapshotRepository.findHistory(printing.getId(), priceKind, "STANDARD")
                                .stream().map(PricingService::toSummary).toList()))
                .toList();
    }

    @Transactional(readOnly = true)
    public List<PriceSummary> getPrintingPrices(UUID printingId) {
        if (!printingRepository.existsById(printingId)) {
            throw new CatalogItemNotFoundException();
        }
        return priceSnapshotRepository.findByPrinting_IdAndPriceKindOrderByObservedAtDesc(
                        printingId, "REFERENCE")
                .stream().map(PricingService::toSummary)
                .toList();
    }

    public static PriceSummary toSummary(PriceSnapshot snapshot) {
        return new PriceSummary(
                snapshot.getPriceKind(),
                snapshot.getFinish(),
                snapshot.getCurrency(),
                snapshot.getMinimumPrice(),
                snapshot.getAveragePrice(),
                snapshot.getMaximumPrice(),
                snapshot.getSource(),
                snapshot.getObservedAt());
    }

    public static PrintingSummary printingSummary(CardPrinting printing, String imageUrl) {
        return new PrintingSummary(
                printing.getId(),
                printing.getEdition().getCode(),
                printing.getEdition().getName(),
                printing.getCollectorNumber(),
                printing.getRarity(),
                printing.getVariant(),
                printing.isAlternateArt(),
                printing.getLanguage(),
                printing.getFinish(),
                imageUrl,
                printing.getReleaseDate());
    }

    public static class CatalogItemNotFoundException extends RuntimeException {
        public CatalogItemNotFoundException() {
            super("Catalog item not found");
        }
    }
}
