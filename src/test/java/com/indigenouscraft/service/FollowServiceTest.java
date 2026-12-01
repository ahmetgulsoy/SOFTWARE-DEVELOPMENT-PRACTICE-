package com.indigenouscraft.service;

import com.indigenouscraft.entity.FollowId;
import com.indigenouscraft.entity.User;
import com.indigenouscraft.enums.UserRole;
import com.indigenouscraft.enums.UserStatus;
import com.indigenouscraft.repository.FollowRepository;
import com.indigenouscraft.repository.UserRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class FollowServiceTest {

    private static final String VIEWER_EMAIL = "viewer@example.com";
    private static final Long VIEWER_ID = 2L;
    private static final Long TARGET_ID = 1L;
    private static final FollowId RELATIONSHIP = new FollowId(VIEWER_ID, TARGET_ID);

    @Mock private FollowRepository follows;
    @Mock private UserRepository users;
    @InjectMocks private FollowService service;

    @ParameterizedTest
    @EnumSource(UserRole.class)
    void follow_shouldUseAuthenticatedViewerAsFollowerAndRequestAnIdempotentInsert(UserRole role) {
        // Arrange
        givenLockedAccounts(account(VIEWER_ID, UserStatus.ACTIVE, role), account(TARGET_ID, UserStatus.ACTIVE, role));
        when(follows.countFollowers(TARGET_ID, UserStatus.ACTIVE)).thenReturn(4L);

        // Act
        var first = service.follow(VIEWER_EMAIL, TARGET_ID);
        var duplicate = service.follow(VIEWER_EMAIL, TARGET_ID);

        // Assert
        assertEquals(new FollowService.FollowResult(true, 4), first);
        assertEquals(first, duplicate);
        var calls = inOrder(follows);
        calls.verify(follows).insertIfAbsent(VIEWER_ID, TARGET_ID);
        calls.verify(follows).countFollowers(TARGET_ID, UserStatus.ACTIVE);
        calls.verify(follows).insertIfAbsent(VIEWER_ID, TARGET_ID);
        calls.verify(follows).countFollowers(TARGET_ID, UserStatus.ACTIVE);
        verifyNoMoreInteractions(follows);
    }

    @Test
    void unfollow_shouldRemoveOnlyTheViewersDirectionalRelationship() {
        // Arrange
        givenLockedAccounts(account(VIEWER_ID, UserStatus.ACTIVE, UserRole.USER),
                account(TARGET_ID, UserStatus.ACTIVE, UserRole.ADMIN));
        when(follows.countFollowers(TARGET_ID, UserStatus.ACTIVE)).thenReturn(3L);

        // Act
        var result = service.unfollow(VIEWER_EMAIL, TARGET_ID);

        // Assert
        assertEquals(new FollowService.FollowResult(false, 3), result);
        var calls = inOrder(follows);
        calls.verify(follows).removeRelationship(RELATIONSHIP);
        calls.verify(follows).countFollowers(TARGET_ID, UserStatus.ACTIVE);
        verifyNoMoreInteractions(follows);
    }

    @Test
    void getCounts_shouldUseOnlyActiveAccountsAndKeepDirectionsSeparate() {
        // Arrange
        when(follows.countFollowers(TARGET_ID, UserStatus.ACTIVE)).thenReturn(4L);
        when(follows.countFollowing(TARGET_ID, UserStatus.ACTIVE)).thenReturn(2L);

        // Act
        var counts = service.getCounts(TARGET_ID);

        // Assert
        assertEquals(new FollowService.FollowCounts(4, 2), counts);
    }

    @Test
    void getList_shouldRejectUnavailableProfilesBeforeReadingRelationships() {
        // Arrange
        var account = mock(UserRepository.PublicAccount.class);
        when(account.getStatus()).thenReturn(UserStatus.DEACTIVATED);
        when(users.findProjectedById(TARGET_ID)).thenReturn(Optional.of(account));

        // Act
        var error = assertThrows(ResponseStatusException.class, () -> service.getList(TARGET_ID, true, 0));

        // Assert
        assertEquals(HttpStatus.NOT_FOUND, error.getStatusCode());
        verifyNoInteractions(follows);
    }

    @Test
    void follow_shouldRejectSelfFollowBeforeLockingAccounts() {
        // Arrange
        givenActiveViewer();

        // Act
        var error = assertThrows(ResponseStatusException.class, () -> service.follow(VIEWER_EMAIL, VIEWER_ID));

        // Assert
        assertEquals(HttpStatus.BAD_REQUEST, error.getStatusCode());
        verify(users).findIdByEmailAndStatus(VIEWER_EMAIL, UserStatus.ACTIVE);
        verifyNoMoreInteractions(users);
        verifyNoInteractions(follows);
    }

    @Test
    void follow_shouldReturnNotFoundForMissingTarget() {
        // Arrange
        givenActiveViewer();
        when(users.findByIdInOrderByIdAsc(List.of(VIEWER_ID, TARGET_ID)))
                .thenReturn(List.of(account(VIEWER_ID, UserStatus.ACTIVE, UserRole.USER)));

        // Act
        var error = assertThrows(ResponseStatusException.class, () -> service.follow(VIEWER_EMAIL, TARGET_ID));

        // Assert
        assertEquals(HttpStatus.NOT_FOUND, error.getStatusCode());
        verifyNoInteractions(follows);
    }

    @Test
    void followAndUnfollow_shouldRejectViewerWithoutAnActiveAccount() {
        // Arrange
        when(users.findIdByEmailAndStatus(VIEWER_EMAIL, UserStatus.ACTIVE)).thenReturn(Optional.empty());

        // Act
        var followError = assertThrows(ResponseStatusException.class, () -> service.follow(VIEWER_EMAIL, TARGET_ID));
        var unfollowError = assertThrows(ResponseStatusException.class, () -> service.unfollow(VIEWER_EMAIL, TARGET_ID));

        // Assert
        assertEquals(HttpStatus.FORBIDDEN, followError.getStatusCode());
        assertEquals(HttpStatus.FORBIDDEN, unfollowError.getStatusCode());
        verifyNoInteractions(follows);
    }

    @ParameterizedTest
    @EnumSource(value = UserStatus.class, names = {"PENDING", "DEACTIVATED"})
    void followAndUnfollow_shouldRecheckViewerStatusAfterLockingAccounts(UserStatus status) {
        // Arrange
        givenLockedAccounts(account(VIEWER_ID, status, UserRole.ADMIN),
                account(TARGET_ID, UserStatus.ACTIVE, UserRole.USER));

        // Act
        var followError = assertThrows(ResponseStatusException.class, () -> service.follow(VIEWER_EMAIL, TARGET_ID));
        var unfollowError = assertThrows(ResponseStatusException.class, () -> service.unfollow(VIEWER_EMAIL, TARGET_ID));

        // Assert
        assertEquals(HttpStatus.FORBIDDEN, followError.getStatusCode());
        assertEquals(HttpStatus.FORBIDDEN, unfollowError.getStatusCode());
        verifyNoInteractions(follows);
    }

    @ParameterizedTest
    @EnumSource(value = UserStatus.class, names = {"PENDING", "DEACTIVATED"})
    void followAndUnfollow_shouldRejectInactiveTargetsWithoutChangingRelationships(UserStatus status) {
        // Arrange
        givenLockedAccounts(account(VIEWER_ID, UserStatus.ACTIVE, UserRole.USER),
                account(TARGET_ID, status, UserRole.USER));

        // Act
        var followError = assertThrows(ResponseStatusException.class, () -> service.follow(VIEWER_EMAIL, TARGET_ID));
        var unfollowError = assertThrows(ResponseStatusException.class, () -> service.unfollow(VIEWER_EMAIL, TARGET_ID));

        // Assert
        assertEquals(HttpStatus.CONFLICT, followError.getStatusCode());
        assertEquals(HttpStatus.CONFLICT, unfollowError.getStatusCode());
        verifyNoInteractions(follows);
    }

    @ParameterizedTest
    @ValueSource(booleans = {true, false})
    void getAction_shouldReflectWhetherTheViewerFollowsTheTarget(boolean following) {
        // Arrange
        givenActiveViewer();
        when(follows.existsById(RELATIONSHIP)).thenReturn(following);

        // Act
        var action = service.getAction(VIEWER_EMAIL, TARGET_ID);

        // Assert
        assertEquals(new FollowService.FollowAction(following), action);
        verify(follows).existsById(RELATIONSHIP);
    }

    @Test
    void getAction_shouldOmitTheActionForTheViewersOwnProfile() {
        // Arrange
        givenActiveViewer();

        // Act
        var action = service.getAction(VIEWER_EMAIL, VIEWER_ID);

        // Assert
        assertNull(action);
        verifyNoInteractions(follows);
    }

    @Test
    void getAction_shouldOmitTheActionForAViewerWithoutAnActiveAccount() {
        // Arrange
        when(users.findIdByEmailAndStatus(VIEWER_EMAIL, UserStatus.ACTIVE)).thenReturn(Optional.empty());

        // Act
        var action = service.getAction(VIEWER_EMAIL, TARGET_ID);

        // Assert
        assertNull(action);
        verifyNoInteractions(follows);
    }

    private void givenActiveViewer() {
        when(users.findIdByEmailAndStatus(VIEWER_EMAIL, UserStatus.ACTIVE)).thenReturn(Optional.of(VIEWER_ID));
    }

    private void givenLockedAccounts(User viewer, User target) {
        givenActiveViewer();
        when(users.findByIdInOrderByIdAsc(List.of(VIEWER_ID, TARGET_ID))).thenReturn(List.of(target, viewer));
    }

    private static User account(Long id, UserStatus status, UserRole role) {
        var user = new User();
        user.setId(id);
        user.setStatus(status);
        user.setRole(role);
        return user;
    }
}
