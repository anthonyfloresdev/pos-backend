package com.afb.pos_backend.expense.controller;

import com.afb.pos_backend.expense.dto.ExpenseCategoryDTO;
import com.afb.pos_backend.expense.service.ExpenseCategoryService;
import jakarta.validation.Valid;
import lombok.AllArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/v1/expense-categories")
@AllArgsConstructor
public class ExpenseCategoryController {

    private final ExpenseCategoryService service;

    @PostMapping(path = "", consumes = {MediaType.APPLICATION_JSON_VALUE}, produces = {MediaType.APPLICATION_JSON_VALUE})
    public ResponseEntity<ExpenseCategoryDTO> createCategory(@RequestBody @Valid ExpenseCategoryDTO category) {
        return ResponseEntity.status(HttpStatus.OK).body(service.createCategory(category));
    }

    /**
     * Categorías activas que puede usar el usuario autenticado (las predeterminadas y las suyas), ordenadas por nombre.
     * Un ADMIN puede indicar el parámetro username para consultar las de otro usuario.
     */
    @GetMapping(path = "", produces = {MediaType.APPLICATION_JSON_VALUE})
    public ResponseEntity<List<ExpenseCategoryDTO>> getCategories(
            @RequestParam(required = false) String search,
            @RequestParam(required = false) String username
    ) {
        return ResponseEntity.status(HttpStatus.OK).body(service.getCategories(username, search));
    }

    @GetMapping(path = "/{id}", produces = {MediaType.APPLICATION_JSON_VALUE})
    public ResponseEntity<ExpenseCategoryDTO> getCategory(@PathVariable("id") String id) {
        return ResponseEntity.status(HttpStatus.OK).body(service.getCategory(id));
    }

    @PutMapping(path = "", consumes = {MediaType.APPLICATION_JSON_VALUE}, produces = {MediaType.APPLICATION_JSON_VALUE})
    public ResponseEntity<ExpenseCategoryDTO> updateCategory(@RequestBody @Valid ExpenseCategoryDTO category) {
        return ResponseEntity.status(HttpStatus.OK).body(service.updateCategory(category));
    }

    @DeleteMapping(path = "/{id}", produces = {MediaType.APPLICATION_JSON_VALUE})
    public ResponseEntity<Map<String, Object>> deleteCategory(@PathVariable("id") String id) {
        Map<String, Object> response = new HashMap<>();
        response.put("message", service.deleteCategory(id));
        return ResponseEntity.status(HttpStatus.OK).body(response);
    }
}
