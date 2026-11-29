package br.com.onepiecemarket.subscription;

import br.com.onepiecemarket.admin.AuditLogService;
import br.com.onepiecemarket.store.Store;
import br.com.onepiecemarket.store.StoreMembershipRepository;
import br.com.onepiecemarket.store.StoreRepository;
import br.com.onepiecemarket.user.UserRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Map;
import java.util.UUID;

import static br.com.onepiecemarket.subscription.PlanDtos.*;

@Service
public class SubscriptionService {

    private final PlanRepository planRepository;
    private final SubscriptionRepository subscriptionRepository;
    private final StoreRepository storeRepository;
    private final StoreMembershipRepository membershipRepository;
    private final UserRepository userRepository;
    private final AuditLogService auditLogService;

    public SubscriptionService(
            PlanRepository planRepository,
            SubscriptionRepository subscriptionRepository,
            StoreRepository storeRepository,
            StoreMembershipRepository membershipRepository,
            UserRepository userRepository,
            AuditLogService auditLogService) {
        this.planRepository = planRepository;
        this.subscriptionRepository = subscriptionRepository;
        this.storeRepository = storeRepository;
        this.membershipRepository = membershipRepository;
        this.userRepository = userRepository;
        this.auditLogService = auditLogService;
    }

    @Transactional(readOnly = true)
    public List<PlanResponse> publicPlans() {
        return planRepository.findByActiveTrueOrderByPriceAsc().stream()
                .map(SubscriptionService::planResponse)
                .toList();
    }

    @Transactional
    public PlanResponse createPlan(UUID adminId, PlanRequest request) {
        if (request.type() == PlanType.FREE && request.price().signum() != 0) {
            throw new SubscriptionConflictException("Free plans must have a zero price");
        }
        Plan plan = planRepository.save(new Plan(
                request.code().trim(), request.name().trim(), request.type(), request.price(),
                request.commissionPercent(), request.benefits() == null ? Map.of() : request.benefits()));
        auditLogService.record(adminId, "PLAN_CREATED", "PLAN", plan.getId(), Map.of("code", plan.getCode()));
        return planResponse(plan);
    }

    @Transactional
    public void setPlanActive(UUID adminId, UUID planId, boolean active) {
        Plan plan = planRepository.findById(planId)
                .orElseThrow(() -> new SubscriptionConflictException("Plan was not found"));
        plan.setActive(active);
        auditLogService.record(adminId, "PLAN_STATUS_CHANGED", "PLAN", planId, Map.of("active", active));
    }

    @Transactional
    public SubscriptionResponse subscribe(UUID userId, SubscribeRequest request) {
        Plan plan = planRepository.findById(request.planId())
                .filter(Plan::isActive)
                .orElseThrow(() -> new SubscriptionConflictException("Active plan was not found"));
        Store store = null;
        if (plan.getType() == PlanType.STORE) {
            if (request.storeId() == null
                    || !membershipRepository.existsByIdStoreIdAndIdUserId(request.storeId(), userId)) {
                throw new SubscriptionConflictException("An authorized store membership is required");
            }
            store = storeRepository.findById(request.storeId())
                    .orElseThrow(() -> new SubscriptionConflictException("Store was not found"));
        } else if (request.storeId() != null) {
            throw new SubscriptionConflictException("Only store plans can be linked to a store");
        }
        if (plan.getType() != PlanType.FREE) {
            throw new SubscriptionBillingUnavailableException();
        }
        Subscription subscription = subscriptionRepository.save(new Subscription(
                userRepository.getReferenceById(userId), store, plan));
        return new SubscriptionResponse(
                subscription.getId(), plan.getId(), plan.getName(), subscription.getStatus(),
                subscription.getStartsAt(), subscription.getEndsAt());
    }

    @Transactional(readOnly = true)
    public List<SubscriptionResponse> mySubscriptions(UUID userId) {
        return subscriptionRepository.findByUser_IdOrderByCreatedAtDesc(userId).stream()
                .map(subscription -> new SubscriptionResponse(
                        subscription.getId(),
                        subscription.getPlan().getId(),
                        subscription.getPlan().getName(),
                        subscription.getStatus(),
                        subscription.getStartsAt(),
                        subscription.getEndsAt()))
                .toList();
    }

    private static PlanResponse planResponse(Plan plan) {
        return new PlanResponse(
                plan.getId(), plan.getCode(), plan.getName(), plan.getType(), plan.getPrice(),
                plan.getCurrency(), plan.getCommissionPercent(), plan.getBenefits(), plan.isActive());
    }

    public static class SubscriptionConflictException extends RuntimeException {
        public SubscriptionConflictException(String message) { super(message); }
    }

    public static class SubscriptionBillingUnavailableException extends RuntimeException {
        public SubscriptionBillingUnavailableException() {
            super("A billing provider is required for paid subscriptions");
        }
    }
}
