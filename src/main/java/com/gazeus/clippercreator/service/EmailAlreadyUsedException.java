package com.gazeus.clippercreator.service;

public class EmailAlreadyUsedException extends RuntimeException {
    public EmailAlreadyUsedException(String email) {
        super("E-mail já cadastrado: " + email);
    }
}
