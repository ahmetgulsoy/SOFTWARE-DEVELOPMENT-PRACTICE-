package com.indigenouscraft.repository;

import com.indigenouscraft.entity.MetadataRequest;
import com.indigenouscraft.enums.ReviewStatus;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;

import java.util.List;
import java.util.Optional;

public interface MetadataRequestRepository extends JpaRepository<MetadataRequest, Long> {
    @EntityGraph(attributePaths = {"requester", "decidedBy"})
    List<MetadataRequest> findAllByOrderByCreatedAtDescIdDesc();

    @EntityGraph(attributePaths = {"requester", "decidedBy"})
    List<MetadataRequest> findByStatusOrderByCreatedAtDescIdDesc(ReviewStatus status);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT request FROM MetadataRequest request WHERE request.id = :id")
    Optional<MetadataRequest> findForDecision(Long id);
}
