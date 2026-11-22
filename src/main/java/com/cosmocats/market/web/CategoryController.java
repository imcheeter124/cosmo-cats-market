package com.cosmocats.market.web;

import com.cosmocats.market.dto.CategoryResponse;
import com.cosmocats.market.service.CategoryService;
import com.cosmocats.market.web.mapper.CatalogMapper;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/categories")
@RequiredArgsConstructor
public class CategoryController {

    private final CategoryService categoryService;
    private final CatalogMapper catalogMapper;

    @GetMapping
    public ResponseEntity<List<CategoryResponse>> getAll() {
        return ResponseEntity.ok(categoryService.getAll().stream()
                .map(catalogMapper::toResponse)
                .toList());
    }
}
