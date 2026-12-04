package com.afb.pos_backend.dashboard.service.implement;

import com.afb.pos_backend.client.service.ClientService;
import com.afb.pos_backend.dashboard.dto.BalanceDTO;
import com.afb.pos_backend.dashboard.dto.DashboardSummaryDTO;
import com.afb.pos_backend.dashboard.service.DashboardService;
import com.afb.pos_backend.expense.service.ExpenseService;
import com.afb.pos_backend.invoce.service.InvoiceService;
import lombok.AllArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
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
    private final ExpenseService expenseService;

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

    @Override
    public BalanceDTO getBalance(String username, LocalDate initialDate, LocalDate endDate) {
        // Los gastos validan primero el rango de fechas (obligatorias y en orden).
        BigDecimal expenses = expenseService.getTotalAmount(username, initialDate, endDate);
        BigDecimal income = invoiceService.getTotalAmount(username, initialDate, endDate);
        return new BalanceDTO(
                initialDate,
                endDate,
                income,
                expenses,
                income.subtract(expenses),
                expenseService.getTotalsByCategory(username, initialDate, endDate)
        );
    }
}
