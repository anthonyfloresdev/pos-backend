package com.afb.pos_backend.expense.dto;

import java.math.BigDecimal;

/**
 * Monto gastado en una categoría dentro de un período.
 */
public record CategoryTotalDTO(
        String categoryId,
        String categoryName,
        BigDecimal total
) {
}
