package com.indigenouscraft.service;

import com.indigenouscraft.entity.User;
import com.indigenouscraft.enums.UserRole;
import com.indigenouscraft.enums.UserStatus;
import com.indigenouscraft.repository.UserRepository;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

@Service
public class UserService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;

    public UserService(
            UserRepository userRepository,
            PasswordEncoder passwordEncoder) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @Transactional
    public User registerUser(User user) {
        user.setStatus(UserStatus.ACTIVE);
        user.setRole(UserRole.USER);

        String normalizedEmail = user.getEmail().trim().toLowerCase();
        user.setEmail(normalizedEmail);

        if (userRepository.existsByEmail(user.getEmail())) {
            throw new IllegalArgumentException(
                    "This email address is already registered.");
        }

        user.setPassword(passwordEncoder.encode(user.getPassword()));

        try {
            return userRepository.saveAndFlush(user);
        } catch (DataIntegrityViolationException exception) {
            throw new IllegalArgumentException("This email address is already registered.",
                    exception);
        }
    }

    public User requireActiveAccount(String email) {
        return userRepository.findByEmail(email).filter(user -> user.getStatus() == UserStatus.ACTIVE)
                .orElseThrow(() -> new AccessDeniedException("Active account required"));
    }

    public User requireAdminAccount(String email) {
        User user = requireActiveAccount(email);
        if (user.getRole() != UserRole.ADMIN) throw new AccessDeniedException("Administrator access required");
        return user;
    }

    public User getActiveAccountById(Long id) {
        return userRepository.findById(id).filter(user -> user.getStatus() == UserStatus.ACTIVE)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Account not found"));
    }

    @Transactional
    public void deactivateUser(Long id) {
        findUserForStatusChange(id).setStatus(UserStatus.DEACTIVATED);
    }

    @Transactional
    public void reactivateUser(Long id) {
        User user = findUserForStatusChange(id);
        if (user.getStatus() == UserStatus.PENDING) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Account is awaiting email verification");
        }
        user.setStatus(UserStatus.ACTIVE);
    }

    private User findUserForStatusChange(Long id) {
        return userRepository.findForUpdateById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Account not found"));
    }
}
