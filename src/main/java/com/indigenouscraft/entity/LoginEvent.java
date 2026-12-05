package com.indigenouscraft.entity;

import jakarta.persistence.*;
import java.time.Instant;

@Entity
@Table(name = "login_event")
public class LoginEvent {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id", nullable = false, updatable = false)
    private User user;

    @Column(nullable = false, updatable = false)
    private Instant loggedInAt;

    protected LoginEvent() {
    }

    public LoginEvent(User user, Instant loggedInAt) {
        this.user = user;
        this.loggedInAt = loggedInAt;
    }
}
