package br.com.onepiecemarket.pricing;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.UUID;

public interface PriceSnapshotRepository extends JpaRepository<PriceSnapshot, UUID> {

    List<PriceSnapshot> findByPrinting_IdAndPriceKindOrderByObservedAtDesc(
            UUID printingId,
            String priceKind);

    @Query("""
            select snapshot from PriceSnapshot snapshot
            where snapshot.printing.id = :printingId
              and snapshot.priceKind = :kind
              and snapshot.finish = :finish
            order by snapshot.observedAt desc
            """)
    List<PriceSnapshot> findHistory(
            @Param("printingId") UUID printingId,
            @Param("kind") String kind,
            @Param("finish") String finish);

    @Query("""
            select snapshot from PriceSnapshot snapshot
            where snapshot.printing.id in :printingIds
              and snapshot.priceKind = 'REFERENCE'
              and snapshot.finish = :finish
              and snapshot.observedAt = (
                  select max(latest.observedAt) from PriceSnapshot latest
                  where latest.printing = snapshot.printing
                    and latest.priceKind = snapshot.priceKind
                    and latest.finish = snapshot.finish)
            """)
    List<PriceSnapshot> findLatestReferencePrices(
            @Param("printingIds") List<UUID> printingIds,
            @Param("finish") String finish);
}
