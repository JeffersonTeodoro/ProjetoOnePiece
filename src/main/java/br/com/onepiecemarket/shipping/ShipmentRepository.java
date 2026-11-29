package br.com.onepiecemarket.shipping;

import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;
import java.util.UUID;

public interface ShipmentRepository extends JpaRepository<Shipment, UUID> {

    Optional<Shipment> findBySellerOrder_Id(UUID sellerOrderId);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select shipment from Shipment shipment join fetch shipment.sellerOrder sellerOrder "
            + "where shipment.provider = :provider and shipment.providerShipmentId = :providerShipmentId")
    Optional<Shipment> findForUpdate(
            @Param("provider") String provider,
            @Param("providerShipmentId") String providerShipmentId);
}
