package br.com.onepiecemarket.order;

import br.com.onepiecemarket.cart.CartItemRepository;
import br.com.onepiecemarket.cart.CartRepository;
import br.com.onepiecemarket.config.MarketplaceSettingsRepository;
import br.com.onepiecemarket.listing.InventoryRepository;
import br.com.onepiecemarket.shipping.ShipmentRepository;
import br.com.onepiecemarket.shipping.ShippingQuoteProvider;
import br.com.onepiecemarket.store.StoreMembershipRepository;
import br.com.onepiecemarket.store.StoreRepository;
import br.com.onepiecemarket.user.AddressRepository;
import br.com.onepiecemarket.user.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static br.com.onepiecemarket.order.CheckoutDtos.CheckoutRequest;
import static br.com.onepiecemarket.order.OrderExceptions.CheckoutConflictException;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class CheckoutServiceTest {

    @Mock private CartRepository cartRepository;
    @Mock private CartItemRepository cartItemRepository;
    @Mock private AddressRepository addressRepository;
    @Mock private UserRepository userRepository;
    @Mock private OrderRepository orderRepository;
    @Mock private SellerOrderRepository sellerOrderRepository;
    @Mock private OrderItemRepository orderItemRepository;
    @Mock private OrderStatusHistoryRepository historyRepository;
    @Mock private InventoryReservationRepository reservationRepository;
    @Mock private InventoryRepository inventoryRepository;
    @Mock private ShippingQuoteSnapshotRepository quoteSnapshotRepository;
    @Mock private ShipmentRepository shipmentRepository;
    @Mock private StoreMembershipRepository membershipRepository;
    @Mock private MarketplaceSettingsRepository settingsRepository;

    private CheckoutService service;

    @BeforeEach
    void setUp() {
        service = new CheckoutService(
                cartRepository,
                cartItemRepository,
                addressRepository,
                userRepository,
                orderRepository,
                sellerOrderRepository,
                orderItemRepository,
                historyRepository,
                reservationRepository,
                inventoryRepository,
                quoteSnapshotRepository,
                shipmentRepository,
                membershipRepository,
                settingsRepository,
                List.<ShippingQuoteProvider>of(),
                "");
    }

    @Test
    void refusesToCheckoutWhenBuyerHasNoCart() {
        UUID buyerId = UUID.randomUUID();
        when(orderRepository.findByBuyer_IdAndIdempotencyKey(buyerId, "checkout-1"))
                .thenReturn(Optional.empty());
        when(cartRepository.findByUserIdForUpdate(buyerId)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.checkout(buyerId, new CheckoutRequest(UUID.randomUUID(), "checkout-1")))
                .isInstanceOf(CheckoutConflictException.class)
                .hasMessage("Cart is empty");
    }

    @Test
    void returnsExistingOrderForRepeatedIdempotencyKey() {
        UUID buyerId = UUID.randomUUID();
        UUID orderId = UUID.randomUUID();
        Order existing = org.mockito.Mockito.mock(Order.class);
        when(existing.getId()).thenReturn(orderId);
        when(existing.getStatus()).thenReturn(OrderStatus.PENDING_PAYMENT);
        when(existing.getCurrency()).thenReturn("BRL");
        when(existing.getItemsSubtotal()).thenReturn(new BigDecimal("12.00"));
        when(existing.getShippingTotal()).thenReturn(BigDecimal.ZERO);
        when(existing.getGrandTotal()).thenReturn(new BigDecimal("12.00"));
        when(existing.getCreatedAt()).thenReturn(java.time.Instant.now());
        when(orderRepository.findByBuyer_IdAndIdempotencyKey(buyerId, "checkout-1"))
                .thenReturn(Optional.of(existing));
        when(sellerOrderRepository.findByOrder_Id(orderId)).thenReturn(List.of());

        var response = service.checkout(
                buyerId, new CheckoutRequest(UUID.randomUUID(), "checkout-1"));

        assertThat(response.id()).isEqualTo(orderId);
        assertThat(response.grandTotal()).isEqualByComparingTo("12.00");
        verify(sellerOrderRepository).findByOrder_Id(orderId);
    }
}
