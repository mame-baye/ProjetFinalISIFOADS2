package com.groupeisi.HelloSpring.dto;

import com.fasterxml.jackson.annotation.JsonInclude;
import io.swagger.v3.oas.annotations.media.Schema;

import java.time.Instant;
import java.util.Map;

@JsonInclude(JsonInclude.Include.NON_NULL)
@Schema(description = "Format commun des erreurs")
public record ErrorResponse(
        @Schema(example = "400") int status,
        @Schema(example = "Donnees invalides") String message,
        @Schema(example = "{\"price\": \"Le prix doit etre strictement positif\"}") Map<String, String> errors,
        Instant timestamp,
        @Schema(example = "/api/products") String path) {

    public static ErrorResponse of(int status, String message, String path) {
        return new ErrorResponse(status, message, null, Instant.now(), path);
    }

    public static ErrorResponse of(int status, String message, Map<String, String> errors, String path) {
        return new ErrorResponse(status, message, errors, Instant.now(), path);
    }
}
