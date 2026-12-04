package com.afb.pos_backend.dashboard.service.implement;

import com.afb.pos_backend.client.service.ClientService;
import com.afb.pos_backend.dashboard.dto.DashboardSummaryDTO;
import com.afb.pos_backend.dashboard.service.DashboardService;
import com.afb.pos_backend.invoce.service.InvoiceService;
import lombok.AllArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;

/**
 * Compone los indicadores a partir de los servicios de cada módulo,
 * de modo que las reglas de pertenencia y filtros se mantienen en un solo lugar.
 */
@Service
@AllArgsConstructor
@Transactional(readOnly = true)
public class DashboardServiceImplementation implements DashboardService {

    private final InvoiceService invoiceService;
    private final ClientService clientService;

    @Override
    public DashboardSummaryDTO getSummary(LocalDate date) {
        LocalDate day = date != null ? date : LocalDate.now();
        return new DashboardSummaryDTO(
                day,
                invoiceService.countInvoices(null, day, day),
                invoiceService.getTotalAmount(null, day, day),
                clientService.countClients(null)
        );
    }
}
