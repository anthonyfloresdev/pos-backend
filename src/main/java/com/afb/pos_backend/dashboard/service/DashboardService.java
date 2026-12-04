package com.afb.pos_backend.dashboard.service;

import com.afb.pos_backend.dashboard.dto.BalanceDTO;
import com.afb.pos_backend.dashboard.dto.DashboardSummaryDTO;

import java.time.LocalDate;

public interface DashboardService {

    /**
     * Indicadores del usuario autenticado para el día indicado.
     *
     * @param date día a consultar; si es nulo se usa la fecha actual del servidor.
     */
    DashboardSummaryDTO getSummary(LocalDate date);

    /**
     * Ingresos vs gastos del usuario dentro del rango de fechas.
     *
     * @param username usuario dueño; nulo o vacío para el usuario autenticado (solo ADMIN puede indicar otro).
     */
    BalanceDTO getBalance(String username, LocalDate initialDate, LocalDate endDate);
}
