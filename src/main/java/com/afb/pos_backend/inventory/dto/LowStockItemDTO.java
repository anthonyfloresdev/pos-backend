package com.afb.pos_backend.inventory.dto;

/**
 * Producto activo cuyo stock llegó al mínimo configurado en su inventario.
 *
 * @param itemId       identificador del artículo.
 * @param code         código del artículo.
 * @param name         nombre del artículo.
 * @param stock        existencias actuales.
 * @param minimumStock stock mínimo configurado.
 */
public record LowStockItemDTO(
        String itemId,
        String code,
        String name,
        int stock,
        Integer minimumStock
) {
}
