
package com.indigenouscraft.controller;

import com.indigenouscraft.dto.CraftRequest;
import com.indigenouscraft.entity.Craft;
import com.indigenouscraft.entity.User;
import com.indigenouscraft.repository.UserRepository;
import com.indigenouscraft.service.*;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import java.util.List;
import com.indigenouscraft.entity.Category;
import java.util.ArrayList;
import com.indigenouscraft.dto.CraftAttributeResponse;
import com.indigenouscraft.entity.AttributeDefinition;
import com.indigenouscraft.enums.ApplicableLevel;
import com.indigenouscraft.entity.AttributeOption;
import com.indigenouscraft.entity.Unit;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import org.springframework.web.multipart.MultipartFile;
import com.indigenouscraft.dto.CraftPartRequest;
import com.indigenouscraft.service.CraftPartService;
import com.indigenouscraft.entity.CraftPart;


@Controller
@RequestMapping("/crafts")
public class CraftController {

    private final CraftService craftService;
    private final UserRepository userRepository;
    private final CategoryService categoryService;
    private final AttributeDefinitionService attributeDefinitionService;
    private final AttributeOptionService attributeOptionService;
    private final UnitService unitService;
    private final CraftAttributeValueService craftAttributeValueService;
    private final CraftImageService craftImageService;
    private final CraftPartService craftPartService;

    public CraftController(
            CraftService craftService,
            UserRepository userRepository,
            CategoryService categoryService,
            AttributeDefinitionService attributeDefinitionService,
            AttributeOptionService attributeOptionService,
            UnitService unitService,
            CraftAttributeValueService craftAttributeValueService,
            CraftImageService craftImageService,
            CraftPartService craftPartService) {

        this.craftService = craftService;
        this.userRepository = userRepository;
        this.categoryService = categoryService;
        this.attributeDefinitionService = attributeDefinitionService;
        this.attributeOptionService = attributeOptionService;
        this.unitService = unitService;
        this.craftAttributeValueService = craftAttributeValueService;
        this.craftImageService = craftImageService;
        this.craftPartService = craftPartService;
    }

    @GetMapping("/my")
    public String showMyCrafts(
            Authentication authentication,
            Model model) {

        User user = userRepository.findByEmail(authentication.getName())
                .orElseThrow(() ->
                        new IllegalStateException("User not found"));

        List<Craft> crafts =
                craftService.getCraftsByUserId(user.getId());

        model.addAttribute("crafts", crafts);

        return "crafts/my-crafts";
    }

    @GetMapping("/{id}")
    public String showCraftDetail(
            @PathVariable Long id,
            Model model) {

        Craft craft = craftService.getActiveCraftById(id);

        model.addAttribute("craft", craft);

        return "crafts/detail";
    }

    @GetMapping("/new")
    public String showCreateForm(Model model) {
        model.addAttribute("craftRequest", new CraftRequest());
        model.addAttribute("categories", categoryService.getAllCategories());
        return "crafts/create";
    }

    @PostMapping
    public String createCraft(
            @ModelAttribute("craftRequest") CraftRequest request,
            @RequestParam(value = "files", required = false)
            List<MultipartFile> files,
            Authentication authentication) {

        User user = userRepository.findByEmail(authentication.getName())
                .orElseThrow(() -> new IllegalStateException("User not found"));

        processCategories(request, user);

        // First create and save the Craft
        Craft savedCraft = craftService.createCraft(request, user);

        // Then upload images using the generated Craft ID
        if (files != null && files.stream().anyMatch(file ->
                file != null && !file.isEmpty())) {

            craftImageService.uploadImages(
                    savedCraft.getId(),
                    user.getId(),
                    files
            );
        }

        return "redirect:/crafts/my";
    }

