package br.com.onepiecemarket.order;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.UUID;

public interface ShippingQuoteSnapshotRepository extends JpaRepository<ShippingQuoteSnapshot, UUID> {
    java.util.Optional<ShippingQuoteSnapshot> findBySellerOrder_Id(UUID sellerOrderId);
}
