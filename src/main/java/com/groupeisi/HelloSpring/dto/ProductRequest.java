package com.groupeisi.HelloSpring.dto;

import com.groupeisi.HelloSpring.dto.validation.MaxTwoDecimals;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;

@Schema(description = "Creation ou modification d'un produit")
public record ProductRequest(
        @Schema(example = "Clavier")
        @NotBlank(message = "Le nom est obligatoire")
        @Size(min = 2, max = 100, message = "Le nom doit contenir entre 2 et 100 caracteres")
        String name,

        @Schema(example = "Clavier mecanique AZERTY", nullable = true)
        @Size(max = 1000, message = "La description doit contenir au plus 1000 caracteres")
        String description,

        @Schema(example = "12.34")
        @NotNull(message = "Le prix est obligatoire")
        @Positive(message = "Le prix doit etre strictement positif")
        @MaxTwoDecimals
        @Digits(integer = 10, fraction = 2, message = "Le prix est trop grand (10 chiffres avant la virgule au plus)")
        BigDecimal price) {

    public ProductRequest {
        name = TextNormalizer.trim(name);
    }
}
