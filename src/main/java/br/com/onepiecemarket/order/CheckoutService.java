package br.com.onepiecemarket.order;

import br.com.onepiecemarket.auth.MarketplaceUserDetails;
import br.com.onepiecemarket.cart.Cart;
import br.com.onepiecemarket.cart.CartItem;
import br.com.onepiecemarket.cart.CartItemRepository;
import br.com.onepiecemarket.cart.CartRepository;
import br.com.onepiecemarket.config.MarketplaceSettingsRepository;
import br.com.onepiecemarket.listing.InventoryRepository;
import br.com.onepiecemarket.listing.Listing;
import br.com.onepiecemarket.listing.ListingStatus;
import br.com.onepiecemarket.shipping.ShippingQuoteProvider;
import br.com.onepiecemarket.shipping.Shipment;
import br.com.onepiecemarket.shipping.ShipmentRepository;
import br.com.onepiecemarket.seller.SellerStatus;
import br.com.onepiecemarket.store.StoreMembershipRepository;
import br.com.onepiecemarket.store.Store;
import br.com.onepiecemarket.store.StoreStatus;
import br.com.onepiecemarket.user.Address;
import br.com.onepiecemarket.user.AddressRepository;
import br.com.onepiecemarket.user.User;
import br.com.onepiecemarket.user.UserRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;

import static br.com.onepiecemarket.order.CheckoutDtos.*;
import static br.com.onepiecemarket.order.OrderExceptions.*;
import static br.com.onepiecemarket.shipping.ShippingExceptions.*;

@Service
public class CheckoutService {

    private final CartRepository cartRepository;
    private final CartItemRepository cartItemRepository;
    private final AddressRepository addressRepository;
    private final UserRepository userRepository;
    private final OrderRepository orderRepository;
    private final SellerOrderRepository sellerOrderRepository;
    private final OrderItemRepository orderItemRepository;
    private final OrderStatusHistoryRepository historyRepository;
    private final InventoryReservationRepository reservationRepository;
    private final InventoryRepository inventoryRepository;
    private final ShippingQuoteSnapshotRepository quoteSnapshotRepository;
    private final ShipmentRepository shipmentRepository;
    private final StoreMembershipRepository membershipRepository;
    private final MarketplaceSettingsRepository settingsRepository;
    private final List<ShippingQuoteProvider> shippingProviders;
    private final String shippingProviderCode;

    public CheckoutService(
            CartRepository cartRepository,
            CartItemRepository cartItemRepository,
            AddressRepository addressRepository,
            UserRepository userRepository,
            OrderRepository orderRepository,
            SellerOrderRepository sellerOrderRepository,
            OrderItemRepository orderItemRepository,
            OrderStatusHistoryRepository historyRepository,
            InventoryReservationRepository reservationRepository,
            InventoryRepository inventoryRepository,
            ShippingQuoteSnapshotRepository quoteSnapshotRepository,
            ShipmentRepository shipmentRepository,
            StoreMembershipRepository membershipRepository,
            MarketplaceSettingsRepository settingsRepository,
            List<ShippingQuoteProvider> shippingProviders,
            @Value("${marketplace.shipping.provider-code:}") String shippingProviderCode) {
        this.cartRepository = cartRepository;
        this.cartItemRepository = cartItemRepository;
        this.addressRepository = addressRepository;
        this.userRepository = userRepository;
        this.orderRepository = orderRepository;
        this.sellerOrderRepository = sellerOrderRepository;
        this.orderItemRepository = orderItemRepository;
        this.historyRepository = historyRepository;
        this.reservationRepository = reservationRepository;
        this.inventoryRepository = inventoryRepository;
        this.quoteSnapshotRepository = quoteSnapshotRepository;
        this.shipmentRepository = shipmentRepository;
        this.membershipRepository = membershipRepository;
        this.settingsRepository = settingsRepository;
        this.shippingProviders = shippingProviders;
        this.shippingProviderCode = shippingProviderCode;
    }

