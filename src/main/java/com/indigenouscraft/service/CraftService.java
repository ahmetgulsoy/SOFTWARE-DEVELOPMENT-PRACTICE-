package com.indigenouscraft.service;

import com.indigenouscraft.dto.CraftRequest;
import com.indigenouscraft.entity.Craft;
import com.indigenouscraft.entity.User;
import com.indigenouscraft.repository.CraftRepository;
import org.springframework.stereotype.Service;
import java.util.List;
import java.util.ArrayList;
import jakarta.persistence.EntityNotFoundException;
import org.springframework.security.access.AccessDeniedException;
import com.indigenouscraft.repository.CategoryRepository;
import com.indigenouscraft.entity.Category;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.HashSet;
import org.springframework.transaction.annotation.Transactional;
import com.indigenouscraft.dto.CraftPartRequest;
import com.indigenouscraft.entity.CraftPart;


@Service
public class CraftService {

    private final CraftRepository craftRepository;
    private final CategoryRepository categoryRepository;
    private final CraftAttributeValueService craftAttributeValueService;
    private final CraftPartService craftPartService;
    private final PartPropertyService partPropertyService;

    public CraftService(CraftRepository craftRepository,
                        CategoryRepository categoryRepository,
                        CraftAttributeValueService craftAttributeValueService,
                        CraftPartService craftPartService,
                        PartPropertyService partPropertyService) {

        this.craftRepository = craftRepository;
        this.categoryRepository = categoryRepository;
        this.craftAttributeValueService = craftAttributeValueService;
        this.craftPartService = craftPartService;
        this.partPropertyService = partPropertyService;

    }

    @Transactional
    public Craft createCraft(CraftRequest request, User user) {

        Craft craft = new Craft();
        craft.setTitle(request.getTitle());
        craft.setDescription(request.getDescription());
        craft.setBackstory(request.getBackstory());
        craft.setLatitude(request.getLatitude());
        craft.setLongitude(request.getLongitude());
        craft.setUser(user);
        craft.setCategories(getCategoriesByIds(request.getCategoryIds()));

        // Save Craft first to generate its ID.
        Craft savedCraft = craftRepository.save(craft);

        // Then validate and save its dynamic attribute values.
        craftAttributeValueService.syncValues(
                savedCraft, request.getAttributeValues());

        // Save Parts associated with the Craft.
        if (request.getParts() != null) {
            for (CraftPartRequest partRequest : request.getParts()) {
                CraftPart savedPart = craftPartService.createPart(
                        savedCraft.getId(),
                        partRequest.getName(),
                        partRequest.getDescription()
                );
                partRequest.setId(savedPart.getId());
                partPropertyService.syncValues(savedPart,
                        new ArrayList<>(savedCraft.getCategories()), partRequest.getAttributeValues(), true);
            }
        }
        return savedCraft;
    }

    public List<Craft> getCraftsByUserId(Long userId) {
        return craftRepository.findAllByUser_Id(userId);
    }

    public Craft getCraftById(Long craftId) {
        return craftRepository.findById(craftId)
                .orElseThrow(() ->
                        new EntityNotFoundException("Craft not found"));
    }


    public Craft getCraftForEditing(Long craftId, User user) {

        return craftRepository.findByIdAndUser_Id(craftId, user.getId())
                .orElseThrow(() ->
                        new EntityNotFoundException("Craft not found"));
    }

    @Transactional
    public Craft updateCraft(Long craftId, CraftRequest request, User user) {

        Craft craft = getCraftForEditing(craftId, user);

        craft.setTitle(request.getTitle());
        craft.setDescription(request.getDescription());
        craft.setBackstory(request.getBackstory());
        craft.setLatitude(request.getLatitude());
        craft.setLongitude(request.getLongitude());
        craft.setCategories(getCategoriesByIds(request.getCategoryIds()));

        // Update dynamic attribute values according to the request.
        craftAttributeValueService.syncValues(
                craft, request.getAttributeValues());

        syncParts(craft, request.getParts());

        return craftRepository.save(craft);
    }

    public List<Craft> getAllActiveCrafts() {
        return craftRepository.findAllActive();
    }

    private Set<Category> getCategoriesByIds(List<Long> categoryIds) {

        if (categoryIds == null || categoryIds.isEmpty()) {
            return new HashSet<>();
        }

        return categoryIds.stream()
                .map(id -> categoryRepository.findById(id)
                        .orElseThrow(() ->
                                new EntityNotFoundException("Category not found: " + id)))
                .collect(Collectors.toSet());
    }

    private void syncParts(Craft craft, List<CraftPartRequest> partRequests) {

        List<CraftPart> existingParts =
                craftPartService.getPartsByCraftId(craft.getId());

        Set<Long> submittedPartIds = new HashSet<>();

        if (partRequests != null) {

            for (CraftPartRequest partRequest : partRequests) {

                if (partRequest.getId() == null) {

                    // Create a new Part
                    CraftPart createdPart = craftPartService.createPart(
                            craft.getId(),
                            partRequest.getName(),
                            partRequest.getDescription()
                    );
                    partRequest.setId(createdPart.getId());
                    partPropertyService.syncValues(createdPart,
                            new ArrayList<>(craft.getCategories()), partRequest.getAttributeValues(),
                            partRequest.isPropertiesSubmitted());

                } else {

                    // Update an existing Part
                    CraftPart updatedPart = craftPartService.updatePart(
                            craft.getId(),
                            partRequest.getId(),
                            partRequest.getName(),
                            partRequest.getDescription()
                    );
                    partPropertyService.syncValues(updatedPart,
                            new ArrayList<>(craft.getCategories()), partRequest.getAttributeValues(),
                            partRequest.isPropertiesSubmitted());

                    submittedPartIds.add(partRequest.getId());
                }
            }
        }

        // Delete Parts removed from the form
        for (CraftPart existingPart : existingParts) {

            if (!submittedPartIds.contains(existingPart.getId())) {
                craftPartService.deletePart(
                        craft.getId(),
                        existingPart.getId()
                );
            }
        }
    }


    public Craft getActiveCraftById(Long craftId) {
        return craftRepository.findActiveById(craftId)
                .orElseThrow(() ->
                        new org.springframework.web.server.ResponseStatusException(
                                org.springframework.http.HttpStatus.NOT_FOUND, "Craft not found"));
    }

    public void deactivateCraft(Long craftId, User user) {

        Craft craft = getCraftForEditing(craftId, user);

        craft.setActive(false);

        craftRepository.save(craft);
    }

    public void reactivateCraft(Long craftId, User user) {

        Craft craft = getCraftById(craftId);

        if (!craft.getUser().getId().equals(user.getId())) {
            throw new AccessDeniedException("Access denied");
        }

        craft.setActive(true);

        craftRepository.save(craft);
    }

}
