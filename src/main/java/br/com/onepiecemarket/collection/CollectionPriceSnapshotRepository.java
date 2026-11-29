package br.com.onepiecemarket.collection;

import org.springframework.data.jpa.repository.JpaRepository;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

public interface CollectionPriceSnapshotRepository extends JpaRepository<CollectionPriceSnapshot, UUID> {
    List<CollectionPriceSnapshot> findByCollection_IdOrderByCapturedAtDesc(UUID collectionId);
    boolean existsByCollection_IdAndCapturedAtAfter(UUID collectionId, Instant capturedAfter);
}
