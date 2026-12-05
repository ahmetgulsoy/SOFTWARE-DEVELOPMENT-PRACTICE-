package com.indigenouscraft.controller;

import com.indigenouscraft.dto.PublicUserReference;
import com.indigenouscraft.entity.Craft;
import com.indigenouscraft.enums.UserStatus;
import com.indigenouscraft.repository.UserRepository;
import com.indigenouscraft.service.*;
import org.springframework.http.HttpStatus;
import org.springframework.http.CacheControl;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Controller
public class CraftDetailController {
    private final CraftService crafts;
    private final UserRepository users;
    private final UserService accounts;
    private final BackstoryService backstories;
    private final CommentService comments;
    private final CraftImageService craftImages;
    private final CraftPartService parts;
    private final PartImageService partImages;
    private final CraftPropertyDisplayService properties;
    private final LocationGeocodingService origins;

    public CraftDetailController(CraftService crafts, UserRepository users, UserService accounts,
                                 BackstoryService backstories, CommentService comments, CraftImageService craftImages,
                                 CraftPartService parts, PartImageService partImages, CraftPropertyDisplayService properties,
                                 LocationGeocodingService origins) {
        this.crafts = crafts;
        this.users = users;
        this.accounts = accounts;
        this.backstories = backstories;
        this.comments = comments;
        this.craftImages = craftImages;
        this.parts = parts;
        this.partImages = partImages;
        this.properties = properties;
        this.origins = origins;
    }

    @GetMapping("/crafts/{id}")
    public String show(@PathVariable Long id, Authentication authentication, Model model) {
        Craft craft = crafts.getCraftWithOwner(id);
        Long viewerId = activeViewerId(authentication);
        requireVisible(craft, viewerId);
        if (craft.isActive()) model.addAttribute("viewerId", viewerId);
        return render(craft, model, false);
    }

    @GetMapping("/crafts/{id}/origin")
    public ResponseEntity<Map<String, String>> showOrigin(@PathVariable Long id, Authentication authentication) {
        Craft craft = crafts.getCraftWithOwner(id);
        requireVisible(craft, activeViewerId(authentication));
        return originResponse(craft);
    }

    @GetMapping("/admin/crafts/{id}/origin")
    public ResponseEntity<Map<String, String>> reviewOrigin(@PathVariable Long id) {
        return originResponse(crafts.getCraftWithOwner(id));
    }

    private Long activeViewerId(Authentication authentication) {
        return authentication == null ? null
                : users.findIdByEmailAndStatus(authentication.getName(), UserStatus.ACTIVE).orElse(null);
    }

    private void requireVisible(Craft craft, Long viewerId) {
        if (!craft.isActive() && !(craft.isSuspended() && craft.getUser().getId().equals(viewerId))) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Craft not found");
        }
    }

    private ResponseEntity<Map<String, String>> originResponse(Craft craft) {
        return origins.reverseGeocode(craft.getLatitude(), craft.getLongitude())
                .map(label -> ResponseEntity.ok().cacheControl(CacheControl.noStore()).body(Map.of("label", label)))
                .orElseGet(() -> ResponseEntity.noContent().cacheControl(CacheControl.noStore()).build());
    }

    @GetMapping("/admin/crafts/{id}")
    public String review(@PathVariable Long id, Model model) {
        return render(crafts.getCraftWithOwner(id), model, true);
    }

    @PostMapping("/admin/crafts/{id}/suspend")
    public String suspend(@PathVariable Long id, Authentication authentication, RedirectAttributes flash) {
        crafts.suspendCraft(id, accounts.requireAdminAccount(authentication.getName()));
        flash.addFlashAttribute("successMessage", "Craft suspended.");
        return "redirect:/admin/crafts/" + id;
    }

    @PostMapping("/admin/crafts/{id}/reactivate")
    public String reactivate(@PathVariable Long id, Authentication authentication, RedirectAttributes flash) {
        crafts.administrativelyReactivateCraft(id, accounts.requireAdminAccount(authentication.getName()));
        flash.addFlashAttribute("successMessage", "Craft reactivated.");
        return "redirect:/admin/crafts/" + id;
    }

    private String render(Craft craft, Model model, boolean adminReview) {
        Long id = craft.getId();
        model.addAttribute("craft", craft);
        var owner = craft.getUser();
        model.addAttribute("publisher", PublicUserReference.from(
                owner.getId(), owner.getName(), owner.getSurname(), owner.getStatus()));
        model.addAttribute("backstories", backstories.getForCraft(id));
        model.addAttribute("adminReview", adminReview);
        model.addAttribute("comments", adminReview ? comments.reviewComments(id) : comments.visibleComments(id));
        model.addAttribute("craftProperties", properties.getCraftProperties(id));
        model.addAttribute("craftImages", craftImages.getImagesForCraft(id));
        var craftParts = parts.getPartsByCraftId(id);
        var imagesByPart = new LinkedHashMap<Long, List<com.indigenouscraft.entity.PartImage>>();
        for (var part : craftParts) {
            imagesByPart.put(part.getId(), partImages.getImagesForPart(part.getId()));
        }
        model.addAttribute("craftParts", craftParts);
        model.addAttribute("partImagesById", imagesByPart);
        model.addAttribute("partPropertiesById", properties.getPartProperties(id));
        return "crafts/detail";
    }
}
