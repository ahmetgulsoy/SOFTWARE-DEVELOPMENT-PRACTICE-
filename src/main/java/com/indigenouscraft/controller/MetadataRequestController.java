package com.indigenouscraft.controller;

import com.indigenouscraft.dto.MetadataRequestForm;
import com.indigenouscraft.enums.ReviewStatus;
import com.indigenouscraft.service.MetadataRequestService;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.util.Map;

@Controller
public class MetadataRequestController {
    private final MetadataRequestService requests;

    public MetadataRequestController(MetadataRequestService requests) {
        this.requests = requests;
    }

    @GetMapping("/metadata-requests/new")
    public String showForm(Model model) {
        model.addAttribute("requestForm", new MetadataRequestForm("", ""));
        return "metadata-request";
    }

    @PostMapping("/metadata-requests/new")
    public String submit(@Valid @ModelAttribute("requestForm") MetadataRequestForm form, BindingResult errors,
                         Authentication authentication, RedirectAttributes flash) {
        if (errors.hasErrors()) return "metadata-request";
        requests.submit(authentication.getName(), form);
        flash.addFlashAttribute("success", "Property request submitted.");
        return "redirect:/metadata-requests/new";
    }

    @PostMapping(path = "/metadata-requests/new", headers = "X-Modal-Submission=true")
    public ResponseEntity<?> submitFromModal(@Valid @ModelAttribute MetadataRequestForm form, BindingResult errors,
                                             Authentication authentication) {
        if (errors.hasFieldErrors("proposedName")) {
            return ResponseEntity.badRequest().body(Map.of("message",
                    "Enter a proposed property name of 1 to 255 characters."));
        }
        if (errors.hasFieldErrors("description")) {
            return ResponseEntity.badRequest().body(Map.of("message", "Enter a description."));
        }
        requests.submit(authentication.getName(), form);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/admin/metadata-requests")
    public String list(@RequestParam(required = false) ReviewStatus status, Model model) {
        model.addAttribute("requests", requests.list(status));
        model.addAttribute("selectedStatus", status);
        model.addAttribute("statuses", ReviewStatus.values());
        return "admin/metadata-requests";
    }

    @PostMapping("/admin/metadata-requests/{id}/accept")
    public String accept(@PathVariable Long id, Authentication auth, RedirectAttributes flash) {
        return decide(id, auth, flash, ReviewStatus.ACCEPTED);
    }

    @PostMapping("/admin/metadata-requests/{id}/reject")
    public String reject(@PathVariable Long id, Authentication auth, RedirectAttributes flash) {
        return decide(id, auth, flash, ReviewStatus.REJECTED);
    }

    private String decide(Long id, Authentication auth, RedirectAttributes flash, ReviewStatus decision) {
        requests.decide(id, auth.getName(), decision);
        flash.addFlashAttribute("success", "Request resolved.");
        return "redirect:/admin/metadata-requests";
    }
}
