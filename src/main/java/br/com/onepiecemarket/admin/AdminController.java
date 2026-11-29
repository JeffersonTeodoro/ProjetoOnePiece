package br.com.onepiecemarket.admin;

import br.com.onepiecemarket.auth.MarketplaceUserDetails;
import br.com.onepiecemarket.admin.AdminDtos.CommissionRequest;
import br.com.onepiecemarket.admin.AdminDtos.ListingModerationRequest;
import br.com.onepiecemarket.admin.AdminDtos.StatusRequest;
import br.com.onepiecemarket.admin.AdminDtos.UserStatusRequest;
import jakarta.validation.Valid;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/admin")
@PreAuthorize("hasAnyRole('ADMIN', 'SUPER_ADMIN')")
public class AdminController {

    private final AdminService adminService;

    public AdminController(AdminService adminService) {
        this.adminService = adminService;
    }

    @GetMapping("/users")
    public Page<AdminDtos.AdminUserResponse> users(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        return adminService.users(PageRequest.of(page, Math.min(size, 100), Sort.by("createdAt").descending()));
    }

    @PutMapping("/users/{id}/status")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void setUserEnabled(
            @AuthenticationPrincipal MarketplaceUserDetails principal,
            @PathVariable UUID id,
            @Valid @RequestBody UserStatusRequest request) {
        adminService.setUserEnabled(principal.getUserId(), id, request.enabled());
    }

    @PutMapping("/stores/{id}/status")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void setStoreStatus(
            @AuthenticationPrincipal MarketplaceUserDetails principal,
            @PathVariable UUID id,
            @Valid @RequestBody StatusRequest request) {
        adminService.updateStoreStatus(principal.getUserId(), id, request);
    }

    @PutMapping("/listings/{id}/moderation")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void moderateListing(
            @AuthenticationPrincipal MarketplaceUserDetails principal,
            @PathVariable UUID id,
            @Valid @RequestBody ListingModerationRequest request) {
        adminService.moderateListing(principal.getUserId(), id, request.status());
    }

    @GetMapping("/settings/commission")
    public BigDecimal commission() {
        return adminService.getCommission();
    }

    @PutMapping("/settings/commission")
    public BigDecimal updateCommission(
            @AuthenticationPrincipal MarketplaceUserDetails principal,
            @Valid @RequestBody CommissionRequest request) {
        return adminService.setCommission(principal.getUserId(), request.percent());
    }

    @GetMapping("/api-usage")
    public List<AdminDtos.ApiUsageResponse> apiUsage() {
        return adminService.apiUsage();
    }
}