    @Transactional
    public OrderResponse checkout(UUID buyerId, CheckoutRequest request) {
        var existing = orderRepository.findByBuyer_IdAndIdempotencyKey(buyerId, request.idempotencyKey());
        if (existing.isPresent()) {
            return toResponse(existing.get());
        }

        Cart cart = cartRepository.findByUserIdForUpdate(buyerId)
                .orElseThrow(() -> new CheckoutConflictException("Cart is empty"));
        List<CartItem> cartItems = cartItemRepository.findAllItems(cart.getId());
        if (cartItems.isEmpty()) {
            throw new CheckoutConflictException("Cart is empty");
        }
        for (CartItem cartItem : cartItems) {
            Listing listing = cartItem.getListing();
            if (listing.getStatus() != ListingStatus.ACTIVE
                    || listing.getStore().getStatus() != StoreStatus.APPROVED
                    || listing.getStore().getSellerProfile().getStatus() != SellerStatus.APPROVED) {
                throw new CheckoutConflictException(
                        "A cart listing is no longer available: " + listing.getId());
            }
        }
        Address address = addressRepository.findByIdAndUser_Id(request.addressId(), buyerId)
                .orElseThrow(() -> new CheckoutConflictException("Shipping address was not found"));
        User buyer = userRepository.findByIdForUpdate(buyerId)
                .orElseThrow(() -> new CheckoutConflictException("Buyer was not found"));

        Map<UUID, List<CartItem>> groupedItems = cartItems.stream()
                .collect(Collectors.groupingBy(
                        item -> item.getListing().getStore().getId(),
                        LinkedHashMap::new,
                        Collectors.toList()));
        Map<UUID, ShippingQuoteProvider.ShippingQuote> quotes = new LinkedHashMap<>();
        for (Map.Entry<UUID, List<CartItem>> group : groupedItems.entrySet()) {
            quotes.put(group.getKey(), getShippingQuote(group.getKey(), address, group.getValue()));
        }

        BigDecimal subtotal = cartItems.stream()
                .map(item -> item.getListing().getUnitPrice().multiply(BigDecimal.valueOf(item.getQuantity())))
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        BigDecimal shippingTotal = quotes.values().stream()
                .map(ShippingQuoteProvider.ShippingQuote::amount)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        Order order = orderRepository.save(new Order(
                buyer, address, addressSnapshot(address), subtotal, shippingTotal, request.idempotencyKey()));
        historyRepository.save(new OrderStatusHistory(order, null, OrderStatus.PENDING_PAYMENT, buyer));

        BigDecimal commissionPercent = settingsRepository.getDefaultCommissionPercent();
        Instant reservationExpiry = Instant.now().plus(30, ChronoUnit.MINUTES);
        for (Map.Entry<UUID, List<CartItem>> group : groupedItems.entrySet()) {
            List<CartItem> items = group.getValue();
            Store store = items.getFirst().getListing().getStore();
            BigDecimal storeSubtotal = items.stream()
                    .map(item -> item.getListing().getUnitPrice().multiply(BigDecimal.valueOf(item.getQuantity())))
                    .reduce(BigDecimal.ZERO, BigDecimal::add);
            ShippingQuoteProvider.ShippingQuote quote = quotes.get(group.getKey());
            BigDecimal commission = storeSubtotal.multiply(commissionPercent)
                    .divide(new BigDecimal("100"), 2, RoundingMode.HALF_UP);
            SellerOrder sellerOrder = sellerOrderRepository.save(new SellerOrder(
                    order, store, storeSubtotal, quote.amount(), commission));
            quoteSnapshotRepository.save(new ShippingQuoteSnapshot(sellerOrder, quote));
            shipmentRepository.save(new Shipment(sellerOrder));

            for (CartItem cartItem : items) {
                Listing listing = cartItem.getListing();
                if (inventoryRepository.reserve(listing.getId(), cartItem.getQuantity()) != 1) {
                    throw new CheckoutConflictException(
                            "Insufficient stock for listing " + listing.getId());
                }
                orderItemRepository.save(new OrderItem(sellerOrder, listing, cartItem.getQuantity()));
                reservationRepository.save(new InventoryReservation(
                        listing, order, cartItem.getQuantity(), reservationExpiry));
            }
        }
        cartItemRepository.deleteByCart_Id(cart.getId());
        return toResponse(order);
    }

