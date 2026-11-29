
package com.indigenouscraft.service;

import com.indigenouscraft.dto.CraftAttributeValueRequest;
import com.indigenouscraft.entity.AttributeDefinition;
import com.indigenouscraft.entity.AttributeOption;
import com.indigenouscraft.entity.Category;
import com.indigenouscraft.entity.Craft;
import com.indigenouscraft.entity.CraftAttributeValue;
import com.indigenouscraft.entity.Unit;
import com.indigenouscraft.enums.ApplicableLevel;
import com.indigenouscraft.enums.AttributeType;
import com.indigenouscraft.repository.AttributeDefinitionRepository;
import com.indigenouscraft.repository.AttributeOptionRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import java.util.regex.Pattern;
import java.util.stream.Collectors;
import com.indigenouscraft.repository.CraftAttributeValueRepository;
import java.util.ArrayList;
import java.util.LinkedHashMap;

@Service
public class CraftAttributeValueService {

    private final AttributeDefinitionRepository attributeDefinitionRepository;
    private final AttributeOptionRepository attributeOptionRepository;
    private final CraftAttributeValueRepository craftAttributeValueRepository;

    private static final Pattern HEX_COLOR_PATTERN =
            Pattern.compile("^#[0-9A-Fa-f]{6}$");

    public CraftAttributeValueService(
            AttributeDefinitionRepository attributeDefinitionRepository,
            AttributeOptionRepository attributeOptionRepository,
            CraftAttributeValueRepository craftAttributeValueRepository) {
        this.attributeDefinitionRepository = attributeDefinitionRepository;
        this.attributeOptionRepository = attributeOptionRepository;
        this.craftAttributeValueRepository = craftAttributeValueRepository;
    }

    @Transactional
    public void syncValues(
            Craft craft,
            List<CraftAttributeValueRequest> requests) {

        // null means: keep existing values unchanged.
        if (requests == null) {
            return;
        }

        Set<Long> submittedAttributeIds = new HashSet<>();

        for (CraftAttributeValueRequest request : requests) {

            if (request.getAttributeId() == null) {
                throw new IllegalArgumentException("Attribute ID is required.");
            }

            Long attributeId = request.getAttributeId();

            if (!submittedAttributeIds.add(attributeId)) {
                throw new IllegalArgumentException(
                        "An attribute cannot be submitted more than once.");
            }

            AttributeDefinition attribute =
                    attributeDefinitionRepository.findById(attributeId)
                            .orElseThrow(() ->
                                    new IllegalArgumentException("Attribute not found."));

            validateAttribute(attribute, craft);
            validateRequest(attribute, request);

            List<CraftAttributeValue> existingValues =
                    craft.getAttributeValues().stream()
                            .filter(value ->
                                    value.getAttribute().getId().equals(attributeId))
                            .toList();

            switch (attribute.getType()) {
                case CHOICE ->
                        syncChoiceValues(craft, attribute, request, existingValues);

                case COLOR ->
                        syncColorValues(craft, attribute, request, existingValues);

                case TEXT, NUMBER ->
                        syncDirectValue(craft, attribute, request, existingValues);
            }
        }

        // Remove values belonging to attributes no longer submitted.
        craft.getAttributeValues().removeIf(value ->
                !submittedAttributeIds.contains(value.getAttribute().getId()));
    }

