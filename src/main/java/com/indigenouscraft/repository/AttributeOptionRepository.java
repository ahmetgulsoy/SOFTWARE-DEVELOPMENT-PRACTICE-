
package com.indigenouscraft.repository;

import com.indigenouscraft.entity.AttributeOption;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface AttributeOptionRepository
        extends JpaRepository<AttributeOption, Long> {

    List<AttributeOption> findByAttribute_IdAndActiveTrue(Long attributeId);

    boolean existsByAttribute_IdAndValueIgnoreCase(
            Long attributeId,
            String value
    );
}
