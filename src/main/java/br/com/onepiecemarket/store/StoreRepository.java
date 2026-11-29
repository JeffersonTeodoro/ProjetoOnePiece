package br.com.onepiecemarket.store;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import br.com.onepiecemarket.seller.SellerStatus;
import jakarta.persistence.LockModeType;

import java.util.Optional;
import java.util.UUID;

public interface StoreRepository extends JpaRepository<Store, UUID> {

    Optional<Store> findBySlugAndStatusAndSellerProfile_Status(
            String slug,
            StoreStatus status,
            SellerStatus sellerStatus);

    Page<Store> findByStatusAndSellerProfile_Status(
            StoreStatus status,
            SellerStatus sellerStatus,
            Pageable pageable);

    boolean existsBySlug(String slug);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select store from Store store where store.id = :storeId")
    Optional<Store> findByIdForUpdate(@Param("storeId") UUID storeId);
}
