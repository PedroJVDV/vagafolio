package com.vagafolio.core.controller;

import com.vagafolio.core.config.UserPrincipal;
import com.vagafolio.core.dto.auth.AuthResponse;
import com.vagafolio.core.dto.auth.GoogleAuthConfigResponse;
import com.vagafolio.core.dto.auth.GoogleSignInRequest;
import com.vagafolio.core.dto.auth.LoginRequest;
import com.vagafolio.core.dto.auth.RegisterRequest;
import com.vagafolio.core.dto.auth.UserProfileResponse;
import com.vagafolio.core.service.AuthService;
import com.vagafolio.core.service.GoogleAuthService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/auth")
@RequiredArgsConstructor
public class AuthController {

    private final AuthService authService;
    private final GoogleAuthService googleAuthService;

    @GetMapping("/google/config")
    public ResponseEntity<GoogleAuthConfigResponse> googleConfig() {
        boolean enabled = googleAuthService.isEnabled();
        return ResponseEntity.ok(new GoogleAuthConfigResponse(
                enabled,
                enabled ? googleAuthService.getClientId() : null
        ));
    }

    @PostMapping("/google")
    public ResponseEntity<AuthResponse> googleSignIn(@Valid @RequestBody GoogleSignInRequest request) {
        return ResponseEntity.ok(googleAuthService.signIn(request.getCredential()));
    }

    @PostMapping("/register")
    public ResponseEntity<AuthResponse> register(@Valid @RequestBody RegisterRequest request) {
        AuthResponse response = authService.register(request);
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    @PostMapping("/login")
    public ResponseEntity<AuthResponse> login(@Valid @RequestBody LoginRequest request) {
        AuthResponse response = authService.login(request);
        return ResponseEntity.ok(response);
    }

    @GetMapping("/me")
    public ResponseEntity<UserProfileResponse> me(@AuthenticationPrincipal UserPrincipal principal) {
        UserProfileResponse profile = authService.getProfile(principal.getId());
        return ResponseEntity.ok(profile);
    }
}
