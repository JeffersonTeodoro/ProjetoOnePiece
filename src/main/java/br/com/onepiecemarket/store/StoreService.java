package br.com.onepiecemarket.store;

import br.com.onepiecemarket.seller.SellerProfile;
import br.com.onepiecemarket.seller.SellerProfileRepository;
import br.com.onepiecemarket.seller.SellerStatus;
import br.com.onepiecemarket.seller.SellerType;
import br.com.onepiecemarket.store.StoreDtos.AddMemberRequest;
import br.com.onepiecemarket.store.StoreDtos.AddressRequest;
import br.com.onepiecemarket.store.StoreDtos.AddressResponse;
import br.com.onepiecemarket.store.StoreDtos.CreateStoreRequest;
import br.com.onepiecemarket.store.StoreDtos.MemberListResponse;
import br.com.onepiecemarket.store.StoreDtos.MemberResponse;
import br.com.onepiecemarket.store.StoreDtos.PublicStoreResponse;
import br.com.onepiecemarket.store.StoreDtos.StoreResponse;
import br.com.onepiecemarket.store.StoreDtos.UpdateStoreRequest;
import br.com.onepiecemarket.user.Role;
import br.com.onepiecemarket.user.User;
import br.com.onepiecemarket.user.UserRepository;
import org.hibernate.exception.ConstraintViolationException;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Locale;
import java.util.UUID;

import static br.com.onepiecemarket.store.StoreExceptions.StoreAccessDeniedException;
import static br.com.onepiecemarket.store.StoreExceptions.StoreConflictException;
import static br.com.onepiecemarket.store.StoreExceptions.StoreMemberNotFoundException;
import static br.com.onepiecemarket.store.StoreExceptions.StoreNotFoundException;

@Service
public class StoreService {

    private final StoreRepository storeRepository;
    private final StoreMembershipRepository membershipRepository;
    private final StoreAddressRepository addressRepository;
    private final StoreSettingsRepository settingsRepository;
    private final SellerProfileRepository sellerProfileRepository;
    private final UserRepository userRepository;

    public StoreService(
            StoreRepository storeRepository,
            StoreMembershipRepository membershipRepository,
            StoreAddressRepository addressRepository,
            StoreSettingsRepository settingsRepository,
            SellerProfileRepository sellerProfileRepository,
            UserRepository userRepository) {
        this.storeRepository = storeRepository;
        this.membershipRepository = membershipRepository;
        this.addressRepository = addressRepository;
        this.settingsRepository = settingsRepository;
        this.sellerProfileRepository = sellerProfileRepository;
        this.userRepository = userRepository;
    }

    @Transactional
    public StoreResponse createStore(UUID userId, CreateStoreRequest request) {
        validateSellerDetails(request);
        String slug = request.slug().trim().toLowerCase(Locale.ROOT);
        if ("me".equals(slug)) {
            throw new StoreConflictException("The selected slug is reserved");
        }
        if (storeRepository.existsBySlug(slug)) {
            throw new StoreConflictException("A store with this slug already exists");
        }

        User user = userRepository.findById(userId)
                .orElseThrow(StoreMemberNotFoundException::new);
        SellerProfile sellerProfile = sellerProfileRepository.findByUser_Id(userId)
                .map(existing -> {
                    if (existing.getSellerType() != request.sellerType()) {
                        throw new StoreConflictException(
                                "Seller type cannot be changed after profile creation");
                    }
                    return existing;
                })
                .orElseGet(() -> sellerProfileRepository.save(new SellerProfile(
                        user,
                        request.sellerType(),
                        request.displayName().trim(),
                        trimToNull(request.legalName()))));

        user.addRole(Role.SELLER);
        Store store = new Store(
                sellerProfile,
                request.name().trim(),
                slug,
                trimToNull(request.description()));
        try {
            storeRepository.saveAndFlush(store);
        } catch (DataIntegrityViolationException exception) {
            if (hasConstraint(exception, "uk_stores_slug")) {
                throw new StoreConflictException("A store with this slug already exists");
            }
            throw exception;
        }

        membershipRepository.save(new StoreMembership(store, user, StoreMemberRole.OWNER));
        StoreSettings settings = new StoreSettings(store);
        settingsRepository.save(settings);
        if (request.address() != null) {
            addressRepository.save(toAddress(store, request.address()));
        }
        settings.update(trimToNull(request.publicContactEmail()), trimToNull(request.publicContactPhone()));
        return toStoreResponse(store);
    }

