package com.afb.pos_backend.invoce.service;

import com.afb.pos_backend.invoce.dto.InvoiceDTO;
import com.afb.pos_backend.payment.dto.PaymentMethodTotalDTO;
import org.springframework.data.domain.Page;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

public interface InvoiceService {
    InvoiceDTO createInvoice(InvoiceDTO invoice);

    /**
     * Todas las facturas de todos los usuarios (uso exclusivo de ADMIN), de la más reciente a la más antigua.
     */
    Page<InvoiceDTO> getAllInvoices(int page, int size);

    /**
     * Facturas no anuladas del usuario dentro del rango de fechas, de la más reciente a la más antigua.
     *
     * @param username usuario dueño; nulo o vacío para el usuario autenticado (solo ADMIN puede indicar otro).
     */
    Page<InvoiceDTO> getInvoices(String username, LocalDate initialDate, LocalDate endDate, int page, int size);

    /**
     * Monto total de las facturas no anuladas del usuario dentro del rango de fechas.
     * Es independiente de la paginación del listado.
     */
    BigDecimal getTotalAmount(String username, LocalDate initialDate, LocalDate endDate);

    /**
     * Cantidad de facturas no anuladas del usuario dentro del rango de fechas.
     */
    long countInvoices(String username, LocalDate initialDate, LocalDate endDate);

    /**
     * Total facturado por método de pago dentro del rango de fechas (facturas no anuladas).
     */
    List<PaymentMethodTotalDTO> getTotalsByPaymentMethod(String username, LocalDate initialDate, LocalDate endDate);

    InvoiceDTO getInvoice(String uid);

    InvoiceDTO updateInvoice(InvoiceDTO invoice);

    String deleteInvoice(String uid);
}
