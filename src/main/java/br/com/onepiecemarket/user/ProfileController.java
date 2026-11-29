package br.com.onepiecemarket.user;

import br.com.onepiecemarket.auth.MarketplaceUserDetails;
import br.com.onepiecemarket.user.ProfileDtos.ChangePasswordRequest;
import br.com.onepiecemarket.user.ProfileDtos.ProfileResponse;
import br.com.onepiecemarket.user.ProfileDtos.UpdateProfileRequest;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/users/me")
public class ProfileController {

    private final ProfileService profileService;

    public ProfileController(ProfileService profileService) {
        this.profileService = profileService;
    }

    @GetMapping
    public ProfileResponse get(@AuthenticationPrincipal MarketplaceUserDetails principal) {
        return profileService.get(principal.getUserId());
    }

    @PutMapping
    public ProfileResponse update(
            @AuthenticationPrincipal MarketplaceUserDetails principal,
            @Valid @RequestBody UpdateProfileRequest request) {
        return profileService.update(principal.getUserId(), request);
    }

    @PutMapping("/password")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void changePassword(
            @AuthenticationPrincipal MarketplaceUserDetails principal,
            @Valid @RequestBody ChangePasswordRequest request) {
        profileService.changePassword(principal.getUserId(), request);
    }
}
