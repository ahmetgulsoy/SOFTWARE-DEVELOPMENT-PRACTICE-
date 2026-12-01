package com.indigenouscraft.service;

import com.indigenouscraft.dto.PublicUserReference;
import com.indigenouscraft.entity.FollowId;
import com.indigenouscraft.entity.User;
import com.indigenouscraft.enums.UserStatus;
import com.indigenouscraft.repository.FollowRepository;
import com.indigenouscraft.repository.UserRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

@Service
public class FollowService {

    private static final int PAGE_SIZE = 12;
    private final FollowRepository follows;
    private final UserRepository users;

    public FollowService(FollowRepository follows, UserRepository users) {
        this.follows = follows;
        this.users = users;
    }

    @Transactional
    public FollowResult follow(String viewerEmail, Long targetId) {
        FollowId id = validateRelationship(viewerEmail, targetId);
        follows.insertIfAbsent(id.followerId(), id.followedId());
        return new FollowResult(true, follows.countFollowers(targetId, UserStatus.ACTIVE));
    }

    @Transactional
    public FollowResult unfollow(String viewerEmail, Long targetId) {
        follows.removeRelationship(validateRelationship(viewerEmail, targetId));
        return new FollowResult(false, follows.countFollowers(targetId, UserStatus.ACTIVE));
    }

    @Transactional(readOnly = true)
    public FollowCounts getCounts(Long id) {
        return new FollowCounts(follows.countFollowers(id, UserStatus.ACTIVE),
                follows.countFollowing(id, UserStatus.ACTIVE));
    }

    @Transactional(readOnly = true)
    public FollowList getList(Long id, boolean followers, int page) {
        UserRepository.PublicAccount owner = users.findProjectedById(id)
                .filter(account -> account.getStatus() == UserStatus.ACTIVE)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Profile unavailable"));
        PageRequest request = PageRequest.of(Math.clamp(page, 0, Integer.MAX_VALUE / PAGE_SIZE), PAGE_SIZE);
        Page<UserRepository.PublicAccount> accounts = followers
                ? follows.findFollowers(id, UserStatus.ACTIVE, request)
                : follows.findFollowing(id, UserStatus.ACTIVE, request);
        return new FollowList(toReference(owner), accounts.map(FollowService::toReference));
    }

    private static PublicUserReference toReference(UserRepository.PublicAccount account) {
        return PublicUserReference.from(account.getId(), account.getName(), account.getSurname(), account.getStatus());
    }

    @Transactional(readOnly = true)
    public FollowAction getAction(String viewerEmail, Long targetId) {
        return users.findIdByEmailAndStatus(viewerEmail, UserStatus.ACTIVE)
                .filter(viewerId -> !viewerId.equals(targetId))
                .map(viewerId -> new FollowAction(follows.existsById(new FollowId(viewerId, targetId))))
                .orElse(null);
    }

    public record FollowAction(boolean following) {
    }

    public record FollowResult(boolean following, long followerCount) {
    }

    public record FollowCounts(long followers, long following) {
    }

    public record FollowList(PublicUserReference owner, Page<PublicUserReference> accounts) {
    }

    private FollowId validateRelationship(String viewerEmail, Long targetId) {
        Long viewerId = users.findIdByEmailAndStatus(viewerEmail, UserStatus.ACTIVE)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.FORBIDDEN, "Active account required"));
        if (viewerId.equals(targetId)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "You cannot follow yourself");
        }

        List<User> accounts = users.findByIdInOrderByIdAsc(List.of(viewerId, targetId));
        if (accounts.size() != 2) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Profile not found");
        }
        for (User account : accounts) {
            if (account.getStatus() != UserStatus.ACTIVE) {
                if (account.getId().equals(viewerId)) {
                    throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Active account required");
                }
                throw new ResponseStatusException(HttpStatus.CONFLICT, "Profile unavailable");
            }
        }
        return new FollowId(viewerId, targetId);
    }
}
