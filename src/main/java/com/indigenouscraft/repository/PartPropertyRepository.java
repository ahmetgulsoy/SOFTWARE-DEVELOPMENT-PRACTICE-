package com.indigenouscraft.repository;

import com.indigenouscraft.entity.PartProperty;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface PartPropertyRepository extends JpaRepository<PartProperty, Long> {

    void deleteByCraftPart_Id(Long partId);

    @Query("""
            SELECT property
            FROM PartProperty property
            JOIN FETCH property.craftPart part
            JOIN FETCH property.attribute attribute
            LEFT JOIN FETCH property.option
            LEFT JOIN FETCH property.unit
            WHERE part.craft.id = :craftId
              AND attribute.applicableLevel IN (
                  com.indigenouscraft.enums.ApplicableLevel.PART,
                  com.indigenouscraft.enums.ApplicableLevel.BOTH)
            ORDER BY part.sortOrder, attribute.sortOrder, attribute.name, property.id
            """)
    List<PartProperty> findAllByCraftIdWithDetails(@Param("craftId") Long craftId);

    @Query("""
            SELECT property
            FROM PartProperty property
            LEFT JOIN FETCH property.attribute
            LEFT JOIN FETCH property.option
            LEFT JOIN FETCH property.unit
            WHERE property.craftPart.id = :partId
            ORDER BY property.attribute.sortOrder, property.attribute.name, property.id
            """)
    List<PartProperty> findAllByPartIdWithDetails(@Param("partId") Long partId);
}
