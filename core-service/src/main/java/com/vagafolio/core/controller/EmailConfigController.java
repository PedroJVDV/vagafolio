package com.vagafolio.core.controller;

import com.vagafolio.core.config.UserPrincipal;
import com.vagafolio.core.dto.email.EmailConfigRequest;
import com.vagafolio.core.dto.email.EmailConfigResponse;
import com.vagafolio.core.service.EmailConfigService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/integrations/email")
@RequiredArgsConstructor
public class EmailConfigController {

    private final EmailConfigService emailConfigService;

    @GetMapping
    public ResponseEntity<EmailConfigResponse> getMyConfig(@AuthenticationPrincipal UserPrincipal principal) {
        return ResponseEntity.ok(emailConfigService.getMyConfig(principal.getId()));
    }

    @PutMapping
    public ResponseEntity<EmailConfigResponse> upsert(
            @AuthenticationPrincipal UserPrincipal principal,
            @Valid @RequestBody EmailConfigRequest request) {
        return ResponseEntity.ok(emailConfigService.upsert(principal.getId(), request));
    }

    @DeleteMapping
    public ResponseEntity<Void> delete(@AuthenticationPrincipal UserPrincipal principal) {
        emailConfigService.delete(principal.getId());
        return ResponseEntity.noContent().build();
    }
}
