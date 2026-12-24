package com.workshopmanager.auth;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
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
}
