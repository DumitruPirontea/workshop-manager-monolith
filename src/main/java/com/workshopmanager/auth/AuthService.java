package com.workshopmanager.auth;

import java.time.Duration;
import java.time.Instant;
import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.Profile;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.stereotype.Service;

@Service
@Profile("!keycloak")
@RequiredArgsConstructor
class AuthService {

    private static final Duration TOKEN_LIFETIME = Duration.ofMinutes(30);
    private final AuthenticationManager authenticationManager;
    private final JwtEncoder encoder;

    LoginResponse login(String username, String password) {
        var credentials = UsernamePasswordAuthenticationToken.unauthenticated(username, password);
        var user = authenticationManager.authenticate(credentials);
        var role = Role.valueOf(user.getAuthorities().iterator().next().getAuthority());
        var now = Instant.now();
        var expiresAt = now.plus(TOKEN_LIFETIME);
        var claims = JwtClaimsSet.builder()
                .issuer(SecurityConfig.ISSUER)
                .subject(user.getName())
                .issuedAt(now)
                .expiresAt(expiresAt)
                .claim("scope", role.name())
                .build();
        var header = JwsHeader.with(MacAlgorithm.HS256).build();
        var token = encoder.encode(JwtEncoderParameters.from(header, claims));
        return new LoginResponse(token.getTokenValue(), expiresAt, user.getName(), role);
    }

    record LoginResponse(String accessToken, Instant expiresAt, String username, Role role) {}
}
