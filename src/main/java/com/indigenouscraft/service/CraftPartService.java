package com.indigenouscraft.service;

import com.indigenouscraft.entity.Craft;
import com.indigenouscraft.entity.CraftPart;
import com.indigenouscraft.repository.CraftRepository;
import com.indigenouscraft.repository.CraftPartRepository;

import jakarta.persistence.EntityNotFoundException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class CraftPartService {

    private final CraftPartRepository craftPartRepository;
    private final CraftRepository craftRepository;

    public CraftPartService(
            CraftPartRepository craftPartRepository,
            CraftRepository craftRepository) {
        this.craftPartRepository = craftPartRepository;
        this.craftRepository = craftRepository;
    }

    // Create a new Part
    @Transactional
    public CraftPart createPart(Long craftId, String name, String description) {

        Craft craft = craftRepository.findById(craftId)
                .orElseThrow(() ->
                        new EntityNotFoundException("Craft not found with id: " + craftId));

        CraftPart part = new CraftPart();
        part.setCraft(craft);
        part.setName(name);
        part.setDescription(description);

        return craftPartRepository.save(part);
    }

    // Get all Parts belonging to a Craft
    @Transactional(readOnly = true)
    public List<CraftPart> getPartsByCraftId(Long craftId) {

        if (!craftRepository.existsById(craftId)) {
            throw new EntityNotFoundException("Craft not found with id: " + craftId);
        }

        return craftPartRepository.findByCraft_IdOrderBySortOrderAsc(craftId);
    }

    // Get a specific Part
    @Transactional(readOnly = true)
    public CraftPart getPartById(Long craftId, Long partId) {

        CraftPart part = craftPartRepository.findById(partId)
                .orElseThrow(() ->
                        new EntityNotFoundException("Part not found with id: " + partId));

        if (!part.getCraft().getId().equals(craftId)) {
            throw new EntityNotFoundException("Part does not belong to this Craft.");
        }

        return part;
    }

    // Update a Part
    @Transactional
    public CraftPart updatePart(
            Long craftId,
            Long partId,
            String name,
            String description) {

        CraftPart part = getPartById(craftId, partId);

        part.setName(name);
        part.setDescription(description);

        return craftPartRepository.save(part);
    }

    // Delete a Part
    @Transactional
    public void deletePart(Long craftId, Long partId) {

        CraftPart part = getPartById(craftId, partId);

        craftPartRepository.delete(part);
    }
}