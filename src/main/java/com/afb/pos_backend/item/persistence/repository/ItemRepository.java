package com.afb.pos_backend.item.persistence.repository;

import com.afb.pos_backend.item.persistence.entity.Item;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

@Repository
public interface ItemRepository extends JpaRepository<Item, String>, JpaSpecificationExecutor<Item> {
    @Modifying
    @Query(value = "UPDATE Item item SET item.active = :value WHERE item.id = :uid")
    int changeActive(@Param("uid") String id, @Param("value") boolean value);

    boolean existsByCodeAndActiveTrue(String code);
}
