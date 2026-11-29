package br.com.onepiecemarket.listing;

import br.com.onepiecemarket.catalog.CardPrintingRepository;
import br.com.onepiecemarket.store.StoreMembershipRepository;
import br.com.onepiecemarket.store.StoreRepository;
import br.com.onepiecemarket.user.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.PageRequest;

import java.util.Optional;
import java.util.UUID;

import static br.com.onepiecemarket.store.StoreExceptions.StoreAccessDeniedException;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ListingServiceTest {

    @Mock private ListingRepository listingRepository;
    @Mock private InventoryRepository inventoryRepository;
    @Mock private ListingImageRepository imageRepository;
    @Mock private ListingStatusHistoryRepository historyRepository;
    @Mock private StoreRepository storeRepository;
    @Mock private StoreMembershipRepository membershipRepository;
    @Mock private CardPrintingRepository printingRepository;
    @Mock private UserRepository userRepository;

    private ListingService listingService;

    @BeforeEach
    void setUp() {
        listingService = new ListingService(
                listingRepository,
                inventoryRepository,
                imageRepository,
                historyRepository,
                storeRepository,
                membershipRepository,
                printingRepository,
                userRepository);
    }

    @Test
    void sellerCannotReadInventoryBySupplyingAnotherStoresId() {
        UUID userId = UUID.randomUUID();
        UUID storeId = UUID.randomUUID();
        when(membershipRepository.findMembership(storeId, userId)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> listingService.searchForStore(userId, storeId, PageRequest.of(0, 50)))
                .isInstanceOf(StoreAccessDeniedException.class);

        verify(listingRepository, never()).findByStore_IdOrderByCreatedAtDesc(any(), any());
    }
}
