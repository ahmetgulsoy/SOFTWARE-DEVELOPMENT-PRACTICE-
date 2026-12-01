package com.indigenouscraft.repository;

import com.indigenouscraft.entity.Follow;
import com.indigenouscraft.entity.FollowId;
import com.indigenouscraft.enums.UserStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;

public interface FollowRepository extends JpaRepository<Follow, FollowId> {

    String FOLLOWERS = " FROM Follow f JOIN f.follower u WHERE f.id.followedId = :id AND u.status = :status";
    String FOLLOWING = " FROM Follow f JOIN f.followed u WHERE f.id.followerId = :id AND u.status = :status";
    String ACCOUNT = "SELECT u.id AS id, u.name AS name, u.surname AS surname, u.status AS status";
    String RECENT_FIRST = " ORDER BY f.createdAt DESC, u.id DESC";

    @Query("SELECT COUNT(f)" + FOLLOWERS)
    long countFollowers(Long id, UserStatus status);

    @Query("SELECT COUNT(f)" + FOLLOWING)
    long countFollowing(Long id, UserStatus status);

    @Query(value = ACCOUNT + FOLLOWERS + RECENT_FIRST, countQuery = "SELECT COUNT(f)" + FOLLOWERS)
    Page<UserRepository.PublicAccount> findFollowers(Long id, UserStatus status, Pageable pageable);

    @Query(value = ACCOUNT + FOLLOWING + RECENT_FIRST, countQuery = "SELECT COUNT(f)" + FOLLOWING)
    Page<UserRepository.PublicAccount> findFollowing(Long id, UserStatus status, Pageable pageable);

    @Modifying
    @Query(value = """
            INSERT INTO follow (follower_id, followed_id) VALUES (:followerId, :followedId)
            ON CONFLICT (follower_id, followed_id) DO NOTHING
            """, nativeQuery = true)
    void insertIfAbsent(Long followerId, Long followedId);

    @Modifying
    @Query("DELETE FROM Follow f WHERE f.id = :id")
    void removeRelationship(FollowId id);
}
