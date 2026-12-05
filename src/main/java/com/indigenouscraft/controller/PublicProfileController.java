package com.indigenouscraft.controller;

import com.indigenouscraft.service.PublicProfileService;
import com.indigenouscraft.service.FollowService;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestParam;

import java.security.Principal;

@Controller
public class PublicProfileController {

    private final PublicProfileService publicProfileService;
    private final FollowService followService;

    public PublicProfileController(PublicProfileService publicProfileService, FollowService followService) {
        this.publicProfileService = publicProfileService;
        this.followService = followService;
    }

    @GetMapping("/users/{id}")
    public String showProfile(@PathVariable Long id, @RequestParam(defaultValue = "0") int page,
                              Principal viewer, Model model) {
        PublicProfileService.Profile profile = publicProfileService.getProfile(id, page);
        model.addAttribute("profile", profile);
        if (profile.user() != null) {
            model.addAttribute("followCounts", followService.getCounts(id));
            model.addAttribute("signedIn", viewer != null);
            if (viewer != null) {
                var followAction = followService.getAction(viewer.getName(), id);
                model.addAttribute("followAction", followAction);
                model.addAttribute("canReportUser", followAction != null);
            }
        }
        return "users/public-profile";
    }

    @GetMapping("/users/{id}/followers")
    public String showFollowers(@PathVariable Long id, @RequestParam(defaultValue = "0") int page, Model model) {
        return showFollowList(id, page, true, model);
    }

    @GetMapping("/users/{id}/following")
    public String showFollowing(@PathVariable Long id, @RequestParam(defaultValue = "0") int page, Model model) {
        return showFollowList(id, page, false, model);
    }

    private String showFollowList(Long id, int page, boolean followers, Model model) {
        FollowService.FollowList list = followService.getList(id, followers, page);
        model.addAttribute("owner", list.owner());
        model.addAttribute("accounts", list.accounts());
        model.addAttribute("heading", followers ? "Followers" : "Following");
        model.addAttribute("listPath", followers ? "followers" : "following");
        return "users/follow-list";
    }
}
