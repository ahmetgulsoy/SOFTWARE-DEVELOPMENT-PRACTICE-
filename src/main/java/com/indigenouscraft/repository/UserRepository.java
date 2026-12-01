package com.indigenouscraft.repository;

import com.indigenouscraft.entity.User;
import com.indigenouscraft.enums.UserRole;
import com.indigenouscraft.enums.UserStatus;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;

import java.util.Optional;
import java.util.List;

public interface UserRepository extends JpaRepository<User, Long> {

    Optional<User> findByEmail(String email);

    boolean existsByEmail(String email);

    @Query("SELECT u.role FROM User u WHERE u.email = :email AND u.status = :status")
    Optional<UserRole> findRoleByEmailAndStatus(String email, UserStatus status);

    Optional<PublicAccount> findProjectedById(Long id);

    @Query("SELECT u.id FROM User u WHERE u.email = :email AND u.status = :status")
    Optional<Long> findIdByEmailAndStatus(String email, UserStatus status);

    @Lock(LockModeType.PESSIMISTIC_READ)
    List<User> findByIdInOrderByIdAsc(List<Long> ids);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    Optional<User> findForUpdateById(Long id);

    interface PublicAccount {
        Long getId();
        String getName();
        String getSurname();
        UserStatus getStatus();
    }
}
