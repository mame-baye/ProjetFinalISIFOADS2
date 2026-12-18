package com.groupeisi.HelloSpring.exceptions;

public class InvalidCredentialsException extends RuntimeException {
    public InvalidCredentialsException() {
        super("Identifiants incorrects");
    }
}
