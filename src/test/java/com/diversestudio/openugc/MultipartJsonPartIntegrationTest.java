package com.diversestudio.openugc;

import com.diversestudio.openugc.support.AbstractIntegrationTest;
import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.mock.web.MockPart;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.request.MockMultipartHttpServletRequestBuilder;
import org.springframework.test.web.servlet.request.RequestPostProcessor;

import java.nio.charset.StandardCharsets;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsInAnyOrder;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Swagger UI, {@code curl -F} and browser {@code FormData} send the "content" part of
 * {@code POST /api/v1/content} without a Content-Type. It must still be parsed as JSON
 * (no 415), and the read-only octet-stream converter must never affect responses.
 */
class MultipartJsonPartIntegrationTest extends AbstractIntegrationTest {

    private static final String JSON = """
            {"name":"Untyped Part Level","description":"sent like curl -F","version":3,"tags":["puzzle","coop"]}
            """;

    @Autowired
    MockMvc mockMvc;

    static String token;

    /** Own IP, so the auth rate limit isn't shared with other test classes. */
    private static RequestPostProcessor fromIp(String ip) {
        return request -> {
            request.setRemoteAddr(ip);
            return request;
        };
    }

    @BeforeEach
    void registerAndLoginOnce() throws Exception {
        if (token != null) {
            return;
        }
        String credentials = """
                {"username":"part_%s","credential":"s3cret-pass"}
                """.formatted(UUID.randomUUID().toString().substring(0, 8));

        mockMvc.perform(post("/api/v1/auth/register").with(fromIp("192.0.2.150"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(credentials))
                .andExpect(status().isCreated());

        MvcResult login = mockMvc.perform(post("/api/v1/auth/login").with(fromIp("192.0.2.150"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(credentials))
                .andExpect(status().isOk())
                .andReturn();
        token = JsonPath.read(login.getResponse().getContentAsString(), "$.token");
    }

    /** A multipart upload whose "content" part is a plain form field: no filename, no Content-Type. */
    private MockMultipartHttpServletRequestBuilder uploadWithUntypedContentPart(String json) {
        MockPart contentPart = new MockPart("content", json.getBytes(StandardCharsets.UTF_8));
        assertThat(contentPart.getContentType()).isNull();

        MockMultipartHttpServletRequestBuilder request = multipart("/api/v1/content")
                .file(new MockMultipartFile("file", "level.zip", "application/zip",
                        "data".getBytes(StandardCharsets.UTF_8)))
                .part(contentPart);
        request.header(HttpHeaders.AUTHORIZATION, "Bearer " + token);
        return request;
    }

    @Test
    void contentPartWithoutContentType_isParsedAsJson() throws Exception {
        mockMvc.perform(uploadWithUntypedContentPart(JSON))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.name").value("Untyped Part Level"))
                .andExpect(jsonPath("$.description").value("sent like curl -F"))
                .andExpect(jsonPath("$.version").value(3))
                .andExpect(jsonPath("$.tags", containsInAnyOrder("puzzle", "coop")));
    }

    @Test
    void contentPartWithoutContentType_isStillValidated() throws Exception {
        // Same path through the new converter, but @Valid must still reject a blank name.
        mockMvc.perform(uploadWithUntypedContentPart("""
                        {"name":"  ","version":1}
                        """))
                .andExpect(status().isBadRequest())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON));
    }

    @Test
    void contentPartWithJsonContentType_stillWorks() throws Exception {
        MockMultipartHttpServletRequestBuilder request = multipart("/api/v1/content")
                .file(new MockMultipartFile("content", "", MediaType.APPLICATION_JSON_VALUE,
                        JSON.getBytes(StandardCharsets.UTF_8)))
                .file(new MockMultipartFile("file", "level.zip", "application/zip",
                        "data".getBytes(StandardCharsets.UTF_8)));
        request.header(HttpHeaders.AUTHORIZATION, "Bearer " + token);

        mockMvc.perform(request)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("Untyped Part Level"));
    }

    @Test
    void jsonEndpoints_stillRespondWithJson_neverOctetStream() throws Exception {
        String body = mockMvc.perform(uploadWithUntypedContentPart(JSON))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        Integer id = JsonPath.read(body, "$.contentId");

        // Accept: */* (what curl and most clients send): JSON, not octet-stream.
        mockMvc.perform(get("/api/v1/content/" + id)
                        .accept(MediaType.ALL)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.contentId").value(id));

        // No Accept header at all.
        mockMvc.perform(get("/api/v1/content")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON));

        // Errors stay ProblemDetail JSON.
        mockMvc.perform(get("/api/v1/content/999999999")
                        .accept(MediaType.ALL)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token))
                .andExpect(status().isNotFound())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON));
    }

    @Test
    void asking_forOctetStream_onJsonEndpoint_isNotAcceptable() throws Exception {
        // If the converter could write, this would come back as 200 application/octet-stream.
        mockMvc.perform(get("/api/v1/content")
                        .accept(MediaType.APPLICATION_OCTET_STREAM)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token))
                .andExpect(status().isNotAcceptable());
    }

    @Test
    void apiDocs_describeContentPartAsJson_andKeepTheMultipartSchema() throws Exception {
        String multipart = "$.paths['/api/v1/content'].post.requestBody.content['multipart/form-data']";
        mockMvc.perform(get("/v3/api-docs"))
                .andExpect(status().isOk())
                .andExpect(jsonPath(multipart + ".encoding.content.contentType").value("application/json"))
                // The encoding annotation must not replace the generated schema.
                .andExpect(jsonPath(multipart + ".schema.properties.content").exists())
                .andExpect(jsonPath(multipart + ".schema.properties.file").exists());
    }
}
