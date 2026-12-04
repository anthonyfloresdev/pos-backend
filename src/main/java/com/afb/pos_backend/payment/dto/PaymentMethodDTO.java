package com.afb.pos_backend.payment.dto;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@AllArgsConstructor
@NoArgsConstructor
public class PaymentMethodDTO {
    private String code;
    private String description;

    /**
     * Indica si es el método de canje: permite monto 0 y exige el motivo.
     */
    private Boolean exchange;
}
