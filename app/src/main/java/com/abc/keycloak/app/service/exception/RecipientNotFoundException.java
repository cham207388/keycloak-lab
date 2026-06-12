package com.abc.keycloak.app.service.exception;

public class RecipientNotFoundException extends RuntimeException {

    public RecipientNotFoundException(String recipient) {
        super("Recipient not found: " + recipient);
    }
}
