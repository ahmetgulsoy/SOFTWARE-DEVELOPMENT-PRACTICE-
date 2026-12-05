package com.indigenouscraft.service;

import com.indigenouscraft.dto.PropertyDefinitionRequest;
import com.indigenouscraft.dto.PropertyOptionRequest;
import com.indigenouscraft.entity.AttributeDefinition;
import com.indigenouscraft.entity.AttributeOption;
import com.indigenouscraft.entity.Category;
import com.indigenouscraft.entity.Unit;
import com.indigenouscraft.enums.AttributeType;
import com.indigenouscraft.repository.AttributeDefinitionRepository;
import com.indigenouscraft.repository.AttributeOptionRepository;
import com.indigenouscraft.repository.CategoryRepository;
import com.indigenouscraft.repository.UnitRepository;
import jakarta.persistence.EntityManager;
import jakarta.persistence.LockModeType;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

@Service
public class AdminMetadataService {
    private final AttributeDefinitionRepository definitions;
    private final AttributeOptionRepository options;
    private final CategoryRepository categories;
    private final UnitRepository units;
    private final EntityManager entityManager;

    public AdminMetadataService(AttributeDefinitionRepository definitions, AttributeOptionRepository options,
                                CategoryRepository categories, UnitRepository units, EntityManager entityManager) {
        this.definitions = definitions;
        this.options = options;
        this.categories = categories;
        this.units = units;
        this.entityManager = entityManager;
    }

    public List<AttributeDefinition> list() {
        return definitions.findAll(Sort.by("name"));
    }

    public AttributeDefinition get(Long id) {
        return definitions.findById(id).orElseThrow(() -> missing("Property"));
    }

    @Transactional
    public Long create(PropertyDefinitionRequest form) {
        var property = new AttributeDefinition();
        property.setName(form.name().trim());
        property.setType(form.type());
        property.setApplicableLevel(form.applicableLevel());
        boolean common = Boolean.TRUE.equals(form.common());
        boolean multiSelect = Boolean.TRUE.equals(form.multiSelect());
        boolean allowOther = Boolean.TRUE.equals(form.allowOther());
        property.setCommon(common);
        boolean choice = form.type() == AttributeType.CHOICE;
        boolean selectable = choice || form.type() == AttributeType.COLOR;
        reject(!selectable && multiSelect || !choice && allowOther,
                "This type does not support the submitted selection settings.");
        property.setMultiSelect(multiSelect);
        property.setAllowOther(allowOther);

        Set<Long> categoryIds = new HashSet<>(orEmpty(form.categoryIds()));
        reject(!common && categoryIds.isEmpty(), "Select at least one category.");
        reject(common && !categoryIds.isEmpty(), "Common properties do not require categories.");
        var selectedCategories = categories.findAllById(categoryIds);
        reject(selectedCategories.size() != categoryIds.size(), "A selected category is unavailable.");

        Set<Long> unitIds = new HashSet<>(orEmpty(form.unitIds()));
        reject(form.type() != AttributeType.NUMBER && !unitIds.isEmpty(), "Only numeric properties support units.");
        var selectedUnits = units.findAllById(unitIds);
        reject(selectedUnits.size() != unitIds.size() || selectedUnits.stream().anyMatch(unit -> !unit.isActive()),
                "A selected unit is unavailable.");
        property.getSupportedUnits().addAll(selectedUnits);
        definitions.saveAndFlush(property);

        for (Category category : selectedCategories) {
            category.getAttributes().add(property);
        }
        for (PropertyOptionRequest option : orEmpty(form.options())) {
            if (trimToNull(option.value()) != null || trimToNull(option.description()) != null
                    || trimToNull(option.colorHex()) != null) {
                saveOption(property, option);
            }
        }
        return property.getId();
    }

    @Transactional
    public void rename(Long id, String name) {
        var property = locked(id);
        property.setName(name.trim());
        definitions.flush();
    }

    @Transactional
    public void addCategory(Long id, Long categoryId) {
        var property = locked(id);
        reject(property.isCommon(), "Category associations apply to category-specific properties.");
        categories.findById(categoryId).orElseThrow(() -> missing("Category")).getAttributes().add(property);
    }

    @Transactional
    public void addOption(Long id, PropertyOptionRequest form) {
        saveOption(locked(id), form);
    }

    @Transactional
    public void updateDescription(Long id, Long optionId, String description) {
        var option = options.findById(optionId)
                .filter(candidate -> candidate.getAttribute().getId().equals(id))
                .orElseThrow(() -> missing("Option"));
        option.setDescription(trimToNull(description));
    }

    public List<Category> categories() {
        return categories.findAll(Sort.by("name"));
    }

    public List<Unit> units() {
        return units.findByActiveTrue();
    }

    private void saveOption(AttributeDefinition property, PropertyOptionRequest form) {
        boolean color = property.getType() == AttributeType.COLOR;
        reject(!color && property.getType() != AttributeType.CHOICE, "This property type does not support options.");
        String value = trimToNull(form.value());
        String hex = trimToNull(form.colorHex());
        reject(value == null, "Enter an option value.");
        reject(color ? hex == null || !hex.matches("#[0-9a-fA-F]{6}") : hex != null,
                color ? "Enter a six-digit HEX color." : "HEX codes only apply to color options.");
        reject(options.existsByAttribute_IdAndValueIgnoreCase(property.getId(), value), "That option already exists.");

        var option = new AttributeOption();
        option.setAttribute(property);
        option.setValue(value);
        option.setDescription(trimToNull(form.description()));
        option.setColorHex(hex == null ? null : hex.toUpperCase(Locale.ROOT));
        options.save(option);
    }

    private AttributeDefinition locked(Long id) {
        var property = entityManager.find(AttributeDefinition.class, id, LockModeType.PESSIMISTIC_WRITE);
        if (property == null) throw missing("Property");
        return property;
    }

    private static <T> List<T> orEmpty(List<T> values) {
        return values == null ? List.of() : values;
    }

    private static String trimToNull(String value) {
        return value == null || value.isBlank() ? null : value.strip();
    }

    private static void reject(boolean condition, String message) {
        if (condition) throw new IllegalArgumentException(message);
    }

    private static ResponseStatusException missing(String resource) {
        return new ResponseStatusException(HttpStatus.NOT_FOUND, resource + " not found");
    }
}
