package com.afb.pos_backend.expense.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class ExpenseCategoryDTO {
    private String id;

    @NotBlank(message = "El nombre de la categoría es obligatorio.")
    @Size(max = 100, message = "El nombre de la categoría no puede superar los 100 caracteres.")
    private String name;

    private Boolean active;

    /**
     * Solo lectura: indica si el usuario actual puede editar o eliminar la categoría.
     * Las predeterminadas solo las puede modificar un ADMIN.
     */
    private Boolean editable;
}