    @GetMapping("/{id}/edit")
    public String showEditForm(
            @PathVariable Long id,
            Authentication authentication,
            Model model) {

        User user = userRepository.findByEmail(authentication.getName())
                .orElseThrow(() ->
                        new IllegalStateException("User not found"));

        Craft craft = craftService.getCraftForEditing(id, user);

        CraftRequest request = new CraftRequest();

        request.setTitle(craft.getTitle());
        request.setDescription(craft.getDescription());
        request.setBackstory(craft.getBackstory());
        request.setLatitude(craft.getLatitude());
        request.setLongitude(craft.getLongitude());

        request.setCategoryIds(
                craft.getCategories().stream()
                        .map(Category::getId)
                        .toList()
        );

        request.setAttributeValues(
                craftAttributeValueService.getValuesForEditing(craft.getId())
        );

        request.setParts(
                craftPartService.getPartsByCraftId(craft.getId())
                        .stream()
                        .map(part -> {
                            CraftPartRequest partRequest = new CraftPartRequest();
                            partRequest.setId(part.getId());
                            partRequest.setName(part.getName());
                            partRequest.setDescription(part.getDescription());
                            return partRequest;
                        })
                        .toList()
        );


        model.addAttribute("craftRequest", request);
        model.addAttribute("craftId", craft.getId());
        model.addAttribute("categories", categoryService.getAllCategories());

        return "crafts/edit";
    }

    @PostMapping("/{id}")
    public String updateCraft(
            @PathVariable Long id,
            @ModelAttribute("craftRequest") CraftRequest request,
            Authentication authentication) {

        User user = userRepository.findByEmail(authentication.getName())
                .orElseThrow(() ->
                        new IllegalStateException("User not found"));

        processCategories(request, user);

        craftService.updateCraft(id, request, user);

        return "redirect:/crafts/my";
    }

    private void processCategories(CraftRequest request, User user) {

        List<Long> categoryIds = request.getCategoryIds() == null
                ? new ArrayList<>()
                : new ArrayList<>(request.getCategoryIds());

        if (request.getNewCategoryNames() != null) {

            for (String name : request.getNewCategoryNames()) {

                if (name == null || name.isBlank()) {
                    continue;
                }

                Category category = categoryService.createOrGetCategory(name, user);

                if (!categoryIds.contains(category.getId())) {
                    categoryIds.add(category.getId());
                }
            }
        }

        request.setCategoryIds(categoryIds);
    }

    @GetMapping("/attributes")
    @ResponseBody
    public List<CraftAttributeResponse> getCraftAttributes(
            @RequestParam(required = false) List<Long> categoryIds) {

        List<AttributeDefinition> attributes =
                attributeDefinitionService.getAttributes(
                        categoryIds, ApplicableLevel.CRAFT);

        return attributes.stream()
                .map(attribute -> {

                    List<CraftAttributeResponse.OptionResponse> options =
                            attributeOptionService
                                    .getActiveOptions(attribute.getId())
                                    .stream()
                                    .map(option ->
                                            new CraftAttributeResponse.OptionResponse(
                                                    option.getId(),
                                                    option.getValue(),
                                                    option.getDescription(),
                                                    option.getColorHex()
                                            ))
                                    .toList();

                    List<CraftAttributeResponse.UnitResponse> units =
                            unitService.getSupportedUnits(attribute.getId())
                                    .stream()
                                    .map(unit ->
                                            new CraftAttributeResponse.UnitResponse(
                                                    unit.getId(),
                                                    unit.getName(),
                                                    unit.getSymbol()
                                            ))
                                    .toList();

                    return new CraftAttributeResponse(
                            attribute.getId(),
                            attribute.getName(),
                            attribute.getType().name(),
                            attribute.isMultiSelect(),
                            attribute.isAllowOther(),
                            options,
                            units
                    );
                })
                .toList();
    }

    @PostMapping("/{id}/images")
    public String uploadCraftImages(
            @PathVariable Long id,
            @RequestParam("files") List<MultipartFile> files,
            Authentication authentication,
            RedirectAttributes redirectAttributes) {

        User user = userRepository.findByEmail(authentication.getName())
                .orElseThrow(() -> new IllegalStateException("User not found"));

        craftImageService.uploadImages(id, user.getId(), files);

        redirectAttributes.addFlashAttribute(
                "successMessage",
                "Images uploaded successfully."
        );

        return "redirect:/crafts/" + id;
    }

    @PostMapping("/{id}/deactivate")
    public String deactivateCraft(@PathVariable Long id,
                                  Authentication authentication) {

        User user = userRepository.findByEmail(authentication.getName())
                .orElseThrow();

        craftService.deactivateCraft(id, user);

        return "redirect:/crafts/my";
    }

    @PostMapping("/{id}/reactivate")
    public String reactivateCraft(@PathVariable Long id,
                                  Authentication authentication) {

        User user = userRepository.findByEmail(authentication.getName())
                .orElseThrow();

        craftService.reactivateCraft(id, user);

        return "redirect:/crafts/my";
    }
}
