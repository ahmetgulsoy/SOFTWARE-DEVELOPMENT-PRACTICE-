package com.indigenouscraft.controller;

import com.indigenouscraft.dto.PropertyFilterResponse;
import com.indigenouscraft.dto.CraftCardResponse;
import com.indigenouscraft.dto.CraftMapResponse;
import com.indigenouscraft.dto.GeocodingResult;
import com.indigenouscraft.dto.MapSearchBounds;
import com.indigenouscraft.dto.NumericPropertyFilter;
import com.indigenouscraft.service.LocationGeocodingService;
import com.indigenouscraft.service.CategoryService;
import com.indigenouscraft.service.CraftDiscoveryService;
import org.springframework.data.domain.Page;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.util.MultiValueMap;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseBody;
import org.springframework.beans.factory.annotation.Value;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.math.BigDecimal;

@Controller
public class DiscoveryController {

    private static final Pattern PROPERTY_PARAMETER = Pattern.compile("pv\\.(\\d+)");
    private static final Pattern NUMERIC_PARAMETER = Pattern.compile("pn\\.(\\d+)");

    private final CraftDiscoveryService craftDiscoveryService;
    private final CategoryService categoryService;
    private final LocationGeocodingService geocodingService;
    private final String mapTileUrl;
    private final String mapTileAttribution;

    public DiscoveryController(CraftDiscoveryService craftDiscoveryService,
                               CategoryService categoryService,
                               LocationGeocodingService geocodingService,
                               @Value("${map.tiles.url:https://tile.openstreetmap.org/{z}/{x}/{y}.png}") String mapTileUrl,
                               @Value("${map.tiles.attribution:© OpenStreetMap contributors}") String mapTileAttribution) {
        this.craftDiscoveryService = craftDiscoveryService;
        this.categoryService = categoryService;
        this.geocodingService = geocodingService;
        this.mapTileUrl = mapTileUrl;
        this.mapTileAttribution = mapTileAttribution;
    }

    @GetMapping("/discovery")
    public String discovery(@RequestParam(required = false) String q,
                            @RequestParam(required = false) List<Long> categoryIds,
                            @RequestParam(defaultValue = "0") int page,
                            @RequestParam(defaultValue = "grid") String view,
                            @RequestParam MultiValueMap<String, String> parameters,
                            Model model) {
        List<Long> selectedCategories = categoryIds == null ? List.of() : categoryIds;
        Map<Long, List<String>> propertyValues = parsePropertyValues(parameters);
        Map<Long, NumericPropertyFilter> numericFilters = parseNumericFilters(parameters);
        String selectedView = "map".equalsIgnoreCase(view) ? "map" : "grid";
        Page<CraftCardResponse> craftPage;
        try {
            craftPage = craftDiscoveryService.search(q, selectedCategories,
                    propertyValues, numericFilters, selectedView.equals("grid") ? page : 0);
        } catch (IllegalArgumentException exception) {
            throw new org.springframework.web.server.ResponseStatusException(
                    org.springframework.http.HttpStatus.BAD_REQUEST, exception.getMessage());
        }

        model.addAttribute("q", q == null ? "" : q);
        model.addAttribute("categories", categoryService.getAllCategories());
        model.addAttribute("selectedCategoryIds", selectedCategories);
        model.addAttribute("filterProperties", craftDiscoveryService.getFilters(selectedCategories));
        model.addAttribute("craftPage", craftPage);
        model.addAttribute("currentPage", craftPage.getNumber());
        model.addAttribute("totalPages", craftPage.getTotalPages());
        model.addAttribute("view", selectedView);
        model.addAttribute("mapTileUrl", mapTileUrl);
        model.addAttribute("mapTileAttribution", mapTileAttribution);
        return "discovery";
    }

