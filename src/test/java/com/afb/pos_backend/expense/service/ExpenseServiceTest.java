package com.afb.pos_backend.expense.service;

import com.afb.pos_backend.common.constant.MessageConstant;
import com.afb.pos_backend.common.dto.ItemType;
import com.afb.pos_backend.common.security.CurrentUserProvider;
import com.afb.pos_backend.config.exception.model.BadRequestException;
import com.afb.pos_backend.expense.dto.ExpenseCategoryDTO;
import com.afb.pos_backend.expense.dto.ExpenseDTO;
import com.afb.pos_backend.expense.dto.ExpenseDetailDTO;
import com.afb.pos_backend.expense.persistence.entity.Expense;
import com.afb.pos_backend.expense.persistence.entity.ExpenseCategory;
import com.afb.pos_backend.expense.persistence.entity.ExpenseDetail;
import com.afb.pos_backend.expense.persistence.repository.ExpenseRepository;
import com.afb.pos_backend.expense.service.implement.ExpenseServiceImplementation;
import com.afb.pos_backend.inventory.persistence.entity.Inventory;
import com.afb.pos_backend.item.dto.ItemDTO;
import com.afb.pos_backend.item.persistence.entity.Item;
import com.afb.pos_backend.item.persistence.repository.ItemRepository;
import com.afb.pos_backend.payment.dto.PaymentMethodDTO;
import com.afb.pos_backend.payment.persistence.entity.PaymentMethod;
import com.afb.pos_backend.payment.persistence.repository.PaymentMethodRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.Spy;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;
import org.modelmapper.ModelMapper;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
public class ExpenseServiceTest {

    @Mock
    private ExpenseRepository repository;
    @Mock
    private ExpenseCategoryService categoryService;
    @Mock
    private ItemRepository itemRepository;
    @Mock
    private PaymentMethodRepository paymentMethodRepository;
    @Spy
    private ModelMapper mapper = new ModelMapper();
    @Mock
    private CurrentUserProvider currentUser;

    @InjectMocks
    private ExpenseServiceImplementation service;

    private Item product;
    private Inventory inventory;

    @BeforeEach
    void setup() {
        when(currentUser.getCurrentUsername()).thenReturn("barbero1");
        when(currentUser.canAccess(any())).thenReturn(true);
        when(categoryService.findUsableCategory(eq("CAT-1"), any())).thenReturn(new ExpenseCategory("CAT-1", "Compra de productos", true));
        when(paymentMethodRepository.findById("01")).thenReturn(Optional.of(new PaymentMethod("01", "Efectivo", true, false)));
        when(repository.save(any(Expense.class))).thenAnswer(invocation -> invocation.getArgument(0));

        product = new Item();
        product.setId("ITEM-1");
        product.setName("Cera");
        product.setType(ItemType.PRODUCT);
        inventory = new Inventory();
        inventory.setStock(2);
        product.setInventory(inventory);
        when(itemRepository.findById("ITEM-1")).thenReturn(Optional.of(product));
    }

    private ExpenseDTO expense(BigDecimal amount) {
        ExpenseCategoryDTO category = new ExpenseCategoryDTO();
        category.setId("CAT-1");

        ExpenseDTO expense = new ExpenseDTO();
        expense.setDate(LocalDate.of(2026, 12, 1));
        expense.setCategory(category);
        expense.setDescription("  Compra de ceras  ");
        expense.setAmount(amount);
        expense.setPaymentMethod(new PaymentMethodDTO("01", null, null));
        expense.setSupplier("   ");
        return expense;
    }

    private ExpenseDetailDTO detail(int quantity, String unitCost) {
        ItemDTO item = new ItemDTO();
        item.setId("ITEM-1");
        ExpenseDetailDTO detail = new ExpenseDetailDTO();
        detail.setItem(item);
        detail.setQuantity(quantity);
        detail.setUnitCost(new BigDecimal(unitCost));
        return detail;
    }

    private Expense savedExpense() {
        ArgumentCaptor<Expense> captor = ArgumentCaptor.forClass(Expense.class);
        verify(repository).save(captor.capture());
        return captor.getValue();
    }

    @Test
    @DisplayName("Un gasto simple guarda el monto recibido y limpia los textos.")
    void testCreateSimpleExpense() {
        service.createExpense(expense(new BigDecimal("150000")));

        Expense saved = savedExpense();
        assertThat(saved.getAmount()).isEqualByComparingTo("150000");
        assertThat(saved.getDescription()).isEqualTo("Compra de ceras");
        assertThat(saved.getSupplier()).isNull();
        assertThat(saved.getPaymentMethod().getDescription()).isEqualTo("Efectivo");
        assertThat(saved.isPurchase()).isFalse();
    }

    @Test
    @DisplayName("Un gasto simple sin monto o en 0 se rechaza.")
    void testCreateSimpleExpenseWithoutAmount() {
        assertThrows(BadRequestException.class, () -> service.createExpense(expense(BigDecimal.ZERO)));
        assertThrows(BadRequestException.class, () -> service.createExpense(expense(null)));

        verify(repository, never()).save(any(Expense.class));
    }

