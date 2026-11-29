package br.com.onepiecemarket.listing;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface ListingImageRepository extends JpaRepository<ListingImage, UUID> {
    List<ListingImage> findByListing_IdOrderByPosition(UUID listingId);
    void deleteByListing_Id(UUID listingId);
}
