package com.afb.pos_backend.dashboard.dto;

import com.afb.pos_backend.expense.dto.CategoryTotalDTO;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

/**
 * Ingresos vs gastos de un período.
 *
 * @param initialDate        primer día del período.
 * @param endDate            último día del período.
 * @param income             total de las facturas no anuladas.
 * @param expenses           total de los gastos no anulados.
 * @param balance            ingresos menos gastos (negativo si se gastó más de lo que entró).
 * @param expensesByCategory gastos agrupados por categoría, de mayor a menor.
 */
public record BalanceDTO(
        LocalDate initialDate,
        LocalDate endDate,
        BigDecimal income,
        BigDecimal expenses,
        BigDecimal balance,
        List<CategoryTotalDTO> expensesByCategory
) {
}
