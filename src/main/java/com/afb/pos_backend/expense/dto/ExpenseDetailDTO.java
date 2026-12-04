package com.afb.pos_backend.expense.dto;

import com.afb.pos_backend.item.dto.ItemDTO;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class ExpenseDetailDTO {
    private String id;

    @NotNull(message = "La referencia al producto es obligatoria.")
    private ItemDTO item;

    @Min(value = 1, message = "La cantidad debe ser mayor a 0.")
    private int quantity;

    @NotNull(message = "El costo unitario es obligatorio.")
    @DecimalMin(value = "0.0", inclusive = false, message = "El costo unitario debe ser mayor a 0.")
    private BigDecimal unitCost;

    /**
     * Solo lectura: cantidad por costo unitario, calculado por el servidor.
     */
    private BigDecimal total;
}
