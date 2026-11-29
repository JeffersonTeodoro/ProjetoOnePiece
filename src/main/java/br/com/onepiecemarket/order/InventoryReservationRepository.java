package br.com.onepiecemarket.order;

import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

public interface InventoryReservationRepository extends JpaRepository<InventoryReservation, UUID> {

    List<InventoryReservation> findByOrder_Id(UUID orderId);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
            select reservation from InventoryReservation reservation
            where reservation.status = :status and reservation.expiresAt <= :now
            """)
    List<InventoryReservation> findExpiredForUpdate(
            @Param("status") InventoryReservation.Status status,
            @Param("now") Instant now,
            org.springframework.data.domain.Pageable pageable);
}
