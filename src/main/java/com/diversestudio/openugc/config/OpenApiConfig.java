package com.diversestudio.openugc.config;

import io.swagger.v3.oas.annotations.OpenAPIDefinition;
import io.swagger.v3.oas.annotations.enums.SecuritySchemeType;
import io.swagger.v3.oas.annotations.info.Info;
import io.swagger.v3.oas.annotations.info.License;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.security.SecurityScheme;
import io.swagger.v3.oas.models.tags.Tag;
import org.springdoc.core.customizers.OpenApiCustomizer;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.List;

/**
 * OpenAPI description shown in /swagger-ui.html
 */
@Configuration
@OpenAPIDefinition(
        info = @Info(
                title = "OpenUGC API",
                version = "${openugc.version:dev}",
                description = "Open-source backend for user-generated content (UGC).\n\n"
                        + "Here you can quickly try and test the endpoints this api has.",
                license = @License(name = "Apache 2.0", url = "https://www.apache.org/licenses/LICENSE-2.0")
        ),
        security = @SecurityRequirement(name = OpenApiConfig.BEARER_AUTH)
)
@SecurityScheme(
        name = OpenApiConfig.BEARER_AUTH,
        type = SecuritySchemeType.HTTP,
        scheme = "bearer",
        bearerFormat = "JWT",
        description = "Token from POST /api/v1/auth/login or /api/v1/auth/guest (paste it without 'Bearer ')"
)
public class OpenApiConfig {

    public static final String BEARER_AUTH = "bearerAuth";

    public static final String TAG_AUTH = "Authorization";
    public static final String TAG_CONTENT = "Content";
    public static final String TAG_USER = "User";
    public static final String TAG_RATING = "Rating";
    public static final String TAG_STATS = "Stats";
    public static final String TAG_ADMIN = "Admin";

    /** Groups in the order Swagger UI shows them, with their descriptions. */
    @Bean
    public OpenApiCustomizer tagOrder() {
        return openApi -> openApi.setTags(List.of(
                new Tag().name(TAG_AUTH).description("Login, register"),
                new Tag().name(TAG_CONTENT).description("Retrieve, publish, download contents"),
                new Tag().name(TAG_USER).description("Retrieve, update user & change password"),
                new Tag().name(TAG_RATING),
                new Tag().name(TAG_STATS),
                new Tag().name(TAG_ADMIN).description("Admin only endpoints")
        ));
    }
}
