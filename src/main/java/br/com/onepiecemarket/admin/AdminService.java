package br.com.onepiecemarket.admin;

import br.com.onepiecemarket.config.MarketplaceSettingsRepository;
import br.com.onepiecemarket.listing.InventoryRepository;
import br.com.onepiecemarket.listing.Listing;
import br.com.onepiecemarket.listing.ListingRepository;
import br.com.onepiecemarket.listing.ListingStatus;
import br.com.onepiecemarket.listing.ListingStatusHistory;
import br.com.onepiecemarket.listing.ListingStatusHistoryRepository;
import br.com.onepiecemarket.seller.SellerStatus;
import br.com.onepiecemarket.store.Store;
import br.com.onepiecemarket.store.StoreRepository;
import br.com.onepiecemarket.store.StoreStatus;
import br.com.onepiecemarket.user.UserRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.Map;
import java.util.UUID;

import static br.com.onepiecemarket.admin.AdminDtos.*;

@Service
public class AdminService {

    private final UserRepository userRepository;
    private final StoreRepository storeRepository;
    private final MarketplaceSettingsRepository settingsRepository;
    private final AuditLogService auditLogService;
    private final JdbcTemplate jdbcTemplate;
    private final ListingRepository listingRepository;
    private final ListingStatusHistoryRepository listingHistoryRepository;
    private final InventoryRepository inventoryRepository;

    public AdminService(
            UserRepository userRepository,
            StoreRepository storeRepository,
            MarketplaceSettingsRepository settingsRepository,
            AuditLogService auditLogService,
            JdbcTemplate jdbcTemplate,
            ListingRepository listingRepository,
            ListingStatusHistoryRepository listingHistoryRepository,
            InventoryRepository inventoryRepository) {
        this.userRepository = userRepository;
        this.storeRepository = storeRepository;
        this.settingsRepository = settingsRepository;
        this.auditLogService = auditLogService;
        this.jdbcTemplate = jdbcTemplate;
        this.listingRepository = listingRepository;
        this.listingHistoryRepository = listingHistoryRepository;
        this.inventoryRepository = inventoryRepository;
    }

    @Transactional(readOnly = true)
    public Page<AdminUserResponse> users(Pageable pageable) {
        return userRepository.findAll(pageable).map(user -> new AdminUserResponse(
                user.getId(), user.getEmail(), user.getFirstName(), user.getLastName(), user.isEnabled()));
    }

    @Transactional
    public void setUserEnabled(UUID adminId, UUID targetId, boolean enabled) {
        var target = userRepository.findByIdForUpdate(targetId)
                .orElseThrow(() -> new AdminNotFoundException("User was not found"));
        target.setEnabled(enabled);
        if (!enabled) {
            jdbcTemplate.update(
                    "UPDATE onepiece_market.refresh_tokens SET revoked_at = CURRENT_TIMESTAMP "
                            + "WHERE user_id = ? AND revoked_at IS NULL",
                    targetId);
        }
        auditLogService.record(adminId, enabled ? "USER_ENABLED" : "USER_SUSPENDED",
                "USER", targetId, Map.of("enabled", enabled));
    }

    @Transactional
    public void updateStoreStatus(UUID adminId, UUID storeId, StatusRequest request) {
        Store store = storeRepository.findById(storeId)
                .orElseThrow(() -> new AdminNotFoundException("Store was not found"));
        store.changeStatus(request.status());
        SellerStatus sellerStatus = request.sellerStatus();
        if (sellerStatus != null) {
            store.getSellerProfile().changeStatus(sellerStatus);
        } else if (request.status() == StoreStatus.APPROVED) {
            store.getSellerProfile().changeStatus(SellerStatus.APPROVED);
        }
        auditLogService.record(
                adminId,
                "STORE_STATUS_CHANGED",
                "STORE",
                storeId,
                Map.of("storeStatus", request.status().name(),
                        "sellerStatus", store.getSellerProfile().getStatus().name()));
    }

    @Transactional
    public BigDecimal setCommission(UUID adminId, BigDecimal percent) {
        settingsRepository.setDefaultCommissionPercent(percent);
        auditLogService.record(adminId, "DEFAULT_COMMISSION_CHANGED", "MARKETPLACE_SETTING", null,
                Map.of("percent", percent));
        return settingsRepository.getDefaultCommissionPercent();
    }

    @Transactional(readOnly = true)
    public BigDecimal getCommission() {
        return settingsRepository.getDefaultCommissionPercent();
    }

    @Transactional
    public void moderateListing(UUID adminId, UUID listingId, ListingStatus status) {
        if (status != ListingStatus.PAUSED && status != ListingStatus.REMOVED) {
            throw new AdminOperationConflictException(
                    "Administrative moderation may only pause or remove a listing");
        }
        Listing listing = listingRepository.findDetails(listingId)
                .orElseThrow(() -> new AdminNotFoundException("Listing was not found"));
        if (status == ListingStatus.REMOVED
                && inventoryRepository.findByListingIdForUpdate(listingId)
                .orElseThrow(() -> new IllegalStateException("Listing inventory is missing"))
                .getReserved() > 0) {
            throw new AdminOperationConflictException("A listing with reserved stock cannot be removed");
        }
        ListingStatus oldStatus = listing.getStatus();
        listing.changeStatus(status);
        listingHistoryRepository.save(new ListingStatusHistory(
                listing, oldStatus, status, userRepository.getReferenceById(adminId)));
        auditLogService.record(adminId, "LISTING_MODERATED", "LISTING", listingId,
                Map.of("oldStatus", oldStatus.name(), "newStatus", status.name()));
    }

    @Transactional(readOnly = true)
    public java.util.List<ApiUsageResponse> apiUsage() {
        return jdbcTemplate.query(
                "SELECT provider, operation, COUNT(*) AS requests, "
                        + "COUNT(*) FILTER (WHERE NOT success) AS failures, "
                        + "COALESCE(SUM(charged_credits), 0) AS credits, "
                        + "MAX(requested_at) AS last_request_at "
                        + "FROM onepiece_market.api_usage GROUP BY provider, operation "
                        + "ORDER BY last_request_at DESC",
                (rs, rowNum) -> new ApiUsageResponse(
                        rs.getString("provider"),
                        rs.getString("operation"),
                        rs.getLong("requests"),
                        rs.getLong("failures"),
                        rs.getLong("credits"),
                        rs.getTimestamp("last_request_at") == null
                                ? null : rs.getTimestamp("last_request_at").toInstant().toString()));
    }

    public static class AdminNotFoundException extends RuntimeException {
        public AdminNotFoundException(String message) { super(message); }
    }

    public static class AdminOperationConflictException extends RuntimeException {
        public AdminOperationConflictException(String message) { super(message); }
    }
}
