package com.afb.pos_backend.client.service;

import com.afb.pos_backend.client.dto.ClientDTO;
import org.springframework.data.domain.Page;

public interface ClientService {
    ClientDTO createClient(ClientDTO client);

    /**
     * Todos los clientes de todos los usuarios (uso exclusivo de ADMIN).
     */
    Page<ClientDTO> getAllClients(int page, int size);

    /**
     * Clientes activos del usuario, ordenados por nombre.
     *
     * @param username usuario dueño; nulo o vacío para el usuario autenticado (solo ADMIN puede indicar otro).
     * @param search   texto opcional a buscar en nombre, correo o teléfono.
     */
    Page<ClientDTO> getClients(String username, String search, int page, int size);

    /**
     * Cantidad de clientes activos del usuario.
     */
    long countClients(String username);

    ClientDTO getClient(String uid);

    ClientDTO updateClient(ClientDTO client);

    String deleteClient(String uid);
}
