package com.afb.pos_backend.expense.controller;

import com.afb.pos_backend.expense.dto.ExpenseDTO;
import com.afb.pos_backend.expense.service.ExpenseService;
import jakarta.validation.Valid;
import lombok.AllArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.HashMap;
import java.util.Map;

@RestController
@RequestMapping("/v1/expenses")
@AllArgsConstructor
public class ExpenseController {

    private final ExpenseService service;

    @PostMapping(path = "", consumes = {MediaType.APPLICATION_JSON_VALUE}, produces = {MediaType.APPLICATION_JSON_VALUE})
    public ResponseEntity<ExpenseDTO> createExpense(@RequestBody @Valid ExpenseDTO expense) {
        return ResponseEntity.status(HttpStatus.OK).body(service.createExpense(expense));
    }

    /**
     * Gastos no anulados del usuario autenticado dentro del rango de fechas, del más reciente al más antiguo.
     * Filtros opcionales: categoría y búsqueda en descripción o proveedor.
     * Un ADMIN puede indicar el parámetro username para consultar los de otro usuario.
     */
    @GetMapping(path = "", produces = {MediaType.APPLICATION_JSON_VALUE})
    public ResponseEntity<Page<ExpenseDTO>> getExpenses(
            @RequestParam LocalDate initialDate,
            @RequestParam LocalDate endDate,
            @RequestParam(required = false) String categoryId,
            @RequestParam(required = false) String search,
            @RequestParam(required = false) String username,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "5") int size
    ) {
        return ResponseEntity.status(HttpStatus.OK)
                .body(service.getExpenses(username, initialDate, endDate, categoryId, search, page, size));
    }

    /**
     * Monto total de los gastos del usuario autenticado dentro del rango de fechas.
     */
    @GetMapping(path = "/total", produces = {MediaType.APPLICATION_JSON_VALUE})
    public ResponseEntity<Map<String, BigDecimal>> getTotal(
            @RequestParam LocalDate initialDate,
            @RequestParam LocalDate endDate,
            @RequestParam(required = false) String username
    ) {
        Map<String, BigDecimal> response = new HashMap<>();
        response.put("total", service.getTotalAmount(username, initialDate, endDate));
        return ResponseEntity.status(HttpStatus.OK).body(response);
    }

    @PreAuthorize("hasRole('ADMIN')")
    @GetMapping(path = "/all", produces = {MediaType.APPLICATION_JSON_VALUE})
    public ResponseEntity<Page<ExpenseDTO>> getAllExpenses(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "5") int size) {
        return ResponseEntity.status(HttpStatus.OK).body(service.getAllExpenses(page, size));
    }

    @GetMapping(path = "/{id}", produces = {MediaType.APPLICATION_JSON_VALUE})
    public ResponseEntity<ExpenseDTO> getExpense(@PathVariable("id") String id) {
        return ResponseEntity.status(HttpStatus.OK).body(service.getExpense(id));
    }

    @PutMapping(path = "", consumes = {MediaType.APPLICATION_JSON_VALUE}, produces = {MediaType.APPLICATION_JSON_VALUE})
    public ResponseEntity<ExpenseDTO> updateExpense(@RequestBody @Valid ExpenseDTO expense) {
        return ResponseEntity.status(HttpStatus.OK).body(service.updateExpense(expense));
    }

    /**
     * Anula el gasto. Si es una compra de productos, resta del inventario lo que había sumado.
     */
    @DeleteMapping(path = "/{id}", produces = {MediaType.APPLICATION_JSON_VALUE})
    public ResponseEntity<Map<String, Object>> deleteExpense(@PathVariable("id") String id) {
        Map<String, Object> response = new HashMap<>();
        response.put("message", service.deleteExpense(id));
        return ResponseEntity.status(HttpStatus.OK).body(response);
    }
}
