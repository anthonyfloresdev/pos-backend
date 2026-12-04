package com.afb.pos_backend.dashboard.dto;

import java.math.BigDecimal;
import java.time.LocalDate;

/**
 * Resumen de indicadores del tablero principal para un día.
 *
 * @param date           día consultado.
 * @param invoicesCount  cantidad de facturas no anuladas del día.
 * @param invoicesTotal  monto total de las facturas no anuladas del día.
 * @param clientsCount   cantidad de clientes activos del usuario.
 */
public record DashboardSummaryDTO(
        LocalDate date,
        long invoicesCount,
        BigDecimal invoicesTotal,
        long clientsCount
) {
}
