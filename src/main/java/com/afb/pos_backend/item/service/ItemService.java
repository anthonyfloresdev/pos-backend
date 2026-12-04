package com.afb.pos_backend.item.service;

import com.afb.pos_backend.common.dto.ItemType;
import com.afb.pos_backend.item.dto.ItemDTO;
import org.springframework.data.domain.Page;

public interface ItemService {
    ItemDTO createItem(ItemDTO item);

    /**
     * Todos los artículos de todos los usuarios (uso exclusivo de ADMIN).
     *
     * @param type tipo opcional de artículo.
     */
    Page<ItemDTO> getAllItems(ItemType type, int page, int size);

    /**
     * Artículos activos del usuario, ordenados por nombre.
     *
     * @param username usuario dueño; nulo o vacío para el usuario autenticado (solo ADMIN puede indicar otro).
     * @param type     tipo opcional de artículo (producto o servicio).
     * @param search   texto opcional a buscar en nombre o código.
     */
    Page<ItemDTO> getItems(String username, ItemType type, String search, int page, int size);

    ItemDTO getItem(String uid);

    ItemDTO updateItem(ItemDTO item);

    String deleteItem(String uid);
}
