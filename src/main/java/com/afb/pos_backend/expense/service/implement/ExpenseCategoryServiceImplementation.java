package com.afb.pos_backend.expense.service.implement;

import com.afb.pos_backend.audit.AuditorAwareImpl;
import com.afb.pos_backend.common.constant.MessageConstant;
import com.afb.pos_backend.common.security.CurrentUserProvider;
import com.afb.pos_backend.config.exception.model.BadRequestException;
import com.afb.pos_backend.config.exception.model.DuplicateResourceException;
import com.afb.pos_backend.config.exception.model.NotFoundException;
import com.afb.pos_backend.expense.dto.ExpenseCategoryDTO;
import com.afb.pos_backend.expense.persistence.entity.ExpenseCategory;
import com.afb.pos_backend.expense.persistence.repository.ExpenseCategoryRepository;
import com.afb.pos_backend.expense.persistence.specification.ExpenseCategorySpecification;
import com.afb.pos_backend.expense.service.ExpenseCategoryService;
import lombok.AllArgsConstructor;
import lombok.extern.log4j.Log4j2;
import org.modelmapper.ModelMapper;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/**
 * Reglas de acceso a las categorías de gastos:
 * - Las predeterminadas (creadas por SYSTEM) las puede usar cualquier usuario, pero solo un ADMIN las modifica.
 * - Las demás pertenecen a quien las creó; un ADMIN puede acceder a todas.
 */
@Service
@Transactional
@AllArgsConstructor
@Log4j2
public class ExpenseCategoryServiceImplementation implements ExpenseCategoryService {

    // Orden alfabético por nombre; el id desempata para que el orden sea estable.
    private static final Sort DEFAULT_SORT = Sort.by(
            Sort.Order.asc("name").ignoreCase(),
            Sort.Order.asc("id")
    );

    private final ExpenseCategoryRepository repository;
    private final ModelMapper mapper;
    private final CurrentUserProvider currentUser;

    @Override
    public ExpenseCategoryDTO createCategory(ExpenseCategoryDTO category) {
        String name = category.getName().trim();
        validateUniqueName(name, currentUser.getCurrentUsername(), "");

        ExpenseCategory entity = new ExpenseCategory();
        entity.setName(name);
        entity.setActive(true);
        return toDTO(repository.save(entity));
    }

    @Override
    @Transactional(readOnly = true)
    public List<ExpenseCategoryDTO> getCategories(String username, String search) {
        String owner = currentUser.resolveOwner(username);
        Specification<ExpenseCategory> specification = Specification.allOf(
                ExpenseCategorySpecification.visibleTo(owner),
                ExpenseCategorySpecification.active(),
                ExpenseCategorySpecification.matches(search)
        );
        return repository.findAll(specification, DEFAULT_SORT).stream()
                .map(this::toDTO)
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public ExpenseCategoryDTO getCategory(String uid) {
        if (uid == null || uid.isBlank()) {
            throw new BadRequestException(String.format(MessageConstant.BAD_REQUEST_ERROR, "identificador de la categoría"));
        }
        return toDTO(findAccessibleCategory(uid));
    }

    @Override
    public ExpenseCategoryDTO updateCategory(ExpenseCategoryDTO category) {
        if (category.getId() == null || category.getId().isBlank()) {
            throw new BadRequestException(String.format(MessageConstant.BAD_REQUEST_ERROR, "identificador de la categoría"));
        }
        ExpenseCategory entity = findModifiableCategory(category.getId());
        String name = category.getName().trim();
        validateUniqueName(name, entity.getCreatedBy(), entity.getId());

        entity.setName(name);
        return toDTO(repository.save(entity));
    }

    @Override
    public String deleteCategory(String uid) {
        if (uid == null || uid.isBlank()) {
            throw new BadRequestException(String.format(MessageConstant.BAD_REQUEST_ERROR, "identificador de la categoría"));
        }
        ExpenseCategory entity = findModifiableCategory(uid);
        entity.setActive(false);
        repository.save(entity);
        log.info("Se ha desactivado la categoría de gasto {}.", uid);
        return String.format("La categoría con identificador: %s ha sido borrada", uid);
    }

    // Sin readOnly: se usa dentro de la transacción de escritura de los gastos.
    @Override
    public ExpenseCategory findUsableCategory(String uid, String owner) {
        if (uid == null || uid.isBlank()) {
            throw new BadRequestException(String.format(MessageConstant.BAD_REQUEST_ERROR, "identificador de la categoría"));
        }
        return repository.findById(uid)
                .filter(category -> Boolean.TRUE.equals(category.getActive()))
                .filter(category -> isDefault(category) || owner.equals(category.getCreatedBy()))
                .orElseThrow(this::notFound);
    }

    /**
     * Busca la categoría y valida que el usuario actual la pueda ver.
     * Si no existe o es de otro usuario se responde como no encontrada para no revelar su existencia.
     */
    private ExpenseCategory findAccessibleCategory(String id) {
        return repository.findById(id)
                .filter(category -> isDefault(category) || currentUser.canAccess(category))
                .orElseThrow(this::notFound);
    }

    /**
     * Busca la categoría y valida que el usuario actual la pueda modificar.
     */
    private ExpenseCategory findModifiableCategory(String id) {
        ExpenseCategory category = findAccessibleCategory(id);
        if (!canModify(category)) {
            throw new AccessDeniedException(MessageConstant.EXPENSE_CATEGORY_NOT_EDITABLE_ERROR);
        }
        return category;
    }

    /**
     * El nombre no se puede repetir entre las categorías que ve el dueño (las predeterminadas y las suyas).
     */
    private void validateUniqueName(String name, String owner, String excludeId) {
        List<String> owners = List.of(AuditorAwareImpl.SYSTEM_AUDITOR, owner);
        if (repository.existsActiveByName(name, owners, excludeId)) {
            throw new DuplicateResourceException(String.format(MessageConstant.DUPLICATE_RESOURCE_ERROR, "nombre de la categoría"));
        }
    }

    private boolean isDefault(ExpenseCategory category) {
        return AuditorAwareImpl.SYSTEM_AUDITOR.equals(category.getCreatedBy());
    }

    private boolean canModify(ExpenseCategory category) {
        return currentUser.isAdmin() || (!isDefault(category) && currentUser.canAccess(category));
    }

    private ExpenseCategoryDTO toDTO(ExpenseCategory category) {
        ExpenseCategoryDTO dto = mapper.map(category, ExpenseCategoryDTO.class);
        dto.setEditable(canModify(category));
        return dto;
    }

    private NotFoundException notFound() {
        return new NotFoundException(String.format(MessageConstant.NOT_FOUND_ERROR, "categoría de gasto"));
    }
}
