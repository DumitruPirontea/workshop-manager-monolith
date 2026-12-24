package com.workshopmanager.auth;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.Profile;
import org.springframework.http.CacheControl;
import org.springframework.http.ResponseEntity;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/auth")
@Profile("!keycloak")
@RequiredArgsConstructor
class AuthController {

    private final AuthService auth;

    @PostMapping("/login")
    ResponseEntity<AuthService.LoginResponse> login(@Valid @RequestBody LoginRequest request) {
        return ResponseEntity.ok().cacheControl(CacheControl.noStore())
                .body(auth.login(request.username(), request.password()));
    }

    @GetMapping("/me")
    CurrentUser me(@AuthenticationPrincipal Jwt jwt) {
        return new CurrentUser(jwt.getSubject(), Role.valueOf(jwt.getClaimAsString("scope")));
    }

    @ExceptionHandler(BadCredentialsException.class)
    ResponseEntity<Void> invalidCredentials() {
        return ResponseEntity.status(401).build();
    }

    record LoginRequest(@NotBlank @Size(max = 80) String username, @NotBlank String password) {}
    record CurrentUser(String username, Role role) {}
}
