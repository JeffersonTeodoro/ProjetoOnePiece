package br.com.onepiecemarket.collection;

import br.com.onepiecemarket.catalog.CardPrinting;
import br.com.onepiecemarket.catalog.CardPrintingRepository;
import br.com.onepiecemarket.collection.CollectionDtos.CategoryRequest;
import br.com.onepiecemarket.collection.CollectionDtos.CategoryResponse;
import br.com.onepiecemarket.collection.CollectionDtos.CollectionItemRequest;
import br.com.onepiecemarket.collection.CollectionDtos.CollectionItemResponse;
import br.com.onepiecemarket.collection.CollectionDtos.CollectionSummary;
import br.com.onepiecemarket.collection.CollectionDtos.CollectionValueHistoryResponse;
import br.com.onepiecemarket.collection.CollectionDtos.ItemHistoryResponse;
import br.com.onepiecemarket.listing.CardCondition;
import br.com.onepiecemarket.pricing.PriceSnapshot;
import br.com.onepiecemarket.pricing.PriceSnapshotRepository;
import br.com.onepiecemarket.user.User;
import br.com.onepiecemarket.user.UserRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Instant;
import java.time.LocalDate;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;

import static br.com.onepiecemarket.collection.CollectionExceptions.CollectionNotFoundException;
import static br.com.onepiecemarket.collection.CollectionExceptions.CollectionItemNotFoundException;
import static br.com.onepiecemarket.collection.CollectionExceptions.CollectionConflictException;

@Service
public class CollectionService {

    private final PersonalCollectionRepository collectionRepository;
    private final CollectionItemRepository itemRepository;
    private final CollectionCategoryRepository categoryRepository;
    private final CollectionItemHistoryRepository itemHistoryRepository;
    private final CollectionPriceSnapshotRepository priceHistoryRepository;
    private final CardPrintingRepository printingRepository;
    private final PriceSnapshotRepository priceSnapshotRepository;
    private final UserRepository userRepository;

    public CollectionService(
            PersonalCollectionRepository collectionRepository,
            CollectionItemRepository itemRepository,
            CollectionCategoryRepository categoryRepository,
            CollectionItemHistoryRepository itemHistoryRepository,
            CollectionPriceSnapshotRepository priceHistoryRepository,
            CardPrintingRepository printingRepository,
            PriceSnapshotRepository priceSnapshotRepository,
            UserRepository userRepository) {
        this.collectionRepository = collectionRepository;
        this.itemRepository = itemRepository;
        this.categoryRepository = categoryRepository;
        this.itemHistoryRepository = itemHistoryRepository;
        this.priceHistoryRepository = priceHistoryRepository;
        this.printingRepository = printingRepository;
        this.priceSnapshotRepository = priceSnapshotRepository;
        this.userRepository = userRepository;
    }

