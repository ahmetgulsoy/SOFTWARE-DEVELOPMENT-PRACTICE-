
package com.indigenouscraft.service;

import com.indigenouscraft.entity.AttributeDefinition;
import com.indigenouscraft.entity.Unit;
import com.indigenouscraft.repository.AttributeDefinitionRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class UnitService {

    private final AttributeDefinitionRepository attributeDefinitionRepository;

    public UnitService(
            AttributeDefinitionRepository attributeDefinitionRepository) {
        this.attributeDefinitionRepository = attributeDefinitionRepository;
    }

    @Transactional(readOnly = true)
    public List<Unit> getSupportedUnits(Long attributeId) {

        AttributeDefinition attribute = attributeDefinitionRepository
                .findById(attributeId)
                .orElseThrow(() ->
                        new IllegalArgumentException("Attribute not found"));

        return attribute.getSupportedUnits()
                .stream()
                .filter(Unit::isActive)
                .toList();
    }
}
