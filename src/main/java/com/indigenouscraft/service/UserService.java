package com.indigenouscraft.service;

import com.indigenouscraft.entity.User;
import com.indigenouscraft.enums.UserRole;
import com.indigenouscraft.enums.UserStatus;
import com.indigenouscraft.repository.UserRepository;
import org.springframework.security.crypto.password.PasswordEncoder;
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
