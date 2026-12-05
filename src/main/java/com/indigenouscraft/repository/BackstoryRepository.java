package com.indigenouscraft.repository;

import com.indigenouscraft.entity.Backstory;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;

import java.util.List;
import java.util.Optional;

public interface BackstoryRepository extends JpaRepository<Backstory, Long> {

    @EntityGraph(attributePaths = "author")
    List<Backstory> findAllByCraftIdOrderByCreatedAtDescIdDesc(Long craftId);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    Optional<Backstory> findByIdAndCraftId(Long id, Long craftId);
}
