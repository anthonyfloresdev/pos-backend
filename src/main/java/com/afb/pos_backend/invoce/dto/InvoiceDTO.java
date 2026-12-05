package com.afb.pos_backend.invoce.dto;

import com.afb.pos_backend.client.dto.ClientDTO;
import com.afb.pos_backend.payment.dto.PaymentMethodDTO;
import com.fasterxml.jackson.annotation.JsonManagedReference;
import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.validation.Valid;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class InvoiceDTO {
    private String id;

    @NotNull(message = "La referencia al cliente es obligatario.")
    private ClientDTO client;

    @NotNull(message = "El total es obligatorio.")
    @DecimalMin(value = "0.0", message = "El total no puede ser negativo.")
    private BigDecimal total;

    @NotNull(message = "El total es obligatorio.")
    @DecimalMin(value = "0.0", message = "El total no puede ser negativo.")
    private BigDecimal subtotal;

    @NotNull(message = "La fecha es obligatoria.")
    private LocalDateTime date;

    @NotNull(message = "La lista de detalles no puede ser nula.")
    @Size(min = 1, message = "La factura debe tener al menos un detalle.")
    @JsonManagedReference("invoice-details")
    @Valid
    private List<InvoiceDetailDTO> details = new ArrayList<>();

    @NotNull(message = "El método de pago es requerido")
    private PaymentMethodDTO paymentMethod;

    /**
     * Motivo del canje. Obligatorio solo cuando el método de pago es de canje.
     */
    @Size(max = 500, message = "El motivo no puede superar los 500 caracteres.")
    private String concept;

    /**
     * Indica si se envía el comprobante por correo al crear la factura (solo si el cliente tiene correo).
     * No se guarda ni se devuelve. Si no viene se envía, por compatibilidad con versiones anteriores de la app.
     */
    @JsonProperty(access = JsonProperty.Access.WRITE_ONLY)
    private Boolean sendEmail;

    // Date formatted dd-MM-yyyy
    public String getDateFormatted() {
        if (date == null) return null;
        DateTimeFormatter format = DateTimeFormatter.ofPattern("dd-MM-yyyy");
        return date.format(format);
    }

}
