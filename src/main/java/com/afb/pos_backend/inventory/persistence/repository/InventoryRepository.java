package com.afb.pos_backend.inventory.persistence.repository;

import com.afb.pos_backend.inventory.dto.LowStockItemDTO;
import com.afb.pos_backend.inventory.persistence.entity.Inventory;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;


@Repository
public interface InventoryRepository extends JpaRepository<Inventory, String> {
    Page<Inventory> findByCreatedBy(Pageable pageable, String uid);

    @Query("SELECT new com.afb.pos_backend.inventory.dto.LowStockItemDTO(it.id, it.code, it.name, inv.stock, inv.minimumStock) " +
            "FROM Inventory inv JOIN inv.item it " +
            "WHERE it.createdBy = :owner " +
            "AND it.active = true " +
            "AND inv.minimumStock IS NOT NULL " +
            "AND inv.stock <= inv.minimumStock " +
            "ORDER BY inv.stock, it.name")
    List<LowStockItemDTO> findLowStockByOwner(@Param("owner") String owner);
}
