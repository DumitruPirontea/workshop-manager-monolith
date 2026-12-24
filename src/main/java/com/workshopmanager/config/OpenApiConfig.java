package com.workshopmanager.config;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.security.SecurityRequirement;
import io.swagger.v3.oas.models.security.SecurityScheme;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration(proxyBeanMethods = false)
class OpenApiConfig {
    @Bean
    OpenAPI workshopApi() {
        var bearer = new SecurityScheme().type(SecurityScheme.Type.HTTP).scheme("bearer").bearerFormat("JWT");
        return new OpenAPI().info(new Info().title("Workshop Manager").version("1.0")
                .description("Log in via POST /api/auth/login and paste the accessToken into Authorize."))
                .components(new Components().addSecuritySchemes("Bearer", bearer))
                .addSecurityItem(new SecurityRequirement().addList("Bearer"));
    }
}