    @Transactional(readOnly = true)
    public Page<OrderResponse> listOrders(UUID buyerId, Pageable pageable) {
        return orderRepository.findByBuyerId(buyerId, pageable).map(this::toResponse);
    }

    @Transactional(readOnly = true)
    public OrderResponse getOrder(UUID buyerId, UUID orderId) {
        return orderRepository.findOwned(orderId, buyerId)
                .map(this::toResponse)
                .orElseThrow(OrderNotFoundException::new);
    }

    @Transactional(readOnly = true)
    public Page<SellerOrderResponse> listSellerOrders(UUID userId, Pageable pageable) {
        List<UUID> storeIds = membershipRepository.findAllStoresForUser(userId).stream()
                .map(membership -> membership.getStore().getId())
                .toList();
        if (storeIds.isEmpty()) {
            return Page.empty(pageable);
        }
        return sellerOrderRepository.findByStoreIds(storeIds, pageable).map(sellerOrder -> {
            ShippingQuoteSnapshot quote = shippingQuoteSnapshot(sellerOrder);
            return new SellerOrderResponse(
                    sellerOrder.getId(),
                    sellerOrder.getStore().getId(),
                    sellerOrder.getStore().getName(),
                    sellerOrder.getStatus(),
                    sellerOrder.getItemsSubtotal(),
                    sellerOrder.getShippingAmount(),
                    quote.getServiceName(),
                    quote.getEstimatedDeliveryDays(),
                    sellerOrder.getCommissionAmount(),
                    sellerOrder.getSellerAmount(),
                    orderItemRepository.findBySellerOrderId(sellerOrder.getId()).stream()
                            .map(this::toItemResponse)
                            .toList());
        });
    }

    @Transactional
    public OrderResponse cancelPendingOrder(UUID buyerId, UUID orderId) {
        Order order = orderRepository.findByIdForUpdate(orderId)
                .filter(candidate -> candidate.getBuyerId().equals(buyerId))
                .orElseThrow(OrderNotFoundException::new);
        if (order.getStatus() != OrderStatus.PENDING_PAYMENT) {
            throw new CheckoutConflictException("Only pending payment orders can be cancelled");
        }

        User buyer = userRepository.getReferenceById(buyerId);
        order.changeStatus(OrderStatus.CANCELLED);
        historyRepository.save(new OrderStatusHistory(order, OrderStatus.PENDING_PAYMENT, OrderStatus.CANCELLED, buyer));
        for (InventoryReservation reservation : reservationRepository.findByOrder_Id(orderId)) {
            if (reservation.getStatus() == InventoryReservation.Status.ACTIVE) {
                if (inventoryRepository.release(reservation.getListing().getId(), reservation.getQuantity()) != 1) {
                    throw new IllegalStateException("Inventory reservation could not be released");
                }
                reservation.changeStatus(InventoryReservation.Status.RELEASED);
            }
        }
        sellerOrderRepository.findByOrder_Id(orderId).forEach(sellerOrder -> sellerOrder.changeStatus(OrderStatus.CANCELLED));
        return toResponse(order);
    }

