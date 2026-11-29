package com.indigenouscraft.repository;

import com.indigenouscraft.entity.CraftPart;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface CraftPartRepository extends JpaRepository<CraftPart, Long> {

    List<CraftPart> findByCraft_IdOrderBySortOrderAsc(Long craftId);

}