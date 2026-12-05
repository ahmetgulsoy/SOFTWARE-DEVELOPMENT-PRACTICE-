package com.indigenouscraft.controller;

import com.indigenouscraft.dto.BackstoryRequest;
import com.indigenouscraft.service.BackstoryService;
import jakarta.validation.Valid;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
@RequestMapping("/crafts/{craftId}/backstories")
public class BackstoryController {

    private final BackstoryService backstories;

    public BackstoryController(BackstoryService backstories) {
        this.backstories = backstories;
    }

    @PostMapping
    public String create(@PathVariable Long craftId, @Valid @ModelAttribute BackstoryRequest request,
                         BindingResult errors, @RequestParam(defaultValue = "false") boolean returnToEdit,
                         Authentication authentication, RedirectAttributes redirect) {
        if (errors.hasErrors()) {
            redirect.addFlashAttribute("backstoryError", errors.getFieldError("content").getDefaultMessage());
            redirect.addFlashAttribute("backstoryDraft", request.content() == null ? "" : request.content());
        } else {
            backstories.create(craftId, authentication.getName(), request.content());
        }
        return backstorySectionUrl(craftId, returnToEdit);
    }

    @PostMapping("/{backstoryId}")
    public String update(@PathVariable Long craftId, @PathVariable Long backstoryId,
                         @Valid @ModelAttribute BackstoryRequest request, BindingResult errors,
                         @RequestParam(defaultValue = "false") boolean returnToEdit,
                         Authentication authentication, RedirectAttributes redirect) {
        if (errors.hasErrors()) {
            redirect.addFlashAttribute("backstoryError", errors.getFieldError("content").getDefaultMessage());
        } else {
            backstories.update(craftId, backstoryId, authentication.getName(), request.content());
        }
        return backstorySectionUrl(craftId, returnToEdit);
    }

    @PostMapping("/{backstoryId}/delete")
    public String delete(@PathVariable Long craftId, @PathVariable Long backstoryId,
                         @RequestParam(defaultValue = "false") boolean returnToEdit,
                         Authentication authentication) {
        backstories.delete(craftId, backstoryId, authentication.getName());
        return backstorySectionUrl(craftId, returnToEdit);
    }

    private String backstorySectionUrl(Long craftId, boolean returnToEdit) {
        return "redirect:/crafts/" + craftId + (returnToEdit ? "/edit" : "") + "#backstories";
    }
}
