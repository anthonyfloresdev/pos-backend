package com.afb.pos_backend.expense.dto;

import com.afb.pos_backend.payment.dto.PaymentMethodDTO;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class ExpenseDTO {
    private String id;

    @NotNull(message = "La fecha es obligatoria.")
    private LocalDate date;

    @NotNull(message = "La categoría es obligatoria.")
    private ExpenseCategoryDTO category;

    @NotBlank(message = "La descripción es obligatoria.")
    @Size(max = 255, message = "La descripción no puede superar los 255 caracteres.")
    private String description;

    /**
     * Monto del gasto. Si tiene detalles se ignora y se calcula como la suma de los detalles.
     */
    private BigDecimal amount;

    @NotNull(message = "El método de pago es requerido.")
    private PaymentMethodDTO paymentMethod;

    @Size(max = 150, message = "El proveedor no puede superar los 150 caracteres.")
    private String supplier;

    @Size(max = 100, message = "El número de comprobante no puede superar los 100 caracteres.")
    private String receiptNumber;

    /**
     * Solo lectura: se anula con DELETE /v1/expenses/{id}.
     */
    private Boolean annulled;

    /**
     * Productos comprados (opcional). Solo se indican al crear el gasto; al editar se ignoran.
     */
    @Valid
    private List<ExpenseDetailDTO> details = new ArrayList<>();
}
