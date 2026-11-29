package br.com.onepiecemarket.subscription;

import br.com.onepiecemarket.auth.MarketplaceUserDetails;
import br.com.onepiecemarket.subscription.PlanDtos.PlanRequest;
import br.com.onepiecemarket.subscription.PlanDtos.PlanResponse;
import br.com.onepiecemarket.subscription.PlanDtos.SubscribeRequest;
import br.com.onepiecemarket.subscription.PlanDtos.SubscriptionResponse;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.UUID;

@RestController
public class PlanController {

    private final SubscriptionService subscriptionService;

    public PlanController(SubscriptionService subscriptionService) {
        this.subscriptionService = subscriptionService;
    }

    @GetMapping("/api/v1/plans")
    public List<PlanResponse> plans() { return subscriptionService.publicPlans(); }

    @PostMapping("/api/v1/admin/plans")
    @PreAuthorize("hasAnyRole('ADMIN', 'SUPER_ADMIN')")
    @ResponseStatus(HttpStatus.CREATED)
    public PlanResponse createPlan(
            @AuthenticationPrincipal MarketplaceUserDetails principal,
            @Valid @RequestBody PlanRequest request) {
        return subscriptionService.createPlan(principal.getUserId(), request);
    }

    @PutMapping("/api/v1/admin/plans/{id}/status")
    @PreAuthorize("hasAnyRole('ADMIN', 'SUPER_ADMIN')")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void setPlanActive(
            @AuthenticationPrincipal MarketplaceUserDetails principal,
            @PathVariable UUID id,
            @RequestParam boolean active) {
        subscriptionService.setPlanActive(principal.getUserId(), id, active);
    }

    @PostMapping("/api/v1/subscriptions")
    @ResponseStatus(HttpStatus.CREATED)
    public SubscriptionResponse subscribe(
            @AuthenticationPrincipal MarketplaceUserDetails principal,
            @Valid @RequestBody SubscribeRequest request) {
        return subscriptionService.subscribe(principal.getUserId(), request);
    }

    @GetMapping("/api/v1/subscriptions/me")
    public List<SubscriptionResponse> mySubscriptions(
            @AuthenticationPrincipal MarketplaceUserDetails principal) {
        return subscriptionService.mySubscriptions(principal.getUserId());
    }
}
