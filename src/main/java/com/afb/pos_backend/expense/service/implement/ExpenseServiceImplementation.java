package com.afb.pos_backend.expense.service.implement;

import com.afb.pos_backend.common.constant.MessageConstant;
import com.afb.pos_backend.common.dto.ItemType;
import com.afb.pos_backend.common.pagination.PaginationUtils;
import com.afb.pos_backend.common.security.CurrentUserProvider;
import com.afb.pos_backend.config.exception.model.BadRequestException;
import com.afb.pos_backend.config.exception.model.NotFoundException;
import com.afb.pos_backend.expense.dto.CategoryTotalDTO;
import com.afb.pos_backend.expense.dto.ExpenseDTO;
import com.afb.pos_backend.expense.dto.ExpenseDetailDTO;
import com.afb.pos_backend.expense.persistence.entity.Expense;
import com.afb.pos_backend.expense.persistence.entity.ExpenseDetail;
import com.afb.pos_backend.expense.persistence.repository.ExpenseRepository;
import com.afb.pos_backend.expense.persistence.specification.ExpenseSpecification;
import com.afb.pos_backend.expense.service.ExpenseCategoryService;
import com.afb.pos_backend.expense.service.ExpenseService;
import com.afb.pos_backend.inventory.persistence.entity.Inventory;
import com.afb.pos_backend.item.persistence.entity.Item;
import com.afb.pos_backend.item.persistence.repository.ItemRepository;
import com.afb.pos_backend.payment.dto.PaymentMethodTotalDTO;
import com.afb.pos_backend.payment.persistence.entity.PaymentMethod;
import com.afb.pos_backend.payment.persistence.repository.PaymentMethodRepository;
import lombok.AllArgsConstructor;
import lombok.extern.log4j.Log4j2;
import org.modelmapper.ModelMapper;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

@Service
@Transactional
@AllArgsConstructor
@Log4j2
public class ExpenseServiceImplementation implements ExpenseService {

    // Del más reciente al más antiguo según la fecha del gasto; luego por creación y el id desempata.
    private static final Sort DEFAULT_SORT = Sort.by(
            Sort.Order.desc("date"),
            Sort.Order.desc("createdAt"),
            Sort.Order.desc("id")
    );

    private final ExpenseRepository repository;
    private final ExpenseCategoryService categoryService;
    private final ItemRepository itemRepository;
    private final PaymentMethodRepository paymentMethodRepository;
    private final ModelMapper mapper;
    private final CurrentUserProvider currentUser;

    @Override
    public ExpenseDTO createExpense(ExpenseDTO expense) {
        Expense entity = new Expense();
        applyGeneralData(entity, expense, currentUser.getCurrentUsername());

        List<ExpenseDetailDTO> details = expense.getDetails() == null ? List.of() : expense.getDetails();
        if (details.isEmpty()) {
            entity.setAmount(requirePositiveAmount(expense.getAmount()));
        } else {
            BigDecimal amount = BigDecimal.ZERO;
            for (ExpenseDetailDTO detail : details) {
                ExpenseDetail detailEntity = toPurchaseDetail(detail);
                entity.addDetail(detailEntity);
                amount = amount.add(detailEntity.getTotal());

                Inventory inventory = detailEntity.getItem().getInventory();
                inventory.setStock(inventory.getStock() + detailEntity.getQuantity());
            }
            entity.setAmount(amount);
        }

        return toDTO(repository.save(entity));
    }

    @Override
    @Transactional(readOnly = true)
    public Page<ExpenseDTO> getAllExpenses(int page, int size) {
        Pageable pageable = PaginationUtils.of(page, size, DEFAULT_SORT);
        return repository.findAll(pageable).map(this::toDTO);
    }

    @Override
    @Transactional(readOnly = true)
    public Page<ExpenseDTO> getExpenses(String username, LocalDate initialDate, LocalDate endDate,
                                        String categoryId, String search, int page, int size) {
        validateDateRange(initialDate, endDate);
        String owner = currentUser.resolveOwner(username);
        Specification<Expense> specification = Specification.allOf(
                ExpenseSpecification.ownedBy(owner),
                ExpenseSpecification.notAnnulled(),
                ExpenseSpecification.dateBetween(initialDate, endDate),
                ExpenseSpecification.inCategory(categoryId),
                ExpenseSpecification.matches(search)
        );
        Pageable pageable = PaginationUtils.of(page, size, DEFAULT_SORT);
        return repository.findAll(specification, pageable).map(this::toDTO);
    }