    @Transactional(readOnly = true)
    public List<CraftAttributeValueRequest> getValuesForEditing(Long craftId) {

        List<CraftAttributeValue> values =
                craftAttributeValueRepository
                        .findAllByCraftIdWithDetails(craftId);

        Map<Long, CraftAttributeValueRequest> groupedValues =
                new LinkedHashMap<>();

        for (CraftAttributeValue value : values) {

            Long attributeId = value.getAttribute().getId();

            CraftAttributeValueRequest request =
                    groupedValues.computeIfAbsent(attributeId, id -> {
                        CraftAttributeValueRequest newRequest =
                                new CraftAttributeValueRequest();

                        newRequest.setAttributeId(id);
                        newRequest.setOptionIds(new ArrayList<>());
                        newRequest.setOtherValues(new ArrayList<>());

                        return newRequest;
                    });

            // Predefined option values
            if (value.getOption() != null) {
                request.getOptionIds().add(value.getOption().getId());
            }

            // Custom and direct values
            switch (value.getAttribute().getType()) {

                case TEXT ->
                        request.setValueText(value.getValueText());

                case CHOICE -> {
                    if (value.getValueText() != null) {
                        request.getOtherValues().add(value.getValueText());
                    }
                }

                case NUMBER -> {
                    request.setValueNumber(value.getValueNumber());

                    if (value.getUnit() != null) {
                        request.setUnitId(value.getUnit().getId());
                    }
                }

                case COLOR -> {
                    if (value.getValueHex() != null) {
                        if (request.getValueHexes() == null) {
                            request.setValueHexes(new ArrayList<>());
                        }

                        request.getValueHexes().add(value.getValueHex());
                    }
                }
            }
        }

        return new ArrayList<>(groupedValues.values());
    }


    private void syncOptionValues(
            Craft craft,
            AttributeDefinition attribute,
            List<Long> optionIds,
            List<CraftAttributeValue> existingValues) {

        List<CraftAttributeValue> existingOptionValues =
                existingValues.stream()
                        .filter(value -> value.getOption() != null)
                        .toList();

        // Remove options that are no longer selected.
        for (CraftAttributeValue existing : existingOptionValues) {
            if (!optionIds.contains(existing.getOption().getId())) {
                craft.getAttributeValues().remove(existing);
            }
        }

        Set<Long> existingOptionIds = existingOptionValues.stream()
                .map(value -> value.getOption().getId())
                .collect(Collectors.toSet());

        // Add only newly selected options.
        List<Long> newOptionIds = optionIds.stream()
                .filter(id -> !existingOptionIds.contains(id))
                .toList();

        if (newOptionIds.isEmpty()) {
            return;
        }

        Map<Long, AttributeOption> options =
                attributeOptionRepository.findAllById(newOptionIds).stream()
                        .collect(Collectors.toMap(
                                AttributeOption::getId,
                                Function.identity()));

        for (Long optionId : newOptionIds) {
            CraftAttributeValue value = new CraftAttributeValue();
            value.setCraft(craft);
            value.setAttribute(attribute);
            value.setOption(options.get(optionId));

            craft.getAttributeValues().add(value);
        }
    }


    private void syncChoiceValues(
            Craft craft,
            AttributeDefinition attribute,
            CraftAttributeValueRequest request,
            List<CraftAttributeValue> existingValues) {

        List<Long> optionIds = request.getOptionIds() == null
                ? List.of()
                : request.getOptionIds();

        List<String> otherValues = request.getOtherValues() == null
                ? List.of()
                : request.getOtherValues();

        syncOptionValues(craft, attribute, optionIds, existingValues);

        List<CraftAttributeValue> remainingCustomValues =
                new ArrayList<>(
                        existingValues.stream()
                                .filter(value ->
                                        value.getOption() == null
                                                && value.getValueText() != null)
                                .toList());

        for (String otherValue : otherValues) {

            String normalizedValue = otherValue.trim();

            CraftAttributeValue matchingValue =
                    remainingCustomValues.stream()
                            .filter(value ->
                                    value.getValueText().equals(normalizedValue))
                            .findFirst()
                            .orElse(null);

            if (matchingValue != null) {
                remainingCustomValues.remove(matchingValue);
            } else {
                CraftAttributeValue newValue = new CraftAttributeValue();
                newValue.setCraft(craft);
                newValue.setAttribute(attribute);
                newValue.setValueText(normalizedValue);

                craft.getAttributeValues().add(newValue);
            }
        }

        // Remove custom values that are no longer submitted.
        for (CraftAttributeValue remaining : remainingCustomValues) {
            craft.getAttributeValues().remove(remaining);
        }
    }


