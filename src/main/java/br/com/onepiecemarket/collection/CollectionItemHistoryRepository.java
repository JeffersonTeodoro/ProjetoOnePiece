package br.com.onepiecemarket.collection;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface CollectionItemHistoryRepository extends JpaRepository<CollectionItemHistory, UUID> {
    List<CollectionItemHistory> findByCollection_IdOrderByCreatedAtDesc(UUID collectionId);
}