    @GetMapping("/discovery/map/crafts")
    @ResponseBody
    public CraftMapResponse mapCrafts(@RequestParam double south,
                                      @RequestParam double north,
                                      @RequestParam double west,
                                      @RequestParam double east,
                                      @RequestParam(required = false) String q,
                                      @RequestParam(required = false) List<Long> categoryIds,
                                      @RequestParam MultiValueMap<String, String> parameters) {
        Map<Long, List<String>> propertyValues = parsePropertyValues(parameters);
        try {
            return craftDiscoveryService.searchMap(q,
                    categoryIds == null ? List.of() : categoryIds,
                    propertyValues, parseNumericFilters(parameters),
                    new MapSearchBounds(south, north, west, east));
        } catch (IllegalArgumentException exception) {
            throw new org.springframework.web.server.ResponseStatusException(
                    org.springframework.http.HttpStatus.BAD_REQUEST, exception.getMessage());
        }
    }

    private Map<Long, NumericPropertyFilter> parseNumericFilters(
            MultiValueMap<String, String> parameters) {
        Map<Long, NumericPropertyFilter> filters = new LinkedHashMap<>();
        parameters.forEach((name, rawValues) -> {
            Matcher matcher = NUMERIC_PARAMETER.matcher(name);
            if (!matcher.matches()) return;
            Long attributeId;
            try {
                attributeId = Long.valueOf(matcher.group(1));
            } catch (NumberFormatException exception) {
                throw badNumericFilter();
            }
            String raw = rawValues == null || rawValues.isEmpty() ? "" : rawValues.getFirst();
            if (raw == null || raw.isBlank()) return;
            if (rawValues.size() != 1 || raw.length() > 64) {
                throw badNumericFilter();
            }
            try {
                BigDecimal value = new BigDecimal(raw.trim());
                List<String> operators = parameters.get("po." + attributeId);
                if (operators != null && operators.size() > 1) throw badNumericFilter();
                String operator = operators == null || operators.isEmpty() ? null : operators.getFirst();
                if (operator == null || operator.isBlank()) operator = "=";
                List<String> unitValues = parameters.get("pu." + attributeId);
                if (unitValues != null && unitValues.size() > 1) throw badNumericFilter();
                String rawUnit = unitValues == null || unitValues.isEmpty() ? null : unitValues.getFirst();
                Long unitId = rawUnit == null || rawUnit.isBlank() ? null : Long.valueOf(rawUnit);
                filters.put(attributeId, new NumericPropertyFilter(value, operator, unitId));
            } catch (NumberFormatException exception) {
                throw badNumericFilter();
            }
        });
        return filters;
    }

    private org.springframework.web.server.ResponseStatusException badNumericFilter() {
        return new org.springframework.web.server.ResponseStatusException(
                org.springframework.http.HttpStatus.BAD_REQUEST, "Invalid numeric property filter.");
    }

    @GetMapping("/discovery/map/geocode")
    @ResponseBody
    public GeocodingResult geocode(@RequestParam String q) {
        return geocodingService.geocode(q)
                .orElseThrow(() -> new org.springframework.web.server.ResponseStatusException(
                        org.springframework.http.HttpStatus.NOT_FOUND, "Location not found."));
    }

    @GetMapping("/discovery/map/geocode/options")
    @ResponseBody
    public List<GeocodingResult> geocodeOptions(@RequestParam String q) {
        return geocodingService.geocodeOptions(q);
    }

    @GetMapping("/discovery/filters")
    @ResponseBody
    public List<PropertyFilterResponse> filters(
            @RequestParam(required = false) List<Long> categoryIds) {
        return craftDiscoveryService.getFilters(categoryIds);
    }

    @GetMapping("/discovery/suggestions")
    @ResponseBody
    public List<String> suggestions(
            @RequestParam Long attributeId,
            @RequestParam(required = false) List<Long> categoryIds,
            @RequestParam(defaultValue = "") String q) {
        return craftDiscoveryService.getSuggestions(attributeId, categoryIds, q);
    }

    private Map<Long, List<String>> parsePropertyValues(
            MultiValueMap<String, String> parameters) {
        Map<Long, List<String>> values = new LinkedHashMap<>();
        parameters.forEach((name, selectedValues) -> {
            Matcher matcher = PROPERTY_PARAMETER.matcher(name);
            if (matcher.matches()) {
                Long attributeId = Long.valueOf(matcher.group(1));
                values.computeIfAbsent(attributeId, ignored -> new ArrayList<>())
                        .addAll(selectedValues);
            }
        });
        return values;
    }
}
