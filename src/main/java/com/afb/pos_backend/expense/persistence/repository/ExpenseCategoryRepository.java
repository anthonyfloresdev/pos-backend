package com.afb.pos_backend.expense.persistence.repository;

import com.afb.pos_backend.expense.persistence.entity.ExpenseCategory;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.Collection;

@Repository
public interface ExpenseCategoryRepository extends JpaRepository<ExpenseCategory, String>, JpaSpecificationExecutor<ExpenseCategory> {

    /**
     * Indica si ya existe una categoría activa con ese nombre (sin distinguir mayúsculas) entre las de los dueños indicados.
     *
     * @param excludeId categoría a ignorar (la que se está editando); vacío al crear.
     */
    @Query("SELECT COUNT(c) > 0 FROM ExpenseCategory c " +
            "WHERE c.active = true " +
            "AND LOWER(c.name) = LOWER(:name) " +
            "AND c.createdBy IN :owners " +
            "AND c.id <> :excludeId")
    boolean existsActiveByName(
            @Param("name") String name,
            @Param("owners") Collection<String> owners,
            @Param("excludeId") String excludeId
    );
}
