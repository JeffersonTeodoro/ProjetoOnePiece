package br.com.onepiecemarket.review;

import br.com.onepiecemarket.admin.AuditLogService;
import br.com.onepiecemarket.order.OrderStatus;
import br.com.onepiecemarket.order.SellerOrder;
import br.com.onepiecemarket.order.SellerOrderRepository;
import br.com.onepiecemarket.review.ReviewDtos.CreateReviewRequest;
import br.com.onepiecemarket.review.ReviewDtos.DisputeRequest;
import br.com.onepiecemarket.review.ReviewDtos.ResolveDisputeRequest;
import br.com.onepiecemarket.review.ReviewDtos.ReviewResponse;
import br.com.onepiecemarket.user.User;
import br.com.onepiecemarket.user.UserRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;
import java.util.Map;

@Service
public class ReviewService {

    private final ReviewRepository reviewRepository;
    private final DisputeRepository disputeRepository;
    private final SellerOrderRepository sellerOrderRepository;
    private final UserRepository userRepository;
    private final AuditLogService auditLogService;

    public ReviewService(
            ReviewRepository reviewRepository,
            DisputeRepository disputeRepository,
            SellerOrderRepository sellerOrderRepository,
            UserRepository userRepository,
            AuditLogService auditLogService) {
        this.reviewRepository = reviewRepository;
        this.disputeRepository = disputeRepository;
        this.sellerOrderRepository = sellerOrderRepository;
        this.userRepository = userRepository;
        this.auditLogService = auditLogService;
    }

    @Transactional
    public ReviewResponse createReview(UUID buyerId, CreateReviewRequest request) {
        SellerOrder sellerOrder = sellerOrderRepository.findByIdForUpdate(request.sellerOrderId())
                .filter(order -> order.getOrder().getBuyerId().equals(buyerId))
                .orElseThrow(() -> new ReviewConflictException("Eligible purchase was not found"));
        if (sellerOrder.getStatus() != OrderStatus.COMPLETED
                || reviewRepository.existsBySellerOrder_Id(sellerOrder.getId())) {
            throw new ReviewConflictException("Only completed purchases may be reviewed once");
        }
        Review review = reviewRepository.save(new Review(
                sellerOrder,
                sellerOrder.getStore(),
                userRepository.getReferenceById(buyerId),
                request.rating(),
                request.comment() == null ? null : request.comment().trim()));
        return toResponse(review);
    }

    @Transactional(readOnly = true)
    public Page<ReviewResponse> publicReviews(String storeSlug, Pageable pageable) {
        return reviewRepository.findPublicByStoreSlug(storeSlug, pageable).map(this::toResponse);
    }

    @Transactional
    public void openDispute(UUID buyerId, DisputeRequest request) {
        SellerOrder sellerOrder = sellerOrderRepository.findByIdForUpdate(request.sellerOrderId())
                .filter(order -> order.getOrder().getBuyerId().equals(buyerId))
                .orElseThrow(() -> new ReviewConflictException("Purchase was not found"));
        if (sellerOrder.getStatus() == OrderStatus.CANCELLED) {
            throw new ReviewConflictException("Cancelled purchases cannot be disputed");
        }
        disputeRepository.save(new Dispute(
                sellerOrder, userRepository.getReferenceById(buyerId), request.reason().trim()));
    }

    @Transactional
    public void moderate(UUID moderatorId, UUID reviewId, String status) {
        if (!status.equals("PUBLISHED") && !status.equals("HIDDEN") && !status.equals("REMOVED")) {
            throw new ReviewConflictException("Unsupported review moderation status");
        }
        Review review = reviewRepository.findById(reviewId)
                .orElseThrow(() -> new ReviewConflictException("Review was not found"));
        review.moderate(status, userRepository.getReferenceById(moderatorId));
        auditLogService.record(moderatorId, "REVIEW_MODERATED", "REVIEW", reviewId,
                Map.of("status", status));
    }

    @Transactional
    public void resolveDispute(UUID moderatorId, UUID disputeId, ResolveDisputeRequest request) {
        if (!request.status().equals("RESOLVED") && !request.status().equals("REJECTED")) {
            throw new ReviewConflictException("Dispute status must be RESOLVED or REJECTED");
        }
        Dispute dispute = disputeRepository.findById(disputeId)
                .orElseThrow(() -> new ReviewConflictException("Dispute was not found"));
        if (!dispute.getStatus().equals("OPEN") && !dispute.getStatus().equals("UNDER_REVIEW")) {
            throw new ReviewConflictException("Dispute is already closed");
        }
        dispute.resolve(request.status(), request.resolution().trim(),
                userRepository.getReferenceById(moderatorId));
        auditLogService.record(moderatorId, "DISPUTE_RESOLVED", "DISPUTE", disputeId,
                Map.of("status", request.status()));
    }

    private ReviewResponse toResponse(Review review) {
        return new ReviewResponse(review.getId(), review.getStore().getId(), review.getRating(),
                review.getComment(), review.getCreatedAt());
    }

    public static class ReviewConflictException extends RuntimeException {
        public ReviewConflictException(String message) { super(message); }
    }
}
