package com.afb.pos_backend.dashboard.controller;

import com.afb.pos_backend.dashboard.dto.BalanceDTO;
import com.afb.pos_backend.dashboard.dto.DashboardSummaryDTO;
import com.afb.pos_backend.dashboard.service.DashboardService;
import lombok.AllArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;

@RestController
@RequestMapping("/v1/dashboard")
@AllArgsConstructor
public class DashboardController {

    private final DashboardService service;

    /**
     * Indicadores del tablero principal del usuario autenticado.
     * Se recomienda que el cliente envíe la fecha local del dispositivo para evitar diferencias de zona horaria.
     */
    @GetMapping(path = "/summary", produces = {MediaType.APPLICATION_JSON_VALUE})
    public ResponseEntity<DashboardSummaryDTO> getSummary(@RequestParam(required = false) LocalDate date) {
        return ResponseEntity.status(HttpStatus.OK).body(service.getSummary(date));
    }

    /**
     * Ingresos vs gastos del usuario autenticado dentro del rango de fechas, con los gastos por categoría.
     * Un ADMIN puede indicar el parámetro username para consultar los de otro usuario.
     */
    @GetMapping(path = "/balance", produces = {MediaType.APPLICATION_JSON_VALUE})
    public ResponseEntity<BalanceDTO> getBalance(
            @RequestParam LocalDate initialDate,
            @RequestParam LocalDate endDate,
            @RequestParam(required = false) String username
    ) {
        return ResponseEntity.status(HttpStatus.OK).body(service.getBalance(username, initialDate, endDate));
    }
}
