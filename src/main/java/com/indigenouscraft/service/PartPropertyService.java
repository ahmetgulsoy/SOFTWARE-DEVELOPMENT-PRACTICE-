package com.indigenouscraft.service;

import com.indigenouscraft.dto.CraftAttributeValueRequest;
import com.indigenouscraft.entity.*;
import com.indigenouscraft.enums.ApplicableLevel;
import com.indigenouscraft.enums.AttributeType;
import com.indigenouscraft.repository.AttributeDefinitionRepository;
import com.indigenouscraft.repository.AttributeOptionRepository;
import com.indigenouscraft.repository.PartPropertyRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.*;
import java.util.function.Function;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

@Service
public class PartPropertyService {

    private static final Pattern HEX_COLOR_PATTERN = Pattern.compile("^#[0-9A-Fa-f]{6}$");

    private final PartPropertyRepository propertyRepository;
    private final AttributeDefinitionRepository attributeRepository;
    private final AttributeOptionRepository optionRepository;

    public PartPropertyService(PartPropertyRepository propertyRepository,
                              AttributeDefinitionRepository attributeRepository,
                              AttributeOptionRepository optionRepository) {
        this.propertyRepository = propertyRepository;
        this.attributeRepository = attributeRepository;
        this.optionRepository = optionRepository;
    }

    @Transactional
    public void syncValues(CraftPart part, List<Category> categories,
                           List<CraftAttributeValueRequest> requests,
                           boolean propertiesSubmitted) {
        if (!propertiesSubmitted) return;
        if (requests == null || requests.isEmpty()) {
            propertyRepository.deleteByCraftPart_Id(part.getId());
            return;
        }

        Set<Long> submitted = new HashSet<>();
        List<PartProperty> properties = new ArrayList<>();
        for (CraftAttributeValueRequest request : requests) {
            if (request.getAttributeId() == null || !submitted.add(request.getAttributeId())) {
                throw new IllegalArgumentException("Each Part property must be submitted once.");
            }
            AttributeDefinition attribute = attributeRepository.findById(request.getAttributeId())
                    .orElseThrow(() -> new IllegalArgumentException("Property not found."));
            validateAttribute(attribute, categories);
            validateRequest(attribute, request);
            addValues(properties, part, attribute, request);
        }
        propertyRepository.deleteByCraftPart_Id(part.getId());
        if (!properties.isEmpty()) {
            // IDENTITY inserts can run before Hibernate flushes the queued deletes.
            propertyRepository.flush();
            propertyRepository.saveAll(properties);
        }
    }

    @Transactional(readOnly = true)
    public List<CraftAttributeValueRequest> getValuesForEditing(Long partId) {
        Map<Long, CraftAttributeValueRequest> grouped = new LinkedHashMap<>();
        for (PartProperty value : propertyRepository.findAllByPartIdWithDetails(partId)) {
            Long attributeId = value.getAttribute().getId();
            CraftAttributeValueRequest request = grouped.computeIfAbsent(attributeId, ignored -> {
                CraftAttributeValueRequest created = new CraftAttributeValueRequest();
                created.setAttributeId(attributeId);
                created.setOptionIds(new ArrayList<>());
                created.setOtherValues(new ArrayList<>());
                created.setValueHexes(new ArrayList<>());
                return created;
            });
            if (value.getOption() != null) request.getOptionIds().add(value.getOption().getId());
            switch (value.getAttribute().getType()) {
                case TEXT -> request.setValueText(value.getValueText());
                case CHOICE -> {
                    if (value.getValueText() != null) request.getOtherValues().add(value.getValueText());
                }
                case NUMBER -> {
                    request.setValueNumber(value.getValueNumber());
                    if (value.getUnit() != null) request.setUnitId(value.getUnit().getId());
                }
                case COLOR -> {
                    if (value.getValueHex() != null) request.getValueHexes().add(value.getValueHex());
                }
            }
        }
        return new ArrayList<>(grouped.values());
    }

    private void validateAttribute(AttributeDefinition attribute, List<Category> categories) {
        if (!attribute.isActive()) throw new IllegalArgumentException("Property is not active.");
        if (attribute.getApplicableLevel() != ApplicableLevel.PART
                && attribute.getApplicableLevel() != ApplicableLevel.BOTH) {
            throw new IllegalArgumentException("This property cannot be used for a Part.");
        }
        if (attribute.isCommon()) return;
        boolean applicable = attribute.getCategories().stream().anyMatch(attributeCategory ->
                categories.stream().anyMatch(category -> category.getId().equals(attributeCategory.getId())));
        if (!applicable) throw new IllegalArgumentException("Property does not apply to this Craft's categories.");
    }

