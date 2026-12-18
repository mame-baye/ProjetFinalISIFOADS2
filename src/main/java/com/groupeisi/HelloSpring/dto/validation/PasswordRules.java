package com.groupeisi.HelloSpring.dto.validation;

import java.nio.charset.StandardCharsets;

/** Regles du mot de passe (le contenu est conserve tel quel, espaces compris). */
public final class PasswordRules {

    public static final int MIN_CHARACTERS = 8;
    public static final int MAX_CHARACTERS = 72;
    /** BCrypt ne traite que 72 octets : on refuse au-dela plutot que de tronquer ou de planter. */
    public static final int MAX_BYTES = 72;

    private PasswordRules() {
    }

    /** Retourne un message d'erreur sans jamais recopier le mot de passe, ou null s'il est valide. */
    public static String check(String password) {
        if (password == null) {
            return "Le mot de passe est obligatoire";
        }
        int characters = password.codePointCount(0, password.length());
        if (characters < MIN_CHARACTERS) {
            return "Le mot de passe doit contenir au moins " + MIN_CHARACTERS + " caracteres";
        }
        if (characters > MAX_CHARACTERS) {
            return "Le mot de passe doit contenir au plus " + MAX_CHARACTERS + " caracteres";
        }
        if (password.getBytes(StandardCharsets.UTF_8).length > MAX_BYTES) {
            return "Le mot de passe ne doit pas depasser " + MAX_BYTES + " octets en UTF-8 (limite de BCrypt)";
        }
        return null;
    }
}
