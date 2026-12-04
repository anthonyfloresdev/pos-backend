package com.afb.pos_backend.dashboard.dto;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalTime;

/**
 * Una factura (ingreso) o un gasto, en el formato común de la lista de movimientos.
 *
 * @param type          INCOME para facturas, EXPENSE para gastos.
 * @param id            identificador de la factura o del gasto.
 * @param date          día del movimiento.
 * @param time          hora de la factura; nulo en los gastos, que solo registran el día.
 * @param title         cliente de la factura o descripción del gasto.
 * @param detail        artículos facturados o categoría del gasto.
 * @param paymentMethod descripción del método de pago.
 * @param amount        monto del movimiento.
 */
public record MovementDTO(
        MovementType type,
        String id,
        LocalDate date,
        LocalTime time,
        String title,
        String detail,
        String paymentMethod,
        BigDecimal amount
) {

    public enum MovementType {
        INCOME,
        EXPENSE
    }
}