    @Test
    @DisplayName("Un gasto con el método de pago Canje se rechaza.")
    void testCreateExpenseWithExchangeMethod() {
        when(paymentMethodRepository.findById("CJ")).thenReturn(Optional.of(new PaymentMethod("CJ", "Canje", true, true)));
        ExpenseDTO expense = expense(new BigDecimal("5000"));
        expense.setPaymentMethod(new PaymentMethodDTO("CJ", null, null));

        BadRequestException error = assertThrows(BadRequestException.class, () -> service.createExpense(expense));

        assertThat(error.getMessage()).isEqualTo(MessageConstant.EXPENSE_EXCHANGE_METHOD_ERROR);
        verify(repository, never()).save(any(Expense.class));
    }

    @Test
    @DisplayName("Una compra calcula el monto con sus detalles y suma el stock.")
    void testCreatePurchase() {
        ExpenseDTO expense = expense(new BigDecimal("1"));
        expense.setDetails(List.of(detail(5, "2500"), detail(1, "1000")));

        service.createExpense(expense);

        Expense saved = savedExpense();
        assertThat(saved.getAmount()).isEqualByComparingTo("13500");
        assertThat(saved.getDetails()).hasSize(2);
        assertThat(saved.getDetails().get(0).getTotal()).isEqualByComparingTo("12500");
        assertThat(inventory.getStock()).isEqualTo(8);
    }

    @Test
    @DisplayName("No se puede comprar un servicio.")
    void testCreatePurchaseOfService() {
        product.setType(ItemType.SERVICE);
        ExpenseDTO expense = expense(null);
        expense.setDetails(List.of(detail(1, "1000")));

        assertThrows(BadRequestException.class, () -> service.createExpense(expense));

        assertThat(inventory.getStock()).isEqualTo(2);
        verify(repository, never()).save(any(Expense.class));
    }

    @Test
    @DisplayName("Editar una compra no cambia su monto ni sus detalles.")
    void testUpdatePurchaseKeepsAmount() {
        Expense purchase = purchaseWithStockAdded(5);
        purchase.setAmount(new BigDecimal("12500"));
        when(repository.findById("EXP-1")).thenReturn(Optional.of(purchase));

        ExpenseDTO changes = expense(new BigDecimal("999"));
        changes.setId("EXP-1");
        changes.setDescription("Editada");
        changes.setDetails(List.of(detail(50, "1")));

        service.updateExpense(changes);

        assertThat(purchase.getDescription()).isEqualTo("Editada");
        assertThat(purchase.getAmount()).isEqualByComparingTo("12500");
        assertThat(purchase.getDetails()).hasSize(1);
        assertThat(inventory.getStock()).isEqualTo(2);
    }

    @Test
    @DisplayName("Anular una compra resta del stock lo que había sumado.")
    void testAnnulPurchaseRevertsStock() {
        inventory.setStock(7);
        Expense purchase = purchaseWithStockAdded(5);
        when(repository.findById("EXP-1")).thenReturn(Optional.of(purchase));

        service.deleteExpense("EXP-1");

        assertThat(purchase.isAnnulled()).isTrue();
        assertThat(inventory.getStock()).isEqualTo(2);
    }

    @Test
    @DisplayName("No se anula una compra si el stock actual es menor a lo comprado.")
    void testAnnulPurchaseWithoutEnoughStock() {
        inventory.setStock(3);
        Expense purchase = purchaseWithStockAdded(5);
        when(repository.findById("EXP-1")).thenReturn(Optional.of(purchase));

        assertThrows(BadRequestException.class, () -> service.deleteExpense("EXP-1"));

        assertThat(purchase.isAnnulled()).isFalse();
        assertThat(inventory.getStock()).isEqualTo(3);
    }

    @Test
    @DisplayName("Un gasto anulado no se puede anular de nuevo.")
    void testAnnulTwice() {
        inventory.setStock(7);
        Expense purchase = purchaseWithStockAdded(5);
        purchase.setAnnulled(true);
        when(repository.findById("EXP-1")).thenReturn(Optional.of(purchase));

        assertThrows(BadRequestException.class, () -> service.deleteExpense("EXP-1"));

        assertThat(inventory.getStock()).isEqualTo(7);
    }

    @Test
    @DisplayName("Un rango de fechas invertido se rechaza.")
    void testInvertedDateRange() {
        assertThrows(BadRequestException.class,
                () -> service.getTotalAmount(null, LocalDate.of(2026, 12, 31), LocalDate.of(2026, 12, 1)));
    }

    private Expense purchaseWithStockAdded(int quantity) {
        Expense purchase = new Expense();
        purchase.setId("EXP-1");
        purchase.setCreatedBy("barbero1");
        purchase.setAnnulled(false);
        ExpenseDetail detail = new ExpenseDetail();
        detail.setItem(product);
        detail.setQuantity(quantity);
        detail.setUnitCost(new BigDecimal("2500"));
        detail.setTotal(new BigDecimal("2500").multiply(BigDecimal.valueOf(quantity)));
        purchase.addDetail(detail);
        return purchase;
    }
}
