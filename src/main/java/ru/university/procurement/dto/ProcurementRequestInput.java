package ru.university.procurement.dto;

import java.time.LocalDate;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

public record ProcurementRequestInput(
        @NotBlank(message = "Укажите, что нужно закупить")
        String itemDescription,

        @NotNull(message = "Укажите количество")
        @Positive(message = "Количество должно быть больше нуля")
        Integer quantity,

        @NotNull(message = "Укажите дату, к которой нужна закупка")
        LocalDate neededBy) {
}
