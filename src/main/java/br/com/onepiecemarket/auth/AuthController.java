package br.com.onepiecemarket.auth;

import br.com.onepiecemarket.auth.AuthDtos.LoginRequest;
import br.com.onepiecemarket.auth.AuthDtos.RefreshRequest;
import br.com.onepiecemarket.auth.AuthDtos.RegisterRequest;
import br.com.onepiecemarket.auth.AuthDtos.TokenResponse;
import br.com.onepiecemarket.auth.AuthDtos.UserResponse;
import br.com.onepiecemarket.auth.EmailActionDtos.EmailRequest;
import br.com.onepiecemarket.auth.EmailActionDtos.ResetPasswordRequest;
import br.com.onepiecemarket.auth.EmailActionDtos.TokenRequest;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/auth")
public class AuthController {

    private final AuthService authService;
    private final EmailActionService emailActionService;

    public AuthController(AuthService authService, EmailActionService emailActionService) {
        this.authService = authService;
        this.emailActionService = emailActionService;
    }

    @PostMapping("/register")
    @ResponseStatus(HttpStatus.CREATED)
    public UserResponse register(@Valid @RequestBody RegisterRequest request) {
        return authService.register(request);
    }

    @PostMapping("/login")
    public TokenResponse login(@Valid @RequestBody LoginRequest request) {
        return authService.login(request);
    }

    @PostMapping("/refresh")
    public TokenResponse refresh(@Valid @RequestBody RefreshRequest request) {
        return authService.refresh(request.refreshToken());
    }

    @PostMapping("/logout")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void logout(@AuthenticationPrincipal MarketplaceUserDetails user) {
        authService.logout(user.getSessionId());
    }

    @GetMapping("/me")
    public UserResponse me(@AuthenticationPrincipal MarketplaceUserDetails user) {
        return authService.currentUser(user.getUserId());
    }

    @PostMapping("/forgot-password")
    @ResponseStatus(HttpStatus.ACCEPTED)
    public void forgotPassword(@Valid @RequestBody EmailRequest request) {
        emailActionService.requestPasswordReset(request);
    }

    @PostMapping("/reset-password")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void resetPassword(@Valid @RequestBody ResetPasswordRequest request) {
        emailActionService.resetPassword(request);
    }

    @PostMapping("/email-verification/request")
    @ResponseStatus(HttpStatus.ACCEPTED)
    public void requestEmailVerification(@AuthenticationPrincipal MarketplaceUserDetails user) {
        emailActionService.requestEmailVerification(user.getUserId());
    }

    @PostMapping("/email-verification/confirm")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void verifyEmail(@Valid @RequestBody TokenRequest request) {
        emailActionService.verifyEmail(request.token());
    }
}
