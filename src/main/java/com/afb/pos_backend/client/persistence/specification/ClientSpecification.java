package com.afb.pos_backend.client.persistence.specification;

import com.afb.pos_backend.client.persistence.entity.Client;
import com.afb.pos_backend.common.persistence.SpecificationUtils;
import org.springframework.data.jpa.domain.Specification;

public final class ClientSpecification {

    private ClientSpecification() {
    }

    public static Specification<Client> ownedBy(String username) {
        return SpecificationUtils.createdBy(username);
    }

    public static Specification<Client> active() {
        return (root, query, cb) -> cb.isTrue(root.get("active"));
    }

    /**
     * Busca en nombre, correo o teléfono. Sin texto de búsqueda no filtra.
     */
    public static Specification<Client> matches(String search) {
        if (SpecificationUtils.isBlank(search)) {
            return null;
        }
        return Specification.anyOf(
                SpecificationUtils.containsIgnoreCase("completeName", search),
                SpecificationUtils.containsIgnoreCase("email", search),
                SpecificationUtils.containsIgnoreCase("phoneNumber", search)
        );
    }
}
