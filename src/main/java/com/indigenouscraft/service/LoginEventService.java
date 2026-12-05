package com.indigenouscraft.service;

import com.indigenouscraft.entity.LoginEvent;
import com.indigenouscraft.repository.LoginEventRepository;
import com.indigenouscraft.repository.UserRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;

@Service
public class LoginEventService {
    private final LoginEventRepository events;
    private final UserRepository users;

    public LoginEventService(LoginEventRepository events, UserRepository users) {
        this.events = events;
        this.users = users;
    }

    @Transactional
    public void recordSuccess(String email) {
        users.findByEmail(email).ifPresent(account -> events.save(new LoginEvent(account, Instant.now())));
    }
}
