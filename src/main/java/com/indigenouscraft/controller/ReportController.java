package com.indigenouscraft.controller;

import com.indigenouscraft.dto.ReportForm;
import com.indigenouscraft.enums.ReportTargetType;
import com.indigenouscraft.enums.ReviewStatus;
import com.indigenouscraft.service.ReportService;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.util.Map;

@Controller
public class ReportController {
    private final ReportService reports;

    public ReportController(ReportService reports) {
        this.reports = reports;
    }

    @PostMapping("/crafts/{id}/reports")
    public String reportCraft(@PathVariable Long id, @Valid @ModelAttribute ReportForm form, BindingResult errors,
                              Authentication auth, RedirectAttributes flash) {
        return submit(ReportTargetType.CRAFT, id, null, form, errors, auth, flash, "/crafts/" + id);
    }

    @PostMapping(path = "/crafts/{id}/reports", headers = "X-Modal-Submission=true")
    public ResponseEntity<?> reportCraftFromModal(@PathVariable Long id, @Valid @ModelAttribute ReportForm form,
                                                  BindingResult errors, Authentication auth) {
        if (errors.hasErrors()) {
            return ResponseEntity.badRequest().body(Map.of("message", "Choose a report reason."));
        }
        try {
            reports.submit(auth.getName(), ReportTargetType.CRAFT, id, null, form);
            return ResponseEntity.noContent().build();
        } catch (ResponseStatusException exception) {
            return ResponseEntity.status(exception.getStatusCode()).body(Map.of("message", exception.getReason()));
        }
    }

    @PostMapping("/users/{id}/reports")
    public String reportUser(@PathVariable Long id, @Valid @ModelAttribute ReportForm form, BindingResult errors,
                             Authentication auth, RedirectAttributes flash) {
        return submit(ReportTargetType.USER, id, null, form, errors, auth, flash, "/users/" + id);
    }

    @PostMapping("/crafts/{craftId}/comments/{id}/reports")
    public String reportComment(@PathVariable Long craftId, @PathVariable Long id, @Valid @ModelAttribute ReportForm form,
                                BindingResult errors, Authentication auth, RedirectAttributes flash) {
        return submit(ReportTargetType.COMMENT, id, craftId, form, errors, auth, flash,
                "/crafts/" + craftId + "#comment-" + id);
    }

    @GetMapping("/admin/reports")
    public String review(@RequestParam(required = false) ReportTargetType targetType,
                         @RequestParam(required = false) ReviewStatus status, Model model) {
        model.addAttribute("reportRows", reports.list(targetType, status));
        model.addAttribute("targetTypes", ReportTargetType.values());
        model.addAttribute("statuses", ReviewStatus.values());
        model.addAttribute("selectedTarget", targetType);
        model.addAttribute("selectedStatus", status);
        return "admin/reports";
    }

    @PostMapping("/admin/reports/{id}/accept")
    public String accept(@PathVariable Long id, Authentication auth, RedirectAttributes flash) {
        return decide(id, auth, flash, ReviewStatus.ACCEPTED);
    }

    @PostMapping("/admin/reports/{id}/reject")
    public String reject(@PathVariable Long id, Authentication auth, RedirectAttributes flash) {
        return decide(id, auth, flash, ReviewStatus.REJECTED);
    }

    private String submit(ReportTargetType type, Long id, Long craftId, ReportForm form, BindingResult errors,
                          Authentication auth, RedirectAttributes flash, String path) {
        if (errors.hasErrors()) {
            flash.addFlashAttribute("reportError", "Choose a report reason.");
            return "redirect:" + path;
        }
        try {
            reports.submit(auth.getName(), type, id, craftId, form);
            flash.addFlashAttribute("reportSuccess", "Report submitted.");
        } catch (ResponseStatusException exception) {
            if (exception.getStatusCode().value() == 404) throw exception;
            flash.addFlashAttribute("reportError", exception.getReason());
        }
        return "redirect:" + path;
    }

    private String decide(Long id, Authentication auth, RedirectAttributes flash, ReviewStatus decision) {
        reports.decide(id, auth.getName(), decision);
        flash.addFlashAttribute("success", "Report resolved.");
        return "redirect:/admin/reports";
    }
}
