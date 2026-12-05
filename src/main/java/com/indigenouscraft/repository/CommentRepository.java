package com.indigenouscraft.repository;

import com.indigenouscraft.entity.CraftComment;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;

import java.util.List;
import java.util.Optional;

public interface CommentRepository extends JpaRepository<CraftComment, Long> {
    @EntityGraph(attributePaths = "author")
    List<CraftComment> findByCraftIdAndDeletedAtIsNullOrderByCreatedAtDescIdDesc(Long craftId);

    @EntityGraph(attributePaths = "author")
    List<CraftComment> findByCraftIdOrderByCreatedAtDescIdDesc(Long craftId);

    Optional<CraftComment> findByIdAndCraftIdAndDeletedAtIsNull(Long id, Long craftId);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT c FROM CraftComment c WHERE c.id = :id AND c.craft.id = :craftId")
    Optional<CraftComment> findForUpdate(Long craftId, Long id);
}