    private void syncColorValues(
            Craft craft,
            AttributeDefinition attribute,
            CraftAttributeValueRequest request,
            List<CraftAttributeValue> existingValues) {

        List<Long> optionIds = request.getOptionIds() == null
                ? List.of()
                : request.getOptionIds();

        List<String> hexValues = request.getValueHexes() == null
                ? List.of()
                : request.getValueHexes();

        // Synchronize predefined colors.
        syncOptionValues(craft, attribute, optionIds, existingValues);

        // Existing custom HEX values.
        List<CraftAttributeValue> remainingHexValues =
                new ArrayList<>(
                        existingValues.stream()
                                .filter(value ->
                                        value.getOption() == null
                                                && value.getValueHex() != null)
                                .toList());

        // Preserve existing HEX records and add only new ones.
        for (String hexValue : hexValues) {

            String normalizedHex = hexValue.trim().toUpperCase();

            CraftAttributeValue matchingValue =
                    remainingHexValues.stream()
                            .filter(value ->
                                    value.getValueHex().equalsIgnoreCase(normalizedHex))
                            .findFirst()
                            .orElse(null);

            if (matchingValue != null) {
                remainingHexValues.remove(matchingValue);
            } else {
                CraftAttributeValue newValue = new CraftAttributeValue();
                newValue.setCraft(craft);
                newValue.setAttribute(attribute);
                newValue.setValueHex(normalizedHex);

                craft.getAttributeValues().add(newValue);
            }
        }

        // Remove HEX values that are no longer submitted.
        for (CraftAttributeValue remaining : remainingHexValues) {
            craft.getAttributeValues().remove(remaining);
        }
    }


    private void syncDirectValue(
            Craft craft,
            AttributeDefinition attribute,
            CraftAttributeValueRequest request,
            List<CraftAttributeValue> existingValues) {

        CraftAttributeValue value = existingValues.stream()
                .filter(existing ->
                        existing.getOption() == null
                                && existing.getValueHex() == null)
                .findFirst()
                .orElse(null);

        // Remove any unexpected extra records for this direct attribute.
        for (CraftAttributeValue existing : existingValues) {
            if (existing != value) {
                craft.getAttributeValues().remove(existing);
            }
        }

        if (value == null) {
            value = new CraftAttributeValue();
            value.setCraft(craft);
            value.setAttribute(attribute);

            craft.getAttributeValues().add(value);
        }

        if (attribute.getType() == AttributeType.TEXT) {

            value.setValueText(request.getValueText());
            value.setValueNumber(null);
            value.setValueHex(null);
            value.setUnit(null);

        } else if (attribute.getType() == AttributeType.NUMBER) {

            value.setValueText(null);
            value.setValueNumber(request.getValueNumber());
            value.setValueHex(null);

            if (request.getUnitId() != null) {
                Unit unit = attribute.getSupportedUnits().stream()
                        .filter(supportedUnit ->
                                supportedUnit.getId().equals(request.getUnitId()))
                        .findFirst()
                        .orElseThrow();

                value.setUnit(unit);
            } else {
                value.setUnit(null);
            }
        }
    }




    private void validateAttribute(
            AttributeDefinition attribute,
            Craft craft) {

        if (!attribute.isActive()) {
            throw new IllegalArgumentException("Attribute is not active.");
        }

        // Craft-level values can use CRAFT and BOTH attributes.
        if (attribute.getApplicableLevel() != ApplicableLevel.CRAFT
                && attribute.getApplicableLevel() != ApplicableLevel.BOTH) {
            throw new IllegalArgumentException(
                    "This attribute cannot be used at Craft level.");
        }

        // Common attributes do not need a Category-Attribute association.
        if (attribute.isCommon()) {
            return;
        }

        // Category-specific attributes must belong to
        // at least one category assigned to this Craft.
        boolean applicableToCraft = attribute.getCategories().stream()
                .anyMatch(attributeCategory ->
                        craft.getCategories().stream()
                                .anyMatch(craftCategory ->
                                        craftCategory.getId().equals(
                                                attributeCategory.getId())));

        if (!applicableToCraft) {
            throw new IllegalArgumentException(
                    "This attribute is not applicable to the selected Craft categories.");
        }
    }

