package com.afb.pos_backend.invoce.controller;

import com.afb.pos_backend.common.email.branding.EmailBrandTheme;
import com.afb.pos_backend.common.email.service.EmailSenderService;
import com.afb.pos_backend.invoce.dto.InvoiceDTO;
import com.afb.pos_backend.invoce.service.InvoiceService;
import jakarta.validation.Valid;
import lombok.extern.log4j.Log4j2;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.domain.Page;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import org.thymeleaf.context.Context;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;

@RestController
@RequestMapping("/v1/invoices")
@Log4j2
public class InvoiceController {
    private static final Locale EMAIL_LOCALE = Locale.forLanguageTag("es-CR");

    private final InvoiceService service;
    private final EmailSenderService emailService;

    // For emails
    private final String companyName;
    private final String companyAddress;
    private final String companyPhone;
    private final String companyEmail;
    private final EmailBrandTheme brandTheme;

    public InvoiceController(InvoiceService service, EmailSenderService emailService, @Value("${app.company-name}") String companyName, @Value("${app.company-address}") String companyAddress, @Value("${app.company-phone}") String companyPhone, @Value("${app.company-email}") String companyEmail, EmailBrandTheme brandTheme) {
        this.service = service;
        this.emailService = emailService;

        this.companyName = companyName;
        this.companyAddress = companyAddress;
        this.companyPhone = companyPhone;
        this.companyEmail = companyEmail;
        this.brandTheme = brandTheme;
    }

    @PostMapping(path = "", consumes = {MediaType.APPLICATION_JSON_VALUE}, produces = {MediaType.APPLICATION_JSON_VALUE})
    public ResponseEntity<InvoiceDTO> createInvoice(@RequestBody @Valid InvoiceDTO invoice) {
        // Se lee antes de crear: la factura creada no trae esta opción.
        boolean emailRequested = !Boolean.FALSE.equals(invoice.getSendEmail());
        InvoiceDTO invoiceCreated = service.createInvoice(invoice);
        if (emailRequested && hasEmail(invoiceCreated)) {
            sendEmailInvoice(invoiceCreated);
        }

        return ResponseEntity.status(HttpStatus.OK).body(invoiceCreated);
    }

    private boolean hasEmail(InvoiceDTO invoice) {
        return invoice != null
                && invoice.getClient() != null
                && invoice.getClient().getEmail() != null
                && !invoice.getClient().getEmail().isBlank();
    }

    /**
     * Facturas no anuladas del usuario autenticado dentro del rango de fechas,
     * de la más reciente a la más antigua.
     * Un ADMIN puede indicar el parámetro username para consultar las de otro usuario.
     */
    @GetMapping(path = "", produces = {MediaType.APPLICATION_JSON_VALUE})
    public ResponseEntity<Page<InvoiceDTO>> getInvoices(
            @RequestParam LocalDate initialDate,
            @RequestParam LocalDate endDate,
            @RequestParam(required = false) String username,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "5") int size
    ) {
        return ResponseEntity.status(HttpStatus.OK).body(service.getInvoices(username, initialDate, endDate, page, size));
    }

    /**
     * Monto total de las facturas del usuario autenticado dentro del rango de fechas.
     */
    @GetMapping(path = "/total", produces = {MediaType.APPLICATION_JSON_VALUE})
    public ResponseEntity<Map<String, BigDecimal>> getTotal(
            @RequestParam LocalDate initialDate,
            @RequestParam LocalDate endDate,
            @RequestParam(required = false) String username
    ) {
        return ResponseEntity.status(HttpStatus.OK).body(totalResponse(username, initialDate, endDate));
    }

    @PreAuthorize("hasRole('ADMIN')")
    @GetMapping(path = "/all", produces = {MediaType.APPLICATION_JSON_VALUE})
    public ResponseEntity<Page<InvoiceDTO>> getAllInvoices(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "5") int size) {
        return ResponseEntity.status(HttpStatus.OK).body(service.getAllInvoices(page, size));
    }

    /**
     * @deprecated Usar GET /v1/invoices. Se mantiene por compatibilidad con versiones anteriores de la app.
     */
    @Deprecated
    @GetMapping(path = "/byUser/{uid}", produces = {MediaType.APPLICATION_JSON_VALUE})
    public ResponseEntity<Page<InvoiceDTO>> getAllInvoicesByCreatedBy(
            @PathVariable String uid,
            @RequestParam LocalDate initialDate,
            @RequestParam LocalDate endDate,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "5") int size
    ) {
        return ResponseEntity.status(HttpStatus.OK).body(service.getInvoices(uid, initialDate, endDate, page, size));
    }

    /**
     * @deprecated Usar GET /v1/invoices/total. Se mantiene por compatibilidad con versiones anteriores de la app.
     */
    @Deprecated
    @GetMapping(path = "/byUser/{uid}/total", produces = {MediaType.APPLICATION_JSON_VALUE})
    public ResponseEntity<Map<String, BigDecimal>> getTotalByCreatedBy(
            @PathVariable String uid,
            @RequestParam LocalDate initialDate,
            @RequestParam LocalDate endDate
    ) {
        return ResponseEntity.status(HttpStatus.OK).body(totalResponse(uid, initialDate, endDate));
    }

    private Map<String, BigDecimal> totalResponse(String username, LocalDate initialDate, LocalDate endDate) {
        Map<String, BigDecimal> response = new HashMap<>();
        response.put("total", service.getTotalAmount(username, initialDate, endDate));
        return response;
    }

    @GetMapping(path = "/{id}", produces = {MediaType.APPLICATION_JSON_VALUE})
    public ResponseEntity<InvoiceDTO> getInvoice(@PathVariable("id") String id) {
        return ResponseEntity.status(HttpStatus.OK).body(service.getInvoice(id));
    }

    @PutMapping(path = "", consumes = {MediaType.APPLICATION_JSON_VALUE}, produces = {MediaType.APPLICATION_JSON_VALUE})
    public ResponseEntity<InvoiceDTO> updateInventory(@RequestBody @Valid InvoiceDTO invoice) {
        return ResponseEntity.status(HttpStatus.OK).body(service.updateInvoice(invoice));
    }

    @DeleteMapping(path = "/{id}", produces = {MediaType.APPLICATION_JSON_VALUE})
    public ResponseEntity<Map<String, Object>> deleteInvoice(@PathVariable("id") String id) {
        Map<String, Object> response = new HashMap<>();
        response.put("message", service.deleteInvoice(id));
        return ResponseEntity.status(HttpStatus.OK).body(response);
    }

    private void sendEmailInvoice(InvoiceDTO invoice) {
        // Locale en español para que las fechas del correo salgan como "3 de diciembre de 2026".
        Context context = new Context(EMAIL_LOCALE);
        context.setVariable("invoice", invoice);
        context.setVariable("companyName", companyName);
        context.setVariable("companyAddress", companyAddress);
        context.setVariable("companyPhone", companyPhone);
        context.setVariable("companyEmail", companyEmail);
        context.setVariable("brand", brandTheme);

        emailService.sendEmailWithLogo(
                invoice.getClient().getEmail(),
                emailSubject(invoice),
                "invoice",
                context
        );
    }

    /**
     * Asunto del correo. No incluye el id de la factura: es un identificador interno sin significado para el cliente.
     */
    private String emailSubject(InvoiceDTO invoice) {
        boolean isExchange = invoice.getPaymentMethod() != null
                && Boolean.TRUE.equals(invoice.getPaymentMethod().getExchange());
        String type = isExchange ? "Comprobante de canje" : "Comprobante de tu compra";
        return String.format("%s en %s", type, companyName);
    }

}
