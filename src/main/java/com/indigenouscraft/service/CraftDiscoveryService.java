package com.indigenouscraft.service;

import com.indigenouscraft.dto.CraftCardResponse;
import com.indigenouscraft.dto.CraftMapResponse;
import com.indigenouscraft.dto.MapSearchBounds;
import com.indigenouscraft.dto.NumericPropertyFilter;
import com.indigenouscraft.dto.PropertyFilterResponse;
import com.indigenouscraft.enums.ApplicableLevel;
import com.indigenouscraft.enums.AttributeType;
import com.indigenouscraft.enums.NumericComparisonOperator;
import com.indigenouscraft.repository.CraftSearchRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.transaction.annotation.Transactional;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Service
public class CraftDiscoveryService {

    private static final int PAGE_SIZE = 12;
    private static final int SUGGESTION_LIMIT = 15;

    private final CraftSearchRepository craftSearchRepository;
    private final AttributeDefinitionService attributeDefinitionService;
    private final int mapResultLimit;

    public CraftDiscoveryService(CraftSearchRepository craftSearchRepository,
                                 AttributeDefinitionService attributeDefinitionService,
                                 @Value("${discovery.map.max-results:1000}") int mapResultLimit) {
        this.craftSearchRepository = craftSearchRepository;
        this.attributeDefinitionService = attributeDefinitionService;
        this.mapResultLimit = Math.max(1, mapResultLimit);
    }

    @Transactional(readOnly = true)
    public Page<CraftCardResponse> search(String query,
                                          List<Long> categoryIds,
                                          Map<Long, List<String>> requestedPropertyValues,
                                          Map<Long, NumericPropertyFilter> requestedNumericFilters,
                                          int page) {
        Map<Long, List<String>> allowedValues = allowedPropertyValues(categoryIds, requestedPropertyValues);
        return craftSearchRepository.search(query, categoryIds, allowedValues,
                allowedNumericFilters(categoryIds, requestedNumericFilters),
                PageRequest.of(Math.max(page, 0), PAGE_SIZE));
    }

    @Transactional(readOnly = true)
    public CraftMapResponse searchMap(String query, List<Long> categoryIds,
                                      Map<Long, List<String>> requestedPropertyValues,
                                      Map<Long, NumericPropertyFilter> requestedNumericFilters,
                                      MapSearchBounds bounds) {
        CraftSearchRepository.MapSearchResult result = craftSearchRepository.searchMap(
                query, categoryIds, allowedPropertyValues(categoryIds, requestedPropertyValues),
                allowedNumericFilters(categoryIds, requestedNumericFilters),
                bounds, mapResultLimit);
        return new CraftMapResponse(result.markers(), result.totalCount(), result.limitExceeded());
    }

    private Map<Long, List<String>> allowedPropertyValues(List<Long> categoryIds,
                                                           Map<Long, List<String>> requested) {
        Map<Long, List<String>> allowedValues = new LinkedHashMap<>();
        Map<Long, PropertyFilterResponse> definitions = getFilters(categoryIds).stream()
                .collect(java.util.stream.Collectors.toMap(
                        PropertyFilterResponse::id, filter -> filter));
        if (requested == null) return allowedValues;
        requested.forEach((attributeId, values) -> {
            PropertyFilterResponse definition = definitions.get(attributeId);
            if (definition != null && !AttributeType.NUMBER.name().equals(definition.type())
                    && values != null) {
                List<String> cleaned = values.stream().filter(value -> value != null && !value.isBlank())
                        .map(String::trim).distinct().toList();
                if (!cleaned.isEmpty()) allowedValues.put(attributeId, cleaned);
            }
        });
        return allowedValues;
    }

    private Map<Long, NumericPropertyFilter> allowedNumericFilters(
            List<Long> categoryIds, Map<Long, NumericPropertyFilter> requested) {
        Map<Long, NumericPropertyFilter> allowed = new LinkedHashMap<>();
        if (requested == null || requested.isEmpty()) return allowed;
        Map<Long, PropertyFilterResponse> definitions = getFilters(categoryIds).stream()
                .collect(java.util.stream.Collectors.toMap(
                        PropertyFilterResponse::id, filter -> filter));
        requested.forEach((attributeId, filter) -> {
            PropertyFilterResponse definition = definitions.get(attributeId);
            if (definition == null || !AttributeType.NUMBER.name().equals(definition.type())) {
                throw new IllegalArgumentException("Numeric filter is not applicable.");
            }
            if (filter.value() == null) return;
            NumericComparisonOperator.fromToken(filter.operator());
            if (!definition.unitBased() && filter.unitId() != null) {
                throw new IllegalArgumentException("This numeric property does not use a unit.");
            }
            if (definition.unitBased() && (filter.unitId() == null
                    || definition.units().stream().noneMatch(unit -> unit.id().equals(filter.unitId())))) {
                throw new IllegalArgumentException("Selected unit is not supported by this property.");
            }
            allowed.put(attributeId, filter);
        });
        return allowed;
    }

    @Transactional(readOnly = true)
    public List<PropertyFilterResponse> getFilters(List<Long> categoryIds) {
        return attributeDefinitionService.getAttributes(categoryIds, ApplicableLevel.CRAFT)
                .stream()
                .map(attribute -> new PropertyFilterResponse(attribute.getId(), attribute.getName(),
                        attribute.getType().name(), attribute.getType() == AttributeType.NUMBER
                        && !attribute.getSupportedUnits().isEmpty(),
                        attribute.getType() == AttributeType.NUMBER
                        ? attribute.getSupportedUnits().stream().filter(unit -> unit.isActive())
                        .sorted(java.util.Comparator.comparing(unit ->
                                unit.getName().toLowerCase(java.util.Locale.ROOT)))
                        .map(unit -> new PropertyFilterResponse.UnitResponse(
                                unit.getId(), unit.getName(), unit.getSymbol())).toList()
                        : List.of()))
                .toList();
    }

    @Transactional(readOnly = true)
    public List<String> getSuggestions(Long attributeId,
                                       List<Long> categoryIds,
                                       String prefix) {
        boolean allowed = getFilters(categoryIds).stream().anyMatch(filter ->
                filter.id().equals(attributeId)
                        && !AttributeType.NUMBER.name().equals(filter.type()));
        if (!allowed) return List.of();
        String normalizedPrefix = prefix == null ? "" : prefix.trim();
        return craftSearchRepository.findSuggestions(
                attributeId, normalizedPrefix, SUGGESTION_LIMIT);
    }
}
