package com.hardwarestore.pos.inventory.service;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.hardwarestore.pos.inventory.dto.CategoryForm;
import com.hardwarestore.pos.inventory.entity.Category;
import com.hardwarestore.pos.inventory.repository.CategoryRepository;

@Service
public class CategoryService {

    private final CategoryRepository categories;

    public CategoryService(CategoryRepository categories) {
        this.categories = categories;
    }

    @Transactional(readOnly = true)
    public List<Category> list() {
        return categories.findAllByOrderByNameAsc();
    }

    /** id de categoría -> cantidad de productos. */
    @Transactional(readOnly = true)
    public Map<Long, Long> productCounts() {
        Map<Long, Long> counts = new HashMap<>();
        for (Object[] row : categories.countProductsByCategory()) {
            counts.put(((Number) row[0]).longValue(), ((Number) row[1]).longValue());
        }
        return counts;
    }

    @Transactional(readOnly = true)
    public Category get(Long id) {
        return categories.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("La categoría no existe."));
    }

    @Transactional
    public Category create(CategoryForm form) {
        String name = form.getName().trim();
        if (categories.existsByNameIgnoreCase(name)) {
            throw new IllegalArgumentException("Ya existe una categoría con ese nombre.");
        }
        Category c = new Category();
        apply(c, form);
        return categories.save(c);
    }

    @Transactional
    public Category update(Long id, CategoryForm form) {
        Category c = get(id);
        String name = form.getName().trim();
        if (categories.existsByNameIgnoreCaseAndIdNot(name, id)) {
            throw new IllegalArgumentException("Ya existe una categoría con ese nombre.");
        }
        apply(c, form);
        return categories.save(c);
    }

    @Transactional
    public void delete(Long id) {
        Category c = get(id);
        long products = categories.countProducts(id);
        if (products > 0) {
            throw new IllegalStateException("No se puede borrar: tiene " + products + " producto(s). Muévelos a otra categoría primero.");
        }
        categories.delete(c);
    }

    private void apply(Category c, CategoryForm form) {
        c.setName(form.getName().trim());
        String d = form.getDescription();
        c.setDescription(d == null || d.isBlank() ? null : d.trim());
    }
}