    @Transactional(readOnly = true)
    public Page<PublicStoreResponse> listPublicStores(Pageable pageable) {
        return storeRepository.findByStatusAndSellerProfile_Status(
                StoreStatus.APPROVED, SellerStatus.APPROVED, pageable)
                .map(this::toPublicResponse);
    }

    @Transactional(readOnly = true)
    public PublicStoreResponse getPublicStore(String slug) {
        Store store = storeRepository.findBySlugAndStatusAndSellerProfile_Status(
                        slug, StoreStatus.APPROVED, SellerStatus.APPROVED)
                .orElseThrow(StoreNotFoundException::new);
        return toPublicResponse(store);
    }

    @Transactional(readOnly = true)
    public List<StoreResponse> getMyStores(UUID userId) {
        return membershipRepository.findAllStoresForUser(userId).stream()
                .map(StoreMembership::getStore)
                .map(this::toStoreResponse)
                .toList();
    }

    @Transactional
    public StoreResponse updateStore(UUID userId, UUID storeId, UpdateStoreRequest request) {
        StoreMembership membership = requireStoreManager(userId, storeId);
        if (membership.getRole() != StoreMemberRole.OWNER
                && membership.getRole() != StoreMemberRole.ADMIN) {
            throw new StoreAccessDeniedException();
        }
        Store store = storeRepository.findById(storeId).orElseThrow(StoreNotFoundException::new);
        store.update(request.name().trim(), trimToNull(request.description()));
        if (request.address() != null) {
            StoreAddress address = addressRepository.findById(storeId).orElse(null);
            if (address == null) {
                addressRepository.save(toAddress(store, request.address()));
            } else {
                updateAddress(address, request.address());
            }
        }
        StoreSettings settings = settingsRepository.findById(storeId)
                .orElseGet(() -> settingsRepository.save(new StoreSettings(store)));
        settings.update(trimToNull(request.publicContactEmail()), trimToNull(request.publicContactPhone()));
        return toStoreResponse(store);
    }

    @Transactional(readOnly = true)
    public MemberListResponse listMembers(UUID userId, UUID storeId) {
        requireStoreManager(userId, storeId);
        Store store = storeRepository.findById(storeId).orElseThrow(StoreNotFoundException::new);
        List<MemberResponse> members = membershipRepository.findAllMembers(storeId).stream()
                .map(membership -> new MemberResponse(
                        membership.getUser().getId(),
                        membership.getUser().getEmail(),
                        membership.getUser().getFirstName() + " " + membership.getUser().getLastName(),
                        membership.getRole()))
                .toList();
        return new MemberListResponse(store.getId(), members);
    }

    @Transactional
    public MemberResponse addMember(UUID userId, UUID storeId, AddMemberRequest request) {
        requireStoreAdmin(userId, storeId);
        if (request.role() == StoreMemberRole.OWNER) {
            throw new StoreConflictException("Store ownership cannot be assigned through team management");
        }
        String email = request.email().trim().toLowerCase(Locale.ROOT);
        User member = userRepository.findByEmail(email).orElseThrow(StoreMemberNotFoundException::new);
        if (membershipRepository.existsByIdStoreIdAndIdUserId(storeId, member.getId())) {
            throw new StoreConflictException("User is already a member of this store");
        }
        Store store = storeRepository.findById(storeId).orElseThrow(StoreNotFoundException::new);
        membershipRepository.save(new StoreMembership(store, member, request.role()));
        return new MemberResponse(
                member.getId(),
                member.getEmail(),
                member.getFirstName() + " " + member.getLastName(),
                request.role());
    }

