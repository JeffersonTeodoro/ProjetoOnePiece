package br.com.onepiecemarket.payment;

import br.com.onepiecemarket.listing.InventoryRepository;
import br.com.onepiecemarket.order.InventoryReservationRepository;
import br.com.onepiecemarket.order.OrderRepository;
import br.com.onepiecemarket.order.OrderStatusHistoryRepository;
import br.com.onepiecemarket.order.SellerOrderRepository;
import br.com.onepiecemarket.order.Order;
import br.com.onepiecemarket.order.SellerOrder;
import br.com.onepiecemarket.store.Store;
import br.com.onepiecemarket.user.User;
import br.com.onepiecemarket.payment.PaymentDtos.PaymentRequest;
import br.com.onepiecemarket.payment.PaymentDtos.PaymentResponse;
import br.com.onepiecemarket.user.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.jdbc.core.JdbcTemplate;

import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.times;
import static org.mockito.ArgumentCaptor.forClass;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class PaymentServiceTest {

    @Mock private OrderRepository orderRepository;
    @Mock private PaymentRepository paymentRepository;
    @Mock private UserRepository userRepository;
    @Mock private JdbcTemplate jdbcTemplate;
    @Mock private OrderStatusHistoryRepository historyRepository;
    @Mock private SellerOrderRepository sellerOrderRepository;
    @Mock private InventoryReservationRepository reservationRepository;
    @Mock private InventoryRepository inventoryRepository;
    @Mock private PaymentGateway gateway;

    private PaymentService service;

    @BeforeEach
    void setUp() {
        service = new PaymentService(
                orderRepository, paymentRepository, userRepository, jdbcTemplate, historyRepository,
                sellerOrderRepository, reservationRepository, inventoryRepository, List.of(gateway), "provider");
    }

    @Test
    void ignoresDuplicateVerifiedWebhookEvents() {
        var event = new PaymentGateway.VerifiedPaymentEvent(
                "provider", "event-1", "payment.paid", "payment-1",
                java.util.UUID.randomUUID(),
                PaymentGateway.PaymentEventStatus.PAID, java.math.BigDecimal.ONE, "BRL", "{\"id\":\"event-1\"}");
        when(gateway.supports("provider")).thenReturn(true);
        when(gateway.verifyWebhook(any(), anyString())).thenReturn(event);
        when(jdbcTemplate.update(anyString(), any(Object[].class))).thenReturn(0);

        boolean processed = service.acceptWebhook("provider", Map.of(), "{\"id\":\"event-1\"}");

        assertThat(processed).isFalse();
        verify(gateway).verifyWebhook(Map.of(), "{\"id\":\"event-1\"}");
    }

    @Test
    void createsOnePaymentSessionForEachSellerOrder() {
        java.util.UUID buyerId = java.util.UUID.randomUUID();
        java.util.UUID orderId = java.util.UUID.randomUUID();
        Order order = mock(Order.class);
        when(order.getId()).thenReturn(orderId);
        when(order.getBuyerId()).thenReturn(buyerId);
        when(order.getStatus()).thenReturn(br.com.onepiecemarket.order.OrderStatus.PENDING_PAYMENT);
        when(order.getGrandTotal()).thenReturn(new java.math.BigDecimal("35.00"));
        when(order.getCurrency()).thenReturn("BRL");
        when(orderRepository.findByIdForUpdate(orderId)).thenReturn(java.util.Optional.of(order));

        SellerOrder firstSellerOrder = sellerOrder(order, "10.00", "2.00", "0.50");
        SellerOrder secondSellerOrder = sellerOrder(order, "20.00", "3.00", "0.00");
        when(sellerOrderRepository.findByOrder_Id(orderId))
                .thenReturn(List.of(firstSellerOrder, secondSellerOrder));
        when(paymentRepository.findByOrder_IdOrderByCreatedAt(orderId)).thenReturn(List.of());
        User buyer = mock(User.class);
        when(buyer.getEmail()).thenReturn("buyer@example.test");
        when(userRepository.getReferenceById(buyerId)).thenReturn(buyer);
        when(gateway.supports("provider")).thenReturn(true);
        when(gateway.createPayment(any())).thenAnswer(invocation -> {
            PaymentGateway.CreatePaymentRequest request = invocation.getArgument(0);
            return new PaymentGateway.PaymentSession(
                    "provider", "preference-" + request.sellerOrderId(),
                    "https://checkout.example/" + request.sellerOrderId(), "PENDING");
        });
        when(paymentRepository.save(any(Payment.class))).thenAnswer(invocation -> invocation.getArgument(0));

        PaymentResponse response = service.initiate(
                buyerId,
                orderId,
                new PaymentRequest("checkout-key"));

        assertThat(response.sellerPayments()).hasSize(2);
        assertThat(response.amount()).isEqualByComparingTo("35.00");
        var requests = forClass(PaymentGateway.CreatePaymentRequest.class);
        verify(gateway, times(2)).createPayment(requests.capture());
        assertThat(requests.getAllValues())
                .extracting(PaymentGateway.CreatePaymentRequest::amount)
                .containsExactlyInAnyOrder(
                        new java.math.BigDecimal("12.00"),
                        new java.math.BigDecimal("23.00"));
    }

    private static SellerOrder sellerOrder(
            Order order,
            String subtotal,
            String shipping,
            String commission) {
        SellerOrder sellerOrder = mock(SellerOrder.class);
        Store store = mock(Store.class);
        when(sellerOrder.getId()).thenReturn(java.util.UUID.randomUUID());
        when(sellerOrder.getOrder()).thenReturn(order);
        when(sellerOrder.getStore()).thenReturn(store);
        when(store.getId()).thenReturn(java.util.UUID.randomUUID());
        when(sellerOrder.getItemsSubtotal()).thenReturn(new java.math.BigDecimal(subtotal));
        when(sellerOrder.getShippingAmount()).thenReturn(new java.math.BigDecimal(shipping));
        when(sellerOrder.getCommissionAmount()).thenReturn(new java.math.BigDecimal(commission));
        when(sellerOrder.getCurrency()).thenReturn("BRL");
        return sellerOrder;
    }
}
