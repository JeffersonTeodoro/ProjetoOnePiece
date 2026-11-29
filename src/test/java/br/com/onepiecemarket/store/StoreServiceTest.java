package br.com.onepiecemarket.store;

import br.com.onepiecemarket.seller.SellerProfile;
import br.com.onepiecemarket.seller.SellerProfileRepository;
import br.com.onepiecemarket.seller.SellerStatus;
import br.com.onepiecemarket.seller.SellerType;
import br.com.onepiecemarket.store.StoreDtos.CreateStoreRequest;
import br.com.onepiecemarket.store.StoreDtos.UpdateStoreRequest;
import br.com.onepiecemarket.user.Role;
import br.com.onepiecemarket.user.User;
import br.com.onepiecemarket.user.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;
import java.util.UUID;

import static br.com.onepiecemarket.store.StoreExceptions.StoreAccessDeniedException;
import static br.com.onepiecemarket.store.StoreExceptions.StoreConflictException;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class StoreServiceTest {

    @Mock
    private StoreRepository storeRepository;

    @Mock
    private StoreMembershipRepository membershipRepository;

    @Mock
    private StoreAddressRepository addressRepository;

    @Mock
    private StoreSettingsRepository settingsRepository;

    @Mock
    private SellerProfileRepository sellerProfileRepository;

    @Mock
    private UserRepository userRepository;

    private StoreService storeService;

    @BeforeEach
    void setUp() {
        storeService = new StoreService(
                storeRepository,
                membershipRepository,
                addressRepository,
                settingsRepository,
                sellerProfileRepository,
                userRepository);
    }

    @Test
    void createsPendingStoreAndAddsOnlyAuthenticatedUserAsOwner() {
        UUID userId = UUID.randomUUID();
        User user = new User("owner@example.com", "hash", "Monkey", "D. Luffy");
        SellerProfile sellerProfile = new SellerProfile(user, SellerType.INDIVIDUAL, "Luffy Cards", null);
        when(userRepository.findById(userId)).thenReturn(Optional.of(user));
        when(storeRepository.existsBySlug("luffy-cards")).thenReturn(false);
        when(sellerProfileRepository.findByUser_Id(userId)).thenReturn(Optional.of(sellerProfile));
        when(storeRepository.saveAndFlush(any(Store.class))).thenAnswer(invocation -> invocation.getArgument(0));
        when(addressRepository.findById(any())).thenReturn(Optional.empty());
        when(settingsRepository.findById(any())).thenReturn(Optional.empty());

        var response = storeService.createStore(
                userId,
                new CreateStoreRequest(
                        SellerType.INDIVIDUAL,
                        "Luffy Cards",
                        null,
                        "Luffy Cards",
                        "luffy-cards",
                        "Cards for collectors",
                        null,
                        null,
                        null));

        assertThat(response.status()).isEqualTo(StoreStatus.PENDING);
        assertThat(response.sellerStatus()).isEqualTo(SellerStatus.PENDING);
        assertThat(response.sellerType()).isEqualTo(SellerType.INDIVIDUAL);
        assertThat(user.getRoles()).contains(Role.SELLER);
        verify(membershipRepository).save(any(StoreMembership.class));
        verify(settingsRepository).save(any(StoreSettings.class));
    }

    @Test
    void storeUpdateCannotBeAuthorizedByKnowingAnotherStoresId() {
        UUID attackerId = UUID.randomUUID();
        UUID storeId = UUID.randomUUID();
        when(membershipRepository.findMembership(storeId, attackerId)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> storeService.updateStore(
                attackerId,
                storeId,
                new UpdateStoreRequest("Hijacked", "Changed", null, null, null)))
                .isInstanceOf(StoreAccessDeniedException.class);

        verify(storeRepository, never()).findById(storeId);
    }

    @Test
    void managerCannotChangeStoreConfiguration() {
        UUID managerId = UUID.randomUUID();
        UUID storeId = UUID.randomUUID();
        User manager = new User("manager@example.com", "hash", "Nami", "Navigator");
        Store store = new Store(
                new SellerProfile(manager, SellerType.BUSINESS, "Business", "Business Ltd."),
                "Store",
                "store",
                null);
        when(membershipRepository.findMembership(storeId, managerId))
                .thenReturn(Optional.of(new StoreMembership(store, manager, StoreMemberRole.MANAGER)));

        assertThatThrownBy(() -> storeService.updateStore(
                managerId,
                storeId,
                new UpdateStoreRequest("Changed", null, null, null, null)))
                .isInstanceOf(StoreAccessDeniedException.class);

        verify(storeRepository, never()).findById(storeId);
    }

    @Test
    void businessSellerMustProvideLegalName() {
        assertThatThrownBy(() -> storeService.createStore(
                UUID.randomUUID(),
                new CreateStoreRequest(
                        SellerType.BUSINESS,
                        "Business",
                        null,
                        "Business Store",
                        "business-store",
                        null,
                        null,
                        null,
                        null)))
                .isInstanceOf(StoreConflictException.class)
                .hasMessageContaining("Legal name");

        verify(userRepository, never()).findById(any());
    }

    @Test
    void publicSlugCannotBeUsedToImpersonateTheAuthenticatedStoresRoute() {
        UUID userId = UUID.randomUUID();

        assertThatThrownBy(() -> storeService.createStore(
                userId,
                new CreateStoreRequest(
                        SellerType.INDIVIDUAL,
                        "Luffy",
                        null,
                        "Luffy",
                        "me",
                        null,
                        null,
                        null,
                        null)))
                .isInstanceOf(StoreConflictException.class)
                .hasMessageContaining("reserved");
    }

    @Test
    void updatesExistingAddressInsteadOfInsertingDuplicateStoreAddress() {
        UUID ownerId = UUID.randomUUID();
        User owner = new User("owner@example.com", "hash", "Monkey", "D. Luffy");
        Store store = new Store(
                new SellerProfile(owner, SellerType.INDIVIDUAL, "Luffy Cards", null),
                "Luffy Cards",
                "luffy-cards",
                null);
        StoreAddress address = new StoreAddress(
                store, "Old Street", "1", null, "Old District",
                "Old City", "Old State", "00000", "BR");
        StoreSettings settings = new StoreSettings(store);
        when(membershipRepository.findMembership(store.getId(), ownerId))
                .thenReturn(Optional.of(new StoreMembership(store, owner, StoreMemberRole.OWNER)));
        when(storeRepository.findById(store.getId())).thenReturn(Optional.of(store));
        when(addressRepository.findById(store.getId())).thenReturn(Optional.of(address));
        when(settingsRepository.findById(store.getId())).thenReturn(Optional.of(settings));

        storeService.updateStore(
                ownerId,
                store.getId(),
                new UpdateStoreRequest(
                        "Luffy Cards",
                        null,
                        new br.com.onepiecemarket.store.StoreDtos.AddressRequest(
                                "New Street", "2", null, "New District",
                                "New City", "New State", "11111", "br"),
                        null,
                        null));

        assertThat(address.getStreet()).isEqualTo("New Street");
        assertThat(address.getCity()).isEqualTo("New City");
        assertThat(address.getCountryCode()).isEqualTo("BR");
        verify(addressRepository, never()).save(any(StoreAddress.class));
    }

    @Test
    void publicStoreProjectionExposesRegionButNotTheFullStreetAddress() {
        User owner = new User("owner@example.com", "hash", "Monkey", "D. Luffy");
        Store store = new Store(
                new SellerProfile(owner, SellerType.BUSINESS, "Cards", "Cards Ltd."),
                "Cards",
                "cards",
                "Collectible cards");
        StoreAddress address = new StoreAddress(
                store, "Private Street", "123", null, "District",
                "São Paulo", "SP", "01000-000", "BR");
        when(storeRepository.findBySlugAndStatusAndSellerProfile_Status(
                "cards", StoreStatus.APPROVED, SellerStatus.APPROVED))
                .thenReturn(Optional.of(store));
        when(addressRepository.findById(store.getId())).thenReturn(Optional.of(address));
        when(settingsRepository.findById(store.getId())).thenReturn(Optional.empty());

        var response = storeService.getPublicStore("cards");

        assertThat(response.city()).isEqualTo("São Paulo");
        assertThat(response.state()).isEqualTo("SP");
        assertThat(response.name()).isEqualTo("Cards");
    }
}
