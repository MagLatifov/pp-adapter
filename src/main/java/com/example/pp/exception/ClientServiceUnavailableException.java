package com.example.pp.exception;

public class ClientServiceUnavailableException extends RuntimeException {

    public ClientServiceUnavailableException(String message) {
        super(message);
    }

}
