package com.afb.pos_backend.invoce;

import com.afb.pos_backend.client.dto.ClientDTO;
import com.afb.pos_backend.common.email.branding.BrandProperties;
import com.afb.pos_backend.common.email.branding.EmailBrandTheme;
import com.afb.pos_backend.common.email.service.EmailSenderService;
import com.afb.pos_backend.invoce.controller.InvoiceController;
import com.afb.pos_backend.invoce.dto.InvoiceDTO;
import com.afb.pos_backend.invoce.service.InvoiceService;
import com.afb.pos_backend.payment.dto.PaymentMethodDTO;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

/**
 * Envío opcional del comprobante por correo al crear una factura.
 */
@ExtendWith(MockitoExtension.class)
public class InvoiceControllerTest {

    @Mock
    private InvoiceService service;
    @Mock
    private EmailSenderService emailService;

    private InvoiceController controller;

    @BeforeEach
    void setup() {
        EmailBrandTheme brand = new EmailBrandTheme(new BrandProperties(null, null, null, null, null));
        controller = new InvoiceController(service, emailService, "Empresa", "", "", "", brand);
    }

    /**
     * La factura creada trae el cliente registrado en la base de datos, con el correo indicado.
     */
    private void createdInvoiceWithClientEmail(String email) {
        ClientDTO client = new ClientDTO();
        client.setEmail(email);
        InvoiceDTO created = new InvoiceDTO();
        created.setClient(client);
        created.setPaymentMethod(new PaymentMethodDTO("01", "Efectivo", false));
        when(service.createInvoice(any())).thenReturn(created);
    }

    private InvoiceDTO request(Boolean sendEmail) {
        InvoiceDTO request = new InvoiceDTO();
        request.setSendEmail(sendEmail);
        return request;
    }

    @Test
    @DisplayName("Si se marca el envío y el cliente tiene correo, se envía a su correo registrado.")
    void testSendsWhenRequested() {
        createdInvoiceWithClientEmail("registrado@correo.com");

        controller.createInvoice(request(true));

        verify(emailService).sendEmailWithLogo(eq("registrado@correo.com"), anyString(), eq("invoice"), any());
    }

    @Test
    @DisplayName("Si no se marca el envío, no se envía aunque el cliente tenga correo.")
    void testDoesNotSendWhenNotRequested() {
        createdInvoiceWithClientEmail("registrado@correo.com");

        controller.createInvoice(request(false));

        verifyNoInteractions(emailService);
    }

    @Test
    @DisplayName("Si se marca el envío pero el cliente no tiene correo, no se envía.")
    void testDoesNotSendWithoutClientEmail() {
        createdInvoiceWithClientEmail(" ");

        controller.createInvoice(request(true));

        verifyNoInteractions(emailService);
    }

    @Test
    @DisplayName("Si la app no indica la opción (versiones anteriores), se envía como antes.")
    void testSendsWhenOptionMissing() {
        createdInvoiceWithClientEmail("registrado@correo.com");

        controller.createInvoice(request(null));

        verify(emailService).sendEmailWithLogo(eq("registrado@correo.com"), anyString(), eq("invoice"), any());
    }
}
