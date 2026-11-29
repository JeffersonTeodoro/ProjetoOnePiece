package br.com.onepiecemarket.listing;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.UUID;

public interface ListingStatusHistoryRepository extends JpaRepository<ListingStatusHistory, UUID> {
}
