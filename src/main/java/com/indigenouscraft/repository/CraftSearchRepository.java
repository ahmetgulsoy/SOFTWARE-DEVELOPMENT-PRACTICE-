package com.indigenouscraft.repository;

import com.indigenouscraft.dto.CraftCardResponse;
import com.indigenouscraft.dto.CraftMapMarkerResponse;
import com.indigenouscraft.dto.MapSearchBounds;
import com.indigenouscraft.dto.NumericPropertyFilter;
import com.indigenouscraft.enums.NumericComparisonOperator;
import jakarta.persistence.EntityManager;
import jakarta.persistence.Query;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Repository;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

@Repository
public class CraftSearchRepository {

    private final EntityManager entityManager;

    public CraftSearchRepository(EntityManager entityManager) {
        this.entityManager = entityManager;
    }

    public Page<CraftCardResponse> search(
            String searchText,
            List<Long> categoryIds,
            Map<Long, List<String>> propertyValues,
            Map<Long, NumericPropertyFilter> numericFilters,
            Pageable pageable) {

        return findCards(buildWhereClause(searchText, categoryIds, propertyValues, numericFilters), pageable);
    }

    public Page<CraftCardResponse> findPublishedBy(Long userId, Pageable pageable) {
        return findCards(new QueryParts("c.status = 'ACTIVE' AND c.user_id = :userId",
                Map.of("userId", userId)), pageable);
    }

    private Page<CraftCardResponse> findCards(QueryParts queryParts, Pageable pageable) {
        String select = """
                SELECT c.id, c.title,
                       (SELECT ci.image_url FROM craft_image ci
                        WHERE ci.craft_id = c.id
                        ORDER BY ci.position ASC, ci.id ASC
                        LIMIT 1) AS image_url
                FROM craft c
                """;
        Query dataQuery = entityManager.createNativeQuery(
                select + " WHERE " + queryParts.whereClause()
                        + " ORDER BY c.created_at DESC, c.id DESC");
        bind(dataQuery, queryParts.parameters());
        dataQuery.setFirstResult(Math.toIntExact(pageable.getOffset()));
        dataQuery.setMaxResults(pageable.getPageSize());

        @SuppressWarnings("unchecked")
        List<Object[]> rows = dataQuery.getResultList();
        List<CraftCardResponse> content = rows.stream()
                .map(row -> new CraftCardResponse(
                        ((Number) row[0]).longValue(),
                        (String) row[1],
                        (String) row[2]))
                .toList();

        Query countQuery = entityManager.createNativeQuery(
                "SELECT COUNT(*) FROM craft c WHERE " + queryParts.whereClause());
        bind(countQuery, queryParts.parameters());
        long total = ((Number) countQuery.getSingleResult()).longValue();

        return new PageImpl<>(content, pageable, total);
    }

    public List<String> findSuggestions(Long attributeId, String prefix, int limit) {
        String sql = """
                SELECT value FROM (
                    SELECT ao.value AS value
                    FROM attribute_option ao
                    JOIN attribute_definition ad ON ad.id = ao.attribute_id
                    WHERE ao.attribute_id = :attributeId
                      AND ao.is_active = TRUE AND ad.is_active = TRUE
                      AND lower(ao.value) LIKE :prefix ESCAPE '!'
                    UNION
                    SELECT cav.value_text AS value
                    FROM craft_attribute_value cav
                    JOIN craft c ON c.id = cav.craft_id
                    WHERE cav.attribute_id = :attributeId AND c.status = 'ACTIVE'
                      AND cav.value_text IS NOT NULL
                      AND lower(cav.value_text) LIKE :prefix ESCAPE '!'
                    UNION
                    SELECT CAST(cav.value_number AS TEXT) AS value
                    FROM craft_attribute_value cav
                    JOIN craft c ON c.id = cav.craft_id
                    WHERE cav.attribute_id = :attributeId AND c.status = 'ACTIVE'
                      AND cav.value_number IS NOT NULL
                      AND lower(CAST(cav.value_number AS TEXT)) LIKE :prefix ESCAPE '!'
                    UNION
                    SELECT cav.value_hex AS value
                    FROM craft_attribute_value cav
                    JOIN craft c ON c.id = cav.craft_id
                    WHERE cav.attribute_id = :attributeId AND c.status = 'ACTIVE'
                      AND cav.value_hex IS NOT NULL
                      AND lower(cav.value_hex) LIKE :prefix ESCAPE '!'
                ) suggestions
                ORDER BY lower(value), value
                LIMIT :limit
                """;
        @SuppressWarnings("unchecked")
        List<String> values = entityManager.createNativeQuery(sql)
                .setParameter("attributeId", attributeId)
                .setParameter("prefix", escapeLike(prefix.toLowerCase(Locale.ROOT)) + "%")
                .setParameter("limit", limit)
                .getResultList();
        return values;
    }

