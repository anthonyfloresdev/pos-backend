package com.afb.pos_backend.dashboard.dto;

import java.math.BigDecimal;

/**
 * Lo que entró, salió y quedó por un método de pago en un período.
 *
 * @param code        código del método de pago.
 * @param description descripción del método de pago.
 * @param income      total facturado con este método.
 * @param expenses    total gastado con este método.
 * @param balance     ingresos menos gastos: lo que debería haber en caja o en la cuenta.
 */
public record PaymentMethodBalanceDTO(
        String code,
        String description,
        BigDecimal income,
        BigDecimal expenses,
        BigDecimal balance
) {
}
