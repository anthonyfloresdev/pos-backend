package com.afb.pos_backend.dashboard.service;

import com.afb.pos_backend.dashboard.dto.BalanceDTO;
import com.afb.pos_backend.dashboard.dto.DashboardSummaryDTO;
import com.afb.pos_backend.dashboard.dto.MovementDTO;
import com.afb.pos_backend.inventory.dto.LowStockItemDTO;

import java.time.LocalDate;
import java.util.List;

public interface DashboardService {

    /**
     * Indicadores del usuario autenticado para el día indicado.
     *
     * @param date día a consultar; si es nulo se usa la fecha actual del servidor.
     */
    DashboardSummaryDTO getSummary(LocalDate date);

    /**
     * Ingresos vs gastos del usuario dentro del rango de fechas, con el desglose por método de pago y por categoría.
     *
     * @param username    usuario dueño; nulo o vacío para el usuario autenticado (solo ADMIN puede indicar otro).
     * @param initialDate primer día; nulo para el acumulado de todo el historial.
     * @param endDate     último día (obligatorio).
     */
    BalanceDTO getBalance(String username, LocalDate initialDate, LocalDate endDate);

    /**
     * Facturas y gastos de un día en una sola lista, de lo más reciente a lo más antiguo.
     *
     * @param username usuario dueño; nulo o vacío para el usuario autenticado (solo ADMIN puede indicar otro).
     * @param date     día a consultar; si es nulo se usa la fecha actual del servidor.
     * @param limit    cantidad máxima de movimientos.
     */
    List<MovementDTO> getMovements(String username, LocalDate date, int limit);

    /**
     * Productos activos del usuario con el stock en el mínimo o por debajo.
     *
     * @param username usuario dueño; nulo o vacío para el usuario autenticado (solo ADMIN puede indicar otro).
     */
    List<LowStockItemDTO> getLowStockItems(String username);
}