    private void validateRequest(AttributeDefinition attribute, CraftAttributeValueRequest request) {
        List<Long> optionIds = request.getOptionIds() == null ? List.of() : request.getOptionIds();
        List<String> otherValues = request.getOtherValues() == null ? List.of() : request.getOtherValues();
        List<String> hexValues = request.getValueHexes() == null ? List.of() : request.getValueHexes();
        if (optionIds.stream().anyMatch(Objects::isNull)
                || otherValues.stream().anyMatch(value -> value == null || value.isBlank())
                || hexValues.stream().anyMatch(value -> value == null || value.isBlank())) {
            throw new IllegalArgumentException("Property values cannot be empty.");
        }
        if (new HashSet<>(optionIds).size() != optionIds.size()) {
            throw new IllegalArgumentException("Duplicate property options are not allowed.");
        }
        switch (attribute.getType()) {
            case TEXT -> {
                if (request.getValueText() == null || request.getValueText().isBlank()
                        || !optionIds.isEmpty() || !otherValues.isEmpty() || !hexValues.isEmpty()
                        || request.getValueNumber() != null || request.getUnitId() != null) {
                    throw new IllegalArgumentException("Invalid text property value.");
                }
            }
            case NUMBER -> {
                if (request.getValueNumber() == null || !optionIds.isEmpty() || !otherValues.isEmpty()
                        || !hexValues.isEmpty() || request.getValueText() != null) {
                    throw new IllegalArgumentException("Invalid numeric property value.");
                }
                if (request.getUnitId() != null) {
                    Unit unit = attribute.getSupportedUnits().stream()
                            .filter(candidate -> candidate.getId().equals(request.getUnitId())
                                    && candidate.isActive())
                            .findFirst().orElseThrow(() ->
                                    new IllegalArgumentException("Unit is not supported by this property."));
                }
            }
            case CHOICE -> {
                if (request.getValueText() != null || request.getValueNumber() != null
                        || request.getUnitId() != null || !hexValues.isEmpty()
                        || (!attribute.isAllowOther() && !otherValues.isEmpty())) {
                    throw new IllegalArgumentException("Invalid choice property value.");
                }
                validateSelectionCount(attribute, optionIds.size() + otherValues.size());
                validateOptions(attribute, optionIds);
            }
            case COLOR -> {
                if (request.getValueText() != null || request.getValueNumber() != null
                        || request.getUnitId() != null || !otherValues.isEmpty()) {
                    throw new IllegalArgumentException("Invalid color property value.");
                }
                if (hexValues.stream().anyMatch(value -> !HEX_COLOR_PATTERN.matcher(value.trim()).matches())) {
                    throw new IllegalArgumentException("Invalid HEX color value.");
                }
                Set<String> uniqueHexes = hexValues.stream()
                        .map(value -> value.trim().toUpperCase(Locale.ROOT)).collect(Collectors.toSet());
                if (uniqueHexes.size() != hexValues.size()) {
                    throw new IllegalArgumentException("Duplicate HEX color values are not allowed.");
                }
                validateSelectionCount(attribute, optionIds.size() + hexValues.size());
                validateOptions(attribute, optionIds);
            }
        }
    }

    private void validateSelectionCount(AttributeDefinition attribute, int count) {
        if (!attribute.isMultiSelect() && count > 1) {
            throw new IllegalArgumentException("This property allows one value only.");
        }
    }

    private void validateOptions(AttributeDefinition attribute, List<Long> optionIds) {
        if (optionIds.isEmpty()) return;
        List<AttributeOption> options = optionRepository.findAllById(optionIds);
        if (options.size() != optionIds.size()) throw new IllegalArgumentException("Property option not found.");
        for (AttributeOption option : options) {
            if (!option.isActive() || !option.getAttribute().getId().equals(attribute.getId())) {
                throw new IllegalArgumentException("Property option is not valid for this property.");
            }
        }
    }

    private void addValues(List<PartProperty> target, CraftPart part,
                           AttributeDefinition attribute, CraftAttributeValueRequest request) {
        List<Long> optionIds = request.getOptionIds() == null ? List.of() : request.getOptionIds();
        Map<Long, AttributeOption> options = optionRepository.findAllById(optionIds).stream()
                .collect(Collectors.toMap(AttributeOption::getId, Function.identity()));
        for (Long optionId : optionIds) {
            PartProperty value = base(part, attribute);
            value.setOption(options.get(optionId));
            target.add(value);
        }
        if (attribute.getType() == AttributeType.CHOICE && request.getOtherValues() != null) {
            for (String text : request.getOtherValues()) {
                if (text == null || text.isBlank()) continue;
                PartProperty value = base(part, attribute);
                value.setValueText(text.trim());
                target.add(value);
            }
        }
        if (attribute.getType() == AttributeType.TEXT || attribute.getType() == AttributeType.NUMBER) {
            PartProperty value = base(part, attribute);
            value.setValueText(request.getValueText());
            value.setValueNumber(request.getValueNumber());
            if (request.getUnitId() != null) {
                value.setUnit(attribute.getSupportedUnits().stream()
                        .filter(unit -> unit.getId().equals(request.getUnitId())).findFirst().orElseThrow());
            }
            target.add(value);
        }
        if (attribute.getType() == AttributeType.COLOR && request.getValueHexes() != null) {
            for (String hex : request.getValueHexes()) {
                if (hex == null || hex.isBlank()) continue;
                PartProperty value = base(part, attribute);
                value.setValueHex(hex.trim().toUpperCase(Locale.ROOT));
                target.add(value);
            }
        }
    }

    private PartProperty base(CraftPart part, AttributeDefinition attribute) {
        PartProperty value = new PartProperty();
        value.setCraftPart(part);
        value.setAttribute(attribute);
        return value;
    }
}
