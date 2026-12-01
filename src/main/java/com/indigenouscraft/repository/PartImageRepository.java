package com.indigenouscraft.repository;

import com.indigenouscraft.entity.PartImage;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface PartImageRepository extends JpaRepository<PartImage, Long> {

    List<PartImage> findByCraftPart_IdOrderByPositionAsc(Long partId);

    Optional<PartImage> findByIdAndCraftPart_Id(Long imageId, Long partId);

    long countByCraftPart_Id(Long partId);
}
