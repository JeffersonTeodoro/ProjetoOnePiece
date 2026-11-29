package br.com.onepiecemarket.order;

import jakarta.persistence.LockModeType;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;
import java.util.UUID;

public interface OrderRepository extends JpaRepository<Order, UUID> {

    Optional<Order> findByBuyer_IdAndIdempotencyKey(UUID buyerId, String idempotencyKey);

    @Query("""
            select order from Order order
            left join fetch order.shippingAddress
            where order.id = :id and order.buyer.id = :buyerId
            """)
    Optional<Order> findOwned(@Param("id") UUID id, @Param("buyerId") UUID buyerId);

    @Query("""
            select order from Order order
            where order.buyer.id = :buyerId
            order by order.createdAt desc
            """)
    Page<Order> findByBuyerId(@Param("buyerId") UUID buyerId, Pageable pageable);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select order from Order order where order.id = :id")
    Optional<Order> findByIdForUpdate(@Param("id") UUID id);
}
