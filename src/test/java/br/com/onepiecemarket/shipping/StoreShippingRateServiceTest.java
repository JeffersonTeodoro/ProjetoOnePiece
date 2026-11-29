package br.com.onepiecemarket.shipping;

import br.com.onepiecemarket.store.Store;
import br.com.onepiecemarket.store.StoreMemberRole;
import br.com.onepiecemarket.store.StoreMembership;
import br.com.onepiecemarket.store.StoreMembershipRepository;
import br.com.onepiecemarket.store.StoreRepository;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.Optional;
import java.util.UUID;

import static br.com.onepiecemarket.shipping.StoreShippingRateDtos.RateRequest;
import static br.com.onepiecemarket.store.StoreExceptions.StoreAccessDeniedException;
import static br.com.onepiecemarket.store.StoreExceptions.StoreConflictException;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class StoreShippingRateServiceTest {

    private final StoreRepository storeRepository = mock(StoreRepository.class);
    private final StoreMembershipRepository membershipRepository = mock(StoreMembershipRepository.class);
    private final StoreShippingRateRepository rateRepository = mock(StoreShippingRateRepository.class);
    private final StoreShippingRateService service = new StoreShippingRateService(
            storeRepository, membershipRepository, rateRepository);

    @Test
    void refusesOverlappingActivePostalCodeRanges() {
        UUID userId = UUID.randomUUID();
        UUID storeId = UUID.randomUUID();
        Store store = mock(Store.class);
        StoreMembership membership = mock(StoreMembership.class);
        when(storeRepository.findByIdForUpdate(storeId)).thenReturn(Optional.of(store));
        when(membershipRepository.findMembership(storeId, userId)).thenReturn(Optional.of(membership));
        when(membership.getRole()).thenReturn(StoreMemberRole.OWNER);
        when(rateRepository.existsActiveOverlap(storeId, "01000000", "02000000", null)).thenReturn(true);

        assertThatThrownBy(() -> service.create(
                userId,
                storeId,
                new RateRequest(
                        "Faixa Sudeste", "01000-000", "02000-000", new BigDecimal("12.50"), null)))
                .isInstanceOf(StoreConflictException.class)
                .hasMessage("Shipping postal-code ranges cannot overlap");
        verify(rateRepository, never()).save(org.mockito.ArgumentMatchers.any());
    }

    @Test
    void onlyStoreOwnersAndAdminsCanManageRates() {
        UUID userId = UUID.randomUUID();
        UUID storeId = UUID.randomUUID();
        Store store = mock(Store.class);
        StoreMembership membership = mock(StoreMembership.class);
        when(storeRepository.findByIdForUpdate(storeId)).thenReturn(Optional.of(store));
        when(membershipRepository.findMembership(storeId, userId)).thenReturn(Optional.of(membership));
        when(membership.getRole()).thenReturn(StoreMemberRole.MANAGER);

        assertThatThrownBy(() -> service.create(
                userId,
                storeId,
                new RateRequest(
                        "Faixa Sudeste", "01000-000", "02000-000", new BigDecimal("12.50"), null)))
                .isInstanceOf(StoreAccessDeniedException.class);
        verify(rateRepository, never()).save(org.mockito.ArgumentMatchers.any());
    }
}
