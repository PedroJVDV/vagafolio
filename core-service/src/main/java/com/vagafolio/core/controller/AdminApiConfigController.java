package com.vagafolio.core.controller;

import com.vagafolio.core.config.UserPrincipal;
import com.vagafolio.core.dto.admin.ApiConnectionTestResponse;
import com.vagafolio.core.dto.admin.ExternalApiConfigRequest;
import com.vagafolio.core.dto.admin.ExternalApiConfigResponse;
import com.vagafolio.core.service.AdminApiConfigService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/admin/external-apis")
@PreAuthorize("hasRole('ADMIN')")
@RequiredArgsConstructor
public class AdminApiConfigController {

    private final AdminApiConfigService adminApiConfigService;

    @GetMapping
    public ResponseEntity<List<ExternalApiConfigResponse>> listAll() {
        return ResponseEntity.ok(adminApiConfigService.listAll());
    }

    @PostMapping
    public ResponseEntity<ExternalApiConfigResponse> create(
            @AuthenticationPrincipal UserPrincipal principal,
            @Valid @RequestBody ExternalApiConfigRequest request) {
        ExternalApiConfigResponse response = adminApiConfigService.create(principal.getId(), request);
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    @PutMapping("/{id}")
    public ResponseEntity<ExternalApiConfigResponse> update(
            @AuthenticationPrincipal UserPrincipal principal,
            @PathVariable UUID id,
            @Valid @RequestBody ExternalApiConfigRequest request) {
        ExternalApiConfigResponse response = adminApiConfigService.update(principal.getId(), id, request);
        return ResponseEntity.ok(response);
    }

    @PatchMapping("/{id}/toggle-public")
    public ResponseEntity<ExternalApiConfigResponse> togglePublic(
            @AuthenticationPrincipal UserPrincipal principal,
            @PathVariable UUID id) {
        ExternalApiConfigResponse response = adminApiConfigService.togglePublic(principal.getId(), id);
        return ResponseEntity.ok(response);
    }

    @PostMapping("/{id}/test")
    public ResponseEntity<ApiConnectionTestResponse> testConnection(@PathVariable UUID id) {
        return ResponseEntity.ok(adminApiConfigService.testConnection(id));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable UUID id) {
        adminApiConfigService.delete(id);
        return ResponseEntity.noContent().build();
    }
}
