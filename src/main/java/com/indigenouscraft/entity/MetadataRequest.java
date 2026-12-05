package com.indigenouscraft.entity;

import com.indigenouscraft.enums.ReviewStatus;
import jakarta.persistence.*;

import java.time.LocalDateTime;

@Entity
@Table(name = "request")
public class MetadataRequest {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "requester_id", nullable = false)
    private User requester;

    @Column(nullable = false)
    private String proposedName;

    @Column(nullable = false, columnDefinition = "TEXT")
    private String description;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private ReviewStatus status = ReviewStatus.PENDING;

    @Column(nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "decided_by")
    private User decidedBy;

    private LocalDateTime decidedAt;

    protected MetadataRequest() {
    }

    public MetadataRequest(User requester, String proposedName, String description) {
        this.requester = requester;
        this.proposedName = proposedName;
        this.description = description;
    }

    @PrePersist
    protected void onCreate() {
        createdAt = LocalDateTime.now();
    }

    public void decide(ReviewStatus decision, User admin) {
        this.status = decision;
        this.decidedBy = admin;
        this.decidedAt = LocalDateTime.now();
    }

    public Long getId() { return id; }
    public User getRequester() { return requester; }
    public String getProposedName() { return proposedName; }
    public String getDescription() { return description; }
    public ReviewStatus getStatus() { return status; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public User getDecidedBy() { return decidedBy; }
    public LocalDateTime getDecidedAt() { return decidedAt; }
}
