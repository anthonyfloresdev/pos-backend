package com.afb.pos_backend.client.service.implement;

import com.afb.pos_backend.client.dto.ClientDTO;
import com.afb.pos_backend.client.persistence.entity.Client;
import com.afb.pos_backend.client.persistence.repository.ClientRepository;
import com.afb.pos_backend.client.persistence.specification.ClientSpecification;
import com.afb.pos_backend.client.service.ClientService;
import com.afb.pos_backend.common.constant.MessageConstant;
import com.afb.pos_backend.common.pagination.PaginationUtils;
import com.afb.pos_backend.common.security.CurrentUserProvider;
import com.afb.pos_backend.config.exception.model.BadRequestException;
import com.afb.pos_backend.config.exception.model.DuplicateResourceException;
import com.afb.pos_backend.config.exception.model.NotFoundException;
import lombok.AllArgsConstructor;
import lombok.extern.log4j.Log4j2;
import org.modelmapper.ModelMapper;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Objects;

@AllArgsConstructor
@Service
@Transactional
@Log4j2
public class ClientServiceImplementation implements ClientService {

    // Orden alfabético por nombre; el id desempata para que la paginación sea estable.
    private static final Sort DEFAULT_SORT = Sort.by(
            Sort.Order.asc("completeName").ignoreCase(),
            Sort.Order.asc("id")
    );

    private final ClientRepository repository;
    private final ModelMapper mapper;
    private final CurrentUserProvider currentUser;

    @Override
    public ClientDTO createClient(ClientDTO client) {
        if (client.getEmail() != null && !client.getEmail().isBlank() && repository.existsByEmailAndActiveTrue(client.getEmail())) {
            throw new DuplicateResourceException(String.format(MessageConstant.DUPLICATE_RESOURCE_ERROR, "correo electrónico"));
        }
        Client clientEntity = repository.save(mapper.map(client, Client.class));
        return mapper.map(clientEntity, ClientDTO.class);
    }

    @Override
    @Transactional(readOnly = true)
    public Page<ClientDTO> getAllClients(int page, int size) {
        Pageable pageable = PaginationUtils.of(page, size, DEFAULT_SORT);
        Page<Client> clientsEntities = repository.findAll(pageable);
        return clientsEntities.map(clientEntity -> mapper.map(clientEntity, ClientDTO.class));
    }

    @Override
    @Transactional(readOnly = true)
    public Page<ClientDTO> getClients(String username, String search, int page, int size) {
        String owner = currentUser.resolveOwner(username);
        Specification<Client> specification = Specification.allOf(
                ClientSpecification.ownedBy(owner),
                ClientSpecification.active(),
                ClientSpecification.matches(search)
        );
        Pageable pageable = PaginationUtils.of(page, size, DEFAULT_SORT);
        Page<Client> clientsEntities = repository.findAll(specification, pageable);
        return clientsEntities.map(clientEntity -> mapper.map(clientEntity, ClientDTO.class));
    }

    @Override
    @Transactional(readOnly = true)
    public long countClients(String username) {
        String owner = currentUser.resolveOwner(username);
        return repository.count(Specification.allOf(
                ClientSpecification.ownedBy(owner),
                ClientSpecification.active()
        ));
    }

    @Override
    @Transactional(readOnly = true)
    public ClientDTO getClient(String uid) {
        if (uid == null || uid.isBlank()) {
            throw new BadRequestException(String.format(MessageConstant.BAD_REQUEST_ERROR, "id"));
        }
        return mapper.map(findAccessibleClient(uid), ClientDTO.class);
    }

    @Override
    public ClientDTO updateClient(ClientDTO client) {
        if (client.getId() == null || client.getId().isBlank()) {
            throw new BadRequestException(String.format(MessageConstant.BAD_REQUEST_ERROR, "uid"));
        }
        Client databaseClient = findAccessibleClient(client.getId());
        if (client.getActive() == null) {
            client.setActive(true);
        }

        if (client.getEmail() != null
                && !client.getEmail().isBlank()
                && !Objects.equals(databaseClient.getEmail(), client.getEmail())
                && repository.existsByEmailAndActiveTrue(client.getEmail())) {
            throw new DuplicateResourceException(String.format(MessageConstant.DUPLICATE_RESOURCE_ERROR, "correo electrónico"));
        }

        Client clientEntity = repository.save(mapper.map(client, Client.class));
        return mapper.map(clientEntity, ClientDTO.class);
    }

    @Override
    public String deleteClient(String uid) {
        if (uid == null || uid.isBlank()) {
            throw new BadRequestException(String.format(MessageConstant.BAD_REQUEST_ERROR, "uid"));
        }
        findAccessibleClient(uid);
        int rowsAffected = repository.changeActive(uid, false);
        log.info("Se ha actualizado {}.", rowsAffected);
        return String.format("El cliente con el id: %s ha sido borrado", uid);
    }

    /**
     * Busca el cliente y valida que el usuario actual tenga acceso a él.
     * Si no existe o pertenece a otro usuario se responde como no encontrado para no revelar su existencia.
     */
    private Client findAccessibleClient(String id) {
        return repository.findById(id)
                .filter(currentUser::canAccess)
                .orElseThrow(() -> new NotFoundException(String.format(MessageConstant.NOT_FOUND_ERROR, "cliente")));
    }
}
