package com.afb.pos_backend.dashboard.service;

import com.afb.pos_backend.client.dto.ClientDTO;
import com.afb.pos_backend.client.service.ClientService;
import com.afb.pos_backend.dashboard.dto.BalanceDTO;
import com.afb.pos_backend.dashboard.dto.MovementDTO;
import com.afb.pos_backend.dashboard.dto.MovementDTO.MovementType;
import com.afb.pos_backend.dashboard.dto.PaymentMethodBalanceDTO;
import com.afb.pos_backend.dashboard.service.implement.DashboardServiceImplementation;
import com.afb.pos_backend.expense.dto.ExpenseCategoryDTO;
import com.afb.pos_backend.expense.dto.ExpenseDTO;
import com.afb.pos_backend.expense.service.ExpenseService;
import com.afb.pos_backend.inventory.service.InventoryService;
import com.afb.pos_backend.invoce.dto.InvoiceDTO;
import com.afb.pos_backend.invoce.dto.InvoiceDetailDTO;
import com.afb.pos_backend.invoce.service.InvoiceService;
import com.afb.pos_backend.item.dto.ItemDTO;
import com.afb.pos_backend.payment.dto.PaymentMethodDTO;
import com.afb.pos_backend.payment.dto.PaymentMethodTotalDTO;
import com.afb.pos_backend.payment.service.PaymentMethodService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;
import org.springframework.data.domain.PageImpl;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
public class DashboardServiceTest {

    private static final LocalDate DAY = LocalDate.of(2026, 12, 4);

    @Mock
    private InvoiceService invoiceService;
    @Mock
    private ClientService clientService;
    @Mock
    private ExpenseService expenseService;
    @Mock
    private InventoryService inventoryService;
    @Mock
    private PaymentMethodService paymentMethodService;

    @InjectMocks
    private DashboardServiceImplementation service;

    @BeforeEach
    void setup() {
        when(paymentMethodService.findAllPaymentMethods()).thenReturn(List.of(
                new PaymentMethodDTO("01", "Efectivo", false),
                new PaymentMethodDTO("02", "Tarjeta", false),
                new PaymentMethodDTO("06", "SINPE Móvil", false),
                new PaymentMethodDTO("CJ", "Canje", true)
        ));
        when(invoiceService.getTotalAmount(any(), any(), any())).thenReturn(new BigDecimal("50000"));
        when(expenseService.getTotalAmount(any(), any(), any())).thenReturn(new BigDecimal("20000"));
        when(invoiceService.countInvoices(any(), any(), any())).thenReturn(6L);
        when(expenseService.countExpenses(any(), any(), any())).thenReturn(2L);
        when(invoiceService.getTotalsByPaymentMethod(any(), any(), any())).thenReturn(List.of(
                new PaymentMethodTotalDTO("01", "Efectivo", new BigDecimal("30000")),
                new PaymentMethodTotalDTO("06", "SINPE Móvil", new BigDecimal("20000")),
                new PaymentMethodTotalDTO("CJ", "Canje", BigDecimal.ZERO)
        ));
        when(expenseService.getTotalsByPaymentMethod(any(), any(), any())).thenReturn(List.of(
                new PaymentMethodTotalDTO("01", "Efectivo", new BigDecimal("5000")),
                new PaymentMethodTotalDTO("04", "Transferencia o depósito bancario", new BigDecimal("15000"))
        ));
        when(expenseService.getTotalsByCategory(any(), any(), any())).thenReturn(List.of());
    }

    @Test
    @DisplayName("El balance da totales, cantidades y el desglose por método de pago sin Canje.")
    void testBalance() {
        BalanceDTO balance = service.getBalance(null, DAY, DAY);

        assertThat(balance.balance()).isEqualByComparingTo("30000");
        assertThat(balance.invoicesCount()).isEqualTo(6);
        assertThat(balance.expensesCount()).isEqualTo(2);
        assertThat(balance.byPaymentMethod()).extracting(PaymentMethodBalanceDTO::code)
                .containsExactly("01", "02", "06", "04");

        PaymentMethodBalanceDTO cash = balance.byPaymentMethod().get(0);
        assertThat(cash.income()).isEqualByComparingTo("30000");
        assertThat(cash.expenses()).isEqualByComparingTo("5000");
        assertThat(cash.balance()).isEqualByComparingTo("25000");

        PaymentMethodBalanceDTO card = balance.byPaymentMethod().get(1);
        assertThat(card.income()).isEqualByComparingTo("0");
        assertThat(card.balance()).isEqualByComparingTo("0");

        PaymentMethodBalanceDTO transfer = balance.byPaymentMethod().get(3);
        assertThat(transfer.balance()).isEqualByComparingTo("-15000");
    }

