package com.afb.pos_backend.invoce.persistence.repository;

import com.afb.pos_backend.invoce.persistence.entity.Invoice;
import com.afb.pos_backend.payment.dto.PaymentMethodTotalDTO;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;


@Repository
public interface InvoiceRepository extends JpaRepository<Invoice, String>, JpaSpecificationExecutor<Invoice> {

    @Transactional
    @Modifying
    @Query(value = "UPDATE Invoice invoice SET invoice.annulled = :value WHERE invoice.id = :uid")
    int annulled(@Param("uid") String uid, @Param("value") boolean value);

    @Query(value = "SELECT item.inventory.stock FROM Item item WHERE item.id = :itemId")
    Integer getStockOfItemById(@Param("itemId") String id);

    @Query("SELECT COALESCE(SUM(i.total), 0) FROM Invoice i " +
            "WHERE i.createdBy = :uid " +
            "AND i.date BETWEEN :initialDate AND :endDate " +
            "AND i.annulled = false")
    BigDecimal getTotalByUserAndDateRange(
            @Param("uid") String uid,
            @Param("initialDate") LocalDateTime initialDate,
            @Param("endDate") LocalDateTime endDate
    );

    @Query("SELECT new com.afb.pos_backend.payment.dto.PaymentMethodTotalDTO(pm.code, pm.description, SUM(i.total)) " +
            "FROM Invoice i JOIN i.paymentMethod pm " +
            "WHERE i.createdBy = :owner " +
            "AND i.date BETWEEN :initialDate AND :endDate " +
            "AND i.annulled = false " +
            "GROUP BY pm.code, pm.description")
    List<PaymentMethodTotalDTO> getTotalsByPaymentMethod(
            @Param("owner") String owner,
            @Param("initialDate") LocalDateTime initialDate,
            @Param("endDate") LocalDateTime endDate
    );

}
