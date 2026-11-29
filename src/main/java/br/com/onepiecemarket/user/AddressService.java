package br.com.onepiecemarket.user;

import br.com.onepiecemarket.user.AddressDtos.AddressRequest;
import br.com.onepiecemarket.user.AddressDtos.AddressResponse;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Locale;
import java.util.UUID;

@Service
public class AddressService {

    private final AddressRepository addressRepository;
    private final UserRepository userRepository;

    public AddressService(AddressRepository addressRepository, UserRepository userRepository) {
        this.addressRepository = addressRepository;
        this.userRepository = userRepository;
    }

    @Transactional(readOnly = true)
    public List<AddressResponse> list(UUID userId) {
        return addressRepository.findByUser_IdOrderByDefaultAddressDescCreatedAtDesc(userId).stream()
                .map(AddressResponse::from)
                .toList();
    }

    @Transactional
    public AddressResponse create(UUID userId, AddressRequest request) {
        User user = userRepository.findByIdForUpdate(userId).orElseThrow(AddressNotFoundException::new);
        if (request.defaultAddress()) {
            addressRepository.clearDefaultForUser(userId);
        }
        Address address = addressRepository.save(new Address(
                user,
                request.label().trim(),
                request.recipient().trim(),
                request.phone().trim(),
                request.street().trim(),
                request.number().trim(),
                trimToNull(request.complement()),
                request.district().trim(),
                request.city().trim(),
                request.state().trim(),
                request.postalCode().trim(),
                request.countryCode().trim().toUpperCase(Locale.ROOT),
                request.defaultAddress()));
        return AddressResponse.from(address);
    }

    @Transactional
    public AddressResponse update(UUID userId, UUID addressId, AddressRequest request) {
        userRepository.findByIdForUpdate(userId).orElseThrow(AddressNotFoundException::new);
        Address address = addressRepository.findOwnedForUpdate(userId, addressId)
                .orElseThrow(AddressNotFoundException::new);
        if (request.defaultAddress()) {
            addressRepository.clearDefaultForUser(userId);
        }
        address.update(
                request.label().trim(),
                request.recipient().trim(),
                request.phone().trim(),
                request.street().trim(),
                request.number().trim(),
                trimToNull(request.complement()),
                request.district().trim(),
                request.city().trim(),
                request.state().trim(),
                request.postalCode().trim(),
                request.countryCode().trim().toUpperCase(Locale.ROOT),
                request.defaultAddress());
        return AddressResponse.from(address);
    }

    @Transactional
    public void delete(UUID userId, UUID addressId) {
        userRepository.findByIdForUpdate(userId).orElseThrow(AddressNotFoundException::new);
        Address address = addressRepository.findOwnedForUpdate(userId, addressId)
                .orElseThrow(AddressNotFoundException::new);
        if (address.isDefaultAddress()) {
            throw new AddressConflictException("Set another default address before deleting this one");
        }
        addressRepository.delete(address);
    }

    private static String trimToNull(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }

    public static class AddressNotFoundException extends RuntimeException {
        public AddressNotFoundException() { super("Address not found"); }
    }

    public static class AddressConflictException extends RuntimeException {
        public AddressConflictException(String message) { super(message); }
    }
}
