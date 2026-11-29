package br.com.onepiecemarket.shipping;

import br.com.onepiecemarket.order.Order;
import br.com.onepiecemarket.order.OrderRepository;
import br.com.onepiecemarket.order.OrderStatus;
import br.com.onepiecemarket.order.OrderStatusHistory;
import br.com.onepiecemarket.order.OrderStatusHistoryRepository;
import br.com.onepiecemarket.order.OrderExceptions.OrderNotFoundException;
import br.com.onepiecemarket.order.SellerOrder;
import br.com.onepiecemarket.order.SellerOrderRepository;
import br.com.onepiecemarket.order.ShippingQuoteSnapshot;
import br.com.onepiecemarket.order.ShippingQuoteSnapshotRepository;
import br.com.onepiecemarket.shipping.ShipmentDtos.ShipmentResponse;
import br.com.onepiecemarket.store.StoreMembershipRepository;
import br.com.onepiecemarket.store.StoreMemberRole;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.Map;
import java.util.UUID;

import static br.com.onepiecemarket.shipping.ShippingExceptions.*;

@Service
public class ShippingService {

    private final java.util.List<ShippingLifecycleProvider> providers;
    private final String providerCode;
    private final StoreMembershipRepository membershipRepository;
    private final SellerOrderRepository sellerOrderRepository;
    private final ShipmentRepository shipmentRepository;
    private final ShippingQuoteSnapshotRepository quoteRepository;
    private final OrderRepository orderRepository;
    private final OrderStatusHistoryRepository historyRepository;
    private final JdbcTemplate jdbcTemplate;

    public ShippingService(
            java.util.List<ShippingLifecycleProvider> providers,
            @Value("${marketplace.shipping.provider-code:}") String providerCode,
            StoreMembershipRepository membershipRepository,
            SellerOrderRepository sellerOrderRepository,
            ShipmentRepository shipmentRepository,
            ShippingQuoteSnapshotRepository quoteRepository,
            OrderRepository orderRepository,
            OrderStatusHistoryRepository historyRepository,
            JdbcTemplate jdbcTemplate) {
        this.providers = providers;
        this.providerCode = providerCode;
        this.membershipRepository = membershipRepository;
        this.sellerOrderRepository = sellerOrderRepository;
        this.shipmentRepository = shipmentRepository;
        this.quoteRepository = quoteRepository;
        this.orderRepository = orderRepository;
        this.historyRepository = historyRepository;
        this.jdbcTemplate = jdbcTemplate;
    }

    @Transactional
    public ShipmentResponse createLabel(UUID userId, UUID sellerOrderId) {
        SellerOrder sellerOrder = sellerOrderRepository.findById(sellerOrderId)
                .orElseThrow(() -> new ShippingQuoteException("Seller order was not found"));
        StoreMemberRole memberRole = membershipRepository.findMembership(sellerOrder.getStore().getId(), userId)
                .map(membership -> membership.getRole())
                .orElseThrow(() -> new ShippingQuoteException("Seller order was not found"));
        if (memberRole == StoreMemberRole.STAFF) {
            throw new ShippingQuoteException("Store manager permissions are required");
        }
        if (sellerOrder.getStatus() != OrderStatus.PAID && sellerOrder.getStatus() != OrderStatus.PROCESSING) {
            throw new ShippingQuoteException("Seller order is not ready for shipment");
        }
        Shipment shipment = shipmentRepository.findBySellerOrder_Id(sellerOrderId)
                .orElseThrow(() -> new ShippingQuoteException("Shipment record was not found"));
        ShippingQuoteSnapshot quote = quoteRepository.findBySellerOrder_Id(sellerOrderId)
                .orElseThrow(() -> new ShippingQuoteException("Shipping quote was not found"));
        if (!quote.getExpiresAt().isAfter(Instant.now())) {
            throw new ShippingQuoteException("Shipping quote has expired");
        }
        ShippingLifecycleProvider provider = providers.stream()
                .filter(candidate -> candidate.supports(providerCode))
                .findFirst()
                .orElseThrow(ShippingIntegrationUnavailableException::new);
        Map<String, String> address = sellerOrder.getOrder().getShippingAddressSnapshot();
        ShippingLifecycleProvider.LabelResponse label = provider.createLabel(
                new ShippingLifecycleProvider.LabelRequest(
                        quote.getProvider(),
                        quote.getServiceCode(),
                        quote.getServiceName(),
                        address,
                        sellerOrderId.toString()));
        if (label == null
                || !providerCode.equals(label.provider())
                || label.providerShipmentId() == null
                || label.trackingCode() == null
                || label.carrier() == null) {
            throw new ShippingQuoteException("Shipping provider returned an invalid label response");
        }
        shipment.labelCreated(label.provider(), label.providerShipmentId(), label.trackingCode(), label.carrier());
        if (sellerOrder.getStatus() == OrderStatus.PAID) {
            sellerOrder.changeStatus(OrderStatus.PROCESSING);
        }
        return toResponse(shipment);
    }

