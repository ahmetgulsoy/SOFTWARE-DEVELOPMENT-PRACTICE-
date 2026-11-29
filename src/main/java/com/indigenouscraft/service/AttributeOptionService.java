
package com.indigenouscraft.service;

import com.indigenouscraft.entity.AttributeOption;
import com.indigenouscraft.repository.AttributeOptionRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class AttributeOptionService {

    private final AttributeOptionRepository attributeOptionRepository;

    public AttributeOptionService(
            AttributeOptionRepository attributeOptionRepository) {
        this.attributeOptionRepository = attributeOptionRepository;
    }

    @Transactional(readOnly = true)
    public List<AttributeOption> getActiveOptions(Long attributeId) {
        return attributeOptionRepository
                .findByAttribute_IdAndActiveTrue(attributeId);
    }
}
