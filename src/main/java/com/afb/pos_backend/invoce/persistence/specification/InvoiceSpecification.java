package com.afb.pos_backend.invoce.persistence.specification;

import com.afb.pos_backend.common.persistence.SpecificationUtils;
import com.afb.pos_backend.invoce.persistence.entity.Invoice;
import org.springframework.data.jpa.domain.Specification;

import java.time.LocalDateTime;

public final class InvoiceSpecification {

    private InvoiceSpecification() {
    }

    public static Specification<Invoice> ownedBy(String username) {
        return SpecificationUtils.createdBy(username);
    }

    public static Specification<Invoice> notAnnulled() {
        return (root, query, cb) -> cb.isFalse(root.get("annulled"));
    }

    /**
     * Facturas cuya fecha (fecha de la factura) está dentro del rango indicado, ambos extremos incluidos.
     */
    public static Specification<Invoice> dateBetween(LocalDateTime from, LocalDateTime to) {
        return (root, query, cb) -> cb.between(root.get("date"), from, to);
    }
}
