package ru.university.procurement.exception;

import org.springframework.http.HttpStatus;

public class InvalidDeliveryException extends ApiException {

    public InvalidDeliveryException(String message) {
        super(HttpStatus.BAD_REQUEST, message);
    }
}
