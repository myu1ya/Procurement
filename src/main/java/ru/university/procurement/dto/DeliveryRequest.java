package ru.university.procurement.dto;

import java.math.BigDecimal;
import java.time.LocalDate;

import lombok.Getter;
import lombok.Setter;
import lombok.NoArgsConstructor;

@Getter
@Setter
@NoArgsConstructor
public class DeliveryRequest {

    private LocalDate actualDeliveryDate;

    private BigDecimal actualTotalPrice;

    private Integer actualQuantity;
}
