package com.indigenouscraft.entity;

import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "comment")
public class CraftComment {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "craft_id", nullable = false, updatable = false)
    private Craft craft;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "author_id", nullable = false, updatable = false)
    private User author;

    @Column(nullable = false, length = 1024)
    private String content;

    @Column(nullable = false, updatable = false)
    private LocalDateTime createdAt;

    private LocalDateTime editedAt;
    private LocalDateTime deletedAt;

    protected CraftComment() {
    }

    public CraftComment(Craft craft, User author, String content) {
        this.craft = craft;
        this.author = author;
        this.content = content;
    }

    @PrePersist
    protected void onCreate() {
        createdAt = LocalDateTime.now();
    }

    public void edit(String content) {
        this.content = content;
        editedAt = LocalDateTime.now();
    }

    public void softDelete() {
        if (deletedAt == null) deletedAt = LocalDateTime.now();
    }

    public Long getId() { return id; }
    public Craft getCraft() { return craft; }
    public User getAuthor() { return author; }
    public String getContent() { return content; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public LocalDateTime getEditedAt() { return editedAt; }
    public LocalDateTime getDeletedAt() { return deletedAt; }
}
