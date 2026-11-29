package br.com.onepiecemarket.listing;

import br.com.onepiecemarket.catalog.CardPrinting;
import br.com.onepiecemarket.catalog.CardPrintingRepository;
import br.com.onepiecemarket.listing.ListingDtos.CreateListingRequest;
import br.com.onepiecemarket.listing.ListingDtos.ListingResponse;
import br.com.onepiecemarket.listing.ListingDtos.UpdateListingRequest;
import br.com.onepiecemarket.seller.SellerStatus;
import br.com.onepiecemarket.store.Store;
import br.com.onepiecemarket.store.StoreMembershipRepository;
import br.com.onepiecemarket.store.StoreRepository;
import br.com.onepiecemarket.store.StoreStatus;
import br.com.onepiecemarket.user.User;
import br.com.onepiecemarket.user.UserRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.net.URI;
import java.util.List;
import java.util.UUID;

import static br.com.onepiecemarket.store.StoreExceptions.StoreAccessDeniedException;
import static br.com.onepiecemarket.store.StoreExceptions.StoreNotFoundException;

@Service
public class ListingService {

    private final ListingRepository listingRepository;
    private final InventoryRepository inventoryRepository;
    private final ListingImageRepository imageRepository;
    private final ListingStatusHistoryRepository historyRepository;
    private final StoreRepository storeRepository;
    private final StoreMembershipRepository membershipRepository;
    private final CardPrintingRepository printingRepository;
    private final UserRepository userRepository;

    public ListingService(
            ListingRepository listingRepository,
            InventoryRepository inventoryRepository,
            ListingImageRepository imageRepository,
            ListingStatusHistoryRepository historyRepository,
            StoreRepository storeRepository,
            StoreMembershipRepository membershipRepository,
            CardPrintingRepository printingRepository,
            UserRepository userRepository) {
        this.listingRepository = listingRepository;
        this.inventoryRepository = inventoryRepository;
        this.imageRepository = imageRepository;
        this.historyRepository = historyRepository;
        this.storeRepository = storeRepository;
        this.membershipRepository = membershipRepository;
        this.printingRepository = printingRepository;
        this.userRepository = userRepository;
    }

    @Transactional(readOnly = true)
    public Page<ListingResponse> search(
            UUID printingId,
            UUID storeId,
            BigDecimal minimumPrice,
            BigDecimal maximumPrice,
            Pageable pageable) {
        if (minimumPrice != null && maximumPrice != null && minimumPrice.compareTo(maximumPrice) > 0) {
            throw new IllegalArgumentException("Minimum price cannot exceed maximum price");
        }
        return listingRepository.search(printingId, storeId, minimumPrice, maximumPrice, pageable)
                .map(this::toResponse);
    }

    @Transactional(readOnly = true)
    public Page<ListingResponse> searchForStore(UUID userId, UUID storeId, Pageable pageable) {
        requireStoreMembership(userId, storeId);
        return listingRepository.findByStore_IdOrderByCreatedAtDesc(storeId, pageable)
                .map(this::toResponse);
    }

    @Transactional(readOnly = true)
    public ListingResponse getPublicListing(UUID listingId) {
        Listing listing = listingRepository.findActiveDetails(listingId)
                .orElseThrow(ListingNotFoundException::new);
        Store store = listing.getStore();
        if (store.getStatus() != StoreStatus.APPROVED
                || store.getSellerProfile().getStatus() != SellerStatus.APPROVED) {
            throw new ListingNotFoundException();
        }
        return toResponse(listing);
    }

    @Transactional
    public ListingResponse create(UUID userId, CreateListingRequest request) {
        requireStoreMembership(userId, request.storeId());
        Store store = storeRepository.findById(request.storeId()).orElseThrow(StoreNotFoundException::new);
        CardPrinting printing = printingRepository.findById(request.printingId())
                .orElseThrow(CatalogItemNotFoundException::new);
        validateImageUrls(request.imageUrls());
        Listing listing = listingRepository.save(new Listing(
                store,
                printing,
                request.title().trim(),
                normalize(request.description()),
                request.condition(),
                request.language().trim().toUpperCase(java.util.Locale.ROOT),
                request.variant().trim(),
                request.finish().trim().toUpperCase(java.util.Locale.ROOT),
                request.unitPrice()));
        inventoryRepository.save(new Inventory(listing, request.quantity()));
        saveImages(listing, request.imageUrls());
        historyRepository.save(new ListingStatusHistory(listing, null, ListingStatus.DRAFT,
                userRepository.getReferenceById(userId)));
        return toResponse(listing);
    }

    @Transactional
    public ListingResponse update(UUID userId, UUID listingId, UpdateListingRequest request) {
        Listing listing = listingRepository.findDetails(listingId).orElseThrow(ListingNotFoundException::new);
        requireStoreMembership(userId, listing.getStore().getId());
        if (listing.getStatus() == ListingStatus.REMOVED || listing.getStatus() == ListingStatus.SOLD) {
            throw new ListingConflictException("Removed or sold listings cannot be edited");
        }
        validateImageUrls(request.imageUrls());
        Inventory inventory = inventoryRepository.findByListingIdForUpdate(listingId)
                .orElseThrow(() -> new IllegalStateException("Listing inventory is missing"));
        int delta = request.quantity() - inventory.getAvailable();
        try {
            inventory.adjustAvailable(delta);
        } catch (IllegalArgumentException exception) {
            throw new ListingConflictException(exception.getMessage());
        }
        listing.update(
                request.title().trim(),
                normalize(request.description()),
                request.condition(),
                request.language().trim().toUpperCase(java.util.Locale.ROOT),
                request.variant().trim(),
                request.finish().trim().toUpperCase(java.util.Locale.ROOT),
                request.unitPrice());
        imageRepository.deleteByListing_Id(listingId);
        saveImages(listing, request.imageUrls());
        return toResponse(listing);
    }

