
package com.indigenouscraft.service;

import com.indigenouscraft.entity.Category;
import com.indigenouscraft.entity.User;
import com.indigenouscraft.repository.CategoryRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Locale;

@Service
public class CategoryService {

    private final CategoryRepository categoryRepository;

    public CategoryService(CategoryRepository categoryRepository) {
        this.categoryRepository = categoryRepository;
    }

    @Transactional
    public Category createOrGetCategory(String name, User user) {

        String normalizedName = name.trim().toLowerCase(Locale.ROOT);

        return categoryRepository.findByNormalizedName(normalizedName)
                .orElseGet(() -> {
                    Category category = new Category();
                    category.setName(name.trim());
                    category.setNormalizedName(normalizedName);
                    category.setCreatedBy(user);

                    return categoryRepository.save(category);
                });
    }

    @Transactional(readOnly = true)
    public List<Category> getAllCategories() {
        return categoryRepository.findAllByOrderByNameAsc();
    }
}
