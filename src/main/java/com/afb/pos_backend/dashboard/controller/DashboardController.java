package com.afb.pos_backend.dashboard.controller;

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
}
