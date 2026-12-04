package com.afb.pos_backend.payment.dto;

import java.math.BigDecimal;

/**
 * Monto acumulado de un método de pago dentro de un período.
 *
 * @param code        código del método de pago.
 * @param description descripción del método de pago.
 * @param total       suma de los montos no anulados.
 */
public record PaymentMethodTotalDTO(
        String code,
        String description,
        BigDecimal total
) {
}
