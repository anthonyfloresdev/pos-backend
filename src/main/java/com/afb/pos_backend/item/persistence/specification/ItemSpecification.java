package com.afb.pos_backend.item.persistence.specification;

import com.afb.pos_backend.common.dto.ItemType;
import com.afb.pos_backend.common.persistence.SpecificationUtils;
import com.afb.pos_backend.item.persistence.entity.Item;
import org.springframework.data.jpa.domain.Specification;

public final class ItemSpecification {

    private ItemSpecification() {
    }

    public static Specification<Item> ownedBy(String username) {
        return SpecificationUtils.createdBy(username);
    }

    public static Specification<Item> active() {
        return (root, query, cb) -> cb.isTrue(root.get("active"));
    }

    /**
     * Filtra por tipo de artículo. Sin tipo no filtra.
     */
    public static Specification<Item> ofType(ItemType type) {
        if (type == null) {
            return null;
        }
        return (root, query, cb) -> cb.equal(root.get("type"), type);
    }

    /**
     * Busca en nombre o código. Sin texto de búsqueda no filtra.
     */
    public static Specification<Item> matches(String search) {
        if (SpecificationUtils.isBlank(search)) {
            return null;
        }
        return Specification.anyOf(
                SpecificationUtils.containsIgnoreCase("name", search),
                SpecificationUtils.containsIgnoreCase("code", search)
        );
    }
}
