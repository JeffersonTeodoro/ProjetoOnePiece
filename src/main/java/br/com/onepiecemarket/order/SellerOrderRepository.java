package br.com.onepiecemarket.order;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.UUID;

public interface SellerOrderRepository extends JpaRepository<SellerOrder, UUID> {

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select sellerOrder from SellerOrder sellerOrder where sellerOrder.id = :id")
    java.util.Optional<SellerOrder> findByIdForUpdate(@Param("id") UUID id);

    List<SellerOrder> findByOrder_Id(UUID orderId);

    @Query("""
            select sellerOrder from SellerOrder sellerOrder
            join fetch sellerOrder.order order
            join fetch sellerOrder.store store
            where store.id in :storeIds
            order by sellerOrder.createdAt desc
            """)
    Page<SellerOrder> findByStoreIds(@Param("storeIds") List<UUID> storeIds, Pageable pageable);

    @Query("""
            select sellerOrder from SellerOrder sellerOrder
            join fetch sellerOrder.order order
            join fetch sellerOrder.store store
            where sellerOrder.id = :id and store.id in :storeIds
            """)
    java.util.Optional<SellerOrder> findOwnedByStoreIds(
            @Param("id") UUID id,
            @Param("storeIds") List<UUID> storeIds);
}
