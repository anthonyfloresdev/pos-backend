package com.afb.pos_backend.invoce.service;

import com.afb.pos_backend.client.dto.ClientDTO;
import com.afb.pos_backend.client.persistence.entity.Client;
import com.afb.pos_backend.client.persistence.repository.ClientRepository;
import com.afb.pos_backend.common.dto.ItemType;
import com.afb.pos_backend.common.security.CurrentUserProvider;
import com.afb.pos_backend.config.exception.model.BadRequestException;
import com.afb.pos_backend.config.exception.model.NotFoundException;
import com.afb.pos_backend.invoce.dto.InvoiceDTO;
import com.afb.pos_backend.invoce.dto.InvoiceDetailDTO;
import com.afb.pos_backend.invoce.persistence.entity.Invoice;
import com.afb.pos_backend.invoce.persistence.repository.InvoiceRepository;
import com.afb.pos_backend.invoce.service.implement.InvoiceServiceImplementation;
import com.afb.pos_backend.item.dto.ItemDTO;
import com.afb.pos_backend.item.persistence.entity.Item;
import com.afb.pos_backend.item.persistence.repository.ItemRepository;
import com.afb.pos_backend.payment.dto.PaymentMethodDTO;
import com.afb.pos_backend.payment.persistence.entity.PaymentMethod;
import com.afb.pos_backend.payment.persistence.repository.PaymentMethodRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;
import org.modelmapper.ModelMapper;

import java.math.BigDecimal;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
public class InvoiceServiceTest {

    @Mock
    private InvoiceRepository repository;
    @Mock
    private ClientRepository clientRepository;
    @Mock
    private ItemRepository itemRepository;
    @Mock
    private PaymentMethodRepository paymentMethodRepository;
    @Mock
    private ModelMapper mapper;
    @Mock
    private CurrentUserProvider currentUser;

    @InjectMocks
    private InvoiceServiceImplementation service;

    private final PaymentMethod cash = new PaymentMethod("01", "Efectivo", true, false);
    private final PaymentMethod exchange = new PaymentMethod("CJ", "Canje", true, true);

    @BeforeEach
    void setup() {
        // El cliente y el artículo existen y pertenecen al usuario.
        when(clientRepository.findById("CLIENT-1")).thenReturn(Optional.of(new Client()));
        when(itemRepository.findById("ITEM-1")).thenReturn(Optional.of(new Item()));
        when(currentUser.canAccess(any())).thenReturn(true);

        when(paymentMethodRepository.findById("01")).thenReturn(Optional.of(cash));
        when(paymentMethodRepository.findById("CJ")).thenReturn(Optional.of(exchange));
        when(mapper.map(cash, PaymentMethodDTO.class)).thenReturn(new PaymentMethodDTO("01", "Efectivo", false));
        when(mapper.map(exchange, PaymentMethodDTO.class)).thenReturn(new PaymentMethodDTO("CJ", "Canje", true));

        Invoice saved = new Invoice();
        when(mapper.map(any(InvoiceDTO.class), eq(Invoice.class))).thenReturn(saved);
        when(repository.save(saved)).thenReturn(saved);
        when(mapper.map(saved, InvoiceDTO.class)).thenReturn(new InvoiceDTO());
    }

    private InvoiceDTO invoice(String paymentCode, BigDecimal amount, String concept) {
        ClientDTO client = new ClientDTO();
        client.setId("CLIENT-1");

        ItemDTO item = new ItemDTO();
        item.setId("ITEM-1");
        item.setType(ItemType.SERVICE);

        InvoiceDetailDTO detail = new InvoiceDetailDTO();
        detail.setItem(item);
        detail.setAmount(2);
        detail.setSubtotal(amount);
        detail.setTotal(amount);

        InvoiceDTO invoice = new InvoiceDTO();
        invoice.setClient(client);
        invoice.getDetails().add(detail);
        invoice.setTotal(amount);
        invoice.setSubtotal(amount);
        invoice.setPaymentMethod(new PaymentMethodDTO(paymentCode, null, null));
        invoice.setConcept(concept);
        return invoice;
    }

    @Test
    @DisplayName("Un canje permite total en 0 cuando indica el motivo.")
    void testExchangeWithZeroAmountAndConcept() {
        InvoiceDTO invoice = invoice("CJ", BigDecimal.ZERO, "  Instalación del sistema de agua  ");

        service.createInvoice(invoice);

        assertThat(invoice.getConcept()).isEqualTo("Instalación del sistema de agua");
        assertThat(invoice.getPaymentMethod().getExchange()).isTrue();
        verify(repository).save(any(Invoice.class));
    }

    @Test
    @DisplayName("Usa los datos registrados del cliente, no los que llegan en la petición.")
    void testUsesRegisteredClient() {
        Client registered = new Client();
        ClientDTO registeredDTO = new ClientDTO();
        registeredDTO.setId("CLIENT-1");
        registeredDTO.setEmail("registrado@correo.com");
        when(clientRepository.findById("CLIENT-1")).thenReturn(Optional.of(registered));
        when(mapper.map(registered, ClientDTO.class)).thenReturn(registeredDTO);

        InvoiceDTO invoice = invoice("01", new BigDecimal("8000"), null);
        invoice.getClient().setEmail("otro@correo.com");

        service.createInvoice(invoice);

        assertThat(invoice.getClient().getEmail()).isEqualTo("registrado@correo.com");
    }

    @Test
    @DisplayName("Un canje sin motivo se rechaza.")
    void testExchangeWithoutConcept() {
        InvoiceDTO invoice = invoice("CJ", BigDecimal.ZERO, "   ");

        BadRequestException error = assertThrows(BadRequestException.class, () -> service.createInvoice(invoice));

        assertThat(error.getMessage()).contains("motivo del canje");
        verify(repository, never()).save(any(Invoice.class));
    }

    @Test
    @DisplayName("Un pago normal en 0 se rechaza.")
    void testCashWithZeroAmount() {
        InvoiceDTO invoice = invoice("01", BigDecimal.ZERO, null);

        assertThrows(BadRequestException.class, () -> service.createInvoice(invoice));

        verify(repository, never()).save(any(Invoice.class));
    }

    @Test
    @DisplayName("Un pago normal ignora el motivo y usa la descripción registrada del método de pago.")
    void testCashClearsConcept() {
        InvoiceDTO invoice = invoice("01", new BigDecimal("8000"), "no aplica");

        service.createInvoice(invoice);

        assertThat(invoice.getConcept()).isNull();
        assertThat(invoice.getPaymentMethod().getDescription()).isEqualTo("Efectivo");
        verify(repository).save(any(Invoice.class));
    }

    @Test
    @DisplayName("Un método de pago inexistente se rechaza.")
    void testUnknownPaymentMethod() {
        InvoiceDTO invoice = invoice("ZZ", new BigDecimal("8000"), null);
        when(paymentMethodRepository.findById("ZZ")).thenReturn(Optional.empty());

        assertThrows(NotFoundException.class, () -> service.createInvoice(invoice));
    }
}
