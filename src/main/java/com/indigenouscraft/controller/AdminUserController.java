package com.indigenouscraft.controller;

import com.indigenouscraft.service.UserService;
import com.indigenouscraft.service.PublicProfileService;
import com.indigenouscraft.service.CraftService;
import com.indigenouscraft.repository.UserRepository;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
@RequestMapping("/admin/users")
public class AdminUserController {

    private final UserService userService;
    private final UserRepository users;
    private final PublicProfileService profiles;
    private final CraftService crafts;

    public AdminUserController(UserService userService, UserRepository users,
                               PublicProfileService profiles, CraftService crafts) {
        this.userService = userService;
        this.users = users;
        this.profiles = profiles;
        this.crafts = crafts;
    }

    @GetMapping("/{id}")
    public String review(@PathVariable Long id, Model model) {
        var account = users.findProjectedById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Account not found"));
        model.addAttribute("reviewAccount", account);
        model.addAttribute("ownedCrafts", crafts.getCraftsByUserId(id));
        model.addAttribute("profile", profiles.getProfile(id, 0));
        return "users/public-profile";
    }

    @PostMapping("/{id}/deactivate")
    public String deactivate(@PathVariable Long id, @RequestParam(defaultValue = "false") boolean returnToProfile,
                             HttpServletResponse response, RedirectAttributes flash) {
        userService.deactivateUser(id);
        return result(id, returnToProfile, response, flash, "Account deactivated.");
    }

    @PostMapping("/{id}/reactivate")
    public String reactivate(@PathVariable Long id, @RequestParam(defaultValue = "false") boolean returnToProfile,
                             HttpServletResponse response, RedirectAttributes flash) {
        userService.reactivateUser(id);
        return result(id, returnToProfile, response, flash, "Account reactivated.");
    }

    private String result(Long id, boolean returnToProfile, HttpServletResponse response,
                          RedirectAttributes flash, String message) {
        if (returnToProfile) {
            flash.addFlashAttribute("moderationSuccess", message);
            return "redirect:/admin/users/" + id;
        }
        response.setStatus(HttpStatus.NO_CONTENT.value());
        return null;
    }
}
