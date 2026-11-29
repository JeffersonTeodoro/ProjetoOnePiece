package br.com.onepiecemarket.review;

import br.com.onepiecemarket.order.Order;
import br.com.onepiecemarket.order.OrderStatus;
import br.com.onepiecemarket.order.SellerOrder;
import br.com.onepiecemarket.order.SellerOrderRepository;
import br.com.onepiecemarket.admin.AuditLogService;
import br.com.onepiecemarket.user.UserRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;
import java.util.UUID;

import static br.com.onepiecemarket.review.ReviewDtos.CreateReviewRequest;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ReviewServiceTest {

    @Mock private ReviewRepository reviewRepository;
    @Mock private DisputeRepository disputeRepository;
    @Mock private SellerOrderRepository sellerOrderRepository;
    @Mock private UserRepository userRepository;
    @Mock private AuditLogService auditLogService;

    @Test
    void rejectsReviewsForOrdersThatAreNotCompleted() {
        UUID buyerId = UUID.randomUUID();
        UUID sellerOrderId = UUID.randomUUID();
        Order order = mock(Order.class);
        SellerOrder sellerOrder = mock(SellerOrder.class);
        when(sellerOrder.getOrder()).thenReturn(order);
        when(order.getBuyerId()).thenReturn(buyerId);
        when(sellerOrder.getStatus()).thenReturn(OrderStatus.PAID);
        when(sellerOrderRepository.findByIdForUpdate(sellerOrderId)).thenReturn(Optional.of(sellerOrder));

        ReviewService service = new ReviewService(
                reviewRepository, disputeRepository, sellerOrderRepository, userRepository, auditLogService);

        assertThatThrownBy(() -> service.createReview(
                buyerId, new CreateReviewRequest(sellerOrderId, 5, "Great")))
                .isInstanceOf(ReviewService.ReviewConflictException.class)
                .hasMessage("Only completed purchases may be reviewed once");
    }
}
