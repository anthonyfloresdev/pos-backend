package com.afb.pos_backend.item.service.implement;

import com.afb.pos_backend.common.constant.MessageConstant;
import com.afb.pos_backend.common.dto.ItemType;
import com.afb.pos_backend.common.pagination.PaginationUtils;
import com.afb.pos_backend.common.security.CurrentUserProvider;
import com.afb.pos_backend.config.exception.model.BadRequestException;
import com.afb.pos_backend.config.exception.model.DuplicateResourceException;
import com.afb.pos_backend.config.exception.model.NotFoundException;
import com.afb.pos_backend.item.dto.ItemDTO;
import com.afb.pos_backend.item.persistence.entity.Item;
import com.afb.pos_backend.item.persistence.repository.ItemRepository;
import com.afb.pos_backend.item.persistence.specification.ItemSpecification;
import com.afb.pos_backend.item.service.ItemService;
import lombok.AllArgsConstructor;
import lombok.extern.log4j.Log4j2;
import org.modelmapper.ModelMapper;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
@AllArgsConstructor
@Log4j2
public class ItemServiceImplementation implements ItemService {
    // Orden alfabético por nombre; el id desempata para que la paginación sea estable.
    private static final Sort DEFAULT_SORT = Sort.by(
            Sort.Order.asc("name").ignoreCase(),
            Sort.Order.asc("id")
    );

    private final ItemRepository repository;
    private final ModelMapper mapper;
    private final CurrentUserProvider currentUser;

    @Override
    public ItemDTO createItem(ItemDTO item) {
        if (item.getCode() == null
                || item.getCode().isEmpty()
                || item.getCode().isBlank()) {
            throw new BadRequestException(String.format(MessageConstant.BAD_REQUEST_ERROR, "código"));
        }
        switch (item.getType()) {
            case PRODUCT:
                if (item.getInventory() != null) {
                    item.getInventory().setItem(item);
                } else {
                    throw new BadRequestException(String.format(MessageConstant.BAD_REQUEST_ERROR, "inventario"));
                }
                break;
            case SERVICE:
                item.setInventory(null);
                break;
            default:
                throw new BadRequestException(String.format(MessageConstant.BAD_REQUEST_TYPE_ITEM, "inventario"));
        }

        boolean existsCodeItem = repository.existsByCodeAndActiveTrue(item.getCode());

        if (existsCodeItem) {
            throw new DuplicateResourceException(String.format(MessageConstant.DUPLICATE_RESOURCE_ERROR, "código"));
        }

        Item itemEntity = repository.save(mapper.map(item, Item.class));
        return mapper.map(itemEntity, ItemDTO.class);
    }

    @Override
    @Transactional(readOnly = true)
    public Page<ItemDTO> getAllItems(ItemType type, int page, int size) {
        Pageable pageable = PaginationUtils.of(page, size, DEFAULT_SORT);
        Page<Item> itemsEntities = repository.findAll(Specification.allOf(ItemSpecification.ofType(type)), pageable);
        return itemsEntities.map(itemEntity -> mapper.map(itemEntity, ItemDTO.class));
    }

    @Override
    @Transactional(readOnly = true)
    public Page<ItemDTO> getItems(String username, ItemType type, String search, int page, int size) {
        String owner = currentUser.resolveOwner(username);
        Specification<Item> specification = Specification.allOf(
                ItemSpecification.ownedBy(owner),
                ItemSpecification.active(),
                ItemSpecification.ofType(type),
                ItemSpecification.matches(search)
        );
        Pageable pageable = PaginationUtils.of(page, size, DEFAULT_SORT);
        Page<Item> itemsEntities = repository.findAll(specification, pageable);
        return itemsEntities.map(itemEntity -> mapper.map(itemEntity, ItemDTO.class));
    }

    @Override
    @Transactional(readOnly = true)
    public ItemDTO getItem(String uid) {
        if (uid == null || uid.isBlank()) {
            throw new BadRequestException(String.format(MessageConstant.BAD_REQUEST_ERROR, "identificador del artículo"));
        }
        return mapper.map(findAccessibleItem(uid), ItemDTO.class);
    }

    @Override
    public ItemDTO updateItem(ItemDTO item) {
        if (item.getId() == null || item.getId().isBlank()) {
            throw new BadRequestException(String.format(MessageConstant.BAD_REQUEST_ERROR, "identificador del artículo"));
        }

        String databaseCode = findAccessibleItem(item.getId()).getCode();

        if (!databaseCode.equals(item.getCode())) {
            if (repository.existsByCodeAndActiveTrue(item.getCode())) {
                throw new DuplicateResourceException(String.format(MessageConstant.DUPLICATE_RESOURCE_ERROR, "código"));
            }
        }

        item.setActive(true);
        Item itemEntity = repository.save(mapper.map(item, Item.class));
        return mapper.map(itemEntity, ItemDTO.class);
    }

    @Override
    public String deleteItem(String uid) {
        if (uid == null || uid.isBlank()) {
            throw new BadRequestException(String.format(MessageConstant.BAD_REQUEST_ERROR, "identificador del artículo"));
        }
        findAccessibleItem(uid);
        int rowsAffected = repository.changeActive(uid, false);
        log.info("Se ha actualizado {} registro.", rowsAffected);
        return String.format("El artículo con identificador: %s ha sido borrado", uid);
    }

    /**
     * Busca el artículo y valida que el usuario actual tenga acceso a él.
     * Si no existe o pertenece a otro usuario se responde como no encontrado para no revelar su existencia.
     */
    private Item findAccessibleItem(String id) {
        return repository.findById(id)
                .filter(currentUser::canAccess)
                .orElseThrow(() -> new NotFoundException(String.format(MessageConstant.NOT_FOUND_ERROR, "artículo")));
    }
}
