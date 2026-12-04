package com.afb.pos_backend.invoce;

import com.afb.pos_backend.client.dto.ClientDTO;
import com.afb.pos_backend.common.dto.ItemType;
import com.afb.pos_backend.common.email.branding.BrandProperties;
import com.afb.pos_backend.common.email.branding.EmailBrandTheme;
import com.afb.pos_backend.invoce.dto.InvoiceDTO;
import com.afb.pos_backend.invoce.dto.InvoiceDetailDTO;
import com.afb.pos_backend.item.dto.ItemDTO;
import com.afb.pos_backend.payment.dto.PaymentMethodDTO;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.thymeleaf.spring6.SpringTemplateEngine;
import org.thymeleaf.context.Context;
import org.thymeleaf.templatemode.TemplateMode;
import org.thymeleaf.templateresolver.ClassLoaderTemplateResolver;

import java.io.IOException;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Locale;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Renderiza la plantilla del correo con datos de ejemplo.
 * Valida las expresiones de Thymeleaf y deja una vista previa en target/email-preview/.
 */
public class InvoiceEmailTemplateTest {

    private static SpringTemplateEngine engine;

    @BeforeAll
    static void setup() {
        ClassLoaderTemplateResolver resolver = new ClassLoaderTemplateResolver();
        resolver.setPrefix("templates/");
        resolver.setSuffix(".html");
        resolver.setTemplateMode(TemplateMode.HTML);
        resolver.setCharacterEncoding("UTF-8");
        engine = new SpringTemplateEngine();
        engine.setTemplateResolver(resolver);
    }

    private static InvoiceDTO invoice(PaymentMethodDTO paymentMethod, String concept, BigDecimal... totals) {
        ClientDTO client = new ClientDTO();
        client.setCompleteName("Carlos Rodríguez");
        client.setEmail("carlos@correo.com");
        client.setPhoneNumber("8888-1234");

        InvoiceDTO invoice = new InvoiceDTO();
        invoice.setClient(client);
        invoice.setDate(LocalDateTime.of(2026, 12, 3, 10, 30));
        invoice.setPaymentMethod(paymentMethod);
        invoice.setConcept(concept);

        String[] names = {"Corte clásico", "Arreglo de barba", "Cera para cabello"};
        BigDecimal sum = BigDecimal.ZERO;
        for (int i = 0; i < totals.length; i++) {
            ItemDTO item = new ItemDTO();
            item.setName(names[i % names.length]);
            item.setType(ItemType.SERVICE);
            InvoiceDetailDTO detail = new InvoiceDetailDTO();
            detail.setItem(item);
            detail.setAmount(i + 1);
            detail.setSubtotal(totals[i]);
            detail.setTotal(totals[i]);
            invoice.getDetails().add(detail);
            sum = sum.add(totals[i]);
        }
        invoice.setSubtotal(sum);
        invoice.setTotal(sum);
        return invoice;
    }

    // Marca actual de Liz Barber Studio (la misma que se configura en su .env).
    private static final EmailBrandTheme LIZ_BRAND = new EmailBrandTheme(new BrandProperties(
            "#F69D1C", "#000000", "Oswald, 'Arial Narrow', Arial, sans-serif", true, null));

    // Diseño neutro: lo que vería otro cliente sin variables BRAND_*.
    private static final EmailBrandTheme NEUTRAL_BRAND = new EmailBrandTheme(new BrandProperties(
            null, null, null, null, null));

    private static String render(InvoiceDTO invoice, String previewName) throws IOException {
        return render(invoice, previewName, LIZ_BRAND, true, "Liz Barber Studio");
    }

