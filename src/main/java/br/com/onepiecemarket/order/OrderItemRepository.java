package br.com.onepiecemarket.order;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.UUID;

public interface OrderItemRepository extends JpaRepository<OrderItem, UUID> {

    @Query("""
            select item from OrderItem item
            join fetch item.listing listing
            join fetch item.printing printing
            join fetch printing.card
            join fetch printing.edition
            where item.sellerOrder.id = :sellerOrderId
            """)
    List<OrderItem> findBySellerOrderId(@Param("sellerOrderId") UUID sellerOrderId);
}
