package com.afb.pos_backend.invoce.service.implement;

import com.afb.pos_backend.client.persistence.repository.ClientRepository;
import com.afb.pos_backend.common.constant.MessageConstant;
import com.afb.pos_backend.common.dto.ItemType;
import com.afb.pos_backend.common.security.CurrentUserProvider;
import com.afb.pos_backend.config.exception.model.BadRequestException;
import com.afb.pos_backend.config.exception.model.DuplicateResourceException;
import com.afb.pos_backend.config.exception.model.NotFoundException;
import com.afb.pos_backend.invoce.dto.InvoiceDTO;
import com.afb.pos_backend.invoce.dto.InvoiceDetailDTO;
import com.afb.pos_backend.invoce.persistence.entity.Invoice;
import com.afb.pos_backend.invoce.persistence.repository.InvoiceRepository;
import com.afb.pos_backend.invoce.service.InvoiceService;
import com.afb.pos_backend.item.persistence.repository.ItemRepository;
import lombok.AllArgsConstructor;
import lombok.extern.log4j.Log4j2;
import org.modelmapper.ModelMapper;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

@Service
@Transactional
@AllArgsConstructor
@Log4j2
public class InvoiceServiceImplementation implements InvoiceService {

    private final InvoiceRepository repository;
    private final ClientRepository clientRepository;
    private final ItemRepository itemRepository;
    private final ModelMapper mapper;
    private final CurrentUserProvider currentUser;

    @Override
    public InvoiceDTO createInvoice(InvoiceDTO invoice) {
        validateReferences(invoice);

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
        Pageable pageable = PageRequest.of(page, size);
        Page<Invoice> invoiceEntities = repository.findAll(pageable);
        return invoiceEntities.map(invoiceEntity -> mapper.map(invoiceEntity, InvoiceDTO.class));
    }

    @Override
    @Transactional(readOnly = true)
    public Page<InvoiceDTO> getAllInvoicesOfUser(int page, int size, String username, LocalDate initialDate, LocalDate endDate) {
        if (initialDate == null || endDate == null) {
            throw new BadRequestException(String.format(MessageConstant.BAD_REQUEST_ERROR, "la fecha inicial y la fecha final"));
        }
        String owner = currentUser.resolveOwner(username);
        Pageable pageable = PageRequest.of(page, size);
        LocalDateTime initialDateParam = initialDate.atStartOfDay();
        LocalDateTime endDateParam = endDate.atTime(23, 59, 59);
        Page<Invoice> invoiceEntities = repository.findByCreatedByAndDateBetweenAndAnnulledFalse(pageable, owner, initialDateParam, endDateParam);
        return invoiceEntities.map(invoiceEntity -> mapper.map(invoiceEntity, InvoiceDTO.class));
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
    public BigDecimal getTotalAmountInvoicesOfUser(String username, LocalDate initialDate, LocalDate endDate) {
        if (initialDate == null || endDate == null) {
            throw new BadRequestException(String.format(MessageConstant.BAD_REQUEST_ERROR, "la fecha inicial y la fecha final"));
        }
        String owner = currentUser.resolveOwner(username);
        LocalDateTime initialDateParam = initialDate.atStartOfDay();
        LocalDateTime endDateParam = endDate.atTime(23, 59, 59);
        return repository.getTotalByUserAndDateRange(owner, initialDateParam, endDateParam);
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
     * Valida que el cliente y los artículos referenciados en la factura existan y pertenezcan al usuario actual.
     */
    private void validateReferences(InvoiceDTO invoice) {
        String clientId = invoice.getClient().getId();
        if (clientId == null || clientId.isBlank()) {
            throw new BadRequestException(String.format(MessageConstant.BAD_REQUEST_ERROR, "identificador del cliente"));
        }
        boolean clientAccessible = clientRepository.findById(clientId)
                .filter(currentUser::canAccess)
                .isPresent();
        if (!clientAccessible) {
            throw new NotFoundException(String.format(MessageConstant.NOT_FOUND_ERROR, "cliente"));
        }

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
