package com.afb.pos_backend.expense.persistence.entity;

import com.afb.pos_backend.audit.Auditable;
import com.afb.pos_backend.payment.persistence.entity.PaymentMethod;
import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

/**
 * Salida de dinero del negocio (alquiler, servicios, compras de productos, etc.).
 * Si tiene detalles es una compra de productos: su monto es la suma de los detalles y suma stock al inventario.
 */
@Entity
@Table(name = "expenses", schema = "pos")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class Expense extends Auditable {
    @Id
    @Column(name = "expense_id")
    @GeneratedValue(strategy = GenerationType.UUID)
    private String id;

    @Column(name = "expense_date", nullable = false)
    private LocalDate date;

    @ManyToOne
    @JoinColumn(name = "category", nullable = false)
    private ExpenseCategory category;

    @Column(name = "description", nullable = false)
    private String description;

    @Column(name = "amount", nullable = false)
    private BigDecimal amount;

    @ManyToOne
    @JoinColumn(name = "payment_method", nullable = false)
    private PaymentMethod paymentMethod;

    @Column(name = "supplier", length = 150)
    private String supplier;

    // Número de la factura o comprobante del proveedor.
    @Column(name = "receipt_number", length = 100)
    private String receiptNumber;

    @Column(name = "annulled", nullable = false)
    private Boolean annulled;

    @OneToMany(mappedBy = "expense", cascade = CascadeType.ALL, orphanRemoval = true, fetch = FetchType.LAZY)
    private List<ExpenseDetail> details = new ArrayList<>();

    public void addDetail(ExpenseDetail detail) {
        detail.setExpense(this);
        this.details.add(detail);
    }

    public boolean isPurchase() {
        return !details.isEmpty();
    }

    public boolean isAnnulled() {
        return Boolean.TRUE.equals(annulled);
    }

    @PrePersist
    protected void onCreate() {
        if (annulled == null) {
            this.annulled = false;
        }
    }
}
