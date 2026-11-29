package br.com.onepiecemarket.integration.liga;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/admin/integrations/liga")
@PreAuthorize("hasAnyRole('ADMIN', 'SUPER_ADMIN')")
public class LigaOnePieceAdminController {

    private final LigaOnePieceService ligaOnePieceService;

    public LigaOnePieceAdminController(LigaOnePieceService ligaOnePieceService) {
        this.ligaOnePieceService = ligaOnePieceService;
    }

    @PostMapping("/editions/sync")
    public int syncEditions() {
        return ligaOnePieceService.syncEditions();
    }

    @PostMapping("/editions/{editionCode}/cards/sync")
    public int syncEditionCards(
            @PathVariable @NotBlank @Size(max = 40) String editionCode,
            @Min(1) @RequestParam(defaultValue = "1") int page,
            @Min(1) @Max(40) @RequestParam(defaultValue = "40") int limit) {
        return ligaOnePieceService.syncEditionCards(editionCode, page, limit);
    }
}
