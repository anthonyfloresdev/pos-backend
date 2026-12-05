package com.afb.pos_backend.invoce.service.implement;

import com.afb.pos_backend.client.dto.ClientDTO;
import com.afb.pos_backend.client.persistence.entity.Client;
import com.afb.pos_backend.client.persistence.repository.ClientRepository;
import com.afb.pos_backend.common.constant.MessageConstant;
import com.afb.pos_backend.common.dto.ItemType;
import com.afb.pos_backend.common.pagination.PaginationUtils;
import com.afb.pos_backend.common.security.CurrentUserProvider;
import com.afb.pos_backend.config.exception.model.BadRequestException;
import com.afb.pos_backend.config.exception.model.DuplicateResourceException;
import com.afb.pos_backend.config.exception.model.NotFoundException;
import com.afb.pos_backend.invoce.dto.InvoiceDTO;
import com.afb.pos_backend.invoce.dto.InvoiceDetailDTO;
import com.afb.pos_backend.invoce.persistence.entity.Invoice;
import com.afb.pos_backend.invoce.persistence.repository.InvoiceRepository;
import com.afb.pos_backend.invoce.persistence.specification.InvoiceSpecification;
import com.afb.pos_backend.invoce.service.InvoiceService;
import com.afb.pos_backend.item.persistence.repository.ItemRepository;
import com.afb.pos_backend.payment.dto.PaymentMethodDTO;
import com.afb.pos_backend.payment.dto.PaymentMethodTotalDTO;
import com.afb.pos_backend.payment.persistence.entity.PaymentMethod;
import com.afb.pos_backend.payment.persistence.repository.PaymentMethodRepository;
import lombok.AllArgsConstructor;
import lombok.extern.log4j.Log4j2;
import org.modelmapper.ModelMapper;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.temporal.ChronoUnit;
import java.util.List;

@Service
@Transactional
@AllArgsConstructor
@Log4j2
public class InvoiceServiceImplementation implements InvoiceService {

    // De la más reciente a la más antigua según su creación; el id desempata para que la paginación sea estable.
    private static final Sort DEFAULT_SORT = Sort.by(
            Sort.Order.desc("createdAt"),
            Sort.Order.desc("id")
    );

    private final InvoiceRepository repository;
    private final ClientRepository clientRepository;
    private final ItemRepository itemRepository;
    private final PaymentMethodRepository paymentMethodRepository;
    private final ModelMapper mapper;
    private final CurrentUserProvider currentUser;

    @Override
    public InvoiceDTO createInvoice(InvoiceDTO invoice) {
        validateReferences(invoice);
        validatePayment(invoice);

        for (InvoiceDetailDTO detail : invoice.getDetails()) {
            if (detail.getItem().getType().equals(ItemType.PRODUCT)) {
                Integer itemStock = repository.getStockOfItemById(detail.getItem().getId());
                if (itemStock < detail.getAmount()) {
                    throw new DuplicateResourceException(String.format(MessageConstant.NO_STOCK_ERROR_MESSAGE, detail.getItem().getName()));
                }
            }

            detail.setInvoice(invoice);
        }

        Invoice invoiceEntity = repository.save(mapper.map(invoice, Invoice.class));
        return mapper.map(invoiceEntity, InvoiceDTO.class);
    }

    @Override
    @Transactional(readOnly = true)
    public Page<InvoiceDTO> getAllInvoices(int page, int size) {
        Pageable pageable = PaginationUtils.of(page, size, DEFAULT_SORT);
        Page<Invoice> invoiceEntities = repository.findAll(pageable);
        return invoiceEntities.map(invoiceEntity -> mapper.map(invoiceEntity, InvoiceDTO.class));
    }

    @Override
    @Transactional(readOnly = true)
    public Page<InvoiceDTO> getInvoices(String username, LocalDate initialDate, LocalDate endDate, int page, int size) {
        Specification<Invoice> specification = invoicesOfUserInRange(username, initialDate, endDate);
        Pageable pageable = PaginationUtils.of(page, size, DEFAULT_SORT);
        Page<Invoice> invoiceEntities = repository.findAll(specification, pageable);
        return invoiceEntities.map(invoiceEntity -> mapper.map(invoiceEntity, InvoiceDTO.class));
    }

    @Override
    @Transactional(readOnly = true)
    public long countInvoices(String username, LocalDate initialDate, LocalDate endDate) {
        return repository.count(invoicesOfUserInRange(username, initialDate, endDate));
    }

    @Override
    @Transactional(readOnly = true)
    public InvoiceDTO getInvoice(String uid) {
        if (uid == null) {
            throw new BadRequestException(String.format(MessageConstant.BAD_REQUEST_ERROR, "el identificador de la factura"));
        }
        return mapper.map(findAccessibleInvoice(uid), InvoiceDTO.class);
    }

    @Override
    public InvoiceDTO updateInvoice(InvoiceDTO invoice) {
        if (invoice.getId() == null || invoice.getId().isBlank()) {
            throw new BadRequestException(String.format(MessageConstant.BAD_REQUEST_ERROR, "identificador de la factura"));
        }
        findAccessibleInvoice(invoice.getId());
        validateReferences(invoice);
        validatePayment(invoice);
        Invoice invoiceEntity = repository.save(mapper.map(invoice, Invoice.class));
        return mapper.map(invoiceEntity, InvoiceDTO.class);
    }

    @Override
    public String deleteInvoice(String uid) {
        if (uid == null || uid.isBlank()) {
            throw new BadRequestException(String.format(MessageConstant.BAD_REQUEST_ERROR, "identificador de la factura"));
        }
        findAccessibleInvoice(uid);
        int rowsAffected = repository.annulled(uid, true);
        log.info("Se ha actualizado {}.", rowsAffected);
        return String.format("La factura con identificador: %s ha sido borrado", uid);
    }

