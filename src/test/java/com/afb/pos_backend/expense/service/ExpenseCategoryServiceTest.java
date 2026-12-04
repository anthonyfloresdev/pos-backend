package com.afb.pos_backend.expense.service;

import com.afb.pos_backend.common.security.CurrentUserProvider;
import com.afb.pos_backend.config.exception.model.DuplicateResourceException;
import com.afb.pos_backend.config.exception.model.NotFoundException;
import com.afb.pos_backend.expense.dto.ExpenseCategoryDTO;
import com.afb.pos_backend.expense.persistence.entity.ExpenseCategory;
import com.afb.pos_backend.expense.persistence.repository.ExpenseCategoryRepository;
import com.afb.pos_backend.expense.service.implement.ExpenseCategoryServiceImplementation;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.Spy;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;
import org.modelmapper.ModelMapper;
import org.springframework.security.access.AccessDeniedException;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
public class ExpenseCategoryServiceTest {

    @Mock
    private ExpenseCategoryRepository repository;
    @Spy
    private ModelMapper mapper = new ModelMapper();
    @Mock
    private CurrentUserProvider currentUser;

    @InjectMocks
    private ExpenseCategoryServiceImplementation service;

    private ExpenseCategory defaultCategory;
    private ExpenseCategory ownCategory;

    @BeforeEach
    void setup() {
        when(currentUser.getCurrentUsername()).thenReturn("barbero1");
        when(currentUser.isAdmin()).thenReturn(false);
        when(currentUser.canAccess(any())).thenAnswer(invocation ->
                "barbero1".equals(((ExpenseCategory) invocation.getArgument(0)).getCreatedBy()));
        when(repository.save(any(ExpenseCategory.class))).thenAnswer(invocation -> invocation.getArgument(0));

        defaultCategory = category("CAT-SYS", "Alquiler", "SYSTEM");
        ownCategory = category("CAT-OWN", "Café", "barbero1");
        when(repository.findById("CAT-SYS")).thenReturn(Optional.of(defaultCategory));
        when(repository.findById("CAT-OWN")).thenReturn(Optional.of(ownCategory));
        when(repository.findById("CAT-OTHER")).thenReturn(Optional.of(category("CAT-OTHER", "Otra", "barbero2")));
    }

    private ExpenseCategory category(String id, String name, String owner) {
        ExpenseCategory category = new ExpenseCategory(id, name, true);
        category.setCreatedBy(owner);
        return category;
    }

    private ExpenseCategoryDTO dto(String id, String name) {
        ExpenseCategoryDTO dto = new ExpenseCategoryDTO();
        dto.setId(id);
        dto.setName(name);
        return dto;
    }

    @Test
    @DisplayName("Un usuario crea su categoría con el nombre recortado.")
    void testCreateCategory() {
        ExpenseCategoryDTO created = service.createCategory(dto(null, "  Café para clientes  "));

        assertThat(created.getName()).isEqualTo("Café para clientes");
        verify(repository).existsActiveByName(eq("Café para clientes"), argThat(owners -> owners.contains("SYSTEM") && owners.contains("barbero1")), eq(""));
    }

    @Test
    @DisplayName("No se repite el nombre de una categoría visible para el usuario.")
    void testCreateDuplicatedCategory() {
        when(repository.existsActiveByName(any(), any(), any())).thenReturn(true);

        assertThrows(DuplicateResourceException.class, () -> service.createCategory(dto(null, "alquiler")));
        verify(repository, never()).save(any());
    }

    @Test
    @DisplayName("Un usuario no puede modificar las categorías predeterminadas.")
    void testUserCannotEditDefaultCategory() {
        assertThrows(AccessDeniedException.class, () -> service.updateCategory(dto("CAT-SYS", "Renta")));
        assertThrows(AccessDeniedException.class, () -> service.deleteCategory("CAT-SYS"));
        assertThat(defaultCategory.getName()).isEqualTo("Alquiler");
        assertThat(defaultCategory.getActive()).isTrue();
    }

    @Test
    @DisplayName("Un ADMIN puede modificar las categorías predeterminadas.")
    void testAdminCanEditDefaultCategory() {
        when(currentUser.isAdmin()).thenReturn(true);

        ExpenseCategoryDTO updated = service.updateCategory(dto("CAT-SYS", "Renta"));

        assertThat(updated.getName()).isEqualTo("Renta");
        assertThat(updated.getEditable()).isTrue();
    }

    @Test
    @DisplayName("La categoría de otro usuario responde como no encontrada.")
    void testOtherUserCategoryNotFound() {
        assertThrows(NotFoundException.class, () -> service.getCategory("CAT-OTHER"));
        assertThrows(NotFoundException.class, () -> service.updateCategory(dto("CAT-OTHER", "Mía")));
    }

    @Test
    @DisplayName("Eliminar una categoría propia la desactiva.")
    void testDeleteOwnCategory() {
        service.deleteCategory("CAT-OWN");

        assertThat(ownCategory.getActive()).isFalse();
    }

    @Test
    @DisplayName("Para registrar gastos solo sirven las categorías activas predeterminadas o propias.")
    void testFindUsableCategory() {
        assertThat(service.findUsableCategory("CAT-SYS", "barbero1")).isSameAs(defaultCategory);
        assertThat(service.findUsableCategory("CAT-OWN", "barbero1")).isSameAs(ownCategory);
        assertThrows(NotFoundException.class, () -> service.findUsableCategory("CAT-OTHER", "barbero1"));

        ownCategory.setActive(false);
        assertThrows(NotFoundException.class, () -> service.findUsableCategory("CAT-OWN", "barbero1"));
    }
}
