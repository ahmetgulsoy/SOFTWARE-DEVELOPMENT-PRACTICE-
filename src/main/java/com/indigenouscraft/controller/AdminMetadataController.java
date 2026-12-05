package com.indigenouscraft.controller;

import com.indigenouscraft.dto.PropertyDefinitionRequest;
import com.indigenouscraft.dto.PropertyOptionRequest;
import com.indigenouscraft.enums.ApplicableLevel;
import com.indigenouscraft.enums.AttributeType;
import com.indigenouscraft.service.AdminMetadataService;
import jakarta.validation.Valid;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
@RequestMapping("/admin/metadata")
public class AdminMetadataController {
    private final AdminMetadataService metadata;

    public AdminMetadataController(AdminMetadataService metadata) {
        this.metadata = metadata;
    }

    @GetMapping
    public String showCatalog(Model model) {
        model.addAttribute("properties", metadata.list());
        model.addAttribute("categories", metadata.categories());
        model.addAttribute("units", metadata.units());
        model.addAttribute("types", AttributeType.values());
        model.addAttribute("levels", ApplicableLevel.values());
        return "admin/metadata";
    }

    @GetMapping("/properties/{id}")
    public String showProperty(@PathVariable Long id, Model model) {
        model.addAttribute("property", metadata.get(id));
        model.addAttribute("categories", metadata.categories());
        return "admin/property";
    }

    @PostMapping("/properties")
    public String create(@Valid @ModelAttribute PropertyDefinitionRequest request, BindingResult errors,
                         RedirectAttributes flash) {
        if (errors.hasErrors()) {
            var error = errors.getFieldError();
            flash.addFlashAttribute("error", error.getField() + " " + error.getDefaultMessage());
            return "redirect:/admin/metadata";
        }
        try {
            Long id = metadata.create(request);
            flash.addFlashAttribute("success", "Property created.");
            return propertyUrl(id);
        } catch (IllegalArgumentException exception) {
            flash.addFlashAttribute("error", exception.getMessage());
        } catch (DataIntegrityViolationException exception) {
            flash.addFlashAttribute("error", "A property with this name already exists or the configuration changed.");
        }
        return "redirect:/admin/metadata";
    }

    @PostMapping("/properties/{id}/name")
    public String rename(@PathVariable Long id, @RequestParam String name, RedirectAttributes flash) {
        return change(id, flash, () -> {
            if (name.isBlank() || name.strip().length() > 255) {
                throw new IllegalArgumentException("Enter a property name of at most 255 characters.");
            }
            metadata.rename(id, name);
        }, "Property name updated.");
    }

    @PostMapping("/properties/{id}/categories")
    public String addCategory(@PathVariable Long id, @RequestParam Long categoryId, RedirectAttributes flash) {
        return change(id, flash, () -> metadata.addCategory(id, categoryId), "Category linked.");
    }

    @PostMapping("/properties/{id}/options")
    public String addOption(@PathVariable Long id, @Valid @ModelAttribute PropertyOptionRequest request,
                            BindingResult errors, RedirectAttributes flash) {
        return change(id, flash, () -> {
            if (errors.hasErrors()) throw new IllegalArgumentException("Check the option field lengths.");
            metadata.addOption(id, request);
        }, "Option added.");
    }

    @PostMapping("/properties/{id}/options/{optionId}/description")
    public String describeOption(@PathVariable Long id, @PathVariable Long optionId,
                                 @RequestParam String description, RedirectAttributes flash) {
        return change(id, flash, () -> {
            if (description.length() > 300) throw new IllegalArgumentException("Use at most 300 characters.");
            metadata.updateDescription(id, optionId, description);
        }, "Option description updated.");
    }

    private String change(Long id, RedirectAttributes flash, Runnable operation, String success) {
        try {
            operation.run();
            flash.addFlashAttribute("success", success);
        } catch (IllegalArgumentException exception) {
            flash.addFlashAttribute("error", exception.getMessage());
        } catch (DataIntegrityViolationException exception) {
            flash.addFlashAttribute("error", "A duplicate already exists or the configuration changed.");
        }
        return propertyUrl(id);
    }

    private String propertyUrl(Long id) {
        return "redirect:/admin/metadata/properties/" + id;
    }
}