    @Override
    @Transactional(readOnly = true)
    public BigDecimal getTotalAmount(String username, LocalDate initialDate, LocalDate endDate) {
        validateDateRange(initialDate, endDate);
        String owner = currentUser.resolveOwner(username);
        return repository.getTotalByUserAndDateRange(owner, startOfDay(initialDate), endOfDay(endDate));
    }

    @Override
    @Transactional(readOnly = true)
    public List<PaymentMethodTotalDTO> getTotalsByPaymentMethod(String username, LocalDate initialDate, LocalDate endDate) {
        validateDateRange(initialDate, endDate);
        String owner = currentUser.resolveOwner(username);
        return repository.getTotalsByPaymentMethod(owner, startOfDay(initialDate), endOfDay(endDate));
    }

    /**
     * Facturas no anuladas del usuario cuya fecha está dentro del rango (días completos).
     */
    private Specification<Invoice> invoicesOfUserInRange(String username, LocalDate initialDate, LocalDate endDate) {
        validateDateRange(initialDate, endDate);
        String owner = currentUser.resolveOwner(username);
        return Specification.allOf(
                InvoiceSpecification.ownedBy(owner),
                InvoiceSpecification.notAnnulled(),
                InvoiceSpecification.dateBetween(startOfDay(initialDate), endOfDay(endDate))
        );
    }

    private void validateDateRange(LocalDate initialDate, LocalDate endDate) {
        if (initialDate == null || endDate == null) {
            throw new BadRequestException(String.format(MessageConstant.BAD_REQUEST_ERROR, "la fecha inicial y la fecha final"));
        }
    }

    private LocalDateTime startOfDay(LocalDate date) {
        return date.atStartOfDay();
    }

    private LocalDateTime endOfDay(LocalDate date) {
        // Precisión de microsegundos (la de las columnas timestamp de PostgreSQL) para no redondear al día siguiente.
        return date.atTime(LocalTime.MAX).truncatedTo(ChronoUnit.MICROS);
    }

    /**
     * Busca la factura y valida que el usuario actual tenga acceso a ella.
     * Si no existe o pertenece a otro usuario se responde como no encontrada para no revelar su existencia.
     */
    private Invoice findAccessibleInvoice(String id) {
        return repository.findById(id)
                .filter(currentUser::canAccess)
                .orElseThrow(() -> new NotFoundException(String.format(MessageConstant.NOT_FOUND_ERROR, "factura")));
    }

    /**
     * Valida el método de pago y los montos según su tipo:
     * - Canje: permite montos en 0 y exige el motivo del canje.
     * - Resto: el total y cada detalle deben ser mayores a 0; el motivo no aplica.
     * Además reemplaza el método de pago recibido por el registrado en la base de datos,
     * para que la respuesta y el correo usen su descripción real.
     */
    private void validatePayment(InvoiceDTO invoice) {
        String code = invoice.getPaymentMethod().getCode();
        if (code == null || code.isBlank()) {
            throw new BadRequestException(String.format(MessageConstant.BAD_REQUEST_ERROR, "método de pago"));
        }
        PaymentMethod paymentMethod = paymentMethodRepository.findById(code)
                .orElseThrow(() -> new NotFoundException(String.format(MessageConstant.NOT_FOUND_ERROR, "método de pago")));
        invoice.setPaymentMethod(mapper.map(paymentMethod, PaymentMethodDTO.class));

        if (paymentMethod.isExchangeMethod()) {
            String concept = invoice.getConcept() == null ? "" : invoice.getConcept().trim();
            if (concept.isEmpty()) {
                throw new BadRequestException(String.format(MessageConstant.BAD_REQUEST_ERROR, "motivo del canje"));
            }
            invoice.setConcept(concept);
            return;
        }

        invoice.setConcept(null);
        boolean hasZeroAmount = !isPositive(invoice.getTotal())
                || invoice.getDetails().stream().anyMatch(detail -> !isPositive(detail.getTotal()));
        if (hasZeroAmount) {
            throw new BadRequestException(MessageConstant.AMOUNT_GREATER_THAN_ZERO_ERROR);
        }
    }

    private boolean isPositive(BigDecimal value) {
        return value != null && value.signum() > 0;
    }

    /**
     * Valida que el cliente y los artículos referenciados en la factura existan y pertenezcan al usuario actual.
     * Reemplaza el cliente recibido por el registrado, para que la respuesta y el correo usen sus datos reales.
     */
    private void validateReferences(InvoiceDTO invoice) {
        String clientId = invoice.getClient().getId();
        if (clientId == null || clientId.isBlank()) {
            throw new BadRequestException(String.format(MessageConstant.BAD_REQUEST_ERROR, "identificador del cliente"));
        }
        Client client = clientRepository.findById(clientId)
                .filter(currentUser::canAccess)
                .orElseThrow(() -> new NotFoundException(String.format(MessageConstant.NOT_FOUND_ERROR, "cliente")));
        invoice.setClient(mapper.map(client, ClientDTO.class));

        for (InvoiceDetailDTO detail : invoice.getDetails()) {
            String itemId = detail.getItem().getId();
            if (itemId == null || itemId.isBlank()) {
                throw new BadRequestException(String.format(MessageConstant.BAD_REQUEST_ERROR, "identificador del artículo"));
            }
            boolean itemAccessible = itemRepository.findById(itemId)
                    .filter(currentUser::canAccess)
                    .isPresent();
            if (!itemAccessible) {
                throw new NotFoundException(String.format(MessageConstant.NOT_FOUND_ERROR, "artículo"));
            }
        }
    }
}
