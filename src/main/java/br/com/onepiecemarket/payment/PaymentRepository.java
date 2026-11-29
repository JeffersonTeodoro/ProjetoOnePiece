package br.com.onepiecemarket.payment;

import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;
import java.util.UUID;

public interface PaymentRepository extends JpaRepository<Payment, UUID> {

    java.util.List<Payment> findByOrder_IdOrderByCreatedAt(UUID orderId);

    Optional<Payment> findByProviderAndProviderPaymentId(String provider, String providerPaymentId);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select payment from Payment payment join fetch payment.order "
            + "where payment.id = :id and payment.provider = :provider")
    Optional<Payment> findForUpdateById(
            @Param("id") UUID id,
            @Param("provider") String provider);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select payment from Payment payment join fetch payment.order where payment.provider = :provider "
            + "and payment.providerPaymentId = :providerPaymentId")
    Optional<Payment> findForUpdate(
            @Param("provider") String provider,
            @Param("providerPaymentId") String providerPaymentId);
}
