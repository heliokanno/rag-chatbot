package com.example.ragchatbot.application.dto;

import java.net.URI;
import java.time.Instant;

/**
 * Resposta de erro seguindo RFC 7807 Problem Details.
 *
 * @param type    URI que identifica o tipo do problema
 * @param title   Resumo curto e legível do tipo de problema
 * @param status  HTTP status code
 * @param detail  Explicação específica desta ocorrência do problema
 * @param instance URI que identifica a ocorrência específica (opcional)
 * @param timestamp Momento em que o erro ocorreu
 */
public record ErrorResponse(
    URI type,
    String title,
    int status,
    String detail,
    URI instance,
    Instant timestamp
) {

    private static final URI DEFAULT_TYPE = URI.create("about:blank");

    public ErrorResponse(String title, int status, String detail) {
        this(DEFAULT_TYPE, title, status, detail, null, Instant.now());
    }

    public ErrorResponse(String title, int status, String detail, URI instance) {
        this(DEFAULT_TYPE, title, status, detail, instance, Instant.now());
    }
}
