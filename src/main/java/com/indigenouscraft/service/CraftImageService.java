package com.indigenouscraft.service;

import com.indigenouscraft.entity.Craft;
import com.indigenouscraft.entity.CraftImage;
import com.indigenouscraft.repository.CraftImageRepository;
import com.indigenouscraft.repository.CraftRepository;
import jakarta.persistence.EntityNotFoundException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

@Service
public class CraftImageService {

    private static final int MAX_IMAGES_PER_CRAFT = 10;
    private static final long MAX_FILE_SIZE = 5 * 1024 * 1024;

    private final CraftRepository craftRepository;
    private final CraftImageRepository craftImageRepository;
    private final ImageStorageService imageStorageService;

    public CraftImageService(
            CraftRepository craftRepository,
            CraftImageRepository craftImageRepository,
            ImageStorageService imageStorageService
    ) {
        this.craftRepository = craftRepository;
        this.craftImageRepository = craftImageRepository;
        this.imageStorageService = imageStorageService;
    }

    @Transactional(readOnly = true)
    public List<CraftImage> getImagesForCraft(Long craftId) {
        return craftImageRepository.findByCraftIdOrderByPositionAsc(craftId);
    }

    @Transactional
    public void deleteImage(Long craftId, Long imageId, Long userId) {
        craftRepository.findByIdAndUser_Id(craftId, userId)
                .orElseThrow(() -> new EntityNotFoundException(
                        "Craft not found or access denied."));

        CraftImage image = craftImageRepository.findByIdAndCraftId(imageId, craftId)
                .orElseThrow(() -> new EntityNotFoundException("Craft image not found."));

        craftImageRepository.delete(image);
        craftImageRepository.flush();

        imageStorageService.delete(image.getStorageKey());

        List<CraftImage> remainingImages =
                craftImageRepository.findByCraftIdOrderByPositionAsc(craftId);
        for (int index = 0; index < remainingImages.size(); index++) {
            remainingImages.get(index).setPosition(index + 1);
        }
    }

    @Transactional
    public List<CraftImage> uploadImages(
            Long craftId,
            Long userId,
            List<MultipartFile> files
    ) {
        // 1. Check whether the Craft belongs to the user
        Craft craft = craftRepository.findByIdAndUser_Id(craftId, userId)
                .orElseThrow(() ->
                        new EntityNotFoundException("Craft not found or access denied.")
                );

        // 2. Remove empty files
        List<MultipartFile> validFiles = files.stream()
                .filter(file -> file != null && !file.isEmpty())
                .toList();

        if (validFiles.isEmpty()) {
            throw new IllegalArgumentException("At least one image must be provided.");
        }

        // 3. Check maximum image count
        long existingImageCount = craftImageRepository.countByCraftId(craftId);

        if (existingImageCount + validFiles.size() > MAX_IMAGES_PER_CRAFT) {
            throw new IllegalArgumentException(
                    "A Craft can have a maximum of 10 images."
            );
        }

        // 4. Validate all files before uploading
        for (MultipartFile file : validFiles) {
            validateImage(file);
        }

        List<CraftImage> uploadedImages = new ArrayList<>();
        List<String> uploadedStorageKeys = new ArrayList<>();

        try {
            int position = (int) existingImageCount + 1;

            // 5. Upload images to Cloudinary and create metadata
            for (MultipartFile file : validFiles) {

                StoredImage storedImage = imageStorageService.upload(file);

                uploadedStorageKeys.add(storedImage.storageKey());

                CraftImage craftImage = new CraftImage();
                craftImage.setCraft(craft);
                craftImage.setStorageKey(storedImage.storageKey());
                craftImage.setImageUrl(storedImage.imageUrl());
                craftImage.setContentType(storedImage.contentType());
                craftImage.setSizeBytes((int) storedImage.sizeBytes());
                craftImage.setPosition(position++);

                uploadedImages.add(craftImage);
            }

            // 6. Save image metadata in PostgreSQL
            return craftImageRepository.saveAllAndFlush(uploadedImages);

        } catch (RuntimeException e) {

            // 7. Clean up Cloudinary files if database saving fails
            for (String storageKey : uploadedStorageKeys) {
                try {
                    imageStorageService.delete(storageKey);
                } catch (RuntimeException cleanupException) {
                    e.addSuppressed(cleanupException);
                }
            }

            throw e;
        }
    }

    private void validateImage(MultipartFile file) {

        if (file.getSize() > MAX_FILE_SIZE) {
            throw new IllegalArgumentException(
                    "Each image must not exceed 5 MB."
            );
        }

        String contentType = file.getContentType();

        if (!"image/jpeg".equals(contentType)
                && !"image/png".equals(contentType)) {
            throw new IllegalArgumentException(
                    "Only JPEG and PNG images are supported."
            );
        }

        try {
            byte[] fileBytes = file.getBytes();

            boolean isJpeg = fileBytes.length >= 3
                    && (fileBytes[0] & 0xFF) == 0xFF
                    && (fileBytes[1] & 0xFF) == 0xD8
                    && (fileBytes[2] & 0xFF) == 0xFF;

            boolean isPng = fileBytes.length >= 8
                    && (fileBytes[0] & 0xFF) == 0x89
                    && fileBytes[1] == 0x50
                    && fileBytes[2] == 0x4E
                    && fileBytes[3] == 0x47
                    && fileBytes[4] == 0x0D
                    && fileBytes[5] == 0x0A
                    && fileBytes[6] == 0x1A
                    && fileBytes[7] == 0x0A;

            if (!isJpeg && !isPng) {
                throw new IllegalArgumentException(
                        "The uploaded file is not a valid JPEG or PNG image."
                );
            }

        } catch (IOException e) {
            throw new RuntimeException("Could not read the uploaded image.", e);
        }
    }
}
