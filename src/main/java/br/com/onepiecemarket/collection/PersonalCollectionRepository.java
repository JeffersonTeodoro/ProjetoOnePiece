package br.com.onepiecemarket.collection;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;
import java.util.UUID;

public interface PersonalCollectionRepository extends JpaRepository<PersonalCollection, UUID> {
    Optional<PersonalCollection> findByUser_Id(UUID userId);
}
