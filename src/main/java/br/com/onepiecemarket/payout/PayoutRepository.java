package br.com.onepiecemarket.payout;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.UUID;

public interface PayoutRepository extends JpaRepository<Payout, UUID> {

    @Query("""
            select payout from Payout payout
            join fetch payout.sellerOrder sellerOrder
            where sellerOrder.store.id in :storeIds
            order by payout.createdAt desc
            """)
    Page<Payout> findByStoreIds(@Param("storeIds") List<UUID> storeIds, Pageable pageable);
}