    public MapSearchResult searchMap(String searchText, List<Long> categoryIds,
                                     Map<Long, List<String>> propertyValues,
                                     Map<Long, NumericPropertyFilter> numericFilters,
                                     MapSearchBounds bounds, int limit) {
        QueryParts queryParts = buildWhereClause(searchText, categoryIds, propertyValues, numericFilters);
        List<String> predicates = new ArrayList<>();
        predicates.add(queryParts.whereClause());
        predicates.add("c.latitude IS NOT NULL AND c.longitude IS NOT NULL");
        predicates.add("c.latitude BETWEEN :south AND :north");
        if (bounds.crossesAntimeridian()) {
            predicates.add("(c.longitude >= :west OR c.longitude <= :east)");
        } else {
            predicates.add("c.longitude BETWEEN :west AND :east");
        }
        Map<String, Object> parameters = new java.util.LinkedHashMap<>(queryParts.parameters());
        parameters.put("south", bounds.south());
        parameters.put("north", bounds.north());
        parameters.put("west", bounds.west());
        parameters.put("east", bounds.east());
        String where = String.join(" AND ", predicates);

        Query countQuery = entityManager.createNativeQuery("SELECT COUNT(*) FROM craft c WHERE " + where);
        bind(countQuery, parameters);
        long total = ((Number) countQuery.getSingleResult()).longValue();
        if (total > limit) return new MapSearchResult(List.of(), total, true);

        String select = """
                SELECT c.id, c.title,
                       (SELECT ci.image_url FROM craft_image ci
                        WHERE ci.craft_id = c.id
                        ORDER BY ci.position ASC, ci.id ASC LIMIT 1),
                       c.latitude, c.longitude
                FROM craft c WHERE %s
                ORDER BY c.id
                """.formatted(where);
        Query dataQuery = entityManager.createNativeQuery(select);
        bind(dataQuery, parameters);
        @SuppressWarnings("unchecked")
        List<Object[]> rows = dataQuery.setMaxResults(limit + 1).getResultList();
        List<CraftMapMarkerResponse> markers = rows.stream()
                .map(row -> new CraftMapMarkerResponse(((Number) row[0]).longValue(),
                        (String) row[1], (String) row[2],
                        ((Number) row[3]).doubleValue(), ((Number) row[4]).doubleValue()))
                .toList();
        return markers.size() > limit
                ? new MapSearchResult(List.of(), total, true)
                : new MapSearchResult(markers, total, false);
    }

    public record MapSearchResult(List<CraftMapMarkerResponse> markers, long totalCount,
                                  boolean limitExceeded) {}

