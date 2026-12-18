package com.groupeisi.HelloSpring.dto;

import java.util.Locale;

/** Normalisation appliquee avant validation et stockage. */
public final class TextNormalizer {

    private TextNormalizer() {
    }

    /** Supprime les espaces aux extremites ; conserve null. */
    public static String trim(String value) {
        return value == null ? null : value.strip();
    }

    /** Supprime les espaces aux extremites et passe en minuscules, independamment de la langue du systeme. */
    public static String email(String value) {
        return value == null ? null : value.strip().toLowerCase(Locale.ROOT);
    }
}
