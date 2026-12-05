package com.indigenouscraft.service;

import com.indigenouscraft.dto.PropertyDisplay;
import com.indigenouscraft.entity.CraftAttributeValue;
import com.indigenouscraft.entity.PartProperty;
import com.indigenouscraft.enums.ApplicableLevel;
import com.indigenouscraft.enums.AttributeType;
import com.indigenouscraft.repository.CraftAttributeValueRepository;
import com.indigenouscraft.repository.PartPropertyRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Service
public class CraftPropertyDisplayService {

    private final CraftAttributeValueRepository craftAttributeValueRepository;
    private final PartPropertyRepository partPropertyRepository;

    public CraftPropertyDisplayService(CraftAttributeValueRepository craftAttributeValueRepository,
                                      PartPropertyRepository partPropertyRepository) {
        this.craftAttributeValueRepository = craftAttributeValueRepository;
        this.partPropertyRepository = partPropertyRepository;
    }

    @Transactional(readOnly = true)
    public List<PropertyDisplay> getCraftProperties(Long craftId) {
        Map<Long, PropertyAccumulator> grouped = new LinkedHashMap<>();
        for (CraftAttributeValue value : craftAttributeValueRepository.findAllByCraftIdWithDetails(craftId)) {
            ApplicableLevel level = value.getAttribute().getApplicableLevel();
            if (level != ApplicableLevel.CRAFT && level != ApplicableLevel.BOTH) continue;
            String label = valueLabel(value);
            if (label == null || label.isBlank()) continue;
            grouped.computeIfAbsent(value.getAttribute().getId(), ignored ->
                    new PropertyAccumulator(value.getAttribute().getName()))
                    .add(label, value.getAttribute().getType() == AttributeType.COLOR
                            ? colorHex(value) : null, value.getOption() == null ? null : value.getOption().getDescription());
        }
        return grouped.values().stream().map(PropertyAccumulator::toDisplay).toList();
    }

    @Transactional(readOnly = true)
    public Map<Long, List<PropertyDisplay>> getPartProperties(Long craftId) {
        Map<Long, Map<Long, PropertyAccumulator>> byPart = new LinkedHashMap<>();
        for (PartProperty property : partPropertyRepository.findAllByCraftIdWithDetails(craftId)) {
            Long partId = property.getCraftPart().getId();
            Long attributeId = property.getAttribute().getId();
            String name = property.getAttribute().getName();
            String label = valueLabel(property);
            if (label == null || label.isBlank()) continue;
            String colorHex = property.getAttribute().getType() == AttributeType.COLOR
                    ? colorHex(property) : null;
            byPart.computeIfAbsent(partId, ignored -> new LinkedHashMap<>())
                    .computeIfAbsent(attributeId, ignored -> new PropertyAccumulator(name))
                    .add(label, colorHex, property.getOption() == null ? null : property.getOption().getDescription());
        }
        Map<Long, List<PropertyDisplay>> result = new LinkedHashMap<>();
        byPart.forEach((partId, properties) -> result.put(partId,
                properties.values().stream().map(PropertyAccumulator::toDisplay).toList()));
        return result;
    }

    private String valueLabel(CraftAttributeValue value) {
        if (value.getOption() != null) return value.getOption().getValue();
        return switch (value.getAttribute().getType()) {
            case TEXT, CHOICE -> value.getValueText();
            case NUMBER -> value.getValueNumber() == null ? null
                    : value.getValueNumber().stripTrailingZeros().toPlainString()
                    + unitSuffix(value.getUnit() == null ? null : value.getUnit().getSymbol());
            case COLOR -> value.getValueHex();
        };
    }

    private String colorHex(CraftAttributeValue value) {
        if (value.getOption() != null && value.getOption().getColorHex() != null) {
            return value.getOption().getColorHex();
        }
        return value.getValueHex();
    }

    private String valueLabel(PartProperty value) {
        if (value.getOption() != null) return value.getOption().getValue();
        return switch (value.getAttribute().getType()) {
            case TEXT, CHOICE -> value.getValueText();
            case NUMBER -> value.getValueNumber() == null ? null
                    : value.getValueNumber().stripTrailingZeros().toPlainString()
                    + unitSuffix(value.getUnit() == null ? null : value.getUnit().getSymbol());
            case COLOR -> value.getValueHex();
        };
    }

    private String colorHex(PartProperty value) {
        if (value.getOption() != null && value.getOption().getColorHex() != null) {
            return value.getOption().getColorHex();
        }
        return value.getValueHex();
    }

    private String unitSuffix(String symbol) {
        return symbol == null || symbol.isBlank() ? "" : " " + symbol;
    }

    private static final class PropertyAccumulator {
        private final String name;
        private final List<PropertyDisplay.PropertyValueDisplay> values = new ArrayList<>();

        private PropertyAccumulator(String name) {
            this.name = name;
        }

        private void add(String label, String colorHex, String description) {
            boolean duplicate = values.stream().anyMatch(value -> value.label().equals(label)
                    && java.util.Objects.equals(value.colorHex(), colorHex));
            if (!duplicate) values.add(new PropertyDisplay.PropertyValueDisplay(label, colorHex, description));
        }

        private PropertyDisplay toDisplay() {
            return new PropertyDisplay(name, List.copyOf(values));
        }
    }
}
