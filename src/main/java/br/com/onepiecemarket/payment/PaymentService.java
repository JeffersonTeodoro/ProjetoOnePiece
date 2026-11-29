package br.com.onepiecemarket.payment;

import br.com.onepiecemarket.listing.InventoryRepository;
import br.com.onepiecemarket.order.InventoryReservation;
import br.com.onepiecemarket.order.InventoryReservationRepository;
import br.com.onepiecemarket.order.Order;
import br.com.onepiecemarket.order.OrderRepository;
import br.com.onepiecemarket.order.OrderStatus;
import br.com.onepiecemarket.order.OrderStatusHistory;
import br.com.onepiecemarket.order.OrderStatusHistoryRepository;
import br.com.onepiecemarket.order.SellerOrder;
import br.com.onepiecemarket.order.SellerOrderRepository;
import br.com.onepiecemarket.payment.PaymentDtos.PaymentRequest;
import br.com.onepiecemarket.payment.PaymentDtos.PaymentResponse;
import br.com.onepiecemarket.payment.PaymentDtos.SellerPaymentResponse;
import br.com.onepiecemarket.user.UserRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import static br.com.onepiecemarket.payment.PaymentExceptions.*;

@Service
public class PaymentService {

    private final OrderRepository orderRepository;
    private final PaymentRepository paymentRepository;
    private final UserRepository userRepository;
    private final JdbcTemplate jdbcTemplate;
    private final OrderStatusHistoryRepository historyRepository;
    private final SellerOrderRepository sellerOrderRepository;
    private final InventoryReservationRepository reservationRepository;
    private final InventoryRepository inventoryRepository;
    private final List<PaymentGateway> gateways;
    private final String providerCode;

    public PaymentService(
            OrderRepository orderRepository,
            PaymentRepository paymentRepository,
            UserRepository userRepository,
            JdbcTemplate jdbcTemplate,
            OrderStatusHistoryRepository historyRepository,
            SellerOrderRepository sellerOrderRepository,
            InventoryReservationRepository reservationRepository,
            InventoryRepository inventoryRepository,
            List<PaymentGateway> gateways,
            @Value("${marketplace.payment.provider-code:}") String providerCode) {
        this.orderRepository = orderRepository;
        this.paymentRepository = paymentRepository;
        this.userRepository = userRepository;
        this.jdbcTemplate = jdbcTemplate;
        this.historyRepository = historyRepository;
        this.sellerOrderRepository = sellerOrderRepository;
        this.reservationRepository = reservationRepository;
        this.inventoryRepository = inventoryRepository;
        this.gateways = gateways;
        this.providerCode = providerCode.toLowerCase(java.util.Locale.ROOT);
    }

    @Transactional
    public PaymentResponse initiate(UUID buyerId, UUID orderId, PaymentRequest request) {
        Order order = orderRepository.findByIdForUpdate(orderId)
                .filter(candidate -> candidate.getBuyerId().equals(buyerId))
                .orElseThrow(() -> new PaymentConflictException("Order was not found"));
        if (order.getStatus() != OrderStatus.PENDING_PAYMENT) {
            throw new PaymentConflictException("Order is not awaiting payment");
        }
        List<SellerOrder> sellerOrders = sellerOrderRepository.findByOrder_Id(orderId);
        if (sellerOrders.isEmpty()) {
            throw new PaymentConflictException("Order has no seller orders");
        }

        List<Payment> existing = paymentRepository.findByOrder_IdOrderByCreatedAt(orderId);
        if (existing.stream().anyMatch(payment -> payment.getSellerOrder() == null)) {
            throw new PaymentConflictException(
                    "Legacy order payment requires manual reconciliation before checkout");
        }
        Map<UUID, Payment> latest = latestPayments(existing);
        if (!latest.isEmpty()) {
            if (latest.size() == sellerOrders.size()
                    && latest.values().stream()
                    .allMatch(payment -> payment.getClientIdempotencyKey().equals(request.idempotencyKey()))) {
                return toResponse(order, latest);
            }
            if (latest.size() != sellerOrders.size()
                    || latest.values().stream().anyMatch(payment -> !"FAILED".equals(payment.getStatus()))) {
                throw new PaymentConflictException(
                        "A seller payment is already pending or completed for this order");
            }
        }

        PaymentGateway gateway = selectedGateway();
        String buyerEmail = userRepository.getReferenceById(buyerId).getEmail();
        Map<UUID, Payment> currentAttempt = new LinkedHashMap<>();
        for (SellerOrder sellerOrder : sellerOrders) {
            UUID paymentId = UUID.randomUUID();
            String idempotencyKey = providerIdempotencyKey(
                    sellerOrder.getId(), request.idempotencyKey());
            PaymentGateway.PaymentSession session = gateway.createPayment(
                    new PaymentGateway.CreatePaymentRequest(
                            paymentId,
                            order.getId(),
                            sellerOrder.getId(),
                            sellerOrder.getStore().getId(),
                            sellerOrder.getItemsSubtotal().add(sellerOrder.getShippingAmount()),
                            sellerOrder.getCommissionAmount(),
                            sellerOrder.getCurrency(),
                            idempotencyKey,
                            buyerEmail));
            if (session == null
                    || !providerCode.equalsIgnoreCase(session.provider())
                    || session.providerCheckoutId() == null
                    || session.checkoutUrl() == null
                    || !session.checkoutUrl().startsWith("https://")) {
                throw new PaymentConflictException("Payment provider returned an invalid session");
            }
            Payment payment = paymentRepository.save(new Payment(
                    paymentId,
                    sellerOrder,
                    providerCode,
                    session,
                    idempotencyKey,
                    request.idempotencyKey()));
            currentAttempt.put(sellerOrder.getId(), payment);
        }
        return toResponse(order, currentAttempt);
    }

