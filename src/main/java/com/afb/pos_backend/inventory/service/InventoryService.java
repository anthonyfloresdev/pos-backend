package com.afb.pos_backend.inventory.service;

import com.afb.pos_backend.inventory.dto.InventoryDTO;
import com.afb.pos_backend.inventory.dto.LowStockItemDTO;
import org.springframework.data.domain.Page;

import java.util.List;

public interface InventoryService {

    InventoryDTO createInventory(InventoryDTO inventory);

    Page<InventoryDTO> getAllInventories(int page, int size);

    Page<InventoryDTO> getAllInventoriesOfUser(int page, int size, String username);

    InventoryDTO getInventory(String uid);

    InventoryDTO updateInventory(InventoryDTO inventory);

    String deleteInventory(String uid);

    /**
     * Productos activos del usuario cuyo stock llegó al mínimo configurado, del más bajo al más alto.
     *
     * @param username usuario dueño; nulo o vacío para el usuario autenticado (solo ADMIN puede indicar otro).
     */
    List<LowStockItemDTO> getLowStockItems(String username);
}
