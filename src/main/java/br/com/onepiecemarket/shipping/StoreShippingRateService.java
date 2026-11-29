package br.com.onepiecemarket.shipping;

import br.com.onepiecemarket.store.Store;
import br.com.onepiecemarket.store.StoreMemberRole;
import br.com.onepiecemarket.store.StoreMembership;
import br.com.onepiecemarket.store.StoreMembershipRepository;
import br.com.onepiecemarket.store.StoreRepository;
import br.com.onepiecemarket.shipping.StoreShippingRateDtos.RateRequest;
import br.com.onepiecemarket.shipping.StoreShippingRateDtos.RateResponse;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

import static br.com.onepiecemarket.store.StoreExceptions.StoreAccessDeniedException;
import static br.com.onepiecemarket.store.StoreExceptions.StoreConflictException;
import static br.com.onepiecemarket.store.StoreExceptions.StoreNotFoundException;

@Service
public class StoreShippingRateService {

    private final StoreRepository storeRepository;
    private final StoreMembershipRepository membershipRepository;
    private final StoreShippingRateRepository rateRepository;

    public StoreShippingRateService(
            StoreRepository storeRepository,
            StoreMembershipRepository membershipRepository,
            StoreShippingRateRepository rateRepository) {
        this.storeRepository = storeRepository;
        this.membershipRepository = membershipRepository;
        this.rateRepository = rateRepository;
    }

    @Transactional(readOnly = true)
    public List<RateResponse> list(UUID userId, UUID storeId) {
        requireAdmin(userId, storeId);
        return rateRepository.findAllByStore_IdOrderByPostalCodeStartAsc(storeId)
                .stream()
                .map(RateResponse::from)
                .toList();
    }

    @Transactional
    public RateResponse create(UUID userId, UUID storeId, RateRequest request) {
        Store store = storeRepository.findByIdForUpdate(storeId)
                .orElseThrow(StoreNotFoundException::new);
        requireAdmin(userId, storeId);
        NormalizedRate normalized = normalize(request);
        ensureNoOverlap(storeId, normalized, null);
        return RateResponse.from(rateRepository.save(new StoreShippingRate(
                store,
                normalized.label(),
                normalized.postalCodeStart(),
                normalized.postalCodeEnd(),
                normalized.amount(),
                normalized.estimatedDeliveryDays())));
    }

    @Transactional
    public RateResponse update(UUID userId, UUID storeId, UUID rateId, RateRequest request) {
        storeRepository.findByIdForUpdate(storeId).orElseThrow(StoreNotFoundException::new);
        requireAdmin(userId, storeId);
        StoreShippingRate rate = rateRepository.findByIdAndStore_Id(rateId, storeId)
                .orElseThrow(StoreNotFoundException::new);
        NormalizedRate normalized = normalize(request);
        ensureNoOverlap(storeId, normalized, rateId);
        rate.update(
                normalized.label(),
                normalized.postalCodeStart(),
                normalized.postalCodeEnd(),
                normalized.amount(),
                normalized.estimatedDeliveryDays());
        return RateResponse.from(rate);
    }

    @Transactional
    public void deactivate(UUID userId, UUID storeId, UUID rateId) {
        storeRepository.findByIdForUpdate(storeId).orElseThrow(StoreNotFoundException::new);
        requireAdmin(userId, storeId);
        StoreShippingRate rate = rateRepository.findByIdAndStore_Id(rateId, storeId)
                .orElseThrow(StoreNotFoundException::new);
        rate.deactivate();
    }

    private void ensureNoOverlap(UUID storeId, NormalizedRate rate, UUID excludedId) {
        if (rateRepository.existsActiveOverlap(
                storeId, rate.postalCodeStart(), rate.postalCodeEnd(), excludedId)) {
            throw new StoreConflictException("Shipping postal-code ranges cannot overlap");
        }
    }

    private static NormalizedRate normalize(RateRequest request) {
        String start = normalizePostalCode(request.postalCodeStart());
        String end = normalizePostalCode(request.postalCodeEnd());
        if (start.compareTo(end) > 0) {
            throw new StoreConflictException("Postal-code range start must not exceed its end");
        }
        return new NormalizedRate(
                request.label().trim(),
                start,
                end,
                request.amount(),
                request.estimatedDeliveryDays());
    }

    private static String normalizePostalCode(String postalCode) {
        return postalCode.replace("-", "");
    }

    private void requireAdmin(UUID userId, UUID storeId) {
        StoreMembership membership = membershipRepository.findMembership(storeId, userId)
                .orElseThrow(StoreAccessDeniedException::new);
        if (membership.getRole() != StoreMemberRole.OWNER
                && membership.getRole() != StoreMemberRole.ADMIN) {
            throw new StoreAccessDeniedException();
        }
    }

    private record NormalizedRate(
            String label,
            String postalCodeStart,
            String postalCodeEnd,
            java.math.BigDecimal amount,
            Integer estimatedDeliveryDays) {
    }
}
