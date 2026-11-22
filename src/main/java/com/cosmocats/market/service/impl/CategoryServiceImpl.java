package com.cosmocats.market.service.impl;

import com.cosmocats.market.domain.Category;
import com.cosmocats.market.repository.CategoryRepository;
import com.cosmocats.market.service.CategoryService;
import com.cosmocats.market.service.mapper.EntityMapper;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class CategoryServiceImpl implements CategoryService {

    private final CategoryRepository categoryRepository;
    private final EntityMapper entityMapper;

    @Override
    public List<Category> getAll() {
        return categoryRepository.findAll(Sort.by("id")).stream()
                .map(entityMapper::toDomain)
                .toList();
    }
}
