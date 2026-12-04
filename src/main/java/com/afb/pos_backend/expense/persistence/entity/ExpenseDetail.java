package com.afb.pos_backend.expense.persistence.entity;

import com.afb.pos_backend.item.persistence.entity.Item;
import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;

/**
 * Producto comprado dentro de un gasto.
 */
@Entity
@Table(name = "expense_details", schema = "pos")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class ExpenseDetail {
    @Id
    @Column(name = "expense_detail_id")
    @GeneratedValue(strategy = GenerationType.UUID)
    private String id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "expense", nullable = false)
    private Expense expense;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "item", nullable = false)
    private Item item;

    @Column(name = "quantity", nullable = false)
    private int quantity;

    @Column(name = "unit_cost", nullable = false)
    private BigDecimal unitCost;

    @Column(name = "total", nullable = false)
    private BigDecimal total;
}
