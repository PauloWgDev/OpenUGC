package com.diversestudio.openugc;

import com.diversestudio.openugc.support.AbstractIntegrationTest;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.test.web.servlet.MockMvc;

import static org.hamcrest.Matchers.contains;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * The OpenAPI description declares the JWT bearer scheme so Swagger UI shows "Authorize".
 */
class OpenApiIntegrationTest extends AbstractIntegrationTest {

    @Autowired
    MockMvc mockMvc;

    @Test
    void apiDocs_declareBearerAuth_andPublicEndpoints() throws Exception {
        mockMvc.perform(get("/v3/api-docs"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.info.title").value("OpenUGC API"))
                .andExpect(jsonPath("$.components.securitySchemes.bearerAuth.type").value("http"))
                .andExpect(jsonPath("$.components.securitySchemes.bearerAuth.scheme").value("bearer"))
                .andExpect(jsonPath("$.components.securitySchemes.bearerAuth.bearerFormat").value("JWT"))
                .andExpect(jsonPath("$.security[0].bearerAuth").isArray())
                .andExpect(jsonPath("$.paths['/api/v1/content'].get.security").doesNotExist())
                .andExpect(jsonPath("$.paths['/api/v1/auth/login'].post.security").isEmpty())
                .andExpect(jsonPath("$.paths['/api/v1/auth/register'].post.security").isEmpty())
                .andExpect(jsonPath("$.paths['/api/v1/auth/guest'].post.security").isEmpty())
                .andExpect(jsonPath("$.paths['/api/v1/content/thumbnail/{id}'].get.security").isEmpty());
    }

    @Test
    void apiDocs_listTagsInSwaggerUiOrder() throws Exception {
        mockMvc.perform(get("/v3/api-docs"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.tags[*].name").value(contains(
                        "Authorization", "Content", "User", "Rating", "Stats", "Admin")))
                .andExpect(jsonPath("$.paths['/api/v1/auth/login'].post.tags[0]").value("Authorization"))
                .andExpect(jsonPath("$.paths['/api/v1/content'].get.tags[0]").value("Content"))
                .andExpect(jsonPath("$.paths['/api/v1/users'].get.tags[0]").value("User"))
                .andExpect(jsonPath("$.paths['/api/v1/rating/{id}'].get.tags[0]").value("Rating"))
                .andExpect(jsonPath("$.paths['/api/v1/stats/{id}'].get.tags[0]").value("Stats"))
                .andExpect(jsonPath("$.paths['/api/v1/admin/users'].post.tags[0]").value("Admin"));
    }
}
