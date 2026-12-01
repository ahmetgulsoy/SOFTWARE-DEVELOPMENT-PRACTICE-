package com.indigenouscraft.repository;

import com.indigenouscraft.entity.CraftPart;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface CraftPartRepository extends JpaRepository<CraftPart, Long> {

    List<CraftPart> findByCraft_IdOrderBySortOrderAsc(Long craftId);

    Optional<CraftPart> findByIdAndCraft_User_Id(Long partId, Long userId);

}