    @Transactional
    public CollectionSummary getMyCollectionSummary(UUID userId) {
        PersonalCollection collection = getOrCreateCollection(userId);
        List<CollectionItem> items = itemRepository.findAllItems(collection.getId());
        Map<UUID, PriceSnapshot> prices = latestPrices(items);
        BigDecimal estimated = BigDecimal.ZERO;
        BigDecimal invested = BigDecimal.ZERO;
        Instant observedAt = null;
        for (CollectionItem item : items) {
            PriceSnapshot price = prices.get(item.getPrinting().getId());
            if (price != null) {
                BigDecimal unitValue = price.getAveragePrice() != null
                        ? price.getAveragePrice()
                        : price.getMinimumPrice();
                if (unitValue != null) {
                    estimated = estimated.add(unitValue.multiply(BigDecimal.valueOf(item.getQuantity())));
                    if (observedAt == null || price.getObservedAt().isAfter(observedAt)) {
                        observedAt = price.getObservedAt();
                    }
                }
            }
            if (item.getPaidUnitPrice() != null) {
                invested = invested.add(item.getPaidUnitPrice().multiply(BigDecimal.valueOf(item.getQuantity())));
            }
        }
        estimated = estimated.setScale(2, RoundingMode.HALF_UP);
        invested = invested.setScale(2, RoundingMode.HALF_UP);
        Instant now = Instant.now();
        if (!priceHistoryRepository.existsByCollection_IdAndCapturedAtAfter(
                collection.getId(), now.minus(java.time.Duration.ofHours(24)))) {
            priceHistoryRepository.save(new CollectionPriceSnapshot(
                    collection, estimated, prices.isEmpty() ? "NO_REFERENCE_DATA" : "LIGAONEPIECE"));
        }

        BigDecimal finalEstimated = estimated;
        List<CollectionItemResponse> top = items.stream()
                .filter(item -> prices.containsKey(item.getPrinting().getId()))
                .sorted(Comparator.comparing(
                        (CollectionItem item) -> {
                            PriceSnapshot price = prices.get(item.getPrinting().getId());
                            BigDecimal unit = price.getAveragePrice() != null
                                    ? price.getAveragePrice()
                                    : price.getMinimumPrice();
                            return unit == null ? BigDecimal.ZERO
                                    : unit.multiply(BigDecimal.valueOf(item.getQuantity()));
                        }).reversed())
                .limit(5)
                .map(this::toResponse)
                .toList();
        long totalCards = items.stream().mapToLong(CollectionItem::getQuantity).sum();
        return new CollectionSummary(
                collection.getId(),
                items.size(),
                totalCards,
                finalEstimated,
                prices.isEmpty() ? "NO_REFERENCE_DATA" : "LIGAONEPIECE",
                observedAt,
                invested,
                top);
    }

    @Transactional
    public Page<CollectionItemResponse> listItems(
            UUID userId,
            String name,
            String edition,
            String rarity,
            String character,
            Boolean favorite,
            Pageable pageable) {
        PersonalCollection collection = getOrCreateCollection(userId);
        return itemRepository.search(
                        collection.getId(),
                        normalizeFilter(name),
                        normalizeFilter(edition),
                        normalizeFilter(rarity),
                        normalizeFilter(character),
                        favorite,
                        pageable)
                .map(this::toResponse);
    }

    @Transactional
    public CollectionItemResponse addItem(UUID userId, CollectionItemRequest request) {
        PersonalCollection collection = getOrCreateCollection(userId);
        CardPrinting printing = printingRepository.findById(request.printingId())
                .orElseThrow(CollectionItemNotFoundException::new);
        CollectionCategory category = resolveCategory(request.categoryId(), collection.getId());
        String language = request.language().trim().toUpperCase(java.util.Locale.ROOT);
        String variant = request.variant().trim();

        CollectionItem item = itemRepository
                .findByCollection_IdAndPrinting_IdAndConditionAndLanguageAndVariant(
                        collection.getId(), printing.getId(), request.condition(), language, variant)
                .orElse(null);
        if (item == null) {
            item = new CollectionItem(
                    collection,
                    printing,
                    category,
                    request.quantity(),
                    request.condition(),
                    language,
                    variant,
                    request.paidUnitPrice(),
                    request.acquiredAt(),
                    request.favorite(),
                    normalize(request.notes()));
            itemRepository.save(item);
            itemHistoryRepository.save(new CollectionItemHistory(
                    collection, item, "ADDED", null, request.quantity()));
        } else {
            int oldQuantity = item.getQuantity();
            int updatedQuantity = Math.addExact(oldQuantity, request.quantity());
            BigDecimal paidPrice = weightedAverage(
                    item.getPaidUnitPrice(), oldQuantity, request.paidUnitPrice(), request.quantity());
            LocalDate acquiredAt = earliest(item.getAcquiredAt(), request.acquiredAt());
            item.update(
                    updatedQuantity,
                    request.condition(),
                    language,
                    variant,
                    paidPrice,
                    acquiredAt,
                    item.isFavorite() || request.favorite(),
                    item.getNotes(),
                    category == null ? item.getCategory() : category);
            itemHistoryRepository.save(new CollectionItemHistory(
                    collection, item, "QUANTITY_ADDED", oldQuantity, updatedQuantity));
        }
        return toResponse(item);
    }

