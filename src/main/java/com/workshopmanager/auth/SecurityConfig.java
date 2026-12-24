package com.workshopmanager.auth;

import com.nimbusds.jose.jwk.source.ImmutableSecret;
import java.security.NoSuchAlgorithmException;
import javax.crypto.KeyGenerator;
import javax.crypto.SecretKey;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.ProviderManager;
import org.springframework.security.authentication.dao.DaoAuthenticationProvider;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtValidators;
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder;
import org.springframework.security.oauth2.jwt.NimbusJwtEncoder;
import org.springframework.security.web.SecurityFilterChain;

import static org.springframework.security.config.Customizer.withDefaults;

@Configuration(proxyBeanMethods = false)
class SecurityConfig {

    static final String ISSUER = "workshop-manager";

    @Bean
    SecurityFilterChain apiSecurity(HttpSecurity http) throws Exception {
        String[] catalog = {"/api/customers/**", "/api/vehicles/**", "/api/parts/**"};
        return http
                // The API only accepts bearer tokens in the Authorization header.
                .csrf(csrf -> csrf.disable())
                .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .authorizeHttpRequests(auth -> auth
                        .dispatcherTypeMatchers(jakarta.servlet.DispatcherType.ERROR).permitAll()
                        .requestMatchers("/swagger-ui.html", "/swagger-ui/**", "/v3/api-docs/**").permitAll()
                        .requestMatchers(HttpMethod.POST, "/api/auth/login").permitAll()
                        .requestMatchers(HttpMethod.GET, "/actuator/health").permitAll()
                        .requestMatchers(HttpMethod.GET, catalog).hasAnyAuthority("SCOPE_ADMIN", "SCOPE_MECHANIC")
                        .requestMatchers(catalog).hasAuthority("SCOPE_ADMIN")
                        .requestMatchers("/api/work-orders/**", "/api/dashboard", "/api/auth/me")
                            .hasAnyAuthority("SCOPE_ADMIN", "SCOPE_MECHANIC")
                        .anyRequest().denyAll())
                .oauth2ResourceServer(resource -> resource.jwt(withDefaults()))
                .build();
    }

    @Bean
    PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    @Bean
    AuthenticationManager authenticationManager(UserRepository users, PasswordEncoder encoder) {
        var provider = new DaoAuthenticationProvider(username -> {
            var account = users.findByUsername(username)
                    .orElseThrow(() -> new UsernameNotFoundException("Unknown user"));
            return org.springframework.security.core.userdetails.User
                    .withUsername(account.getUsername())
                    .password(account.getPasswordHash())
                    .authorities(account.getRole().name())
                    .build();
        });
        provider.setPasswordEncoder(encoder);
        return new ProviderManager(provider);
    }

    // Local demo: restarting the monolith invalidates all previously issued tokens.
    @Bean
    SecretKey signingKey() throws NoSuchAlgorithmException {
        var generator = KeyGenerator.getInstance("HmacSHA256");
        generator.init(256);
        return generator.generateKey();
    }

    @Bean
    JwtEncoder jwtEncoder(SecretKey key) {
        return new NimbusJwtEncoder(new ImmutableSecret<>(key));
    }

    @Bean
    JwtDecoder jwtDecoder(SecretKey key) {
        var decoder = NimbusJwtDecoder.withSecretKey(key).build();
        decoder.setJwtValidator(JwtValidators.createDefaultWithIssuer(ISSUER));
        return decoder;
    }
}
