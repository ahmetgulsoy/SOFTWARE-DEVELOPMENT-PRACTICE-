package com.indigenouscraft.repository;

import com.indigenouscraft.entity.LoginEvent;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.time.Instant;

public interface LoginEventRepository extends JpaRepository<LoginEvent, Long> {
    @Query("""
            SELECT COUNT(DISTINCT e.user.id) FROM LoginEvent e
            WHERE e.loggedInAt >= :start AND e.loggedInAt < :end
            """)
    long countDistinctUsers(Instant start, Instant end);
}
