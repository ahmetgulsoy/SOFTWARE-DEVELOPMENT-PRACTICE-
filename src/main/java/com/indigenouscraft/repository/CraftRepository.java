
package com.indigenouscraft.repository;

import com.indigenouscraft.entity.Craft;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;
import java.time.LocalDateTime;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface CraftRepository extends JpaRepository<Craft, Long> {

    List<Craft> findAllByUser_Id(Long userId);

    long countByCreatedAtGreaterThanEqualAndCreatedAtLessThan(LocalDateTime start, LocalDateTime end);

    Optional<Craft> findByIdAndUser_Id(Long craftId, Long userId);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT c FROM Craft c WHERE c.id = :id")
    Optional<Craft> findForStatusUpdate(Long id);

    @Query("SELECT c FROM Craft c JOIN FETCH c.user WHERE c.id = :id")
    Optional<Craft> findWithOwner(Long id);

    @Query("SELECT c FROM Craft c WHERE c.status = com.indigenouscraft.enums.CraftStatus.ACTIVE ORDER BY c.createdAt DESC")
    List<Craft> findAllActive();

    @Query("SELECT c FROM Craft c JOIN FETCH c.user WHERE c.id = :id AND c.status = com.indigenouscraft.enums.CraftStatus.ACTIVE")
    Optional<Craft> findActiveById(@Param("id") Long id);
}
