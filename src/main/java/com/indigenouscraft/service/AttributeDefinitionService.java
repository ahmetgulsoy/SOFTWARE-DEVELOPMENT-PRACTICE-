
package com.indigenouscraft.service;

import com.indigenouscraft.entity.AttributeDefinition;
import com.indigenouscraft.enums.ApplicableLevel;
import com.indigenouscraft.repository.AttributeDefinitionRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Service
public class AttributeDefinitionService {

    private final AttributeDefinitionRepository attributeDefinitionRepository;

    public AttributeDefinitionService(
            AttributeDefinitionRepository attributeDefinitionRepository) {
        this.attributeDefinitionRepository = attributeDefinitionRepository;
    }

    @Transactional(readOnly = true)
    public List<AttributeDefinition> getAttributes(
            List<Long> categoryIds,
            ApplicableLevel level) {

        Collection<ApplicableLevel> applicableLevels;

        if (level == ApplicableLevel.CRAFT) {
            applicableLevels = List.of(
                    ApplicableLevel.CRAFT,
                    ApplicableLevel.BOTH
            );
        } else if (level == ApplicableLevel.PART) {
            applicableLevels = List.of(
                    ApplicableLevel.PART,
                    ApplicableLevel.BOTH
            );
        } else {
            throw new IllegalArgumentException(
                    "Invalid applicable level: " + level
            );
        }

        Map<Long, AttributeDefinition> attributes = new LinkedHashMap<>();

        List<AttributeDefinition> commonAttributes =
                attributeDefinitionRepository
                        .findByCommonTrueAndActiveTrueAndApplicableLevelIn(
                                applicableLevels
                        );

        for (AttributeDefinition attribute : commonAttributes) {
            attributes.put(attribute.getId(), attribute);
        }

        if (categoryIds != null && !categoryIds.isEmpty()) {
            for (Long categoryId : categoryIds) {

                List<AttributeDefinition> categoryAttributes =
                        attributeDefinitionRepository
                                .findDistinctByCategories_IdAndActiveTrueAndApplicableLevelIn(
                                        categoryId,
                                        applicableLevels
                                );

                for (AttributeDefinition attribute : categoryAttributes) {
                    attributes.put(attribute.getId(), attribute);
                }
            }
        }

        return attributes.values().stream()
                .sorted(java.util.Comparator
                        .comparing(AttributeDefinition::getSortOrder,
                                java.util.Comparator.nullsLast(Integer::compareTo))
                        .thenComparing(AttributeDefinition::getId,
                                java.util.Comparator.nullsLast(Long::compareTo)))
                .toList();
    }
}
