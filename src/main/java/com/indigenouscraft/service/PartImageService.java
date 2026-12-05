package com.indigenouscraft.service;

import com.indigenouscraft.entity.CraftPart;
import com.indigenouscraft.entity.PartImage;
import com.indigenouscraft.repository.CraftPartRepository;
import com.indigenouscraft.repository.PartImageRepository;
import jakarta.persistence.EntityNotFoundException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

@Service
public class PartImageService {

    private static final int MAX_IMAGES_PER_PART = 5;
    private static final long MAX_FILE_SIZE = 5 * 1024 * 1024;

    private final CraftPartRepository craftPartRepository;
    private final CraftService crafts;
    private final PartImageRepository partImageRepository;
    private final ImageStorageService imageStorageService;

    public PartImageService(CraftPartRepository craftPartRepository, CraftService crafts,
                            PartImageRepository partImageRepository,
                            ImageStorageService imageStorageService) {
        this.craftPartRepository = craftPartRepository;
        this.crafts = crafts;
        this.partImageRepository = partImageRepository;
        this.imageStorageService = imageStorageService;
    }

    @Transactional(readOnly = true)
    public List<PartImage> getImagesForPart(Long partId) {
        return partImageRepository.findByCraftPart_IdOrderByPositionAsc(partId);
    }

    @Transactional
    public List<PartImage> uploadImages(Long craftId, Long partId, Long userId, List<MultipartFile> files) {
        CraftPart part = getOwnedPart(craftId, partId, userId);
        List<MultipartFile> validFiles = files == null ? List.of() : files.stream()
                .filter(file -> file != null && !file.isEmpty())
                .toList();

        if (validFiles.isEmpty()) {
            throw new IllegalArgumentException("At least one image must be provided.");
        }

        long existingCount = partImageRepository.countByCraftPart_Id(partId);
        if (existingCount + validFiles.size() > MAX_IMAGES_PER_PART) {
            throw new IllegalArgumentException("A Part can have a maximum of 5 images.");
        }
        validFiles.forEach(this::validateImage);

        List<PartImage> images = new ArrayList<>();
        List<String> uploadedKeys = new ArrayList<>();
        try {
            int position = (int) existingCount + 1;
            for (MultipartFile file : validFiles) {
                StoredImage stored = imageStorageService.upload(file);
                uploadedKeys.add(stored.storageKey());

                PartImage image = new PartImage();
                image.setCraftPart(part);
                image.setStorageKey(stored.storageKey());
                image.setImageUrl(stored.imageUrl());
                image.setContentType(stored.contentType());
                image.setSizeBytes((int) stored.sizeBytes());
                image.setPosition(position++);
                images.add(image);
            }
            return partImageRepository.saveAllAndFlush(images);
        } catch (RuntimeException e) {
            for (String key : uploadedKeys) {
                try {
                    imageStorageService.delete(key);
                } catch (RuntimeException cleanupException) {
                    e.addSuppressed(cleanupException);
                }
            }
            throw e;
        }
    }

    @Transactional
    public void deleteImage(Long craftId, Long partId, Long imageId, Long userId) {
        getOwnedPart(craftId, partId, userId);
        PartImage image = partImageRepository.findByIdAndCraftPart_Id(imageId, partId)
                .orElseThrow(() -> new EntityNotFoundException("Part image not found."));

        partImageRepository.delete(image);
        partImageRepository.flush();
        imageStorageService.delete(image.getStorageKey());

        List<PartImage> remaining = partImageRepository.findByCraftPart_IdOrderByPositionAsc(partId);
        for (int index = 0; index < remaining.size(); index++) {
            remaining.get(index).setPosition(index + 1);
        }
    }

    private CraftPart getOwnedPart(Long craftId, Long partId, Long userId) {
        crafts.lockOwnedEditableCraft(craftId, userId);
        CraftPart part = craftPartRepository.findByIdAndCraft_User_Id(partId, userId)
                .orElseThrow(() -> new EntityNotFoundException("Part not found or access denied."));
        if (!part.getCraft().getId().equals(craftId)) {
            throw new EntityNotFoundException("Part does not belong to this Craft.");
        }
        return part;
    }

    private void validateImage(MultipartFile file) {
        if (file.getSize() > MAX_FILE_SIZE) {
            throw new IllegalArgumentException("Each image must not exceed 5 MB.");
        }
        String contentType = file.getContentType();
        if (!"image/jpeg".equals(contentType) && !"image/png".equals(contentType)) {
            throw new IllegalArgumentException("Only JPEG and PNG images are supported.");
        }
        try {
            byte[] bytes = file.getBytes();
            boolean jpeg = bytes.length >= 3 && (bytes[0] & 0xFF) == 0xFF
                    && (bytes[1] & 0xFF) == 0xD8 && (bytes[2] & 0xFF) == 0xFF;
            boolean png = bytes.length >= 8 && (bytes[0] & 0xFF) == 0x89
                    && bytes[1] == 0x50 && bytes[2] == 0x4E && bytes[3] == 0x47
                    && bytes[4] == 0x0D && bytes[5] == 0x0A
                    && bytes[6] == 0x1A && bytes[7] == 0x0A;
            if (!jpeg && !png) {
                throw new IllegalArgumentException("The uploaded file is not a valid JPEG or PNG image.");
            }
        } catch (IOException e) {
            throw new RuntimeException("Could not read the uploaded image.", e);
        }
    }
}
