
package com.indigenouscraft.repository;

import com.indigenouscraft.entity.Unit;
import com.indigenouscraft.enums.UnitGroup;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface UnitRepository extends JpaRepository<Unit, Long> {

    List<Unit> findByUnitGroupAndActiveTrue(UnitGroup unitGroup);

    List<Unit> findByActiveTrue();
}