    @Transactional
    public void removeMember(UUID userId, UUID storeId, UUID memberId) {
        requireStoreAdmin(userId, storeId);
        StoreMembership membership = membershipRepository.findMembership(storeId, memberId)
                .orElseThrow(StoreMemberNotFoundException::new);
        if (membership.getRole() == StoreMemberRole.OWNER) {
            throw new StoreConflictException("Store owner cannot be removed from the store");
        }
        membershipRepository.delete(membership);
    }

    private StoreMembership requireStoreManager(UUID userId, UUID storeId) {
        StoreMembership membership = membershipRepository.findMembership(storeId, userId)
                .orElseThrow(StoreAccessDeniedException::new);
        if (membership.getRole() == StoreMemberRole.STAFF) {
            throw new StoreAccessDeniedException();
        }
        return membership;
    }

    private StoreMembership requireStoreAdmin(UUID userId, UUID storeId) {
        StoreMembership membership = requireStoreManager(userId, storeId);
        if (membership.getRole() != StoreMemberRole.OWNER
                && membership.getRole() != StoreMemberRole.ADMIN) {
            throw new StoreAccessDeniedException();
        }
        return membership;
    }

    private StoreResponse toStoreResponse(Store store) {
        StoreAddress address = addressRepository.findById(store.getId()).orElse(null);
        StoreSettings settings = settingsRepository.findById(store.getId()).orElse(null);
        return new StoreResponse(
                store.getId(),
                store.getName(),
                store.getSlug(),
                store.getDescription(),
                store.getStatus(),
                store.getSellerProfile().getSellerType(),
                store.getSellerProfile().getStatus(),
                AddressResponse.from(address),
                settings == null ? null : settings.getPublicContactEmail(),
                settings == null ? null : settings.getPublicContactPhone());
    }

    private PublicStoreResponse toPublicResponse(Store store) {
        StoreAddress address = addressRepository.findById(store.getId()).orElse(null);
        StoreSettings settings = settingsRepository.findById(store.getId()).orElse(null);
        return new PublicStoreResponse(
                store.getId(),
                store.getName(),
                store.getSlug(),
                store.getDescription(),
                store.getSellerProfile().getSellerType(),
                address == null ? null : address.getCity(),
                address == null ? null : address.getState(),
                settings == null ? null : settings.getPublicContactEmail(),
                settings == null ? null : settings.getPublicContactPhone());
    }

    private static StoreAddress toAddress(Store store, AddressRequest request) {
        return new StoreAddress(
                store,
                request.street().trim(),
                request.number().trim(),
                trimToNull(request.complement()),
                request.district().trim(),
                request.city().trim(),
                request.state().trim(),
                request.postalCode().trim(),
                request.countryCode().trim().toUpperCase(Locale.ROOT));
    }

    private static void updateAddress(StoreAddress address, AddressRequest request) {
        address.update(
                request.street().trim(),
                request.number().trim(),
                trimToNull(request.complement()),
                request.district().trim(),
                request.city().trim(),
                request.state().trim(),
                request.postalCode().trim(),
                request.countryCode().trim().toUpperCase(Locale.ROOT));
    }

    private static void validateSellerDetails(CreateStoreRequest request) {
        if (request.sellerType() == SellerType.BUSINESS
                && (request.legalName() == null || request.legalName().isBlank())) {
            throw new StoreConflictException("Legal name is required for business sellers");
        }
        if (request.sellerType() == SellerType.INDIVIDUAL
                && request.legalName() != null && !request.legalName().isBlank()) {
            throw new StoreConflictException("Legal name is only accepted for business sellers");
        }
    }

    private static String trimToNull(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        return value.trim();
    }

    private static boolean hasConstraint(DataIntegrityViolationException exception, String constraintName) {
        Throwable cause = exception;
        while (cause != null) {
            if (cause instanceof ConstraintViolationException violation
                    && constraintName.equals(violation.getConstraintName())) {
                return true;
            }
            cause = cause.getCause();
        }
        return false;
    }
}
