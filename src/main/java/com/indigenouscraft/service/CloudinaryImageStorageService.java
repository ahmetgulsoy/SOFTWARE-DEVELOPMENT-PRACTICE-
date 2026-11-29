package com.indigenouscraft.service;

import com.cloudinary.Cloudinary;
import com.cloudinary.utils.ObjectUtils;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.util.Map;

@Service
public class CloudinaryImageStorageService implements ImageStorageService {

    private final Cloudinary cloudinary;

    public CloudinaryImageStorageService(Cloudinary cloudinary) {
        this.cloudinary = cloudinary;
    }

    @Override
    public StoredImage upload(MultipartFile file) {

        if (file == null || file.isEmpty()) {
            throw new IllegalArgumentException("Image file cannot be empty.");
        }

        try {
            Map<?, ?> result = cloudinary.uploader().upload(
                    file.getBytes(),
                    ObjectUtils.asMap(
                            "folder", "indigenous-craft/crafts",
                            "resource_type", "image"
                    )
            );

            return new StoredImage(
                    (String) result.get("public_id"),
                    (String) result.get("secure_url"),
                    file.getContentType(),
                    file.getSize()
            );

        } catch (Exception e) {
            e.printStackTrace();
            throw new RuntimeException(
                    "Failed to upload image to Cloudinary: " + e.getMessage(), e
            );
        }
    }

    @Override
    public void delete(String storageKey) {

        try {
            cloudinary.uploader().destroy(
                    storageKey,
                    ObjectUtils.emptyMap()
            );

        } catch (Exception e) {
            throw new RuntimeException("Failed to delete image from Cloudinary.", e);
        }
    }
}