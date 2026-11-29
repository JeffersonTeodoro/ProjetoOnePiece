package br.com.onepiecemarket.order;

import br.com.onepiecemarket.auth.MarketplaceUserDetails;
import br.com.onepiecemarket.order.CheckoutDtos.CheckoutRequest;
import br.com.onepiecemarket.order.CheckoutDtos.OrderResponse;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

@RestController
public class OrderController {

    private final CheckoutService checkoutService;

    public OrderController(CheckoutService checkoutService) {
        this.checkoutService = checkoutService;
    }

    @PostMapping("/api/v1/checkout")
    @ResponseStatus(HttpStatus.CREATED)
    public OrderResponse checkout(
            @AuthenticationPrincipal MarketplaceUserDetails principal,
            @Valid @RequestBody CheckoutRequest request) {
        return checkoutService.checkout(principal.getUserId(), request);
    }

    @GetMapping("/api/v1/orders/me")
    public Page<OrderResponse> myOrders(
            @AuthenticationPrincipal MarketplaceUserDetails principal,
            @Min(0) @RequestParam(defaultValue = "0") int page,
            @Min(1) @Max(100) @RequestParam(defaultValue = "20") int size) {
        return checkoutService.listOrders(
                principal.getUserId(), PageRequest.of(page, Math.min(size, 100), Sort.by(Sort.Direction.DESC, "createdAt")));
    }

    @GetMapping("/api/v1/seller/orders")
    public Page<CheckoutDtos.SellerOrderResponse> sellerOrders(
            @AuthenticationPrincipal MarketplaceUserDetails principal,
            @Min(0) @RequestParam(defaultValue = "0") int page,
            @Min(1) @Max(100) @RequestParam(defaultValue = "20") int size) {
        return checkoutService.listSellerOrders(
                principal.getUserId(),
                PageRequest.of(page, size, Sort.by(Sort.Direction.DESC, "createdAt")));
    }

    @GetMapping("/api/v1/orders/{id}")
    public OrderResponse getOrder(
            @AuthenticationPrincipal MarketplaceUserDetails principal,
            @PathVariable UUID id) {
        return checkoutService.getOrder(principal.getUserId(), id);
    }

    @PostMapping("/api/v1/orders/{id}/cancel")
    public OrderResponse cancel(
            @AuthenticationPrincipal MarketplaceUserDetails principal,
            @PathVariable UUID id) {
        return checkoutService.cancelPendingOrder(principal.getUserId(), id);
    }
}
