package com.example.youth_housing_finance.infrastructure.external.molit;

public class MolitRentException extends RuntimeException {

    public MolitRentException(String message) {
        super(message);
    }

    public MolitRentException(String message, Throwable cause) {
        super(message, cause);
    }
}
