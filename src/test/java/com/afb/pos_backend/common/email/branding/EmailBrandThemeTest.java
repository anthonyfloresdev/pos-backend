package com.afb.pos_backend.common.email.branding;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

public class EmailBrandThemeTest {

    private static EmailBrandTheme theme(String primary, String header, String font, Boolean stripe) {
        return new EmailBrandTheme(new BrandProperties(primary, header, font, stripe, null));
    }

    @Test
    @DisplayName("Sin configuración usa un diseño neutro sin franja ni tipografía externa.")
    void testDefaults() {
        EmailBrandTheme theme = theme(null, "", null, null);

        assertThat(theme.getPrimaryColor()).isEqualTo(EmailBrandTheme.DEFAULT_PRIMARY);
        assertThat(theme.getHeaderColor()).isEqualTo(EmailBrandTheme.DEFAULT_HEADER);
        assertThat(theme.isShowStripe()).isFalse();
        assertThat(theme.getTitleFontUrl()).isNull();
        assertThat(theme.getTitleFontStack()).contains("Arial");
    }

    @Test
    @DisplayName("Encabezado oscuro usa texto blanco y encabezado claro usa texto oscuro.")
    void testHeaderTextContrast() {
        assertThat(theme("#F69D1C", "#000000", null, true).getHeaderTextColor()).isEqualTo("#FFFFFF");
        assertThat(theme("#F69D1C", "#FFFFFF", null, true).getHeaderTextColor()).isEqualTo("#1A1A1A");
    }

    @Test
    @DisplayName("Si el acento no contrasta con el encabezado, en el pie se usa el color del texto.")
    void testHeaderAccentFallback() {
        assertThat(theme("#F69D1C", "#000000", null, false).getHeaderAccentColor()).isEqualTo("#F69D1C");
        assertThat(theme("#FFD54F", "#FFFFFF", null, false).getHeaderAccentColor()).isEqualTo("#1A1A1A");
    }

    @Test
    @DisplayName("Un color inválido usa el valor por defecto y el formato corto se expande.")
    void testColorNormalization() {
        assertThat(theme("naranja", "#000", null, false).getPrimaryColor()).isEqualTo(EmailBrandTheme.DEFAULT_PRIMARY);
        assertThat(theme("#f69d1c", "#000", null, false).getHeaderColor()).isEqualTo("#000000");
        assertThat(theme("#f69d1c", "#000", null, false).getPrimaryColor()).isEqualTo("#F69D1C");
    }

    @Test
    @DisplayName("Calcula el tono claro del acento y la franja alternada.")
    void testDerivedValues() {
        EmailBrandTheme theme = theme("#F69D1C", "#000000", "Oswald, 'Arial Narrow', Arial, sans-serif", true);

        assertThat(theme.getPrimarySoftColor()).isEqualTo("#FEF3E4");
        assertThat(theme.getStripeColors()).hasSize(20).startsWith("#F69D1C", "#000000");
        assertThat(theme.getTitleFontUrl()).isEqualTo("https://fonts.googleapis.com/css2?family=Oswald:wght@500;600&display=swap");
    }
}
