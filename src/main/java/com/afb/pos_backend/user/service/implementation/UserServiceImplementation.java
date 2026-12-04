package com.afb.pos_backend.user.service.implementation;

import com.afb.pos_backend.common.constant.MessageConstant;
import com.afb.pos_backend.common.dto.RoleUser;
import com.afb.pos_backend.common.security.CurrentUserProvider;
import com.afb.pos_backend.config.exception.model.BadRequestException;
import com.afb.pos_backend.config.exception.model.DuplicateResourceException;
import com.afb.pos_backend.config.exception.model.NotFoundException;
import com.afb.pos_backend.user.dto.UserDTO;
import com.afb.pos_backend.user.persistence.entity.User;
import com.afb.pos_backend.user.persistence.repository.UserRepository;
import com.afb.pos_backend.user.service.UserService;
import lombok.AllArgsConstructor;
import lombok.extern.log4j.Log4j2;
import org.modelmapper.ModelMapper;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.time.temporal.ChronoUnit;

@Service
@Transactional
@Log4j2
@AllArgsConstructor
public class UserServiceImplementation implements UserService {

    static final int PASSWORD_MIN_LENGTH = 8;
    static final int COMPLETE_NAME_MAX_LENGTH = 100;

    private final UserRepository repository;
    private final PasswordEncoder encoder;
    private final ModelMapper mapper;
    private final CurrentUserProvider currentUser;

    @Override
    public UserDTO createUser(UserDTO user) {
        if (user.getPassword() == null || user.getPassword().isBlank()) {
            throw new BadRequestException(String.format(MessageConstant.BAD_REQUEST_ERROR, "contraseña"));
        }
        validatePassword(user.getPassword());
        user.setCompleteName(normalizeCompleteName(user.getCompleteName()));
        boolean existsUser = repository.existsByUsername(user.getUsername());
        if (existsUser) {
            throw new DuplicateResourceException(String.format(MessageConstant.DUPLICATE_RESOURCE_ERROR, user.getUsername()));
        }
        String passwordEncoded = encoder.encode(user.getPassword());
        user.setPassword(passwordEncoded);
        User userEntity = repository.save(mapper.map(user, User.class));
        return mapper.map(userEntity, UserDTO.class);
    }

    @Override
    @Transactional(readOnly = true)
    public Page<UserDTO> getAllUsers(int page, int size) {
        Pageable pageable = PageRequest.of(page, size);
        Page<User> usersEntities = repository.findAll(pageable);
        return usersEntities.map(userEntity -> mapper.map(userEntity, UserDTO.class));
    }

    @Override
    @Transactional(readOnly = true)
    public Page<UserDTO> getAllUsers(int page, int size, RoleUser role) {
        Pageable pageable = PageRequest.of(page, size);
        Page<User> usersEntities = repository.findByRole(pageable, role);
        return usersEntities.map(userEntity -> mapper.map(userEntity, UserDTO.class));
    }

    @Override
    @Transactional(readOnly = true)
    public Page<UserDTO> getAllUsersOfUser(int page, int size, String username) {
        String owner = currentUser.resolveOwner(username);
        Pageable pageable = PageRequest.of(page, size);
        Page<User> usersEntities = repository.findByCreatedBy(pageable, owner);
        return usersEntities.map(userEntity -> mapper.map(userEntity, UserDTO.class));
    }

    @Override
    @Transactional(readOnly = true)
    public UserDTO getUser(String uid) {
        if (uid == null || uid.isBlank()) {
            throw new BadRequestException(String.format(MessageConstant.BAD_REQUEST_ERROR, "identificador del usuario"));
        }
        return mapper.map(findAccessibleUser(uid), UserDTO.class);
    }

    @Override
    @Transactional(readOnly = true)
    public UserDTO getByUsername(String username) {
        if (username == null || username.isBlank()) {
            throw new BadRequestException(String.format(MessageConstant.BAD_REQUEST_ERROR, "nombre de usuario"));
        }
        User userEntity = repository.findByUsername(username).orElseThrow(() -> new NotFoundException(String.format(MessageConstant.NOT_FOUND_ERROR, "usuario")));
        return mapper.map(userEntity, UserDTO.class);
    }