    @Transactional
    public boolean acceptWebhook(String provider, Map<String, String> headers, String rawBody) {
        String normalizedProvider = provider.toLowerCase(java.util.Locale.ROOT);
        PaymentGateway gateway = gateways.stream()
                .filter(candidate -> candidate.supports(normalizedProvider))
                .findFirst()
                .orElseThrow(PaymentIntegrationUnavailableException::new);
        PaymentGateway.VerifiedPaymentEvent event;
        try {
            event = gateway.verifyWebhook(headers, rawBody);
        } catch (PaymentGateway.WebhookVerificationException exception) {
            throw new InvalidPaymentWebhookException();
        }
        if (event == null
                || !normalizedProvider.equalsIgnoreCase(event.provider())
                || event.eventId() == null
                || event.eventType() == null
                || event.rawPayload() == null
                || event.providerPaymentId() == null
                || event.localPaymentId() == null) {
            throw new InvalidPaymentWebhookException();
        }
        int inserted = jdbcTemplate.update(
                "INSERT INTO onepiece_market.payment_webhook_events "
                        + "(id, provider, provider_event_id, event_type, payload) "
                        + "VALUES (?, ?, ?, ?, ?::jsonb) ON CONFLICT (provider, provider_event_id) DO NOTHING",
                UUID.randomUUID(), normalizedProvider, event.eventId(), event.eventType(), event.rawPayload());
        if (inserted == 0) {
            return false;
        }
        if (event.status() != PaymentGateway.PaymentEventStatus.IGNORED) {
            processEvent(event);
        }
        jdbcTemplate.update(
                "UPDATE onepiece_market.payment_webhook_events SET processed_at = CURRENT_TIMESTAMP "
                        + "WHERE provider = ? AND provider_event_id = ?",
                normalizedProvider, event.eventId());
        return true;
    }

    private void processEvent(PaymentGateway.VerifiedPaymentEvent event) {
        Payment payment = paymentRepository.findForUpdateById(event.localPaymentId(), event.provider())
                .orElseThrow(() -> new PaymentConflictException("Payment was not found"));
        Order order = orderRepository.findByIdForUpdate(payment.getOrder().getId())
                .orElseThrow(() -> new PaymentConflictException("Order was not found"));
        SellerOrder sellerOrder = payment.getSellerOrder();
        if (sellerOrder == null) {
            throw new PaymentConflictException("Legacy order payment requires manual reconciliation");
        }
        if (event.amount() == null
                || event.amount().compareTo(payment.getAmount()) != 0
                || !payment.getCurrency().equals(event.currency())) {
            throw new PaymentConflictException("Payment event amount or currency does not match");
        }
        payment.setProviderPaymentId(event.providerPaymentId());
        switch (event.status()) {
            case PAID -> markSellerPaymentPaid(event, payment, sellerOrder, order);
            case FAILED -> {
                if (!"PAID".equals(payment.getStatus()) && !"REFUNDED".equals(payment.getStatus())) {
                    payment.changeStatus("FAILED");
                }
            }
            case REFUNDED -> markSellerPaymentRefunded(event, payment, sellerOrder, order);
            case IGNORED -> {
            }
        }
    }

