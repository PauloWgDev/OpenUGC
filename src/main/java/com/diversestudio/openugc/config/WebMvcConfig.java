package com.diversestudio.openugc.config;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.converter.HttpMessageConverter;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

import java.util.List;

/**
 * Spring MVC customizations.
 * <p>
 * Uses {@code extendMessageConverters} (not {@code configureMessageConverters}), so Spring
 * Boot's converter list, including its Jackson converter, stays as it is and only one
 * converter is appended. The converter is deliberately not a bean: a bean would be picked
 * up by Boot's {@code HttpMessageConverters} (shared with RestTemplate/RestClient builders)
 * and put at the front of the list.
 */
@Configuration
public class WebMvcConfig implements WebMvcConfigurer {

    private final ObjectMapper objectMapper;

    /** The ObjectMapper configured by Spring Boot (spring.jackson.* properties). */
    public WebMvcConfig(ObjectMapper objectMapper) {
        this.objectMapper = objectMapper;
    }

    @Override
    public void extendMessageConverters(List<HttpMessageConverter<?>> converters) {
        boolean alreadyRegistered = converters.stream()
                .anyMatch(OctetStreamJsonHttpMessageConverter.class::isInstance);
        if (!alreadyRegistered) {
            // Last, so byte[]/Resource/String converters still win for application/octet-stream.
            converters.add(new OctetStreamJsonHttpMessageConverter(objectMapper));
        }
    }
}
