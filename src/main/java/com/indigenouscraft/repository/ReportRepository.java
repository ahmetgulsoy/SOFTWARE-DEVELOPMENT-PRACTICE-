package com.indigenouscraft.repository;

import com.indigenouscraft.entity.Report;
import com.indigenouscraft.enums.ReportTargetType;
import com.indigenouscraft.enums.ReviewStatus;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;

import java.util.List;
import java.util.Optional;

public interface ReportRepository extends JpaRepository<Report, Long> {
    long countByStatus(ReviewStatus status);

    @Modifying
    @Query(value = """
            INSERT INTO report (reporter_id, target_type, target_id, reason, description)
            VALUES (:reporterId, :targetType, :targetId, :reason, :description)
            ON CONFLICT (reporter_id, target_type, target_id) WHERE status = 'PENDING' DO NOTHING
            """, nativeQuery = true)
    int insertPending(Long reporterId, String targetType, Long targetId, String reason, String description);

    @EntityGraph(attributePaths = {"reporter", "decidedBy"})
    @Query("""
            SELECT r FROM Report r WHERE (:target IS NULL OR r.targetType = :target)
              AND (:status IS NULL OR r.status = :status) ORDER BY r.createdAt DESC, r.id DESC
            """)
    List<Report> findForReview(ReportTargetType target, ReviewStatus status);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT r FROM Report r WHERE r.id = :id")
    Optional<Report> findForDecision(Long id);
}
