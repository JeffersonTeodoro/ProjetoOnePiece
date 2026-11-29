package br.com.onepiecemarket.auth;

import br.com.onepiecemarket.user.Role;
import br.com.onepiecemarket.user.User;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;

import java.util.Collection;
import java.util.UUID;

public class MarketplaceUserDetails implements UserDetails {

    private final User user;
    private final UUID sessionId;

    public MarketplaceUserDetails(User user, UUID sessionId) {
        this.user = user;
        this.sessionId = sessionId;
    }

    public static MarketplaceUserDetails withoutSession(User user) {
        return new MarketplaceUserDetails(user, null);
    }

    public UUID getUserId() {
        return user.getId();
    }

    public UUID getSessionId() {
        return sessionId;
    }

    public User getUser() {
        return user;
    }

    @Override
    public Collection<? extends GrantedAuthority> getAuthorities() {
        return user.getRoles().stream()
                .map(Role::name)
                .map(role -> new SimpleGrantedAuthority("ROLE_" + role))
                .toList();
    }

    @Override
    public String getPassword() {
        return user.getPasswordHash();
    }

    @Override
    public String getUsername() {
        return user.getEmail();
    }

    @Override
    public boolean isEnabled() {
        return user.isEnabled();
    }
}
