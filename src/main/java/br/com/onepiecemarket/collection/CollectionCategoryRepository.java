package br.com.onepiecemarket.collection;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface CollectionCategoryRepository extends JpaRepository<CollectionCategory, UUID> {
    List<CollectionCategory> findByCollection_IdOrderByName(UUID collectionId);
    Optional<CollectionCategory> findByIdAndCollection_Id(UUID id, UUID collectionId);
    boolean existsByCollection_IdAndNameIgnoreCase(UUID collectionId, String name);
}
