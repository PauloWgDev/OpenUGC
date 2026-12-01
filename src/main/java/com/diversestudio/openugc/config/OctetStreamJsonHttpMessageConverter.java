package com.diversestudio.openugc.config;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.http.HttpOutputMessage;
import org.springframework.http.MediaType;
import org.springframework.http.converter.HttpMessageNotWritableException;
import org.springframework.http.converter.json.AbstractJackson2HttpMessageConverter;
import org.springframework.lang.Nullable;

import java.lang.reflect.Type;

/**
 * Read-only converter that parses {@code application/octet-stream} bodies as JSON.
 * <p>
 * Swagger UI, {@code curl -F} and browser {@code FormData} send a plain text field of a
 * multipart request without a {@code Content-Type}, and Spring treats a missing type as
 * {@code application/octet-stream}. Without this converter, a {@code @RequestPart} bound to
 * a DTO (the {@code content} part of {@code POST /api/v1/content}) fails with 415.
 * <p>
 * It uses the application's own {@link ObjectMapper}, so it parses exactly like the regular
 * JSON converter (same modules, naming and unknown-property rules).
 * <p>
 * It never writes: every {@code canWrite} variant returns {@code false}, so content
 * negotiation can never choose it for a response (including error and ProblemDetail
 * responses), and {@link #writeInternal} fails loudly if it is ever called directly.
 * <p>
 * Registered by {@link WebMvcConfig} at the end of the converter list, so converters that
 * really handle octet-stream ({@code byte[]}, {@code Resource}, {@code String}) keep priority.
 */
public class OctetStreamJsonHttpMessageConverter extends AbstractJackson2HttpMessageConverter {

    public OctetStreamJsonHttpMessageConverter(ObjectMapper objectMapper) {
        super(objectMapper, MediaType.APPLICATION_OCTET_STREAM);
    }

    @Override
    public boolean canWrite(Class<?> clazz, @Nullable MediaType mediaType) {
        return false;
    }

    @Override
    public boolean canWrite(@Nullable Type type, Class<?> clazz, @Nullable MediaType mediaType) {
        return false;
    }

    @Override
    protected boolean canWrite(@Nullable MediaType mediaType) {
        return false;
    }

    @Override
    protected void writeInternal(Object object, @Nullable Type type, HttpOutputMessage outputMessage) {
        throw new HttpMessageNotWritableException(
                getClass().getSimpleName() + " is read-only and must never write a response");
    }
}
