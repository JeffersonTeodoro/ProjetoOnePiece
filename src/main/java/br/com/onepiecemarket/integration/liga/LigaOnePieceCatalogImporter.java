package br.com.onepiecemarket.integration.liga;

import br.com.onepiecemarket.catalog.Card;
import br.com.onepiecemarket.catalog.CardImage;
import br.com.onepiecemarket.catalog.CardImageRepository;
import br.com.onepiecemarket.catalog.CardPrinting;
import br.com.onepiecemarket.catalog.CardPrintingRepository;
import br.com.onepiecemarket.catalog.CardRepository;
import br.com.onepiecemarket.catalog.Edition;
import br.com.onepiecemarket.catalog.EditionRepository;
import br.com.onepiecemarket.pricing.PriceSnapshot;
import br.com.onepiecemarket.pricing.PriceSnapshotRepository;
import com.fasterxml.jackson.databind.JsonNode;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.cache.annotation.CacheEvict;

import java.time.Instant;
import java.util.Locale;
import java.util.UUID;

@Service
public class LigaOnePieceCatalogImporter {

    private static final String SOURCE = "LIGAONEPIECE";

    private final EditionRepository editionRepository;
    private final CardRepository cardRepository;
    private final CardPrintingRepository printingRepository;
    private final CardImageRepository imageRepository;
    private final PriceSnapshotRepository priceSnapshotRepository;
    private final LigaOnePieceMapper mapper;

    public LigaOnePieceCatalogImporter(
            EditionRepository editionRepository,
            CardRepository cardRepository,
            CardPrintingRepository printingRepository,
            CardImageRepository imageRepository,
            PriceSnapshotRepository priceSnapshotRepository,
            LigaOnePieceMapper mapper) {
        this.editionRepository = editionRepository;
        this.cardRepository = cardRepository;
        this.printingRepository = printingRepository;
        this.imageRepository = imageRepository;
        this.priceSnapshotRepository = priceSnapshotRepository;
        this.mapper = mapper;
    }

    @Transactional
    @CacheEvict(cacheNames = "catalog-card-details", allEntries = true)
    public int importEditions(JsonNode data) {
        JsonNode editions = mapper.array(data, "editions");
        int imported = 0;
        for (JsonNode node : editions) {
            String code = mapper.text(node, "edition_code");
            String name = mapper.text(node, "name");
            String externalId = mapper.text(node, "edition_id");
            if (code == null || name == null) {
                continue;
            }
            Edition edition = editionRepository.findBySourceAndCode(SOURCE, code)
                    .orElseGet(() -> new Edition(SOURCE, externalId, code, name));
            edition.update(
                    name,
                    mapper.text(node, "name_en"),
                    mapper.text(node, "name_pt"),
                    mapper.date(node, "release_date"),
                    mapper.text(node, "group"),
                    mapper.text(node, "grouped_under_id"),
                    mapper.text(node, "icon_url"),
                    mapper.text(node, "cards_url"));
            editionRepository.save(edition);
            imported++;
        }
        editionRepository.flush();
        return imported;
    }

    @Transactional
    @CacheEvict(cacheNames = "catalog-card-details", allEntries = true)
    public int importSearchResults(JsonNode data, Instant observedAt) {
        JsonNode results = mapper.array(data, "results");
        int imported = 0;
        for (JsonNode row : results) {
            if ("product".equalsIgnoreCase(mapper.text(row, "type"))) {
                continue;
            }
            String cardExternalId = mapper.text(row, "card_id");
            String cardName = mapper.text(row, "name");
            String editionCode = mapper.text(row, "edition_code");
            String collectorNumber = mapper.text(row, "number");
            if (cardExternalId == null || cardName == null || editionCode == null || collectorNumber == null) {
                continue;
            }

            Edition edition = editionRepository.findBySourceAndCode(SOURCE, editionCode)
                    .orElseGet(() -> editionRepository.save(new Edition(
                            SOURCE,
                            mapper.text(row, "edition_id"),
                            editionCode,
                            mapper.text(row, "edition_name") == null
                                    ? editionCode
                                    : mapper.text(row, "edition_name"))));
            Card card = cardRepository.findBySourceAndExternalId(SOURCE, cardExternalId)
                    .orElseGet(() -> new Card(SOURCE, cardExternalId, cardName));
            card.updateSearchData(
                    cardName,
                    mapper.text(row, "name_alt"),
                    mapper.text(row, "card"),
                    mapper.text(row, "rarity"));
            cardRepository.saveAndFlush(card);

            String variant = "STANDARD";
            String finish = "STANDARD";
            CardPrinting printing = printingRepository
                    .findByCardAndEditionAndCollectorNumberAndVariantAndLanguageAndFinish(
                            card, edition, collectorNumber, variant, "UNSPECIFIED", finish)
                    .orElseGet(() -> new CardPrinting(
                            card,
                            edition,
                            SOURCE,
                            mapper.text(row, "card_id") + ":" + editionCode + ":" + collectorNumber,
                            collectorNumber,
                            mapper.text(row, "rarity"),
                            null,
                            null,
                            edition.getReleaseDate(),
                            variant,
                            false,
                            "UNSPECIFIED",
                            finish));
            printingRepository.saveAndFlush(printing);

            String imageUrl = mapper.text(row, "image_url");
            if (imageUrl != null && !imageRepository.existsByPrinting_IdAndImageUrl(printing.getId(), imageUrl)) {
                imageRepository.save(new CardImage(printing, imageUrl, "CARD", null, SOURCE));
            }

            if (mapper.amount(row, "price_min_brl") != null
                    || mapper.amount(row, "price_avg_brl") != null
                    || mapper.amount(row, "price_max_brl") != null) {
                priceSnapshotRepository.save(new PriceSnapshot(
                        printing,
                        SOURCE,
                        "REFERENCE",
                        finish,
                        "BRL",
                        mapper.amount(row, "price_min_brl"),
                        mapper.amount(row, "price_avg_brl"),
                        mapper.amount(row, "price_max_brl"),
                        observedAt));
            }
            imported++;
        }
        return imported;
    }

    @Transactional
    public int importBuylist(JsonNode data, Instant observedAt) {
        JsonNode cardData = data.path("card");
        String externalCardId = mapper.text(cardData, "card_id");
        if (externalCardId == null) {
            return 0;
        }
        Card card = cardRepository.findBySourceAndExternalId(SOURCE, externalCardId).orElse(null);
        if (card == null) {
            return 0;
        }

        JsonNode rows = mapper.array(data, "buylist");
        int imported = 0;
        for (JsonNode row : rows) {
            String editionCode = mapper.text(row, "edition_code");
            String collectorNumber = mapper.text(row, "number");
            if (editionCode == null || collectorNumber == null) {
                continue;
            }
            Edition edition = editionRepository.findBySourceAndCode(SOURCE, editionCode).orElse(null);
            if (edition == null) {
                continue;
            }
            CardPrinting printing = printingRepository
                    .findByCardAndEditionAndCollectorNumberAndVariantAndLanguageAndFinish(
                            card, edition, collectorNumber, "STANDARD", "UNSPECIFIED", "STANDARD")
                    .orElse(null);
            if (printing == null) {
                continue;
            }
            var price = mapper.amount(row, "buy_price_brl");
            if (price == null) {
                continue;
            }
            priceSnapshotRepository.save(new PriceSnapshot(
                    printing, SOURCE, "BUYLIST", "STANDARD", "BRL", price, price, price, observedAt));
            imported++;
        }
        return imported;
    }
}
