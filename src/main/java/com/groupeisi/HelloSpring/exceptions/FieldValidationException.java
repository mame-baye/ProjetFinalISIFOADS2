package com.groupeisi.HelloSpring.exceptions;

import java.util.Map;

/** Erreur de validation metier (400) avec le detail par champ. */
public class FieldValidationException extends RuntimeException {

    private final transient Map<String, String> errors;

    public FieldValidationException(String message, Map<String, String> errors) {
        super(message);
        this.errors = errors;
    }

    public Map<String, String> getErrors() {
        return errors;
    }
}
