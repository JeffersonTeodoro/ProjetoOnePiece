package br.com.onepiecemarket.catalog;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface CardImageRepository extends JpaRepository<CardImage, UUID> {
    List<CardImage> findByPrinting_Id(UUID printingId);
    boolean existsByPrinting_IdAndImageUrl(UUID printingId, String imageUrl);
}
