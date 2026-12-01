
package com.indigenouscraft.repository;

import com.indigenouscraft.entity.CraftAttributeValue;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.util.List;

public interface CraftAttributeValueRepository
        extends JpaRepository<CraftAttributeValue, Long> {

    List<CraftAttributeValue> findByCraft_Id(Long craftId);

    List<CraftAttributeValue> findByCraft_IdAndAttribute_Id(
            Long craftId,
            Long attributeId
    );

    boolean existsByCraft_IdAndOption_Id(
            Long craftId,
            Long optionId
    );

    @Query("""
    SELECT cav
    FROM CraftAttributeValue cav
    LEFT JOIN FETCH cav.attribute
    LEFT JOIN FETCH cav.option
    LEFT JOIN FETCH cav.unit
    WHERE cav.craft.id = :craftId
    ORDER BY cav.attribute.sortOrder, cav.attribute.name, cav.id
    """)
    List<CraftAttributeValue> findAllByCraftIdWithDetails(
            @Param("craftId") Long craftId
    );
}
