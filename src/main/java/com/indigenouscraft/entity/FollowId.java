package com.indigenouscraft.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;

import java.io.Serializable;

@Embeddable
public record FollowId(
        @Column(name = "follower_id") Long followerId,
        @Column(name = "followed_id") Long followedId) implements Serializable {
}
