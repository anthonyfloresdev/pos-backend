package com.afb.pos_backend.client.service.implement;

import com.afb.pos_backend.client.dto.ClientDTO;
import com.afb.pos_backend.client.persistence.entity.Client;
import com.afb.pos_backend.client.persistence.repository.ClientRepository;
import com.afb.pos_backend.client.service.ClientService;
import com.afb.pos_backend.common.constant.MessageConstant;
import com.afb.pos_backend.common.security.CurrentUserProvider;
import com.afb.pos_backend.config.exception.model.BadRequestException;
import com.afb.pos_backend.config.exception.model.DuplicateResourceException;
import com.afb.pos_backend.config.exception.model.NotFoundException;
import lombok.AllArgsConstructor;
import lombok.extern.log4j.Log4j2;
import org.modelmapper.ModelMapper;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Objects;

@AllArgsConstructor
@Service
@Transactional
@Log4j2
public class ClientServiceImplementation implements ClientService {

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
        Pageable pageable = PageRequest.of(page, size);
        Page<Client> clientsEntities = repository.findAll(pageable);
        return clientsEntities.map(clientEntity -> mapper.map(clientEntity, ClientDTO.class));
    }

    @Override
    @Transactional(readOnly = true)
    public Page<ClientDTO> getAllClientsOfUser(int page, int size, String username, String name) {
        String owner = currentUser.resolveOwner(username);
        Pageable pageable = PageRequest.of(page, size);
        Page<Client> clientsEntities = repository.findByCreatedByAndActiveTrueAndCompleteNameContainingIgnoreCaseOrderByCompleteName(pageable, owner, name);
        return clientsEntities.map(clientEntity -> mapper.map(clientEntity, ClientDTO.class));
    }

    @Override
    @Transactional(readOnly = true)
    public Page<ClientDTO> getAllClientsOfUser(int page, int size, String username) {
        String owner = currentUser.resolveOwner(username);
        Pageable pageable = PageRequest.of(page, size);
        Page<Client> clientsEntities = repository.findByCreatedByAndActiveTrueOrderByCompleteName(pageable, owner);
        return clientsEntities.map(clientEntity -> mapper.map(clientEntity, ClientDTO.class));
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