    /**
     * El usuario con la sesión iniciada. La app lo usa para conocer su id y mostrar su perfil.
     */
    @Override
    @Transactional(readOnly = true)
    public UserDTO getCurrentUser() {
        User userEntity = repository.findByUsername(currentUser.getCurrentUsername())
                .orElseThrow(() -> new NotFoundException(String.format(MessageConstant.NOT_FOUND_ERROR, "usuario")));
        return mapper.map(userEntity, UserDTO.class);
    }

    /**
     * Actualiza solo los campos editables del usuario.
     * El username no se modifica porque es la referencia de pertenencia (created_by) de los demás registros.
     * La contraseña se codifica solo si se envía, y el rol solo puede cambiarlo un ADMIN.
     * Al cambiar la contraseña se registra el momento del cambio: los tokens emitidos antes
     * dejan de ser válidos y se cierran las sesiones en otros dispositivos.
     */
    @Override
    public UserDTO updateUser(UserDTO user) {
        if (user.getId() == null || user.getId().isBlank()) {
            throw new BadRequestException(String.format(MessageConstant.BAD_REQUEST_ERROR, "identificador del usuario"));
        }
        User userEntity = findAccessibleUser(user.getId());

        userEntity.setCompleteName(normalizeCompleteName(user.getCompleteName()));
        if (user.getPassword() != null && !user.getPassword().isBlank()) {
            validatePassword(user.getPassword());
            userEntity.setPassword(encoder.encode(user.getPassword()));
            userEntity.setPasswordChangedAt(Instant.now().truncatedTo(ChronoUnit.MILLIS));
        }
        if (user.getRole() != null && currentUser.isAdmin()) {
            userEntity.setRole(user.getRole());
        }

        User userUpdated = repository.save(userEntity);
        return mapper.map(userUpdated, UserDTO.class);
    }

    private void validatePassword(String password) {
        if (password.length() < PASSWORD_MIN_LENGTH) {
            throw new BadRequestException(String.format(MessageConstant.PASSWORD_LENGTH_ERROR, PASSWORD_MIN_LENGTH));
        }
    }

    /** El nombre se guarda sin espacios al inicio ni al final; no puede quedar vacío ni pasar del máximo. */
    private String normalizeCompleteName(String completeName) {
        String trimmed = completeName == null ? "" : completeName.trim();
        if (trimmed.isEmpty()) {
            throw new BadRequestException(String.format(MessageConstant.BAD_REQUEST_ERROR, "nombre completo"));
        }
        if (trimmed.length() > COMPLETE_NAME_MAX_LENGTH) {
            throw new BadRequestException(String.format(MessageConstant.COMPLETE_NAME_LENGTH_ERROR, COMPLETE_NAME_MAX_LENGTH));
        }
        return trimmed;
    }

    @Override
    public String deleteUser(String uid) {
        if (uid == null || uid.isBlank()) {
            throw new BadRequestException(String.format(MessageConstant.BAD_REQUEST_ERROR, "identificador del usuario"));
        }
        boolean userExists = repository.existsById(uid);
        if (!userExists) {
            throw new NotFoundException(String.format(MessageConstant.NOT_FOUND_ERROR, "usuario"));
        }
        int rowsAffected = repository.changeActive(uid, false);
        log.info("Se ha actualizado {} registro.", rowsAffected);
        return String.format("El usuario con identificador: %s ha sido borrado", uid);
    }

    /**
     * Busca el usuario y valida que el usuario actual tenga acceso: es ADMIN o es él mismo.
     * Si no existe o no tiene acceso se responde como no encontrado para no revelar su existencia.
     */
    private User findAccessibleUser(String id) {
        return repository.findById(id)
                .filter(user -> currentUser.isAdmin() || user.getUsername().equals(currentUser.getCurrentUsername()))
                .orElseThrow(() -> new NotFoundException(String.format(MessageConstant.NOT_FOUND_ERROR, "usuario")));
    }
}
