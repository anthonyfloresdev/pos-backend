package com.afb.pos_backend.expense.service;

import com.afb.pos_backend.expense.dto.ExpenseCategoryDTO;
import com.afb.pos_backend.expense.persistence.entity.ExpenseCategory;

import java.util.List;

public interface ExpenseCategoryService {

    ExpenseCategoryDTO createCategory(ExpenseCategoryDTO category);

    /**
     * Categorías activas que puede usar el usuario (las predeterminadas y las suyas), ordenadas por nombre.
     *
     * @param username usuario dueño; nulo o vacío para el usuario autenticado (solo ADMIN puede indicar otro).
     * @param search   texto opcional a buscar en el nombre.
     */
    List<ExpenseCategoryDTO> getCategories(String username, String search);

    ExpenseCategoryDTO getCategory(String uid);

    ExpenseCategoryDTO updateCategory(ExpenseCategoryDTO category);

    /**
     * Desactiva la categoría. Los gastos que ya la usan la conservan.
     */
    String deleteCategory(String uid);

    /**
     * Busca una categoría activa que el usuario indicado pueda usar en sus gastos.
     *
     * @throws com.afb.pos_backend.config.exception.model.NotFoundException si no existe o no la puede usar.
     */
    ExpenseCategory findUsableCategory(String uid, String owner);
}
