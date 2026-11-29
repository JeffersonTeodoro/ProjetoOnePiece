package br.com.onepiecemarket.review;

import br.com.onepiecemarket.auth.MarketplaceUserDetails;
import br.com.onepiecemarket.review.ReviewDtos.CreateReviewRequest;
import br.com.onepiecemarket.review.ReviewDtos.DisputeRequest;
import br.com.onepiecemarket.review.ReviewDtos.ResolveDisputeRequest;
import br.com.onepiecemarket.review.ReviewDtos.ReviewResponse;
import jakarta.validation.Valid;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

@RestController
public class ReviewController {

    private final ReviewService reviewService;

    public ReviewController(ReviewService reviewService) {
        this.reviewService = reviewService;
    }

    @PostMapping("/api/v1/reviews")
    @ResponseStatus(HttpStatus.CREATED)
    public ReviewResponse create(
            @AuthenticationPrincipal MarketplaceUserDetails principal,
            @Valid @RequestBody CreateReviewRequest request) {
        return reviewService.createReview(principal.getUserId(), request);
    }

    @PostMapping("/api/v1/disputes")
    @ResponseStatus(HttpStatus.CREATED)
    public void dispute(
            @AuthenticationPrincipal MarketplaceUserDetails principal,
            @Valid @RequestBody DisputeRequest request) {
        reviewService.openDispute(principal.getUserId(), request);
    }

    @GetMapping("/api/v1/stores/{slug}/reviews")
    public Page<ReviewResponse> publicReviews(
            @PathVariable String slug,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        return reviewService.publicReviews(
                slug, PageRequest.of(page, Math.min(size, 100), Sort.by(Sort.Direction.DESC, "createdAt")));
    }

    @PostMapping("/api/v1/admin/reviews/{id}/moderation")
    @PreAuthorize("hasAnyRole('ADMIN', 'SUPER_ADMIN')")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void moderateReview(
            @AuthenticationPrincipal MarketplaceUserDetails principal,
            @PathVariable UUID id,
            @RequestParam String status) {
        reviewService.moderate(principal.getUserId(), id, status);
    }

    @PostMapping("/api/v1/admin/disputes/{id}/resolution")
    @PreAuthorize("hasAnyRole('ADMIN', 'SUPER_ADMIN')")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void resolveDispute(
            @AuthenticationPrincipal MarketplaceUserDetails principal,
            @PathVariable UUID id,
            @Valid @RequestBody ResolveDisputeRequest request) {
        reviewService.resolveDispute(principal.getUserId(), id, request);
    }
}
