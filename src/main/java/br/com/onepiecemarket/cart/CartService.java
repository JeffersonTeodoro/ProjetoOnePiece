package br.com.onepiecemarket.cart;

import br.com.onepiecemarket.cart.CartDtos.AddCartItemRequest;
import br.com.onepiecemarket.cart.CartDtos.CartItemResponse;
import br.com.onepiecemarket.cart.CartDtos.CartResponse;
import br.com.onepiecemarket.cart.CartDtos.UpdateCartItemRequest;
import br.com.onepiecemarket.listing.InventoryRepository;
import br.com.onepiecemarket.listing.Listing;
import br.com.onepiecemarket.listing.ListingRepository;
import br.com.onepiecemarket.listing.ListingStatus;
import br.com.onepiecemarket.seller.SellerStatus;
import br.com.onepiecemarket.store.StoreStatus;
import br.com.onepiecemarket.user.User;
import br.com.onepiecemarket.user.UserRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

import static br.com.onepiecemarket.cart.CartExceptions.CartConflictException;
import static br.com.onepiecemarket.cart.CartExceptions.CartItemNotFoundException;
import static br.com.onepiecemarket.listing.ListingService.ListingNotFoundException;

@Service
public class CartService {

    private final CartRepository cartRepository;
    private final CartItemRepository itemRepository;
    private final ListingRepository listingRepository;
    private final InventoryRepository inventoryRepository;
    private final UserRepository userRepository;

    public CartService(
            CartRepository cartRepository,
            CartItemRepository itemRepository,
            ListingRepository listingRepository,
            InventoryRepository inventoryRepository,
            UserRepository userRepository) {
        this.cartRepository = cartRepository;
        this.itemRepository = itemRepository;
        this.listingRepository = listingRepository;
        this.inventoryRepository = inventoryRepository;
        this.userRepository = userRepository;
    }

    @Transactional
    public CartResponse getCart(UUID userId) {
        Cart cart = getOrCreateCart(userId);
        return toResponse(cart);
    }

    @Transactional
    public CartResponse addItem(UUID userId, AddCartItemRequest request) {
        Cart cart = getOrCreateCartForUpdate(userId);
        Listing listing = listingRepository.findActiveDetails(request.listingId())
                .orElseThrow(ListingNotFoundException::new);
        ensurePublicStoreListing(listing);
        int available = inventoryRepository.findById(listing.getId())
                .orElseThrow(() -> new IllegalStateException("Listing inventory is missing"))
                .getAvailable();
        CartItem item = itemRepository.findByCart_IdAndListing_Id(cart.getId(), listing.getId()).orElse(null);
        int requested = request.quantity() + (item == null ? 0 : item.getQuantity());
        if (requested > available) {
            throw new CartConflictException("Requested quantity exceeds available stock");
        }
        if (item == null) {
            itemRepository.save(new CartItem(cart, listing, request.quantity()));
        } else {
            item.setQuantity(requested);
        }
        return toResponse(cart);
    }

    @Transactional
    public CartResponse updateItem(UUID userId, UUID itemId, UpdateCartItemRequest request) {
        Cart cart = getOrCreateCartForUpdate(userId);
        CartItem item = itemRepository.findOwnedForUpdate(itemId, cart.getId())
                .orElseThrow(CartItemNotFoundException::new);
        int available = inventoryRepository.findById(item.getListing().getId())
                .orElseThrow(() -> new IllegalStateException("Listing inventory is missing"))
                .getAvailable();
        if (request.quantity() > available) {
            throw new CartConflictException("Requested quantity exceeds available stock");
        }
        item.setQuantity(request.quantity());
        return toResponse(cart);
    }

    @Transactional
    public void removeItem(UUID userId, UUID itemId) {
        Cart cart = getOrCreateCartForUpdate(userId);
        CartItem item = itemRepository.findOwnedForUpdate(itemId, cart.getId())
                .orElseThrow(CartItemNotFoundException::new);
        itemRepository.delete(item);
    }

    private Cart getOrCreateCart(UUID userId) {
        return cartRepository.findByUser_Id(userId).orElseGet(() -> {
            User user = userRepository.findByIdForUpdate(userId)
                    .orElseThrow(CartItemNotFoundException::new);
            return cartRepository.findByUser_Id(userId).orElseGet(() -> cartRepository.save(new Cart(user)));
        });
    }

    private Cart getOrCreateCartForUpdate(UUID userId) {
        return cartRepository.findByUserIdForUpdate(userId).orElseGet(() -> {
            User user = userRepository.findByIdForUpdate(userId)
                    .orElseThrow(CartItemNotFoundException::new);
            return cartRepository.findByUserIdForUpdate(userId).orElseGet(() -> cartRepository.save(new Cart(user)));
        });
    }

    private CartResponse toResponse(Cart cart) {
        List<CartItemResponse> items = itemRepository.findAllItems(cart.getId()).stream()
                .map(item -> {
                    Listing listing = item.getListing();
                    BigDecimal subtotal = listing.getUnitPrice().multiply(BigDecimal.valueOf(item.getQuantity()));
                    return new CartItemResponse(
                            item.getId(),
                            listing.getId(),
                            listing.getStore().getId(),
                            listing.getStore().getName(),
                            listing.getPrinting().getCard().getName(),
                            listing.getPrinting().getEdition().getCode(),
                            listing.getPrinting().getCollectorNumber(),
                            item.getQuantity(),
                            listing.getUnitPrice(),
                            subtotal);
                })
                .toList();
        BigDecimal subtotal = items.stream().map(CartItemResponse::subtotal)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        return new CartResponse(items, subtotal, "BRL");
    }

    private static void ensurePublicStoreListing(Listing listing) {
        if (listing.getStatus() != ListingStatus.ACTIVE
                || listing.getStore().getStatus() != StoreStatus.APPROVED
                || listing.getStore().getSellerProfile().getStatus() != SellerStatus.APPROVED) {
            throw new ListingNotFoundException();
        }
    }
}
