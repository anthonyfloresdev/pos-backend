package com.afb.pos_backend.common.email.branding;

import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * Configuración de marca para los correos (app.brand en application.yml, variables BRAND_* y APP_LOGO_PATH).
 *
 * @param primaryColor color de acento en hexadecimal (ej. #F69D1C).
 * @param headerColor  color de fondo del encabezado y del pie (ej. #000000).
 * @param titleFont    lista CSS de tipografías para títulos y total (ej. Oswald, 'Arial Narrow', Arial, sans-serif).
 *                     La primera se intenta cargar desde Google Fonts. Vacío: Helvetica/Arial.
 * @param showStripe   muestra la franja decorativa de dos colores bajo el encabezado.
 * @param logoPath     ruta a un archivo de logo. Vacío: se usa static/logo.png del proyecto si existe.
 */
@ConfigurationProperties(prefix = "app.brand")
public record BrandProperties(
        String primaryColor,
        String headerColor,
        String titleFont,
        Boolean showStripe,
        String logoPath
) {
    /** Una variable vacía (por ejemplo, desde docker-compose) equivale a no mostrar la franja. */
    public boolean isStripeEnabled() {
        return Boolean.TRUE.equals(showStripe);
    }
}
