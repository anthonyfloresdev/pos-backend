package com.afb.pos_backend.expense.persistence.entity;

import com.afb.pos_backend.audit.Auditable;
import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * Categoría para agrupar los gastos.
 * Las predeterminadas (creadas por SYSTEM) las ve cualquier usuario; las demás solo quien las creó.
 */
@Entity
@Table(name = "expense_categories", schema = "pos")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class ExpenseCategory extends Auditable {
    @Id
    @Column(name = "category_id")
    @GeneratedValue(strategy = GenerationType.UUID)
    private String id;

    @Column(name = "name", nullable = false, length = 100)
    private String name;

    @Column(name = "active", nullable = false)
    private Boolean active;

    @PrePersist
    protected void onCreate() {
        if (this.active == null) {
            this.active = true;
        }
    }
}
