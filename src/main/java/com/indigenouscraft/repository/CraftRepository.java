
package com.indigenouscraft.repository;

import com.indigenouscraft.entity.Craft;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface CraftRepository extends JpaRepository<Craft, Long> {

    List<Craft> findAllByUser_Id(Long userId);

    Optional<Craft> findByIdAndUser_Id(Long craftId, Long userId);

    @Query("SELECT c FROM Craft c WHERE c.isActive = true ORDER BY c.createdAt DESC")
    List<Craft> findAllActive();

    @Query("SELECT c FROM Craft c JOIN FETCH c.user WHERE c.id = :id AND c.isActive = true")
    Optional<Craft> findActiveById(@Param("id") Long id);
}
