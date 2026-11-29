package br.com.onepiecemarket.user;

import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface AddressRepository extends JpaRepository<Address, UUID> {

    List<Address> findByUser_IdOrderByDefaultAddressDescCreatedAtDesc(UUID userId);

    Optional<Address> findByIdAndUser_Id(UUID id, UUID userId);

    @Modifying
    @Query("update Address address set address.defaultAddress = false where address.user.id = :userId")
    int clearDefaultForUser(@Param("userId") UUID userId);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select address from Address address where address.user.id = :userId and address.id = :addressId")
    Optional<Address> findOwnedForUpdate(@Param("userId") UUID userId, @Param("addressId") UUID addressId);
}
