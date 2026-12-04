package com.afb.pos_backend.common.persistence;

import com.afb.pos_backend.audit.Auditable;
import org.springframework.data.jpa.domain.Specification;

import java.util.Locale;

/**
 * Specifications reutilizables para cualquier entidad auditable.
 * Las que reciben un filtro opcional devuelven null cuando no hay filtro,
 * de modo que Specification.allOf/anyOf simplemente las ignora.
 */
public final class SpecificationUtils {

    private static final char LIKE_ESCAPE = '\\';

    private SpecificationUtils() {
    }

    /**
     * Registros creados por el usuario indicado (pertenencia).
     */
    public static <T extends Auditable> Specification<T> createdBy(String username) {
        return (root, query, cb) -> cb.equal(root.get("createdBy"), username);
    }

    /**
     * Coincidencia parcial sin distinguir mayúsculas sobre un atributo de texto.
     */
    public static <T> Specification<T> containsIgnoreCase(String attribute, String search) {
        if (isBlank(search)) {
            return null;
        }
        String pattern = toLikePattern(search);
        return (root, query, cb) -> cb.like(cb.lower(root.get(attribute)), pattern, LIKE_ESCAPE);
    }

    public static boolean isBlank(String value) {
        return value == null || value.isBlank();
    }

    /**
     * Convierte el texto de búsqueda en un patrón LIKE, escapando los comodines que escriba el usuario.
     */
    private static String toLikePattern(String search) {
        String escaped = search.trim().toLowerCase(Locale.ROOT)
                .replace("\\", "\\\\")
                .replace("%", "\\%")
                .replace("_", "\\_");
        return "%" + escaped + "%";
    }
}
