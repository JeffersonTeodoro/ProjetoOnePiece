package br.com.onepiecemarket.order;

import br.com.onepiecemarket.listing.InventoryRepository;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.LinkedHashSet;
import java.util.Set;
import java.util.UUID;

@Service
public class InventoryReservationExpirationService {

    private final InventoryReservationRepository reservationRepository;
    private final InventoryRepository inventoryRepository;
    private final OrderRepository orderRepository;
    private final SellerOrderRepository sellerOrderRepository;
    private final OrderStatusHistoryRepository historyRepository;

    public InventoryReservationExpirationService(
            InventoryReservationRepository reservationRepository,
            InventoryRepository inventoryRepository,
            OrderRepository orderRepository,
            SellerOrderRepository sellerOrderRepository,
            OrderStatusHistoryRepository historyRepository) {
        this.reservationRepository = reservationRepository;
        this.inventoryRepository = inventoryRepository;
        this.orderRepository = orderRepository;
        this.sellerOrderRepository = sellerOrderRepository;
        this.historyRepository = historyRepository;
    }

    @Transactional
    public int expireBatch() {
        var expired = reservationRepository.findExpiredForUpdate(
                InventoryReservation.Status.ACTIVE, Instant.now(), PageRequest.of(0, 100));
        Set<UUID> affectedOrders = new LinkedHashSet<>();
        for (InventoryReservation reservation : expired) {
            if (inventoryRepository.release(reservation.getListing().getId(), reservation.getQuantity()) != 1) {
                throw new IllegalStateException("Expired inventory reservation could not be released");
            }
            reservation.changeStatus(InventoryReservation.Status.EXPIRED);
            affectedOrders.add(reservation.getOrder().getId());
        }
        for (UUID orderId : affectedOrders) {
            Order order = orderRepository.findByIdForUpdate(orderId).orElseThrow();
            if (order.getStatus() == OrderStatus.PENDING_PAYMENT
                    && reservationRepository.findByOrder_Id(orderId).stream()
                    .noneMatch(item -> item.getStatus() == InventoryReservation.Status.ACTIVE)) {
                var sellerOrders = sellerOrderRepository.findByOrder_Id(orderId);
                sellerOrders.stream()
                        .filter(sellerOrder -> sellerOrder.getStatus() == OrderStatus.PENDING_PAYMENT)
                        .forEach(sellerOrder -> {
                            sellerOrder.changeStatus(OrderStatus.CANCELLED);
                            historyRepository.save(new OrderStatusHistory(
                                    sellerOrder, OrderStatus.PENDING_PAYMENT, OrderStatus.CANCELLED, null));
                        });
                boolean anyPaid = sellerOrders.stream().anyMatch(
                        sellerOrder -> sellerOrder.getStatus() == OrderStatus.PAID);
                if (!anyPaid) {
                    order.changeStatus(OrderStatus.CANCELLED);
                    historyRepository.save(new OrderStatusHistory(
                            order, OrderStatus.PENDING_PAYMENT, OrderStatus.CANCELLED, null));
                }
            }
        }
        return expired.size();
    }
}
