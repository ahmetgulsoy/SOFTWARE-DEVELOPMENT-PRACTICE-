package com.indigenouscraft.controller;

import com.indigenouscraft.service.FollowService;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RestController;

import java.security.Principal;

@RestController
public class FollowController {

    private final FollowService follows;

    public FollowController(FollowService follows) {
        this.follows = follows;
    }

    @PostMapping("/users/{id}/follow")
    public FollowService.FollowResult follow(@PathVariable Long id, Principal viewer) {
        return follows.follow(viewer.getName(), id);
    }

    @DeleteMapping("/users/{id}/follow")
    public FollowService.FollowResult unfollow(@PathVariable Long id, Principal viewer) {
        return follows.unfollow(viewer.getName(), id);
    }
}
