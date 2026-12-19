package ru.university.procurement.exception;

import org.springframework.http.HttpStatus;

public class OrderAlreadyExistsException extends ApiException {

    public OrderAlreadyExistsException() {
        super(HttpStatus.CONFLICT, "По этой заявке заказ уже оформлен");
    }
}