    @Transactional
    public CollectionItemResponse updateItem(UUID userId, UUID itemId, CollectionItemRequest request) {
        PersonalCollection collection = findCollection(userId);
        CollectionItem item = itemRepository.findItem(itemId, collection.getId())
                .orElseThrow(CollectionItemNotFoundException::new);
        if (!item.getPrinting().getId().equals(request.printingId())) {
            throw new CollectionConflictException("A collection item's printing cannot be changed");
        }
        CollectionCategory category = resolveCategory(request.categoryId(), collection.getId());
        int oldQuantity = item.getQuantity();
        item.update(
                request.quantity(),
                request.condition(),
                request.language().trim().toUpperCase(java.util.Locale.ROOT),
                request.variant().trim(),
                request.paidUnitPrice(),
                request.acquiredAt(),
                request.favorite(),
                normalize(request.notes()),
                category);
        itemHistoryRepository.save(new CollectionItemHistory(
                collection, item, "UPDATED", oldQuantity, request.quantity()));
        return toResponse(item);
    }

    @Transactional
    public void removeItem(UUID userId, UUID itemId) {
        PersonalCollection collection = findCollection(userId);
        CollectionItem item = itemRepository.findItem(itemId, collection.getId())
                .orElseThrow(CollectionItemNotFoundException::new);
        itemHistoryRepository.saveAndFlush(new CollectionItemHistory(
                collection, item, "REMOVED", item.getQuantity(), 0));
        itemRepository.delete(item);
    }

    @Transactional
    public CategoryResponse addCategory(UUID userId, CategoryRequest request) {
        PersonalCollection collection = getOrCreateCollection(userId);
        String name = request.name().trim();
        if (categoryRepository.existsByCollection_IdAndNameIgnoreCase(collection.getId(), name)) {
            throw new CollectionConflictException("A category with this name already exists");
        }
        return toCategory(categoryRepository.save(new CollectionCategory(collection, name)));
    }

    @Transactional
    public List<CategoryResponse> getCategories(UUID userId) {
        PersonalCollection collection = getOrCreateCollection(userId);
        return categoryRepository.findByCollection_IdOrderByName(collection.getId()).stream()
                .map(CollectionService::toCategory)
                .toList();
    }

    @Transactional(readOnly = true)
    public CollectionHistoryResponse getHistory(UUID userId) {
        PersonalCollection collection = findCollection(userId);
        List<ItemHistoryResponse> itemHistory = itemHistoryRepository
                .findByCollection_IdOrderByCreatedAtDesc(collection.getId()).stream()
                .map(history -> new ItemHistoryResponse(
                        history.getItem() == null ? null : history.getItem().getId(),
                        history.getEventType(),
                        history.getOldQuantity(),
                        history.getNewQuantity(),
                        history.getCreatedAt()))
                .toList();
        List<CollectionValueHistoryResponse> priceHistory = priceHistoryRepository
                .findByCollection_IdOrderByCapturedAtDesc(collection.getId()).stream()
                .map(snapshot -> new CollectionValueHistoryResponse(
                        snapshot.getEstimatedValue(), snapshot.getSource(), snapshot.getCapturedAt()))
                .toList();
        return new CollectionHistoryResponse(itemHistory, priceHistory);
    }

    @Transactional(readOnly = true)
    public String exportCsv(UUID userId) {
        PersonalCollection collection = findCollection(userId);
        StringBuilder csv = new StringBuilder(
                "card,card_code,edition,collector_number,rarity,variant,quantity,condition,language,"
                        + "paid_unit_price,acquired_at,favorite,category\r\n");
        for (CollectionItem item : itemRepository.findAllItems(collection.getId())) {
            csv.append(csv(item.getPrinting().getCard().getName())).append(',')
                    .append(csv(item.getPrinting().getCard().getCardCode())).append(',')
                    .append(csv(item.getPrinting().getEdition().getCode())).append(',')
                    .append(csv(item.getPrinting().getCollectorNumber())).append(',')
                    .append(csv(item.getPrinting().getRarity())).append(',')
                    .append(csv(item.getVariant())).append(',')
                    .append(item.getQuantity()).append(',')
                    .append(item.getCondition()).append(',')
                    .append(csv(item.getLanguage())).append(',')
                    .append(item.getPaidUnitPrice() == null ? "" : item.getPaidUnitPrice()).append(',')
                    .append(item.getAcquiredAt() == null ? "" : item.getAcquiredAt()).append(',')
                    .append(item.isFavorite()).append(',')
                    .append(csv(item.getCategory() == null ? null : item.getCategory().getName()))
                    .append("\r\n");
        }
        return csv.toString();
    }

