package com.afb.pos_backend.expense.persistence.repository;

import com.afb.pos_backend.expense.dto.CategoryTotalDTO;
import com.afb.pos_backend.payment.dto.PaymentMethodTotalDTO;
import com.afb.pos_backend.expense.persistence.entity.Expense;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

@Repository
public interface ExpenseRepository extends JpaRepository<Expense, String>, JpaSpecificationExecutor<Expense> {

    @Query("SELECT COALESCE(SUM(e.amount), 0) FROM Expense e " +
            "WHERE e.createdBy = :owner " +
            "AND e.date BETWEEN :initialDate AND :endDate " +
            "AND e.annulled = false")
    BigDecimal getTotalByOwnerAndDateRange(
            @Param("owner") String owner,
            @Param("initialDate") LocalDate initialDate,
            @Param("endDate") LocalDate endDate
    );

    @Query("SELECT new com.afb.pos_backend.expense.dto.CategoryTotalDTO(c.id, c.name, SUM(e.amount)) " +
            "FROM Expense e JOIN e.category c " +
            "WHERE e.createdBy = :owner " +
            "AND e.date BETWEEN :initialDate AND :endDate " +
            "AND e.annulled = false " +
            "GROUP BY c.id, c.name " +
            "ORDER BY SUM(e.amount) DESC, c.name")
    List<CategoryTotalDTO> getTotalsByCategory(
            @Param("owner") String owner,
            @Param("initialDate") LocalDate initialDate,
            @Param("endDate") LocalDate endDate
    );

    @Query("SELECT new com.afb.pos_backend.payment.dto.PaymentMethodTotalDTO(pm.code, pm.description, SUM(e.amount)) " +
            "FROM Expense e JOIN e.paymentMethod pm " +
            "WHERE e.createdBy = :owner " +
            "AND e.date BETWEEN :initialDate AND :endDate " +
            "AND e.annulled = false " +
            "GROUP BY pm.code, pm.description")
    List<PaymentMethodTotalDTO> getTotalsByPaymentMethod(
            @Param("owner") String owner,
            @Param("initialDate") LocalDate initialDate,
            @Param("endDate") LocalDate endDate
    );

    @Query("SELECT COUNT(e) FROM Expense e " +
            "WHERE e.createdBy = :owner " +
            "AND e.date BETWEEN :initialDate AND :endDate " +
            "AND e.annulled = false")
    long countByOwnerAndDateRange(
            @Param("owner") String owner,
            @Param("initialDate") LocalDate initialDate,
            @Param("endDate") LocalDate endDate
    );
}