    private void validateRequest(
            AttributeDefinition attribute,
            CraftAttributeValueRequest request) {

        List<Long> optionIds = request.getOptionIds() == null
                ? List.of()
                : request.getOptionIds();

        List<String> otherValues = request.getOtherValues() == null
                ? List.of()
                : request.getOtherValues();

        if (optionIds.stream().anyMatch(id -> id == null)
                || otherValues.stream().anyMatch(value ->
                value == null || value.isBlank())) {
            throw new IllegalArgumentException("Submitted values cannot be empty.");
        }

        if (new HashSet<>(optionIds).size() != optionIds.size()) {
            throw new IllegalArgumentException("Duplicate options are not allowed.");
        }

        switch (attribute.getType()) {
            case TEXT -> validateText(request, optionIds, otherValues);

            case NUMBER -> validateNumber(attribute, request, optionIds, otherValues);

            case CHOICE -> validateChoice(
                    attribute, request, optionIds, otherValues);

            case COLOR -> validateColor(
                    attribute, request, optionIds, otherValues);
        }
    }

    private void validateText(
            CraftAttributeValueRequest request,
            List<Long> optionIds,
            List<String> otherValues) {

        if (request.getValueText() == null
                || request.getValueText().isBlank()) {
            throw new IllegalArgumentException("Text value is required.");
        }

        if (!optionIds.isEmpty() || !otherValues.isEmpty()
                || request.getValueNumber() != null
                || (request.getValueHexes() != null
                && !request.getValueHexes().isEmpty())
                || request.getUnitId() != null) {
            throw new IllegalArgumentException("Invalid value fields for TEXT attribute.");
        }
    }

    private void validateNumber(
            AttributeDefinition attribute,
            CraftAttributeValueRequest request,
            List<Long> optionIds,
            List<String> otherValues) {

        if (request.getValueNumber() == null) {
            throw new IllegalArgumentException("Numeric value is required.");
        }

        if (!optionIds.isEmpty() || !otherValues.isEmpty()
                || request.getValueText() != null
                || (request.getValueHexes() != null
                && !request.getValueHexes().isEmpty())) {
            throw new IllegalArgumentException(
                    "Invalid value fields for NUMBER attribute.");
        }

        if (request.getUnitId() != null) {
            Unit unit = attribute.getSupportedUnits().stream()
                    .filter(supportedUnit ->
                            supportedUnit.getId().equals(request.getUnitId()))
                    .findFirst()
                    .orElseThrow(() -> new IllegalArgumentException(
                            "This unit is not supported by the attribute."));

            if (!unit.isActive()) {
                throw new IllegalArgumentException("Selected unit is not active.");
            }
        }
    }

    private void validateChoice(
            AttributeDefinition attribute,
            CraftAttributeValueRequest request,
            List<Long> optionIds,
            List<String> otherValues) {

        if (request.getValueText() != null
                || request.getValueNumber() != null
                || (request.getValueHexes() != null
                && !request.getValueHexes().isEmpty())
                || request.getUnitId() != null) {
            throw new IllegalArgumentException(
                    "Invalid value fields for CHOICE attribute.");
        }

        if (!attribute.isAllowOther() && !otherValues.isEmpty()) {
            throw new IllegalArgumentException(
                    "Custom values are not allowed for this attribute.");
        }

        validateSelectionCount(attribute, optionIds.size() + otherValues.size());
        validateOptions(attribute, optionIds);
    }

    private void validateColor(
            AttributeDefinition attribute,
            CraftAttributeValueRequest request,
            List<Long> optionIds,
            List<String> otherValues) {

        if (request.getValueText() != null
                || request.getValueNumber() != null
                || request.getUnitId() != null
                || !otherValues.isEmpty()) {

            throw new IllegalArgumentException(
                    "Invalid value fields for COLOR attribute.");
        }

        List<String> hexValues = request.getValueHexes() == null
                ? List.of()
                : request.getValueHexes();

        if (hexValues.stream().anyMatch(
                hex -> hex == null || hex.isBlank())) {

            throw new IllegalArgumentException(
                    "HEX color values cannot be empty.");
        }

        Set<String> normalizedHexValues = hexValues.stream()
                .map(hex -> hex.trim().toUpperCase())
                .collect(Collectors.toSet());

        if (normalizedHexValues.size() != hexValues.size()) {
            throw new IllegalArgumentException(
                    "Duplicate HEX colors are not allowed.");
        }

        for (String hexValue : hexValues) {
            if (!HEX_COLOR_PATTERN.matcher(hexValue.trim()).matches()) {
                throw new IllegalArgumentException(
                        "Invalid HEX color format.");
            }
        }

        int totalSelectionCount = optionIds.size() + hexValues.size();

        if (totalSelectionCount == 0) {
            throw new IllegalArgumentException("A color value is required.");
        }

        validateSelectionCount(attribute, totalSelectionCount);
        validateOptions(attribute, optionIds);
    }