    private QueryParts buildWhereClause(
            String searchText,
            List<Long> categoryIds,
            Map<Long, List<String>> propertyValues,
            Map<Long, NumericPropertyFilter> numericFilters) {
        List<String> predicates = new ArrayList<>();
        Map<String, Object> parameters = new java.util.LinkedHashMap<>();
        predicates.add("c.status = 'ACTIVE'");

        if (searchText != null && !searchText.isBlank()) {
            String pattern = "%" + escapeLike(searchText.trim().toLowerCase(Locale.ROOT)) + "%";
            parameters.put("searchText", pattern);
            predicates.add("""
                    (
                        lower(c.title) LIKE :searchText ESCAPE '!'
                        OR lower(c.description) LIKE :searchText ESCAPE '!'
                        OR EXISTS (
                            SELECT 1 FROM backstory b
                            WHERE b.craft_id = c.id
                              AND lower(b.content) LIKE :searchText ESCAPE '!'
                        )
                        OR EXISTS (
                            SELECT 1 FROM craft_category cc
                            JOIN category cat ON cat.id = cc.category_id
                            WHERE cc.craft_id = c.id
                              AND lower(cat.name) LIKE :searchText ESCAPE '!'
                        )
                        OR EXISTS (
                            SELECT 1 FROM craft_attribute_value cav
                            LEFT JOIN attribute_option ao ON ao.id = cav.option_id
                            WHERE cav.craft_id = c.id AND (
                                lower(COALESCE(cav.value_text, '')) LIKE :searchText ESCAPE '!'
                                OR lower(COALESCE(CAST(cav.value_number AS TEXT), '')) LIKE :searchText ESCAPE '!'
                                OR lower(COALESCE(cav.value_hex, '')) LIKE :searchText ESCAPE '!'
                                OR lower(COALESCE(ao.value, '')) LIKE :searchText ESCAPE '!'
                            )
                        )
                    )
                    """);
        }

        if (categoryIds != null && !categoryIds.isEmpty()) {
            predicates.add("EXISTS (SELECT 1 FROM craft_category cc "
                    + "WHERE cc.craft_id = c.id AND cc.category_id IN (:categoryIds))");
            parameters.put("categoryIds", categoryIds);
        }

        int groupIndex = 0;
        for (Map.Entry<Long, List<String>> group : propertyValues.entrySet()) {
            Set<String> values = new LinkedHashSet<>();
            group.getValue().stream()
                    .filter(value -> value != null && !value.isBlank())
                    .map(value -> value.trim().toLowerCase(Locale.ROOT))
                    .forEach(values::add);
            if (values.isEmpty()) continue;

            String parameterName = "propertyValues" + groupIndex++;
            predicates.add("EXISTS (SELECT 1 FROM craft_attribute_value cav "
                    + "LEFT JOIN attribute_option ao ON ao.id = cav.option_id "
                    + "WHERE cav.craft_id = c.id AND cav.attribute_id = :attributeId"
                    + groupIndex + " AND ("
                    + "lower(COALESCE(cav.value_text, '')) IN (:" + parameterName + ") OR "
                    + "lower(COALESCE(CAST(cav.value_number AS TEXT), '')) IN (:" + parameterName + ") OR "
                    + "lower(COALESCE(cav.value_hex, '')) IN (:" + parameterName + ") OR "
                    + "lower(COALESCE(ao.value, '')) IN (:" + parameterName + "))) ");
            parameters.put("attributeId" + groupIndex, group.getKey());
            parameters.put(parameterName, values);
        }

        int numericIndex = 0;
        for (Map.Entry<Long, NumericPropertyFilter> entry : numericFilters.entrySet()) {
            NumericPropertyFilter filter = entry.getValue();
            NumericComparisonOperator operator = NumericComparisonOperator.fromToken(filter.operator());
            String attributeParameter = "numericAttribute" + numericIndex;
            String valueParameter = "numericValue" + numericIndex;
            String unitParameter = "numericUnit" + numericIndex;
            String unitPredicate = filter.unitId() == null
                    ? "cav.unit_id IS NULL"
                    : "cav.unit_id = :" + unitParameter;
            predicates.add("EXISTS (SELECT 1 FROM craft_attribute_value cav "
                    + "WHERE cav.craft_id = c.id AND cav.attribute_id = :" + attributeParameter
                    + " AND cav.value_number " + operator.sqlToken() + " :" + valueParameter
                    + " AND " + unitPredicate + ")");
            parameters.put(attributeParameter, entry.getKey());
            parameters.put(valueParameter, filter.value());
            if (filter.unitId() != null) parameters.put(unitParameter, filter.unitId());
            numericIndex++;
        }

        return new QueryParts(String.join(" AND ", predicates), parameters);
    }

    private void bind(Query query, Map<String, Object> parameters) {
        parameters.forEach(query::setParameter);
    }

    private String escapeLike(String value) {
        return value.replace("!", "!!").replace("%", "!%").replace("_", "!_");
    }

    private record QueryParts(String whereClause, Map<String, Object> parameters) {
    }
}