    private PersonalCollection getOrCreateCollection(UUID userId) {
        return collectionRepository.findByUser_Id(userId).orElseGet(() -> {
            User user = userRepository.findById(userId)
                    .orElseThrow(() -> new CollectionNotFoundException());
            return collectionRepository.save(new PersonalCollection(user));
        });
    }

    private PersonalCollection findCollection(UUID userId) {
        return collectionRepository.findByUser_Id(userId)
                .orElseThrow(CollectionNotFoundException::new);
    }

    private CollectionCategory resolveCategory(UUID categoryId, UUID collectionId) {
        if (categoryId == null) {
            return null;
        }
        return categoryRepository.findByIdAndCollection_Id(categoryId, collectionId)
                .orElseThrow(() -> new CollectionItemNotFoundException());
    }

    private Map<UUID, PriceSnapshot> latestPrices(List<CollectionItem> items) {
        List<UUID> printingIds = items.stream()
                .map(item -> item.getPrinting().getId())
                .distinct()
                .toList();
        if (printingIds.isEmpty()) {
            return Map.of();
        }
        return priceSnapshotRepository.findLatestReferencePrices(printingIds, "STANDARD").stream()
                .collect(Collectors.toMap(
                        snapshot -> snapshot.getPrinting().getId(),
                        Function.identity(),
                        (first, second) -> first.getObservedAt().isAfter(second.getObservedAt()) ? first : second));
    }

    private CollectionItemResponse toResponse(CollectionItem item) {
        return new CollectionItemResponse(
                item.getId(),
                item.getPrinting().getId(),
                item.getPrinting().getCard().getName(),
                item.getPrinting().getCard().getCardCode(),
                item.getPrinting().getEdition().getCode(),
                item.getPrinting().getEdition().getName(),
                item.getPrinting().getCollectorNumber(),
                item.getPrinting().getRarity(),
                item.getVariant(),
                item.getQuantity(),
                item.getCondition(),
                item.getLanguage(),
                item.getPaidUnitPrice(),
                item.getAcquiredAt(),
                item.isFavorite(),
                item.getNotes(),
                item.getCategory() == null ? null : toCategory(item.getCategory()));
    }

    private static BigDecimal weightedAverage(
            BigDecimal oldPrice, int oldQuantity, BigDecimal newPrice, int newQuantity) {
        if (newPrice == null) {
            return oldPrice;
        }
        if (oldPrice == null) {
            return newPrice;
        }
        return oldPrice.multiply(BigDecimal.valueOf(oldQuantity))
                .add(newPrice.multiply(BigDecimal.valueOf(newQuantity)))
                .divide(BigDecimal.valueOf(oldQuantity + newQuantity), 2, RoundingMode.HALF_UP);
    }

    private static LocalDate earliest(LocalDate first, LocalDate second) {
        if (first == null) {
            return second;
        }
        return second == null || first.isBefore(second) ? first : second;
    }

    private static CategoryResponse toCategory(CollectionCategory category) {
        return new CategoryResponse(category.getId(), category.getName());
    }

    private static String normalize(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }

    private static String normalizeFilter(String value) {
        return value == null || value.isBlank() ? "" : value.trim();
    }

    private static String csv(String value) {
        if (value == null) {
            return "";
        }
        return "\"" + value.replace("\"", "\"\"") + "\"";
    }

    public record CollectionHistoryResponse(
            List<ItemHistoryResponse> items,
            List<CollectionValueHistoryResponse> prices) {
    }
}
