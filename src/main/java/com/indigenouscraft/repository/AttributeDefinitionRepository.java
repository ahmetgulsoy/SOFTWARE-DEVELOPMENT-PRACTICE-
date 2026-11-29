
package com.indigenouscraft.repository;

import com.indigenouscraft.entity.AttributeDefinition;
import com.indigenouscraft.enums.ApplicableLevel;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Collection;
import java.util.List;

public interface AttributeDefinitionRepository
        extends JpaRepository<AttributeDefinition, Long> {

    List<AttributeDefinition> findByCommonTrueAndActiveTrueAndApplicableLevelIn(
            Collection<ApplicableLevel> applicableLevels
    );

    List<AttributeDefinition> findDistinctByCategories_IdAndActiveTrueAndApplicableLevelIn(
            Long categoryId,
            Collection<ApplicableLevel> applicableLevels
    );

}
