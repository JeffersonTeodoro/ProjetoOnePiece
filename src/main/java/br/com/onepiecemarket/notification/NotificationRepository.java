package br.com.onepiecemarket.notification;

import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;

import java.util.List;
import java.util.UUID;

public interface NotificationRepository extends JpaRepository<Notification, UUID> {

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query(value = "SELECT * FROM onepiece_market.notifications "
            + "WHERE channel = 'EMAIL' AND status = 'PENDING' ORDER BY created_at "
            + "LIMIT 25 FOR UPDATE SKIP LOCKED", nativeQuery = true)
    List<Notification> findPendingForUpdate();
}