    @Test
    @DisplayName("Sin fecha inicial el balance es el acumulado de todo el historial.")
    void testAccumulatedBalance() {
        BalanceDTO balance = service.getBalance(null, null, DAY);

        assertThat(balance.initialDate()).isNull();
        verify(invoiceService).getTotalAmount(isNull(), eq(LocalDate.of(2000, 1, 1)), eq(DAY));
        verify(expenseService).getTotalAmount(isNull(), eq(LocalDate.of(2000, 1, 1)), eq(DAY));
    }

    @Test
    @DisplayName("Los movimientos unen facturas y gastos: facturas por hora descendente y luego los gastos.")
    void testMovements() {
        when(invoiceService.getInvoices(any(), eq(DAY), eq(DAY), eq(0), anyInt())).thenReturn(new PageImpl<>(List.of(
                invoice("F-1", LocalTime.of(9, 30), "Carlos Mora", "6000"),
                invoice("F-2", LocalTime.of(10, 40), "Juan Pérez", "9000")
        )));
        when(expenseService.getExpenses(any(), eq(DAY), eq(DAY), isNull(), isNull(), eq(0), anyInt()))
                .thenReturn(new PageImpl<>(List.of(expense())));

        List<MovementDTO> movements = service.getMovements(null, DAY, 20);

        assertThat(movements).extracting(MovementDTO::id).containsExactly("F-2", "F-1", "G-1");
        MovementDTO first = movements.get(0);
        assertThat(first.type()).isEqualTo(MovementType.INCOME);
        assertThat(first.title()).isEqualTo("Juan Pérez");
        assertThat(first.detail()).isEqualTo("Corte + Barba");
        assertThat(first.paymentMethod()).isEqualTo("Efectivo");
        MovementDTO last = movements.get(2);
        assertThat(last.type()).isEqualTo(MovementType.EXPENSE);
        assertThat(last.detail()).isEqualTo("Servicios públicos");
        assertThat(last.time()).isNull();
    }

    @Test
    @DisplayName("El límite de movimientos se respeta y nunca supera el máximo de página.")
    void testMovementsLimit() {
        when(invoiceService.getInvoices(any(), any(), any(), anyInt(), anyInt())).thenReturn(new PageImpl<>(List.of(
                invoice("F-1", LocalTime.of(9, 30), "Carlos Mora", "6000"),
                invoice("F-2", LocalTime.of(10, 40), "Juan Pérez", "9000")
        )));
        when(expenseService.getExpenses(any(), any(), any(), any(), any(), anyInt(), anyInt()))
                .thenReturn(new PageImpl<>(List.of(expense())));

        assertThat(service.getMovements(null, DAY, 2)).hasSize(2);

        service.getMovements(null, DAY, 5000);
        verify(invoiceService).getInvoices(isNull(), eq(DAY), eq(DAY), eq(0), eq(100));
    }

    private InvoiceDTO invoice(String id, LocalTime time, String clientName, String total) {
        ClientDTO client = new ClientDTO();
        client.setCompleteName(clientName);
        InvoiceDTO invoice = new InvoiceDTO();
        invoice.setId(id);
        invoice.setDate(LocalDateTime.of(DAY, time));
        invoice.setClient(client);
        invoice.setTotal(new BigDecimal(total));
        invoice.setPaymentMethod(new PaymentMethodDTO("01", "Efectivo", false));
        invoice.setDetails(List.of(detail("Corte"), detail("Barba")));
        return invoice;
    }

    private InvoiceDetailDTO detail(String itemName) {
        ItemDTO item = new ItemDTO();
        item.setName(itemName);
        InvoiceDetailDTO detail = new InvoiceDetailDTO();
        detail.setItem(item);
        return detail;
    }

    private ExpenseDTO expense() {
        ExpenseCategoryDTO category = new ExpenseCategoryDTO();
        category.setName("Servicios públicos");
        ExpenseDTO expense = new ExpenseDTO();
        expense.setId("G-1");
        expense.setDate(DAY);
        expense.setDescription("Recibo de luz");
        expense.setCategory(category);
        expense.setAmount(new BigDecimal("38200"));
        expense.setPaymentMethod(new PaymentMethodDTO("06", "SINPE Móvil", false));
        return expense;
    }
}
