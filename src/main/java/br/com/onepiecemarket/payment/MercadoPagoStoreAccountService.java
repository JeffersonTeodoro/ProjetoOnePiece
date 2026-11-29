package br.com.onepiecemarket.payment;

import br.com.onepiecemarket.store.Store;
import br.com.onepiecemarket.store.StoreMemberRole;
import br.com.onepiecemarket.store.StoreMembership;
import br.com.onepiecemarket.store.StoreMembershipRepository;
import br.com.onepiecemarket.store.StoreRepository;
import br.com.onepiecemarket.store.StoreStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.security.MessageDigest;
import java.security.SecureRandom;
import java.time.Instant;
import java.util.Base64;
import java.util.HexFormat;
import java.util.UUID;

import static br.com.onepiecemarket.payment.PaymentExceptions.PaymentConflictException;
import static br.com.onepiecemarket.store.StoreExceptions.StoreAccessDeniedException;
import static br.com.onepiecemarket.store.StoreExceptions.StoreNotFoundException;

@Service
public class MercadoPagoStoreAccountService {

    private final JdbcTemplate jdbcTemplate;
    private final StoreRepository storeRepository;
    private final StoreMembershipRepository membershipRepository;
    private final MercadoPagoClient client;
    private final MercadoPagoTokenCipher cipher;
    private final MercadoPagoProperties properties;
    private final SecureRandom secureRandom = new SecureRandom();

    public MercadoPagoStoreAccountService(
            JdbcTemplate jdbcTemplate,
            StoreRepository storeRepository,
            StoreMembershipRepository membershipRepository,
            MercadoPagoClient client,
            MercadoPagoTokenCipher cipher,
            MercadoPagoProperties properties) {
        this.jdbcTemplate = jdbcTemplate;
        this.storeRepository = storeRepository;
        this.membershipRepository = membershipRepository;
        this.client = client;
        this.cipher = cipher;
        this.properties = properties;
    }

    @Transactional
    public AuthorizationResponse beginConnection(UUID userId, UUID storeId) {
        requireStoreAdmin(userId, storeId);
        Store store = storeRepository.findById(storeId).orElseThrow(StoreNotFoundException::new);
        if (store.getStatus() != StoreStatus.APPROVED
                || !properties.oauthConfigured()
                || !properties.endpointsConfigured()) {
            throw new PaymentConflictException(
                    "Store approval and Mercado Pago HTTPS configuration are required");
        }
        cipher.validateConfiguration();
        byte[] bytes = new byte[32];
        secureRandom.nextBytes(bytes);
        String state = Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
        jdbcTemplate.update(
                "INSERT INTO onepiece_market.mercadopago_oauth_states "
                        + "(id, store_id, user_id, state_hash, expires_at) "
                        + "VALUES (?, ?, ?, ?, CURRENT_TIMESTAMP + INTERVAL '10 minutes')",
                UUID.randomUUID(), storeId, userId, sha256(state));
        return new AuthorizationResponse(client.authorizationUrl(state));
    }

    @Transactional
    public ConnectionResponse completeConnection(String code, String state) {
        if (code == null || code.isBlank() || code.length() > 2000
                || state == null || state.length() > 200) {
            throw new PaymentConflictException("Mercado Pago authorization response is invalid");
        }
        var states = jdbcTemplate.query(
                "SELECT id, store_id FROM onepiece_market.mercadopago_oauth_states "
                        + "WHERE state_hash = ? AND consumed_at IS NULL AND expires_at > CURRENT_TIMESTAMP "
                        + "FOR UPDATE",
                (row, index) -> new OAuthState(
                        row.getObject("id", UUID.class),
                        row.getObject("store_id", UUID.class)),
                sha256(state));
        if (states.isEmpty()) {
            throw new PaymentConflictException("Mercado Pago authorization state is invalid or expired");
        }
        OAuthState oauthState = states.getFirst();
        jdbcTemplate.update(
                "UPDATE onepiece_market.mercadopago_oauth_states SET consumed_at = CURRENT_TIMESTAMP WHERE id = ?",
                oauthState.id());

        MercadoPagoClient.OAuthToken token = client.exchangeCode(code);
        if (token.userId().length() > 100) {
            throw new PaymentConflictException("Mercado Pago returned an invalid account identifier");
        }
        jdbcTemplate.update(
                "INSERT INTO onepiece_market.mercadopago_store_accounts "
                        + "(store_id, provider_user_id, access_token_encrypted, refresh_token_encrypted, "
                        + "expires_at, scope, connected_at, updated_at) VALUES (?, ?, ?, ?, ?, ?, "
                        + "CURRENT_TIMESTAMP, CURRENT_TIMESTAMP) "
                        + "ON CONFLICT (store_id) DO UPDATE SET provider_user_id = EXCLUDED.provider_user_id, "
                        + "access_token_encrypted = EXCLUDED.access_token_encrypted, "
                        + "refresh_token_encrypted = EXCLUDED.refresh_token_encrypted, "
                        + "expires_at = EXCLUDED.expires_at, scope = EXCLUDED.scope, "
                        + "connected_at = CURRENT_TIMESTAMP, updated_at = CURRENT_TIMESTAMP",
                oauthState.storeId(),
                token.userId(),
                cipher.encrypt(token.accessToken()),
                cipher.encrypt(token.refreshToken()),
                Instant.now().plusSeconds(token.expiresIn()),
                token.scope());
        return new ConnectionResponse(oauthState.storeId(), token.userId(), true);
    }

