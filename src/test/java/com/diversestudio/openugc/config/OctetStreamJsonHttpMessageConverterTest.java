package com.diversestudio.openugc.config;

import com.diversestudio.openugc.dto.ContentCreationDTO;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.http.ProblemDetail;
import org.springframework.mock.http.MockHttpInputMessage;
import org.springframework.mock.http.MockHttpOutputMessage;

import java.nio.charset.StandardCharsets;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/** Unit test of the converter alone: reads octet-stream as JSON, never writes. No Spring context. */
class OctetStreamJsonHttpMessageConverterTest {

    private final OctetStreamJsonHttpMessageConverter converter =
            new OctetStreamJsonHttpMessageConverter(new ObjectMapper());

    @Test
    void readsOctetStreamAsJson() throws Exception {
        assertThat(converter.canRead(ContentCreationDTO.class, MediaType.APPLICATION_OCTET_STREAM)).isTrue();
        assertThat(converter.canRead(ContentCreationDTO.class, ContentCreationDTO.class,
                MediaType.APPLICATION_OCTET_STREAM)).isTrue();

        MockHttpInputMessage input = new MockHttpInputMessage("""
                {"name":"Level","description":"d","version":2,"tags":["a"]}
                """.getBytes(StandardCharsets.UTF_8));
        input.getHeaders().setContentType(MediaType.APPLICATION_OCTET_STREAM);

        ContentCreationDTO dto = (ContentCreationDTO) converter.read(ContentCreationDTO.class, input);
        assertThat(dto.name()).isEqualTo("Level");
        assertThat(dto.description()).isEqualTo("d");
        assertThat(dto.version()).isEqualTo(2);
        assertThat(dto.tags()).containsExactly("a");
    }

    @Test
    void onlyClaimsOctetStream() {
        assertThat(converter.getSupportedMediaTypes()).containsExactly(MediaType.APPLICATION_OCTET_STREAM);
        assertThat(converter.canRead(ContentCreationDTO.class, MediaType.APPLICATION_JSON)).isFalse();
        assertThat(converter.canRead(ContentCreationDTO.class, MediaType.TEXT_PLAIN)).isFalse();
    }

    @Test
    void neverWrites() {
        for (MediaType type : new MediaType[] {null, MediaType.ALL, MediaType.APPLICATION_OCTET_STREAM}) {
            assertThat(converter.canWrite(ContentCreationDTO.class, type)).isFalse();
            assertThat(converter.canWrite(ProblemDetail.class, type)).isFalse();
            assertThat(converter.canWrite(ContentCreationDTO.class, ContentCreationDTO.class, type)).isFalse();
            assertThat(converter.canWrite(null, Object.class, type)).isFalse();
        }
        assertThatThrownBy(() -> converter.write(new ContentCreationDTO("n", null, 0, null, null, null),
                MediaType.APPLICATION_OCTET_STREAM, new MockHttpOutputMessage()))
                .isInstanceOf(org.springframework.http.converter.HttpMessageNotWritableException.class);
    }
}