    @Transactional
    public boolean acceptWebhook(String providerCode, Map<String, String> headers, String rawBody) {
        ShippingLifecycleProvider provider = providers.stream()
                .filter(candidate -> candidate.supports(providerCode))
                .findFirst()
                .orElseThrow(ShippingIntegrationUnavailableException::new);
        ShippingLifecycleProvider.VerifiedShipmentEvent event;
        try {
            event = provider.verifyWebhook(headers, rawBody);
        } catch (ShippingLifecycleProvider.WebhookVerificationException exception) {
            throw new InvalidShippingWebhookException();
        }
        if (event == null
                || !providerCode.equals(event.provider())
                || event.eventId() == null
                || event.providerShipmentId() == null
                || event.status() == null
                || event.occurredAt() == null) {
            throw new InvalidShippingWebhookException();
        }
        Shipment shipment = shipmentRepository.findForUpdate(providerCode, event.providerShipmentId())
                .orElseThrow(() -> new ShippingQuoteException("Shipment was not found"));
        int inserted = jdbcTemplate.update(
                "INSERT INTO onepiece_market.shipment_events "
                        + "(id, shipment_id, provider, provider_event_id, status, description, occurred_at) "
                        + "VALUES (?, ?, ?, ?, ?, ?, ?) ON CONFLICT DO NOTHING",
                UUID.randomUUID(), shipment.getId(), providerCode, event.eventId(),
                event.status().name(), event.description(), event.occurredAt());
        if (inserted == 0) {
            return false;
        }
        SellerOrder sellerOrder = shipment.getSellerOrder();
        if (event.status() == ShipmentStatus.DELIVERED
                && (sellerOrder.getStatus() == OrderStatus.CANCELLED
                || sellerOrder.getStatus() == OrderStatus.REFUNDED)) {
            throw new ShippingQuoteException("A cancelled or refunded order cannot be delivered");
        }
        shipment.updateStatus(event.status());
        if (event.status() == ShipmentStatus.DELIVERED) {
            OrderStatus oldSellerStatus = sellerOrder.getStatus();
            sellerOrder.changeStatus(OrderStatus.COMPLETED);
            historyRepository.save(new OrderStatusHistory(
                    sellerOrder, oldSellerStatus, OrderStatus.COMPLETED, null));
            Order order = orderRepository.findByIdForUpdate(sellerOrder.getOrder().getId())
                    .orElseThrow(() -> new ShippingQuoteException("Order was not found"));
            if (sellerOrderRepository.findByOrder_Id(order.getId()).stream()
                    .allMatch(candidate -> candidate.getStatus() == OrderStatus.COMPLETED)) {
                OrderStatus oldOrderStatus = order.getStatus();
                order.changeStatus(OrderStatus.COMPLETED);
                historyRepository.save(new OrderStatusHistory(
                        order, oldOrderStatus, OrderStatus.COMPLETED, null));
            }
        }
        return true;
    }

    @Transactional(readOnly = true)
    public java.util.List<ShipmentResponse> getForBuyer(UUID buyerId, UUID orderId) {
        Order order = orderRepository.findOwned(orderId, buyerId)
                .orElseThrow(OrderNotFoundException::new);
        return sellerOrderRepository.findByOrder_Id(order.getId()).stream()
                .map(sellerOrder -> shipmentRepository.findBySellerOrder_Id(sellerOrder.getId())
                        .orElseThrow(() -> new ShippingQuoteException("Shipment record was not found")))
                .map(ShippingService::toResponse)
                .toList();
    }

    private static ShipmentResponse toResponse(Shipment shipment) {
        return new ShipmentResponse(
                shipment.getId(),
                shipment.getSellerOrder().getId(),
                shipment.getStatus(),
                shipment.getProvider(),
                shipment.getCarrier(),
                shipment.getTrackingCode(),
                shipment.getUpdatedAt());
    }
}