    @Transactional(readOnly = true)
    public ConnectionResponse connectionStatus(UUID userId, UUID storeId) {
        requireStoreAdmin(userId, storeId);
        var accounts = jdbcTemplate.query(
                "SELECT provider_user_id FROM onepiece_market.mercadopago_store_accounts WHERE store_id = ?",
                (row, index) -> row.getString("provider_user_id"),
                storeId);
        return accounts.isEmpty()
                ? new ConnectionResponse(storeId, null, false)
                : new ConnectionResponse(storeId, accounts.getFirst(), true);
    }

    @Transactional
    public String accessToken(UUID storeId) {
        var accounts = jdbcTemplate.query(
                "SELECT access_token_encrypted, refresh_token_encrypted, expires_at "
                        + "FROM onepiece_market.mercadopago_store_accounts WHERE store_id = ? FOR UPDATE",
                (row, index) -> new AccountTokens(
                        row.getString("access_token_encrypted"),
                        row.getString("refresh_token_encrypted"),
                        row.getTimestamp("expires_at").toInstant()),
                storeId);
        if (accounts.isEmpty()) {
            throw new PaymentConflictException("Store is not connected to Mercado Pago");
        }
        return validAccessToken(accounts.getFirst(), storeId);
    }

    @Transactional
    public String accessTokenByProviderUserId(String providerUserId) {
        var accounts = jdbcTemplate.query(
                "SELECT store_id, access_token_encrypted, refresh_token_encrypted, expires_at "
                        + "FROM onepiece_market.mercadopago_store_accounts WHERE provider_user_id = ? FOR UPDATE",
                (row, index) -> new AccountTokens(
                        row.getString("access_token_encrypted"),
                        row.getString("refresh_token_encrypted"),
                        row.getTimestamp("expires_at").toInstant(),
                        row.getObject("store_id", UUID.class)),
                providerUserId);
        if (accounts.isEmpty()) {
            throw new PaymentConflictException("Mercado Pago account is not connected to a store");
        }
        AccountTokens account = accounts.getFirst();
        return validAccessToken(account, account.storeId());
    }

    private String validAccessToken(AccountTokens account, UUID storeId) {
        if (account.expiresAt().isAfter(Instant.now().plusSeconds(120))) {
            return cipher.decrypt(account.accessToken());
        }
        MercadoPagoClient.OAuthToken refreshed = client.refreshToken(cipher.decrypt(account.refreshToken()));
        jdbcTemplate.update(
                "UPDATE onepiece_market.mercadopago_store_accounts SET provider_user_id = ?, "
                        + "access_token_encrypted = ?, refresh_token_encrypted = ?, expires_at = ?, "
                        + "scope = ?, updated_at = CURRENT_TIMESTAMP WHERE store_id = ?",
                refreshed.userId(),
                cipher.encrypt(refreshed.accessToken()),
                cipher.encrypt(refreshed.refreshToken()),
                Instant.now().plusSeconds(refreshed.expiresIn()),
                refreshed.scope(),
                storeId);
        return refreshed.accessToken();
    }

    private StoreMembership requireStoreAdmin(UUID userId, UUID storeId) {
        StoreMembership membership = membershipRepository.findMembership(storeId, userId)
                .orElseThrow(StoreAccessDeniedException::new);
        if (membership.getRole() != StoreMemberRole.OWNER
                && membership.getRole() != StoreMemberRole.ADMIN) {
            throw new StoreAccessDeniedException();
        }
        return membership;
    }

    private static String sha256(String value) {
        try {
            return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256")
                    .digest(value.getBytes(java.nio.charset.StandardCharsets.UTF_8)));
        } catch (java.security.NoSuchAlgorithmException exception) {
            throw new IllegalStateException("SHA-256 is not available", exception);
        }
    }

    private record OAuthState(UUID id, UUID storeId) { }
    private record AccountTokens(String accessToken, String refreshToken, Instant expiresAt, UUID storeId) {
        private AccountTokens(String accessToken, String refreshToken, Instant expiresAt) {
            this(accessToken, refreshToken, expiresAt, null);
        }
    }

    public record AuthorizationResponse(String authorizationUrl) { }
    public record ConnectionResponse(UUID storeId, String providerUserId, boolean connected) { }
}
