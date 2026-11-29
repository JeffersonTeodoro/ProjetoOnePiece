package br.com.onepiecemarket.review;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;
import java.util.UUID;

public interface ReviewRepository extends JpaRepository<Review, UUID> {

    boolean existsBySellerOrder_Id(UUID sellerOrderId);

    @Query("""
            select review from Review review
            join fetch review.store store
            where store.slug = :slug and store.status = 'APPROVED'
              and review.status = 'PUBLISHED'
            order by review.createdAt desc
            """)
    Page<Review> findPublicByStoreSlug(@Param("slug") String slug, Pageable pageable);

    @Query("select review from Review review join fetch review.store where review.id = :id")
    Optional<Review> findWithStore(@Param("id") UUID id);
}
