package com.indigenouscraft.service;

import com.indigenouscraft.dto.CraftMapResponse;
import com.indigenouscraft.dto.MapSearchBounds;
import com.indigenouscraft.dto.NumericPropertyFilter;
import com.indigenouscraft.dto.PropertyFilterResponse;
import com.indigenouscraft.entity.AttributeDefinition;
import com.indigenouscraft.entity.Unit;
import com.indigenouscraft.enums.ApplicableLevel;
import com.indigenouscraft.enums.AttributeType;
import com.indigenouscraft.repository.AttributeDefinitionRepository;
import com.indigenouscraft.repository.CraftSearchRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.PageRequest;

import java.math.BigDecimal;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class CraftDiscoveryServiceTest {

    private static final List<Long> CATEGORIES = List.of(7L);

    @Mock private CraftSearchRepository crafts;
    @Mock private AttributeDefinitionService definitions;
    @Mock private AttributeDefinitionRepository attributeRepository;

    private CraftDiscoveryService discovery;

    @BeforeEach
    void setUp() {
        discovery = new CraftDiscoveryService(crafts, definitions, 50);
    }

    @Test
    void getFilters_shouldUseCommonAndSelectedCategoryDefinitionsForCraftAndBothLevels() {
        // Arrange
        var attributeService = new AttributeDefinitionService(attributeRepository);
        var discoveryWithDefinitions = new CraftDiscoveryService(crafts, attributeService, 50);
        var craftLevels = List.of(ApplicableLevel.CRAFT, ApplicableLevel.BOTH);
        var common = attribute(1L, AttributeType.TEXT, ApplicableLevel.CRAFT);
        var shared = attribute(2L, AttributeType.CHOICE, ApplicableLevel.BOTH);
        var category = attribute(3L, AttributeType.COLOR, ApplicableLevel.CRAFT);
        when(attributeRepository.findByCommonTrueAndActiveTrueAndApplicableLevelIn(craftLevels))
                .thenReturn(List.of(common, shared));
        when(attributeRepository.findDistinctByCategories_IdAndActiveTrueAndApplicableLevelIn(7L, craftLevels))
                .thenReturn(List.of(shared, category));

        // Act
        var withoutCategory = discoveryWithDefinitions.getFilters(List.of());
        var withCategory = discoveryWithDefinitions.getFilters(CATEGORIES);

        // Assert
        assertEquals(List.of(1L, 2L), filterIds(withoutCategory));
        assertEquals(List.of(1L, 2L, 3L), filterIds(withCategory));
        verify(attributeRepository).findDistinctByCategories_IdAndActiveTrueAndApplicableLevelIn(7L, craftLevels);
        verify(attributeRepository, times(2)).findByCommonTrueAndActiveTrueAndApplicableLevelIn(craftLevels);
        verifyNoMoreInteractions(attributeRepository);
    }

    @Test
    void search_shouldCleanPropertyValuesAndDiscardUnavailableOrNumericTextFilters() {
        // Arrange
        givenCraftDefinitions(attribute(1L, AttributeType.TEXT), attribute(2L, AttributeType.CHOICE),
                attribute(3L, AttributeType.NUMBER));

        // Act
        discovery.search("basket", CATEGORIES, Map.of(
                1L, Arrays.asList(" oak ", "oak", "", null, " ash "),
                2L, List.of(" "),
                3L, List.of("20"),
                99L, List.of("part-only")), null, 2);

        // Assert
        verify(crafts).search("basket", CATEGORIES, Map.of(1L, List.of("oak", "ash")),
                Map.of(), PageRequest.of(2, 12));
    }

    @ParameterizedTest
    @CsvSource({"0,0", "-7,0", "3,3"})
    void search_shouldUseFixedPageSizeAndNormalizeNegativePages(int requestedPage, int expectedPage) {
        // Arrange
        givenCraftDefinitions();

        // Act
        discovery.search(null, CATEGORIES, null, null, requestedPage);

        // Assert
        verify(crafts).search(isNull(), eq(CATEGORIES), eq(Map.of()), eq(Map.of()),
                eq(PageRequest.of(expectedPage, 12)));
    }

    @Test
    void search_shouldPassValidNumericFiltersAndIgnoreMissingValues() {
        // Arrange
        var measured = attribute(1L, AttributeType.NUMBER);
        measured.setSupportedUnits(Set.of(unit(10L, "Centimetre", true)));
        givenCraftDefinitions(measured, attribute(2L, AttributeType.NUMBER), attribute(3L, AttributeType.NUMBER));
        var withUnit = numeric(">=", 10L);
        var withoutUnit = numeric("<", null);

        // Act
        discovery.search("basket", CATEGORIES, null,
                Map.of(1L, withUnit, 2L, withoutUnit, 3L, new NumericPropertyFilter(null, "=", null)), 0);

        // Assert
        verify(crafts).search("basket", CATEGORIES, Map.of(), Map.of(1L, withUnit, 2L, withoutUnit),
                PageRequest.of(0, 12));
    }

    @Test
    void search_shouldRejectNumericFiltersForUnavailableAndNonNumericDefinitions() {
        // Arrange
        givenCraftDefinitions(attribute(1L, AttributeType.TEXT));

        // Act and Assert
        for (long id : List.of(1L, 99L)) {
            assertRejectedNumericFilter(id, numeric("=", null), "Numeric filter is not applicable.");
        }
    }

    @ParameterizedTest
    @ValueSource(strings = {"!=", "contains", ""})
    void search_shouldRejectUnsupportedComparisonOperators(String operator) {
        // Arrange
        givenCraftDefinitions(attribute(1L, AttributeType.NUMBER));

        // Act and Assert
        assertRejectedNumericFilter(1L, numeric(operator, null), "Invalid numeric comparison operator.");
    }

    @Test
    void search_shouldRejectMissingInactiveAndUnknownUnitsForMeasuredProperties() {
        // Arrange
        var measured = attribute(1L, AttributeType.NUMBER);
        measured.setSupportedUnits(Set.of(unit(10L, "Centimetre", true), unit(11L, "Inch", false)));
        givenCraftDefinitions(measured);

        // Act and Assert
        for (Long unitId : Arrays.asList(null, 11L, 99L)) {
            assertRejectedNumericFilter(1L, numeric("=", unitId), "Selected unit is not supported by this property.");
        }
    }

    @Test
    void search_shouldRejectAUnitForUnitlessProperties() {
        // Arrange
        givenCraftDefinitions(attribute(1L, AttributeType.NUMBER));

        // Act and Assert
        assertRejectedNumericFilter(1L, numeric("=", 10L), "This numeric property does not use a unit.");
    }

    @Test
    void getFilters_shouldExposeOnlyActiveUnitsInNameOrder() {
        // Arrange
        var measured = attribute(1L, AttributeType.NUMBER);
        measured.setSupportedUnits(Set.of(unit(10L, "metre", true), unit(11L, "Centimetre", true),
                unit(12L, "Inch", false)));
        givenCraftDefinitions(measured, attribute(2L, AttributeType.NUMBER));

        // Act
        var filters = discovery.getFilters(CATEGORIES);

        // Assert
        assertTrue(filters.getFirst().unitBased());
        assertEquals(List.of(11L, 10L), filters.getFirst().units().stream().map(PropertyFilterResponse.UnitResponse::id).toList());
        assertFalse(filters.getLast().unitBased());
        assertTrue(filters.getLast().units().isEmpty());
    }

    @Test
    void getSuggestions_shouldValidatePropertyAndNormalizePrefix() {
        // Arrange
        givenCraftDefinitions(attribute(1L, AttributeType.TEXT), attribute(2L, AttributeType.NUMBER));
        when(crafts.findSuggestions(1L, "we", 15)).thenReturn(List.of("weaving"));
        when(crafts.findSuggestions(1L, "", 15)).thenReturn(List.of("weaving", "basketry"));

        // Act
        var suggestions = discovery.getSuggestions(1L, CATEGORIES, " we ");
        var defaults = discovery.getSuggestions(1L, CATEGORIES, null);

        // Assert
        assertEquals(List.of("weaving"), suggestions);
        assertEquals(List.of("weaving", "basketry"), defaults);
        assertTrue(discovery.getSuggestions(2L, CATEGORIES, "").isEmpty());
        assertTrue(discovery.getSuggestions(99L, CATEGORIES, "").isEmpty());
        verify(crafts).findSuggestions(1L, "we", 15);
        verify(crafts).findSuggestions(1L, "", 15);
        verifyNoMoreInteractions(crafts);
    }

    @ParameterizedTest
    @CsvSource({"50,50", "0,1", "-10,1"})
    void searchMap_shouldPassValidatedFiltersBoundsAndConfiguredLimit(int configuredLimit, int expectedLimit) {
        // Arrange
        discovery = new CraftDiscoveryService(crafts, definitions, configuredLimit);
        givenCraftDefinitions(attribute(1L, AttributeType.TEXT), attribute(2L, AttributeType.NUMBER));
        var bounds = new MapSearchBounds(-20, 20, 170, -170);
        var comparison = numeric(">", null);
        when(crafts.searchMap("basket", CATEGORIES, Map.of(1L, List.of("oak")), Map.of(2L, comparison),
                bounds, expectedLimit)).thenReturn(new CraftSearchRepository.MapSearchResult(List.of(), 100, true));

        // Act
        CraftMapResponse response = discovery.searchMap("basket", CATEGORIES,
                Map.of(1L, List.of(" oak ", "oak"), 99L, List.of("excluded")),
                Map.of(2L, comparison), bounds);

        // Assert
        assertTrue(bounds.crossesAntimeridian());
        assertEquals(new CraftMapResponse(List.of(), 100, true), response);
    }

    @ParameterizedTest
    @CsvSource({"21,20,0,5", "-91,20,0,5", "0,91,0,5", "0,20,-181,5", "0,20,0,181", "NaN,20,0,5"})
    void mapBounds_shouldRejectInvalidCoordinates(double south, double north, double west, double east) {
        assertThrows(IllegalArgumentException.class, () -> new MapSearchBounds(south, north, west, east));
    }

    private void assertRejectedNumericFilter(long id, NumericPropertyFilter filter, String message) {
        var exception = assertThrows(IllegalArgumentException.class,
                () -> discovery.search(null, CATEGORIES, null, Map.of(id, filter), 0));
        assertEquals(message, exception.getMessage());
        verifyNoInteractions(crafts);
    }

    private void givenCraftDefinitions(AttributeDefinition... attributes) {
        when(definitions.getAttributes(CATEGORIES, ApplicableLevel.CRAFT)).thenReturn(List.of(attributes));
    }

    private static List<Long> filterIds(List<PropertyFilterResponse> filters) {
        return filters.stream().map(PropertyFilterResponse::id).toList();
    }

    private static NumericPropertyFilter numeric(String operator, Long unitId) {
        return new NumericPropertyFilter(BigDecimal.TEN, operator, unitId);
    }

    private static AttributeDefinition attribute(long id, AttributeType type) {
        return attribute(id, type, ApplicableLevel.CRAFT);
    }

    private static AttributeDefinition attribute(long id, AttributeType type, ApplicableLevel level) {
        var definition = new AttributeDefinition();
        definition.setId(id);
        definition.setName("Property " + id);
        definition.setType(type);
        definition.setApplicableLevel(level);
        return definition;
    }

    private static Unit unit(long id, String name, boolean active) {
        var unit = new Unit();
        unit.setId(id);
        unit.setName(name);
        unit.setSymbol(name.substring(0, 1));
        unit.setActive(active);
        return unit;
    }
}
