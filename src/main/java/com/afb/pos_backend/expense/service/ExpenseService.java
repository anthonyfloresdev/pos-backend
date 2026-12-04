package com.afb.pos_backend.expense.service;

import com.afb.pos_backend.expense.dto.CategoryTotalDTO;
import com.afb.pos_backend.expense.dto.ExpenseDTO;
import com.afb.pos_backend.payment.dto.PaymentMethodTotalDTO;
import org.springframework.data.domain.Page;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

public interface ExpenseService {

    /**
     * Registra un gasto. Si tiene detalles es una compra: el monto se calcula con los detalles
     * y la cantidad de cada producto se suma a su inventario.
     */
    ExpenseDTO createExpense(ExpenseDTO expense);

    /**
     * Todos los gastos de todos los usuarios (uso exclusivo de ADMIN), del más reciente al más antiguo.
     */
    Page<ExpenseDTO> getAllExpenses(int page, int size);

    /**
     * Gastos no anulados del usuario dentro del rango de fechas, del más reciente al más antiguo.
     *
     * @param username   usuario dueño; nulo o vacío para el usuario autenticado (solo ADMIN puede indicar otro).
     * @param categoryId categoría opcional por la que filtrar.
     * @param search     texto opcional a buscar en la descripción o el proveedor.
     */
    Page<ExpenseDTO> getExpenses(String username, LocalDate initialDate, LocalDate endDate,
                                 String categoryId, String search, int page, int size);

    /**
     * Monto total de los gastos no anulados del usuario dentro del rango de fechas.
     */
    BigDecimal getTotalAmount(String username, LocalDate initialDate, LocalDate endDate);

    /**
     * Monto gastado por categoría dentro del rango de fechas, de la categoría con más gasto a la de menos.
     */
    List<CategoryTotalDTO> getTotalsByCategory(String username, LocalDate initialDate, LocalDate endDate);

    /**
     * Total gastado por método de pago dentro del rango de fechas (gastos no anulados).
     */
    List<PaymentMethodTotalDTO> getTotalsByPaymentMethod(String username, LocalDate initialDate, LocalDate endDate);

    /**
     * Cantidad de gastos no anulados del usuario dentro del rango de fechas.
     */
    long countExpenses(String username, LocalDate initialDate, LocalDate endDate);

    ExpenseDTO getExpense(String uid);

    /**
     * Actualiza los datos generales del gasto. Los detalles de una compra no se modifican:
     * para corregirlos se anula el gasto y se registra de nuevo.
     */
    ExpenseDTO updateExpense(ExpenseDTO expense);

    /**
     * Anula el gasto. Si es una compra, resta del inventario lo que había sumado.
     */
    String deleteExpense(String uid);
}