    @Override
    @Transactional(readOnly = true)
    public BigDecimal getTotalAmount(String username, LocalDate initialDate, LocalDate endDate) {
        validateDateRange(initialDate, endDate);
        String owner = currentUser.resolveOwner(username);
        return repository.getTotalByOwnerAndDateRange(owner, initialDate, endDate);
    }

    @Override
    @Transactional(readOnly = true)
    public List<CategoryTotalDTO> getTotalsByCategory(String username, LocalDate initialDate, LocalDate endDate) {
        validateDateRange(initialDate, endDate);
        String owner = currentUser.resolveOwner(username);
        return repository.getTotalsByCategory(owner, initialDate, endDate);
    }

    @Override
    @Transactional(readOnly = true)
    public List<PaymentMethodTotalDTO> getTotalsByPaymentMethod(String username, LocalDate initialDate, LocalDate endDate) {
        validateDateRange(initialDate, endDate);
        String owner = currentUser.resolveOwner(username);
        return repository.getTotalsByPaymentMethod(owner, initialDate, endDate);
    }

    @Override
    @Transactional(readOnly = true)
    public long countExpenses(String username, LocalDate initialDate, LocalDate endDate) {
        validateDateRange(initialDate, endDate);
        String owner = currentUser.resolveOwner(username);
        return repository.countByOwnerAndDateRange(owner, initialDate, endDate);
    }

    @Override
    @Transactional(readOnly = true)
    public ExpenseDTO getExpense(String uid) {
        if (uid == null || uid.isBlank()) {
            throw new BadRequestException(String.format(MessageConstant.BAD_REQUEST_ERROR, "identificador del gasto"));
        }
        return toDTO(findAccessibleExpense(uid));
    }

    @Override
    public ExpenseDTO updateExpense(ExpenseDTO expense) {
        if (expense.getId() == null || expense.getId().isBlank()) {
            throw new BadRequestException(String.format(MessageConstant.BAD_REQUEST_ERROR, "identificador del gasto"));
        }
        Expense entity = findActiveExpense(expense.getId());
        // La categoría debe ser una que pueda usar el dueño del gasto (importa cuando un ADMIN edita el de otro usuario).
        applyGeneralData(entity, expense, entity.getCreatedBy());

        // El monto de una compra depende de sus detalles, que no se editan.
        if (!entity.isPurchase()) {
            entity.setAmount(requirePositiveAmount(expense.getAmount()));
        }

        return toDTO(repository.save(entity));
    }

    @Override
    public String deleteExpense(String uid) {
        if (uid == null || uid.isBlank()) {
            throw new BadRequestException(String.format(MessageConstant.BAD_REQUEST_ERROR, "identificador del gasto"));
        }
        Expense entity = findActiveExpense(uid);

        // Primero se valida todo y luego se modifica, para no dejar el inventario a medias.
        for (ExpenseDetail detail : entity.getDetails()) {
            Inventory inventory = detail.getItem().getInventory();
            if (inventory == null || inventory.getStock() < detail.getQuantity()) {
                throw new BadRequestException(String.format(MessageConstant.EXPENSE_ANNUL_STOCK_ERROR, detail.getItem().getName()));
            }
        }
        for (ExpenseDetail detail : entity.getDetails()) {
            Inventory inventory = detail.getItem().getInventory();
            inventory.setStock(inventory.getStock() - detail.getQuantity());
        }

        entity.setAnnulled(true);
        repository.save(entity);
        log.info("Se ha anulado el gasto {}.", uid);
        return String.format("El gasto con identificador: %s ha sido anulado", uid);
    }

