package com.afb.pos_backend.inventory.service.implement;

import com.afb.pos_backend.common.constant.MessageConstant;
import com.afb.pos_backend.common.security.CurrentUserProvider;
import com.afb.pos_backend.config.exception.model.BadRequestException;
import com.afb.pos_backend.config.exception.model.NotFoundException;
import com.afb.pos_backend.inventory.dto.InventoryDTO;
import com.afb.pos_backend.inventory.dto.LowStockItemDTO;
import com.afb.pos_backend.inventory.persistence.entity.Inventory;
import com.afb.pos_backend.inventory.persistence.repository.InventoryRepository;
import com.afb.pos_backend.inventory.service.InventoryService;
import com.afb.pos_backend.item.persistence.repository.ItemRepository;
import lombok.AllArgsConstructor;
import lombok.extern.log4j.Log4j2;
import org.modelmapper.ModelMapper;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@Transactional
@AllArgsConstructor
@Log4j2
public class InventoryServiceImplementation implements InventoryService {

    private final InventoryRepository repository;
    private final ItemRepository itemRepository;
    private final ModelMapper mapper;
    private final CurrentUserProvider currentUser;

    @Override
    public InventoryDTO createInventory(InventoryDTO inventory) {
        boolean itemAccessible = itemRepository.findById(inventory.getItem().getId())
                .filter(currentUser::canAccess)
                .isPresent();
        if (!itemAccessible) {
            throw new NotFoundException(String.format(MessageConstant.NOT_FOUND_ERROR, "artículo"));
        }
        Inventory inventoryEntity = repository.save(mapper.map(inventory, Inventory.class));
        return mapper.map(inventoryEntity, InventoryDTO.class);
    }

    @Override
    @Transactional(readOnly = true)
    public Page<InventoryDTO> getAllInventories(int page, int size) {
        Pageable pageable = PageRequest.of(page, size);
        Page<Inventory> inventoryEntities = repository.findAll(pageable);
        return inventoryEntities.map(inventoryEntity -> mapper.map(inventoryEntity, InventoryDTO.class));
    }

    @Override
    @Transactional(readOnly = true)
    public Page<InventoryDTO> getAllInventoriesOfUser(int page, int size, String username) {
        String owner = currentUser.resolveOwner(username);
        Pageable pageable = PageRequest.of(page, size);
        Page<Inventory> inventoryEntities = repository.findByCreatedBy(pageable, owner);
        return inventoryEntities.map(inventoryEntity -> mapper.map(inventoryEntity, InventoryDTO.class));
    }

    @Override
    @Transactional(readOnly = true)
    public InventoryDTO getInventory(String uid) {
        if (uid == null) {
            throw new BadRequestException(String.format(MessageConstant.BAD_REQUEST_ERROR, "el identificador del inventario"));
        }
        return mapper.map(findAccessibleInventory(uid), InventoryDTO.class);
    }

    @Override
    public InventoryDTO updateInventory(InventoryDTO inventory) {
        if (inventory.getId() == null || inventory.getId().isBlank()) {
            throw new BadRequestException(String.format(MessageConstant.BAD_REQUEST_ERROR, "identificador del inventario"));
        }
        findAccessibleInventory(inventory.getId());
        Inventory inventoryEntity = repository.save(mapper.map(inventory, Inventory.class));
        return mapper.map(inventoryEntity, InventoryDTO.class);
    }

    @Override
    public String deleteInventory(String uid) {
        if (uid == null || uid.isBlank()) {
            throw new BadRequestException(String.format(MessageConstant.BAD_REQUEST_ERROR, "identificador del inventario"));
        }
        findAccessibleInventory(uid);
        repository.deleteById(uid);
        log.info("Se ha eliminado el inventario con identificador {}.", uid);
        return String.format("El inventario con identificador: %s ha sido borrado", uid);
    }

    @Override
    @Transactional(readOnly = true)
    public List<LowStockItemDTO> getLowStockItems(String username) {
        return repository.findLowStockByOwner(currentUser.resolveOwner(username));
    }

    /**
     * Busca el inventario y valida que el usuario actual tenga acceso a él.
     * Si no existe o pertenece a otro usuario se responde como no encontrado para no revelar su existencia.
     */
    private Inventory findAccessibleInventory(String id) {
        return repository.findById(id)
                .filter(currentUser::canAccess)
                .orElseThrow(() -> new NotFoundException(String.format(MessageConstant.NOT_FOUND_ERROR, "inventario")));
    }
}
