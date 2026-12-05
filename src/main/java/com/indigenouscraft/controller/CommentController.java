package com.indigenouscraft.controller;

import com.indigenouscraft.dto.CommentForm;
import com.indigenouscraft.service.CommentService;
import jakarta.validation.Valid;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
public class CommentController {
    private final CommentService comments;

    public CommentController(CommentService comments) {
        this.comments = comments;
    }

    @PostMapping("/crafts/{craftId}/comments")
    public String create(@PathVariable Long craftId, @Valid @ModelAttribute CommentForm form, BindingResult errors,
                         Authentication authentication, RedirectAttributes flash) {
        if (errors.hasErrors()) {
            flash.addFlashAttribute("commentError", "Enter a comment of at most 1024 characters.");
            flash.addFlashAttribute("commentDraft", form.content());
        } else {
            comments.create(craftId, authentication.getName(), form.content());
        }
        return "redirect:/crafts/" + craftId + "#comments";
    }

    @PostMapping("/crafts/{craftId}/comments/{id}")
    public String edit(@PathVariable Long craftId, @PathVariable Long id, @Valid @ModelAttribute CommentForm form,
                       BindingResult errors, Authentication authentication, RedirectAttributes flash) {
        if (errors.hasErrors()) {
            flash.addFlashAttribute("commentError", "Enter a comment of at most 1024 characters.");
        } else {
            comments.edit(craftId, id, authentication.getName(), form.content());
        }
        return "redirect:/crafts/" + craftId + "#comments";
    }

    @PostMapping("/admin/crafts/{craftId}/comments/{id}/delete")
    public String delete(@PathVariable Long craftId, @PathVariable Long id,
                         @RequestParam(defaultValue = "false") boolean returnToReview,
                         Authentication authentication, RedirectAttributes flash) {
        comments.delete(craftId, id, authentication.getName());
        flash.addFlashAttribute("commentSuccess", "Comment removed from public view.");
        return "redirect:" + (returnToReview ? "/admin" : "") + "/crafts/" + craftId + "#comments";
    }
}
