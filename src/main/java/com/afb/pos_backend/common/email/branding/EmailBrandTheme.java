package com.afb.pos_backend.common.email.branding;

import lombok.Getter;
import lombok.extern.log4j.Log4j2;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.stereotype.Component;

import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import java.util.regex.Pattern;

/**
 * Valores de diseño que usan las plantillas de correo (variable "brand").
 * Parte de dos colores configurables y calcula el resto para que cualquier combinación sea legible:
 * color del texto sobre el encabezado, tono claro del acento y un acento alternativo si no contrasta.
 */
@Getter
@Log4j2
@Component
@EnableConfigurationProperties(BrandProperties.class)
public class EmailBrandTheme {

    static final String DEFAULT_PRIMARY = "#2E6DB4";
    static final String DEFAULT_HEADER = "#1F1F1F";
    private static final String DEFAULT_FONT_STACK = "Helvetica, Arial, sans-serif";
    private static final String DARK_TEXT = "#1A1A1A";
    private static final String LIGHT_TEXT = "#FFFFFF";
    private static final int STRIPE_SEGMENTS = 20;
    private static final Pattern HEX_COLOR = Pattern.compile("^#([0-9a-fA-F]{3}|[0-9a-fA-F]{6})$");

    /** Color de acento (franja, línea del total, borde del motivo de canje). */
    private final String primaryColor;
    /** Fondo del encabezado y del pie. */
    private final String headerColor;
    /** Texto sobre el encabezado y el pie: blanco o casi negro según el fondo. */
    private final String headerTextColor;
    /** Texto secundario del pie. */
    private final String headerMutedColor;
    /** Acento sobre el encabezado; si el acento no contrasta, se usa el color del texto. */
    private final String headerAccentColor;
    /** Tono muy claro del acento para fondos (caja del motivo de canje). */
    private final String primarySoftColor;
    /** Lista CSS de tipografías para títulos y total. */
    private final String titleFontStack;
    /** URL de Google Fonts para la primera tipografía, o null si no se configuró. */
    private final String titleFontUrl;
    private final boolean showStripe;
    /** Colores alternados de la franja decorativa. */
    private final List<String> stripeColors;

    public EmailBrandTheme(BrandProperties properties) {
        this.primaryColor = normalizeColor(properties.primaryColor(), DEFAULT_PRIMARY, "BRAND_PRIMARY_COLOR");
        this.headerColor = normalizeColor(properties.headerColor(), DEFAULT_HEADER, "BRAND_HEADER_COLOR");

        boolean darkHeader = luminance(headerColor) < 0.5;
        this.headerTextColor = darkHeader ? LIGHT_TEXT : DARK_TEXT;
        this.headerMutedColor = darkHeader ? "#BDBDBD" : "#4A4A4A";
        this.headerAccentColor = contrastRatio(primaryColor, headerColor) >= 3.0 ? primaryColor : headerTextColor;
        this.primarySoftColor = mixWithWhite(primaryColor, 0.12);

        String font = properties.titleFont() == null ? "" : properties.titleFont().trim();
        this.titleFontStack = font.isEmpty() ? DEFAULT_FONT_STACK : font;
        this.titleFontUrl = font.isEmpty() ? null : googleFontUrl(font);

        this.showStripe = properties.isStripeEnabled();
        List<String> stripe = new ArrayList<>(STRIPE_SEGMENTS);
        for (int i = 0; i < STRIPE_SEGMENTS; i++) {
            stripe.add(i % 2 == 0 ? primaryColor : headerColor);
        }
        this.stripeColors = Collections.unmodifiableList(stripe);
    }

    static String normalizeColor(String value, String fallback, String variableName) {
        if (value == null || value.isBlank()) {
            return fallback;
        }
        String color = value.trim();
        if (!HEX_COLOR.matcher(color).matches()) {
            log.warn("El color {}={} no es válido (formato #RRGGBB). Se usará {}.", variableName, color, fallback);
            return fallback;
        }
        if (color.length() == 4) {
            color = "#" + color.charAt(1) + color.charAt(1) + color.charAt(2) + color.charAt(2) + color.charAt(3) + color.charAt(3);
        }
        return color.toUpperCase(Locale.ROOT);
    }

    /** Luminancia relativa según WCAG (0 = negro, 1 = blanco). */
    static double luminance(String hex) {
        int[] rgb = rgb(hex);
        double r = channel(rgb[0]);
        double g = channel(rgb[1]);
        double b = channel(rgb[2]);
        return 0.2126 * r + 0.7152 * g + 0.0722 * b;
    }

    static double contrastRatio(String first, String second) {
        double l1 = luminance(first);
        double l2 = luminance(second);
        return (Math.max(l1, l2) + 0.05) / (Math.min(l1, l2) + 0.05);
    }

    static String mixWithWhite(String hex, double colorWeight) {
        int[] rgb = rgb(hex);
        int r = (int) Math.round(rgb[0] * colorWeight + 255 * (1 - colorWeight));
        int g = (int) Math.round(rgb[1] * colorWeight + 255 * (1 - colorWeight));
        int b = (int) Math.round(rgb[2] * colorWeight + 255 * (1 - colorWeight));
        return String.format("#%02X%02X%02X", r, g, b);
    }

    private static double channel(int value) {
        double c = value / 255.0;
        return c <= 0.03928 ? c / 12.92 : Math.pow((c + 0.055) / 1.055, 2.4);
    }

    private static int[] rgb(String hex) {
        return new int[]{
                Integer.parseInt(hex.substring(1, 3), 16),
                Integer.parseInt(hex.substring(3, 5), 16),
                Integer.parseInt(hex.substring(5, 7), 16)
        };
    }

    private static String googleFontUrl(String fontStack) {
        String family = fontStack.split(",")[0].trim().replace("'", "").replace("\"", "");
        if (family.isEmpty()) {
            return null;
        }
        return "https://fonts.googleapis.com/css2?family="
                + URLEncoder.encode(family, StandardCharsets.UTF_8)
                + ":wght@500;600&display=swap";
    }
}