    private void markSellerPaymentPaid(
            PaymentGateway.VerifiedPaymentEvent event,
            Payment payment,
            SellerOrder sellerOrder,
            Order order) {
        if ("PAID".equals(payment.getStatus()) && sellerOrder.getStatus() == OrderStatus.PAID) {
            return;
        }
        if (sellerOrder.getStatus() != OrderStatus.PENDING_PAYMENT
                || order.getStatus() != OrderStatus.PENDING_PAYMENT) {
            throw new PaymentConflictException(
                    "Late payment event requires reconciliation for the current order state");
        }
        List<InventoryReservation> reservations = reservationRepository.findByOrder_Id(order.getId());
        boolean foundReservation = false;
        for (InventoryReservation reservation : reservations) {
            if (!reservation.getListing().getStore().getId().equals(sellerOrder.getStore().getId())) {
                continue;
            }
            foundReservation = true;
            if (reservation.getStatus() == InventoryReservation.Status.ACTIVE) {
                if (!reservation.getExpiresAt().isAfter(Instant.now())) {
                    throw new PaymentConflictException(
                            "Inventory reservation expired before payment confirmation");
                }
                if (inventoryRepository.commitReserved(
                        reservation.getListing().getId(), reservation.getQuantity()) != 1) {
                    throw new PaymentConflictException("Reserved inventory could not be committed");
                }
                reservation.changeStatus(InventoryReservation.Status.COMMITTED);
            } else if (reservation.getStatus() != InventoryReservation.Status.COMMITTED) {
                throw new PaymentConflictException("Seller inventory reservation is no longer active");
            }
        }
        if (!foundReservation) {
            throw new PaymentConflictException("Seller inventory reservation was not found");
        }

        payment.changeStatus("PAID");
        sellerOrder.changeStatus(OrderStatus.PAID);
        historyRepository.save(new OrderStatusHistory(
                sellerOrder, OrderStatus.PENDING_PAYMENT, OrderStatus.PAID, null));
        jdbcTemplate.update(
                "INSERT INTO onepiece_market.payment_splits "
                        + "(id, payment_id, seller_order_id, gross_amount, commission_amount, "
                        + "net_amount, currency) VALUES (?, ?, ?, ?, ?, ?, ?)",
                UUID.randomUUID(), payment.getId(), sellerOrder.getId(),
                payment.getAmount(), sellerOrder.getCommissionAmount(),
                sellerOrder.getSellerAmount(), payment.getCurrency());
        jdbcTemplate.update(
                "INSERT INTO onepiece_market.financial_ledger "
                        + "(id, order_id, seller_order_id, payment_id, entry_type, amount, "
                        + "currency, reference) VALUES (?, ?, ?, ?, 'PAYMENT', ?, ?, ?)",
                UUID.randomUUID(), order.getId(), sellerOrder.getId(), payment.getId(),
                payment.getAmount(), payment.getCurrency(), event.eventId());
        if (sellerOrder.getCommissionAmount().signum() > 0) {
            jdbcTemplate.update(
                    "INSERT INTO onepiece_market.financial_ledger "
                            + "(id, order_id, seller_order_id, payment_id, entry_type, amount, "
                            + "currency, reference) VALUES (?, ?, ?, ?, 'COMMISSION', ?, ?, ?)",
                    UUID.randomUUID(), order.getId(), sellerOrder.getId(), payment.getId(),
                    sellerOrder.getCommissionAmount(), payment.getCurrency(), event.eventId());
        }

        List<SellerOrder> sellerOrders = sellerOrderRepository.findByOrder_Id(order.getId());
        if (sellerOrders.stream().allMatch(item -> item.getStatus() == OrderStatus.PAID)) {
            order.changeStatus(OrderStatus.PAID);
            historyRepository.save(new OrderStatusHistory(
                    order, OrderStatus.PENDING_PAYMENT, OrderStatus.PAID, null));
        }
    }