    private void validateSelectionCount(
            AttributeDefinition attribute,
            int selectionCount) {

        if (!attribute.isMultiSelect() && selectionCount > 1) {
            throw new IllegalArgumentException(
                    "Only one value can be selected for this attribute.");
        }
    }

    private void validateOptions(
            AttributeDefinition attribute,
            List<Long> optionIds) {

        if (optionIds.isEmpty()) {
            return;
        }

        List<AttributeOption> options =
                attributeOptionRepository.findAllById(optionIds);

        if (options.size() != optionIds.size()) {
            throw new IllegalArgumentException("One or more options were not found.");
        }

        for (AttributeOption option : options) {

            if (!option.isActive()) {
                throw new IllegalArgumentException("Selected option is not active.");
            }

            if (!option.getAttribute().getId().equals(attribute.getId())) {
                throw new IllegalArgumentException(
                        "Selected option does not belong to this attribute.");
            }
        }
    }

    private void addValues(
            Craft craft,
            AttributeDefinition attribute,
            CraftAttributeValueRequest request) {

        List<Long> optionIds = request.getOptionIds() == null
                ? List.of()
                : request.getOptionIds();

        List<String> otherValues = request.getOtherValues() == null
                ? List.of()
                : request.getOtherValues();

        // Save selected predefined options as separate rows.
        if (!optionIds.isEmpty()) {
            Map<Long, AttributeOption> options =
                    attributeOptionRepository.findAllById(optionIds).stream()
                            .collect(Collectors.toMap(
                                    AttributeOption::getId,
                                    Function.identity()));

            for (Long optionId : optionIds) {
                CraftAttributeValue value = new CraftAttributeValue();
                value.setCraft(craft);
                value.setAttribute(attribute);
                value.setOption(options.get(optionId));
                craft.getAttributeValues().add(value);
            }
        }

        // Save custom CHOICE values as valueText.
        for (String otherValue : otherValues) {
            CraftAttributeValue value = new CraftAttributeValue();
            value.setCraft(craft);
            value.setAttribute(attribute);
            value.setValueText(otherValue.trim());
            craft.getAttributeValues().add(value);
        }

        // Save direct values for TEXT and NUMBER.
        if (attribute.getType() == AttributeType.TEXT
                || attribute.getType() == AttributeType.NUMBER) {

            CraftAttributeValue value = new CraftAttributeValue();
            value.setCraft(craft);
            value.setAttribute(attribute);

            value.setValueText(request.getValueText());
            value.setValueNumber(request.getValueNumber());

            if (request.getUnitId() != null) {
                Unit unit = attribute.getSupportedUnits().stream()
                        .filter(supportedUnit ->
                                supportedUnit.getId().equals(request.getUnitId()))
                        .findFirst()
                        .orElseThrow();

                value.setUnit(unit);
            }

            craft.getAttributeValues().add(value);
        }

        // Save custom COLOR values as separate rows.
        if (attribute.getType() == AttributeType.COLOR
                && request.getValueHexes() != null) {

            for (String hexValue : request.getValueHexes()) {

                if (hexValue == null || hexValue.isBlank()) {
                    continue;
                }

                CraftAttributeValue value = new CraftAttributeValue();
                value.setCraft(craft);
                value.setAttribute(attribute);
                value.setValueHex(hexValue.trim().toUpperCase());

                craft.getAttributeValues().add(value);
            }
        }
    }
}
