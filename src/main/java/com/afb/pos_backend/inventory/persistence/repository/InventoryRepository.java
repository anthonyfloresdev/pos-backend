package com.afb.pos_backend.inventory.persistence.repository;

import com.afb.pos_backend.inventory.persistence.entity.Inventory;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;


@Repository
public interface InventoryRepository extends JpaRepository<Inventory, String> {
    Page<Inventory> findByCreatedBy(Pageable pageable, String uid);
}