    @Transactional
    public ListingResponse changeStatus(UUID userId, UUID listingId, ListingStatus newStatus) {
        Listing listing = listingRepository.findDetails(listingId).orElseThrow(ListingNotFoundException::new);
        requireStoreMembership(userId, listing.getStore().getId());
        ListingStatus oldStatus = listing.getStatus();
        if (!isAllowedTransition(oldStatus, newStatus)) {
            throw new ListingConflictException("Listing status transition is not allowed");
        }
        if (newStatus == ListingStatus.ACTIVE
                && (listing.getStore().getStatus() != StoreStatus.APPROVED
                || listing.getStore().getSellerProfile().getStatus() != SellerStatus.APPROVED)) {
            throw new ListingConflictException("Store and seller must be approved before activating listings");
        }
        if (newStatus == ListingStatus.SOLD) {
            Inventory inventory = inventoryRepository.findByListingIdForUpdate(listingId)
                    .orElseThrow(() -> new IllegalStateException("Listing inventory is missing"));
            if (inventory.getAvailable() > 0 || inventory.getReserved() > 0) {
                throw new ListingConflictException("Listings with stock cannot be marked sold");
            }
        }
        listing.changeStatus(newStatus);
        historyRepository.save(new ListingStatusHistory(
                listing, oldStatus, newStatus, userRepository.getReferenceById(userId)));
        return toResponse(listing);
    }

    @Transactional
    public void remove(UUID userId, UUID listingId) {
        Listing listing = listingRepository.findDetails(listingId).orElseThrow(ListingNotFoundException::new);
        requireStoreMembership(userId, listing.getStore().getId());
        if (listing.getStatus() == ListingStatus.SOLD || listing.getStatus() == ListingStatus.REMOVED) {
            throw new ListingConflictException("Listing cannot be removed");
        }
        Inventory inventory = inventoryRepository.findByListingIdForUpdate(listingId)
                .orElseThrow(() -> new IllegalStateException("Listing inventory is missing"));
        if (inventory.getReserved() > 0) {
            throw new ListingConflictException("Listing has reserved stock and cannot be removed");
        }
        changeStatus(userId, listingId, ListingStatus.REMOVED);
    }

    private void requireStoreMembership(UUID userId, UUID storeId) {
        var membership = membershipRepository.findMembership(storeId, userId)
                .orElseThrow(StoreAccessDeniedException::new);
        if (membership.getRole() == br.com.onepiecemarket.store.StoreMemberRole.STAFF) {
            throw new StoreAccessDeniedException();
        }
    }

    private ListingResponse toResponse(Listing listing) {
        Inventory inventory = inventoryRepository.findById(listing.getId())
                .orElseThrow(() -> new IllegalStateException("Listing inventory is missing"));
        return new ListingResponse(
                listing.getId(),
                listing.getStore().getId(),
                listing.getStore().getName(),
                listing.getPrinting().getId(),
                listing.getPrinting().getCard().getName(),
                listing.getPrinting().getCard().getCardCode(),
                listing.getPrinting().getEdition().getCode(),
                listing.getPrinting().getCollectorNumber(),
                listing.getTitle(),
                listing.getDescription(),
                listing.getCondition(),
                listing.getLanguage(),
                listing.getVariant(),
                listing.getFinish(),
                listing.getUnitPrice(),
                listing.getCurrency(),
                listing.getStatus(),
                inventory.getAvailable(),
                inventory.getReserved(),
                imageRepository.findByListing_IdOrderByPosition(listing.getId()).stream()
                        .map(ListingImage::getImageUrl)
                        .toList());
    }

    private void saveImages(Listing listing, List<String> imageUrls) {
        if (imageUrls == null) {
            return;
        }
        for (int position = 0; position < imageUrls.size(); position++) {
            imageRepository.save(new ListingImage(listing, imageUrls.get(position).trim(), position));
        }
    }

    private static void validateImageUrls(List<String> imageUrls) {
        if (imageUrls == null) {
            return;
        }
        for (String value : imageUrls) {
            URI uri;
            try {
                uri = URI.create(value.trim());
            } catch (IllegalArgumentException exception) {
                throw new IllegalArgumentException("Image URLs must be valid HTTPS URLs");
            }
            if (!"https".equalsIgnoreCase(uri.getScheme())
                    || uri.getHost() == null
                    || uri.getHost().equalsIgnoreCase("localhost")
                    || uri.getHost().equals("127.0.0.1")
                    || uri.getHost().equals("::1")) {
                throw new IllegalArgumentException("Image URLs must use HTTPS and a public host");
            }
        }
    }

    private static boolean isAllowedTransition(ListingStatus oldStatus, ListingStatus newStatus) {
        return switch (oldStatus) {
            case DRAFT -> newStatus == ListingStatus.ACTIVE || newStatus == ListingStatus.REMOVED;
            case ACTIVE -> newStatus == ListingStatus.PAUSED || newStatus == ListingStatus.REMOVED;
            case PAUSED -> newStatus == ListingStatus.ACTIVE || newStatus == ListingStatus.REMOVED;
            case SOLD, REMOVED -> false;
        };
    }

    private static String normalize(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }

    public static class ListingNotFoundException extends RuntimeException {
        public ListingNotFoundException() { super("Listing not found"); }
    }

    public static class ListingConflictException extends RuntimeException {
        public ListingConflictException(String message) { super(message); }
    }

    public static class CatalogItemNotFoundException extends RuntimeException {
        public CatalogItemNotFoundException() { super("Card printing not found"); }
    }
}