    /**
     * Copia los datos generales del gasto (todo menos el monto y los detalles),
     * validando la categoría y el método de pago contra la base de datos.
     *
     * @param owner usuario dueño del gasto, para validar que pueda usar la categoría.
     */
    private void applyGeneralData(Expense entity, ExpenseDTO expense, String owner) {
        entity.setDate(expense.getDate());
        entity.setCategory(categoryService.findUsableCategory(expense.getCategory().getId(), owner));
        entity.setPaymentMethod(findPaymentMethod(expense.getPaymentMethod().getCode()));
        entity.setDescription(expense.getDescription().trim());
        entity.setSupplier(trimToNull(expense.getSupplier()));
        entity.setReceiptNumber(trimToNull(expense.getReceiptNumber()));
    }

    /**
     * Construye el detalle de compra validando que el producto exista, pertenezca al usuario y tenga inventario.
     */
    private ExpenseDetail toPurchaseDetail(ExpenseDetailDTO detail) {
        String itemId = detail.getItem().getId();
        if (itemId == null || itemId.isBlank()) {
            throw new BadRequestException(String.format(MessageConstant.BAD_REQUEST_ERROR, "identificador del producto"));
        }
        Item item = itemRepository.findById(itemId)
                .filter(currentUser::canAccess)
                .orElseThrow(() -> new NotFoundException(String.format(MessageConstant.NOT_FOUND_ERROR, "artículo")));
        if (item.getType() != ItemType.PRODUCT) {
            throw new BadRequestException(String.format(MessageConstant.EXPENSE_ITEM_NOT_PRODUCT_ERROR, item.getName()));
        }
        if (item.getInventory() == null) {
            throw new BadRequestException(String.format(MessageConstant.EXPENSE_ITEM_WITHOUT_INVENTORY_ERROR, item.getName()));
        }

        ExpenseDetail entity = new ExpenseDetail();
        entity.setItem(item);
        entity.setQuantity(detail.getQuantity());
        entity.setUnitCost(detail.getUnitCost());
        entity.setTotal(detail.getUnitCost().multiply(BigDecimal.valueOf(detail.getQuantity())));
        return entity;
    }

    private PaymentMethod findPaymentMethod(String code) {
        if (code == null || code.isBlank()) {
            throw new BadRequestException(String.format(MessageConstant.BAD_REQUEST_ERROR, "método de pago"));
        }
        PaymentMethod paymentMethod = paymentMethodRepository.findById(code)
                .orElseThrow(() -> new NotFoundException(String.format(MessageConstant.NOT_FOUND_ERROR, "método de pago")));
        // El canje es un intercambio sin dinero: no aplica a un gasto.
        if (paymentMethod.isExchangeMethod()) {
            throw new BadRequestException(MessageConstant.EXPENSE_EXCHANGE_METHOD_ERROR);
        }
        return paymentMethod;
    }

    /**
     * Busca el gasto y valida que el usuario actual tenga acceso a él.
     * Si no existe o pertenece a otro usuario se responde como no encontrado para no revelar su existencia.
     */
    private Expense findAccessibleExpense(String id) {
        return repository.findById(id)
                .filter(currentUser::canAccess)
                .orElseThrow(() -> new NotFoundException(String.format(MessageConstant.NOT_FOUND_ERROR, "gasto")));
    }

    /**
     * Igual que findAccessibleExpense, pero rechaza los gastos anulados (no se editan ni se anulan dos veces).
     */
    private Expense findActiveExpense(String id) {
        Expense expense = findAccessibleExpense(id);
        if (expense.isAnnulled()) {
            throw new BadRequestException(MessageConstant.EXPENSE_ALREADY_ANNULLED_ERROR);
        }
        return expense;
    }

    private BigDecimal requirePositiveAmount(BigDecimal amount) {
        if (amount == null || amount.signum() <= 0) {
            throw new BadRequestException(MessageConstant.EXPENSE_AMOUNT_GREATER_THAN_ZERO_ERROR);
        }
        return amount;
    }

    private void validateDateRange(LocalDate initialDate, LocalDate endDate) {
        if (initialDate == null || endDate == null) {
            throw new BadRequestException(String.format(MessageConstant.BAD_REQUEST_ERROR, "la fecha inicial y la fecha final"));
        }
        if (initialDate.isAfter(endDate)) {
            throw new BadRequestException(MessageConstant.DATE_RANGE_ERROR);
        }
    }

    private String trimToNull(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }

    private ExpenseDTO toDTO(Expense expense) {
        return mapper.map(expense, ExpenseDTO.class);
    }
}
