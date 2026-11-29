package br.com.onepiecemarket.auth;

import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;
import java.util.UUID;

public interface EmailActionTokenRepository extends JpaRepository<EmailActionToken, UUID> {

    @Modifying
    @Query("update EmailActionToken token set token.usedAt = CURRENT_TIMESTAMP "
            + "where token.user.id = :userId and token.action = :action and token.usedAt is null")
    int invalidateUnused(
            @Param("userId") UUID userId,
            @Param("action") EmailActionToken.Action action);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select token from EmailActionToken token join fetch token.user "
            + "where token.tokenHash = :tokenHash")
    Optional<EmailActionToken> findByHashForUpdate(@Param("tokenHash") String tokenHash);
}
