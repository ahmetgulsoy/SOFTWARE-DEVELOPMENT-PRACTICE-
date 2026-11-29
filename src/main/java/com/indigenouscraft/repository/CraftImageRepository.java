package com.indigenouscraft.repository;

import com.indigenouscraft.entity.CraftImage;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface CraftImageRepository extends JpaRepository<CraftImage, Long> {

    List<CraftImage> findByCraftIdOrderByPositionAsc(Long craftId);

    long countByCraftId(Long craftId);
}