    private void markSellerPaymentRefunded(
            PaymentGateway.VerifiedPaymentEvent event,
            Payment payment,
            SellerOrder sellerOrder,
            Order order) {
        if ("REFUNDED".equals(payment.getStatus())) {
            return;
        }
        if (!"PAID".equals(payment.getStatus()) || sellerOrder.getStatus() != OrderStatus.PAID) {
            throw new PaymentConflictException("Refund event does not match the seller order state");
        }
        OrderStatus sellerPreviousStatus = sellerOrder.getStatus();
        payment.changeStatus("REFUNDED");
        sellerOrder.changeStatus(OrderStatus.REFUNDED);
        historyRepository.save(new OrderStatusHistory(
                sellerOrder, sellerPreviousStatus, OrderStatus.REFUNDED, null));
        jdbcTemplate.update(
                "INSERT INTO onepiece_market.financial_ledger "
                        + "(id, order_id, seller_order_id, payment_id, entry_type, amount, currency, reference) "
                        + "VALUES (?, ?, ?, ?, 'REFUND', ?, ?, ?)",
                UUID.randomUUID(), order.getId(), sellerOrder.getId(), payment.getId(),
                payment.getAmount().negate(), payment.getCurrency(), event.eventId());
        if (sellerOrder.getCommissionAmount().signum() > 0) {
            jdbcTemplate.update(
                    "INSERT INTO onepiece_market.financial_ledger "
                            + "(id, order_id, seller_order_id, payment_id, entry_type, amount, currency, reference) "
                            + "VALUES (?, ?, ?, ?, 'REVERSAL', ?, ?, ?)",
                    UUID.randomUUID(), order.getId(), sellerOrder.getId(), payment.getId(),
                    sellerOrder.getCommissionAmount().negate(), payment.getCurrency(), event.eventId());
        }
        List<SellerOrder> sellerOrders = sellerOrderRepository.findByOrder_Id(order.getId());
        if (sellerOrders.stream().allMatch(item -> item.getStatus() == OrderStatus.REFUNDED
                || item.getStatus() == OrderStatus.CANCELLED)) {
            OrderStatus oldStatus = order.getStatus();
            order.changeStatus(OrderStatus.REFUNDED);
            historyRepository.save(new OrderStatusHistory(
                    order, oldStatus, OrderStatus.REFUNDED, null));
        }
    }

    private PaymentGateway selectedGateway() {
        return gateways.stream()
                .filter(candidate -> candidate.supports(providerCode))
                .findFirst()
                .orElseThrow(PaymentIntegrationUnavailableException::new);
    }

    private static PaymentResponse toResponse(Order order, Map<UUID, Payment> payments) {
        List<SellerPaymentResponse> sellerPayments = payments.values().stream()
                .map(payment -> new SellerPaymentResponse(
                        payment.getSellerOrder().getId(),
                        payment.getStatus(),
                        payment.getAmount(),
                        payment.getCurrency(),
                        payment.getCheckoutUrl()))
                .toList();
        String status = sellerPayments.stream().allMatch(payment -> "PAID".equals(payment.status()))
                ? "PAID" : sellerPayments.stream().anyMatch(payment -> "PAID".equals(payment.status()))
                ? "PARTIALLY_PAID" : sellerPayments.stream().anyMatch(payment -> "PENDING".equals(payment.status()))
                ? "PENDING" : "FAILED";
        return new PaymentResponse(
                order.getId(),
                payments.values().stream().findFirst().map(Payment::getProvider).orElse("mercadopago"),
                status,
                order.getGrandTotal(),
                order.getCurrency(),
                sellerPayments);
    }

    private static Map<UUID, Payment> latestPayments(List<Payment> payments) {
        Map<UUID, Payment> latest = new LinkedHashMap<>();
        for (Payment payment : payments) {
            if (payment.getSellerOrder() != null) {
                latest.put(payment.getSellerOrder().getId(), payment);
            }
        }
        return latest;
    }

    private static String providerIdempotencyKey(UUID sellerOrderId, String requestKey) {
        try {
            byte[] digest = MessageDigest.getInstance("SHA-256")
                    .digest(requestKey.getBytes(StandardCharsets.UTF_8));
            return sellerOrderId + ":" + java.util.HexFormat.of().formatHex(digest);
        } catch (NoSuchAlgorithmException exception) {
            throw new IllegalStateException("SHA-256 is not available", exception);
        }
    }
}