    private ShippingQuoteProvider.ShippingQuote getShippingQuote(
            UUID storeId, Address address, List<CartItem> items) {
        ShippingQuoteProvider provider = shippingProviders.stream()
                .filter(candidate -> candidate.supports(shippingProviderCode))
                .findFirst()
                .orElseThrow(ShippingIntegrationUnavailableException::new);
        List<ShippingQuoteProvider.ShippingItem> quoteItems = items.stream()
                .map(item -> new ShippingQuoteProvider.ShippingItem(
                        item.getListing().getPrinting().getId(),
                        item.getQuantity(),
                        item.getListing().getTitle(),
                        item.getListing().getUnitPrice()))
                .toList();
        ShippingQuoteProvider.ShippingQuote quote = provider.quote(
                new ShippingQuoteProvider.ShippingRequest(
                        storeId, address.getPostalCode(), address.getCountryCode(), quoteItems));
        if (quote == null
                || quote.amount() == null
                || quote.amount().signum() < 0
                || !"BRL".equals(quote.currency())
                || quote.expiresAt() == null
                || !quote.expiresAt().isAfter(Instant.now())
                || quote.provider() == null
                || !shippingProviderCode.equals(quote.provider())
                || quote.serviceCode() == null
                || quote.serviceName() == null
                || (quote.estimatedDeliveryDays() != null && quote.estimatedDeliveryDays() < 0)) {
            throw new ShippingQuoteException("Shipping provider returned an invalid or expired quote");
        }
        return quote;
    }

    private ShippingQuoteSnapshot shippingQuoteSnapshot(SellerOrder sellerOrder) {
        return quoteSnapshotRepository.findBySellerOrder_Id(sellerOrder.getId())
                .orElseThrow(() -> new CheckoutConflictException("Shipping quote was not found"));
    }

    private OrderResponse toResponse(Order order) {
        List<SellerOrderResponse> sellers = sellerOrderRepository.findByOrder_Id(order.getId()).stream()
                .map(sellerOrder -> {
                    ShippingQuoteSnapshot quote = shippingQuoteSnapshot(sellerOrder);
                    return new SellerOrderResponse(
                            sellerOrder.getId(),
                            sellerOrder.getStore().getId(),
                            sellerOrder.getStore().getName(),
                            sellerOrder.getStatus(),
                            sellerOrder.getItemsSubtotal(),
                            sellerOrder.getShippingAmount(),
                            quote.getServiceName(),
                            quote.getEstimatedDeliveryDays(),
                            sellerOrder.getCommissionAmount(),
                            sellerOrder.getSellerAmount(),
                            orderItemRepository.findBySellerOrderId(sellerOrder.getId()).stream()
                                    .map(this::toItemResponse)
                                    .toList());
                })
                .toList();
        return new OrderResponse(
                order.getId(),
                order.getStatus(),
                order.getCurrency(),
                order.getItemsSubtotal(),
                order.getShippingTotal(),
                order.getGrandTotal(),
                order.getCreatedAt(),
                sellers);
    }

    private OrderItemResponse toItemResponse(OrderItem item) {
        Listing listing = item.getListing();
        return new OrderItemResponse(
                listing.getId(),
                item.getTitleSnapshot(),
                listing.getPrinting().getCard().getName(),
                listing.getPrinting().getEdition().getCode(),
                listing.getPrinting().getCollectorNumber(),
                item.getQuantity(),
                item.getUnitPrice(),
                item.getLineTotal());
    }

    private static Map<String, String> addressSnapshot(Address address) {
        Map<String, String> snapshot = new LinkedHashMap<>();
        snapshot.put("recipient", address.getRecipient());
        snapshot.put("phone", address.getPhone());
        snapshot.put("street", address.getStreet());
        snapshot.put("number", address.getNumber());
        snapshot.put("complement", address.getComplement() == null ? "" : address.getComplement());
        snapshot.put("district", address.getDistrict());
        snapshot.put("city", address.getCity());
        snapshot.put("state", address.getState());
        snapshot.put("postalCode", address.getPostalCode());
        snapshot.put("countryCode", address.getCountryCode());
        return snapshot;
    }
}
