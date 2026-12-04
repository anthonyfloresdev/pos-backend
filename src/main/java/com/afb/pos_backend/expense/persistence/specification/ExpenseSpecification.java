package com.afb.pos_backend.expense.persistence.specification;

import com.afb.pos_backend.common.persistence.SpecificationUtils;
import com.afb.pos_backend.expense.persistence.entity.Expense;
import org.springframework.data.jpa.domain.Specification;

import java.time.LocalDate;

public final class ExpenseSpecification {

    private ExpenseSpecification() {
    }

    public static Specification<Expense> ownedBy(String username) {
        return SpecificationUtils.createdBy(username);
    }

    public static Specification<Expense> notAnnulled() {
        return (root, query, cb) -> cb.isFalse(root.get("annulled"));
    }

    /**
     * Gastos cuya fecha está dentro del rango indicado, ambos extremos incluidos.
     */
    public static Specification<Expense> dateBetween(LocalDate from, LocalDate to) {
        return (root, query, cb) -> cb.between(root.get("date"), from, to);
    }

    /**
     * Gastos de la categoría indicada. Sin categoría no filtra.
     */
    public static Specification<Expense> inCategory(String categoryId) {
        if (SpecificationUtils.isBlank(categoryId)) {
            return null;
        }
        return (root, query, cb) -> cb.equal(root.get("category").get("id"), categoryId);
    }

    /**
     * Busca en la descripción o el proveedor. Sin texto de búsqueda no filtra.
     */
    public static Specification<Expense> matches(String search) {
        if (SpecificationUtils.isBlank(search)) {
            return null;
        }
        return Specification.anyOf(
                SpecificationUtils.containsIgnoreCase("description", search),
                SpecificationUtils.containsIgnoreCase("supplier", search)
        );
    }
}
