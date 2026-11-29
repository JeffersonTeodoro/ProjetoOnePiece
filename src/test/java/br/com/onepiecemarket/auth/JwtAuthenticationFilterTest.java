package br.com.onepiecemarket.auth;

import br.com.onepiecemarket.user.User;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.mock.web.MockFilterChain;
import org.springframework.security.core.context.SecurityContextHolder;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class JwtAuthenticationFilterTest {

    @Mock
    private JwtService jwtService;

    @Mock
    private MarketplaceUserDetailsService userDetailsService;

    @Mock
    private RefreshTokenRepository refreshTokenRepository;

    @AfterEach
    void clearSecurityContext() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void authenticatesOnlyAnActiveSession() throws Exception {
        UUID userId = UUID.randomUUID();
        UUID sessionId = UUID.randomUUID();
        MarketplaceUserDetails user = new MarketplaceUserDetails(
                new User("user@example.com", "bcrypt-hash", "Monkey", "D. Luffy"),
                sessionId);
        when(jwtService.parseAccessToken("signed-token"))
                .thenReturn(new JwtService.TokenClaims(userId, sessionId));
        when(refreshTokenRepository.existsBySessionIdAndRevokedAtIsNullAndExpiresAtAfter(eq(sessionId), any()))
                .thenReturn(true);
        when(userDetailsService.loadUserById(userId, sessionId)).thenReturn(user);

        filter().doFilter(
                requestWithBearerToken(),
                new MockHttpServletResponse(),
                new MockFilterChain());

        assertThat(SecurityContextHolder.getContext().getAuthentication())
                .isNotNull()
                .satisfies(authentication -> assertThat(authentication.getPrincipal()).isSameAs(user));
    }

    @Test
    void rejectsAccessTokenWhenItsSessionHasBeenRevoked() throws Exception {
        UUID sessionId = UUID.randomUUID();
        when(jwtService.parseAccessToken("signed-token"))
                .thenReturn(new JwtService.TokenClaims(UUID.randomUUID(), sessionId));
        when(refreshTokenRepository.existsBySessionIdAndRevokedAtIsNullAndExpiresAtAfter(eq(sessionId), any()))
                .thenReturn(false);

        filter().doFilter(
                requestWithBearerToken(),
                new MockHttpServletResponse(),
                new MockFilterChain());

        assertThat(SecurityContextHolder.getContext().getAuthentication()).isNull();
        verify(userDetailsService, never()).loadUserById(any(), any());
    }

    private JwtAuthenticationFilter filter() {
        return new JwtAuthenticationFilter(jwtService, userDetailsService, refreshTokenRepository);
    }

    private static MockHttpServletRequest requestWithBearerToken() {
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.addHeader("Authorization", "Bearer signed-token");
        return request;
    }
}
