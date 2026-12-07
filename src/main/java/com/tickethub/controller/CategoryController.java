package com.tickethub.controller;

import com.tickethub.constants.ApiPaths;
import com.tickethub.dto.response.CategoryResponse;
import com.tickethub.repository.CategoriaRepository;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping(ApiPaths.CATEGORIES)
@RequiredArgsConstructor
public class CategoryController {

    private final CategoriaRepository categoriaRepository;

    /** Las categorías activas, para el selector de "Nuevo folio". Cualquier persona con sesión puede verlas. */
    @GetMapping
    public List<CategoryResponse> list() {
        return categoriaRepository.findByActivaTrueOrderByNombreAsc().stream()
                .map(c -> new CategoryResponse(c.getId(), c.getNombre(), c.getDescripcion()))
                .toList();
    }
}