    private static String render(InvoiceDTO invoice, String previewName, EmailBrandTheme brand,
                                 boolean logoExists, String companyName) throws IOException {
        Context context = new Context(Locale.forLanguageTag("es-CR"));
        context.setVariable("invoice", invoice);
        context.setVariable("brand", brand);
        context.setVariable("logoExists", logoExists);
        context.setVariable("companyName", companyName);
        context.setVariable("companyAddress", "San José, Costa Rica");
        context.setVariable("companyPhone", "+506 8888-0000");
        context.setVariable("companyEmail", "hola@lizbarber.com");
        String html = engine.process("invoice", context);

        Path preview = Path.of("target", "email-preview", previewName);
        Files.createDirectories(preview.getParent());
        Files.writeString(preview, html, StandardCharsets.UTF_8);
        return html;
    }

    @Test
    @DisplayName("El correo de una compra muestra montos con coma de miles y sin el id de la factura.")
    void testPurchaseEmail() throws IOException {
        InvoiceDTO invoice = invoice(new PaymentMethodDTO("01", "Efectivo", false), null,
                new BigDecimal("8000"), new BigDecimal("1234567.5"));
        invoice.setId("17a12850-18d0-40ec-8fa1-d89501051ea5");

        String html = render(invoice, "compra.html");

        assertThat(html).contains("₡1,234,567.50", "₡8,000.00", "₡1,242,567.50");
        assertThat(html).contains("Hola, Carlos Rodríguez", "3 de diciembre de 2026", "Efectivo");
        assertThat(html).contains("Correo electrónico").doesNotContain(">Email<");
        assertThat(html).doesNotContain("17a12850");
        assertThat(html).doesNotContain("Motivo del canje");
    }

    @Test
    @DisplayName("El correo de un canje muestra el motivo y permite total en 0.")
    void testExchangeEmail() throws IOException {
        InvoiceDTO invoice = invoice(new PaymentMethodDTO("CJ", "Canje", true),
                "Instalación del sistema de agua en el local.", BigDecimal.ZERO, BigDecimal.ZERO);

        String html = render(invoice, "canje.html");

        assertThat(html).contains("Motivo del canje", "Instalación del sistema de agua en el local.");
        assertThat(html).contains("comprobante del canje", "₡0.00");
    }

    @Test
    @DisplayName("Sin correo ni teléfono del cliente no muestra esas etiquetas.")
    void testEmailWithoutClientContact() throws IOException {
        InvoiceDTO invoice = invoice(new PaymentMethodDTO("06", "SINPE Móvil", false), null, new BigDecimal("5000"));
        invoice.getClient().setEmail(null);
        invoice.getClient().setPhoneNumber(null);

        String html = render(invoice, "sin-contacto.html");

        assertThat(html).doesNotContain("Correo electrónico").doesNotContain(">Teléfono<");
    }

    @Test
    @DisplayName("La marca configurada define colores, franja y tipografía.")
    void testBrandedEmail() throws IOException {
        InvoiceDTO invoice = invoice(new PaymentMethodDTO("01", "Efectivo", false), null, new BigDecimal("8000"));

        String html = render(invoice, "marca-liz.html");

        assertThat(html).contains("background-color:#000000", "background-color:#F69D1C");
        assertThat(html).contains("fonts.googleapis.com/css2?family=Oswald");
        assertThat(html).contains("cid:logoImage");
    }

    @Test
    @DisplayName("Otro cliente sin marca ni logo recibe un diseño neutro con el nombre de su empresa.")
    void testNeutralEmailWithoutLogo() throws IOException {
        InvoiceDTO invoice = invoice(new PaymentMethodDTO("01", "Efectivo", false), null, new BigDecimal("15000"));

        String html = render(invoice, "neutro-sin-logo.html", NEUTRAL_BRAND, false, "Agenda Dra. Pérez");

        assertThat(html).doesNotContain("cid:logoImage").doesNotContain("fonts.googleapis.com");
        assertThat(html).doesNotContain("#F69D1C");
        assertThat(html).contains("Agenda Dra. Pérez", "background-color:" + NEUTRAL_BRAND.getHeaderColor(), "₡15,000.00");
    }
}
