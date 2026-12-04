package com.afb.pos_backend.expense.persistence.specification;

import com.afb.pos_backend.audit.AuditorAwareImpl;
import com.afb.pos_backend.common.persistence.SpecificationUtils;
import com.afb.pos_backend.expense.persistence.entity.ExpenseCategory;
import org.springframework.data.jpa.domain.Specification;

public final class ExpenseCategorySpecification {

    private ExpenseCategorySpecification() {
    }

    public static Specification<ExpenseCategory> active() {
        return (root, query, cb) -> cb.isTrue(root.get("active"));
    }

    /**
     * Categorías que puede usar el usuario: las predeterminadas y las suyas.
     */
    public static Specification<ExpenseCategory> visibleTo(String username) {
        return (root, query, cb) -> root.get("createdBy").in(AuditorAwareImpl.SYSTEM_AUDITOR, username);
    }

    /**
     * Busca en el nombre. Sin texto de búsqueda no filtra.
     */
    public static Specification<ExpenseCategory> matches(String search) {
        return SpecificationUtils.containsIgnoreCase("name", search);
    }
}
