package com.groupeisi.HelloSpring.exceptions;

import com.groupeisi.HelloSpring.entities.User;

import java.sql.SQLException;
import java.util.Locale;

/**
 * Identifie precisement une violation de la contrainte d'unicite de l'email :
 * les autres erreurs de base ne doivent pas devenir des conflits d'email.
 */
public final class UniqueEmailViolations {

    private static final String UNIQUE_VIOLATION_SQL_STATE = "23505";

    private UniqueEmailViolations() {
    }

    public static boolean isEmailConflict(Throwable error) {
        Throwable current = error;
        int depth = 0;
        while (current != null && depth++ < 20) {
            if (current instanceof org.hibernate.exception.ConstraintViolationException violation) {
                String name = violation.getConstraintName();
                if (name != null && name.toLowerCase(Locale.ROOT).contains(User.EMAIL_UNIQUE_CONSTRAINT)) {
                    return true;
                }
            }
            if (current instanceof SQLException sql && UNIQUE_VIOLATION_SQL_STATE.equals(sql.getSQLState())) {
                String message = sql.getMessage();
                if (message != null && message.toLowerCase(Locale.ROOT).contains(User.EMAIL_UNIQUE_CONSTRAINT)) {
                    return true;
                }
            }
            current = current.getCause() == current ? null : current.getCause();
        }
        return false;
    }
}
