package com.afb.pos_backend.dashboard.service.implement;

import com.afb.pos_backend.client.dto.ClientDTO;
import com.afb.pos_backend.client.service.ClientService;
import com.afb.pos_backend.common.pagination.PaginationUtils;
import com.afb.pos_backend.dashboard.dto.BalanceDTO;
import com.afb.pos_backend.dashboard.dto.DashboardSummaryDTO;
import com.afb.pos_backend.dashboard.dto.MovementDTO;
import com.afb.pos_backend.dashboard.dto.MovementDTO.MovementType;
import com.afb.pos_backend.dashboard.dto.PaymentMethodBalanceDTO;
import com.afb.pos_backend.dashboard.service.DashboardService;
import com.afb.pos_backend.expense.dto.ExpenseDTO;
import com.afb.pos_backend.expense.service.ExpenseService;
import com.afb.pos_backend.inventory.dto.LowStockItemDTO;
import com.afb.pos_backend.inventory.service.InventoryService;
import com.afb.pos_backend.invoce.dto.InvoiceDTO;
import com.afb.pos_backend.invoce.dto.InvoiceDetailDTO;
import com.afb.pos_backend.invoce.service.InvoiceService;
import com.afb.pos_backend.item.dto.ItemDTO;
import com.afb.pos_backend.payment.dto.PaymentMethodDTO;
import com.afb.pos_backend.payment.dto.PaymentMethodTotalDTO;
import com.afb.pos_backend.payment.service.PaymentMethodService;
import lombok.AllArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/**
 * Compone los indicadores a partir de los servicios de cada módulo,
 * de modo que las reglas de pertenencia y filtros se mantienen en un solo lugar.
 */
@Service
@AllArgsConstructor
@Transactional(readOnly = true)
public class DashboardServiceImplementation implements DashboardService {

    /**
     * Fecha desde la que se cuenta el acumulado cuando no se indica la fecha inicial:
     * anterior a cualquier registro posible del sistema.
     */
    static final LocalDate HISTORY_START = LocalDate.of(2000, 1, 1);

    private final InvoiceService invoiceService;
    private final ClientService clientService;
    private final ExpenseService expenseService;
    private final InventoryService inventoryService;
    private final PaymentMethodService paymentMethodService;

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
        LocalDate from = initialDate != null ? initialDate : HISTORY_START;
        // Los gastos validan primero el rango de fechas (obligatorias y en orden).
        BigDecimal expenses = expenseService.getTotalAmount(username, from, endDate);
        BigDecimal income = invoiceService.getTotalAmount(username, from, endDate);
        return new BalanceDTO(
                initialDate,
                endDate,
                income,
                expenses,
                income.subtract(expenses),
                invoiceService.countInvoices(username, from, endDate),
                expenseService.countExpenses(username, from, endDate),
                balanceByPaymentMethod(
                        invoiceService.getTotalsByPaymentMethod(username, from, endDate),
                        expenseService.getTotalsByPaymentMethod(username, from, endDate)
                ),
                expenseService.getTotalsByCategory(username, from, endDate)
        );
    }

    @Override
    public List<MovementDTO> getMovements(String username, LocalDate date, int limit) {
        LocalDate day = date != null ? date : LocalDate.now();
        int size = Math.min(Math.max(limit, 1), PaginationUtils.MAX_PAGE_SIZE);

        Stream<MovementDTO> invoices = invoiceService.getInvoices(username, day, day, 0, size)
                .stream()
                .map(this::toMovement);
        Stream<MovementDTO> expenses = expenseService.getExpenses(username, day, day, null, null, 0, size)
                .stream()
                .map(this::toMovement);

        // Los gastos no tienen hora: quedan después de las facturas del mismo día.
        return Stream.concat(invoices, expenses)
                .sorted(Comparator.comparing(MovementDTO::date).reversed()
                        .thenComparing(MovementDTO::time, Comparator.nullsLast(Comparator.reverseOrder())))
                .limit(size)
                .toList();
    }

    @Override
    public List<LowStockItemDTO> getLowStockItems(String username) {
        return inventoryService.getLowStockItems(username);
    }

    /**
     * Une los totales de facturas y gastos por método de pago.
     * Los métodos visibles aparecen siempre (aunque estén en 0), en el orden del catálogo;
     * los de canje se omiten porque no mueven dinero.
     */
    private List<PaymentMethodBalanceDTO> balanceByPaymentMethod(List<PaymentMethodTotalDTO> income,
                                                                 List<PaymentMethodTotalDTO> expenses) {
        List<PaymentMethodDTO> catalog = paymentMethodService.findAllPaymentMethods();
        List<String> exchangeCodes = catalog.stream()
                .filter(method -> Boolean.TRUE.equals(method.getExchange()))
                .map(PaymentMethodDTO::getCode)
                .toList();

        Map<String, String> descriptions = new LinkedHashMap<>();
        catalog.stream()
                .filter(method -> !exchangeCodes.contains(method.getCode()))
                .forEach(method -> descriptions.put(method.getCode(), method.getDescription()));
        // Un método oculto del catálogo que tenga movimientos también se muestra.
        Stream.concat(income.stream(), expenses.stream())
                .filter(total -> !exchangeCodes.contains(total.code()))
                .forEach(total -> descriptions.putIfAbsent(total.code(), total.description()));

        Map<String, BigDecimal> incomeByCode = totalsByCode(income);
        Map<String, BigDecimal> expensesByCode = totalsByCode(expenses);

        List<PaymentMethodBalanceDTO> result = new ArrayList<>();
        descriptions.forEach((code, description) -> {
            BigDecimal in = incomeByCode.getOrDefault(code, BigDecimal.ZERO);
            BigDecimal out = expensesByCode.getOrDefault(code, BigDecimal.ZERO);
            result.add(new PaymentMethodBalanceDTO(code, description, in, out, in.subtract(out)));
        });
        return result;
    }

    private Map<String, BigDecimal> totalsByCode(List<PaymentMethodTotalDTO> totals) {
        return totals.stream().collect(Collectors.toMap(PaymentMethodTotalDTO::code, PaymentMethodTotalDTO::total, BigDecimal::add));
    }

    private MovementDTO toMovement(InvoiceDTO invoice) {
        ClientDTO client = invoice.getClient();
        String items = invoice.getDetails().stream()
                .map(InvoiceDetailDTO::getItem)
                .filter(Objects::nonNull)
                .map(ItemDTO::getName)
                .collect(Collectors.joining(" + "));
        return new MovementDTO(
                MovementType.INCOME,
                invoice.getId(),
                invoice.getDate().toLocalDate(),
                invoice.getDate().toLocalTime(),
                client != null ? client.getCompleteName() : null,
                items,
                invoice.getPaymentMethod() != null ? invoice.getPaymentMethod().getDescription() : null,
                invoice.getTotal()
        );
    }

    private MovementDTO toMovement(ExpenseDTO expense) {
        return new MovementDTO(
                MovementType.EXPENSE,
                expense.getId(),
                expense.getDate(),
                null,
                expense.getDescription(),
                expense.getCategory() != null ? expense.getCategory().getName() : null,
                expense.getPaymentMethod() != null ? expense.getPaymentMethod().getDescription() : null,
                expense.getAmount()
        );
    }
}
