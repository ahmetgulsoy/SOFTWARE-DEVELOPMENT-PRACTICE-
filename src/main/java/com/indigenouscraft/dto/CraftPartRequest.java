package com.indigenouscraft.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import org.springframework.web.multipart.MultipartFile;
import java.util.ArrayList;
import java.util.List;

public class CraftPartRequest {

    private Long id;

    @NotBlank(message = "Part name is required")
    @Size(max = 150, message = "Part name cannot exceed 150 characters")
    private String name;

    private String description;

    private List<MultipartFile> imageFiles = new ArrayList<>();
    private List<CraftAttributeValueRequest> attributeValues = new ArrayList<>();
    private boolean propertiesSubmitted;

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }
    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public List<MultipartFile> getImageFiles() { return imageFiles; }
    public void setImageFiles(List<MultipartFile> imageFiles) { this.imageFiles = imageFiles; }
    public List<CraftAttributeValueRequest> getAttributeValues() { return attributeValues; }
    public void setAttributeValues(List<CraftAttributeValueRequest> attributeValues) {
        this.attributeValues = attributeValues;
    }
    public boolean isPropertiesSubmitted() { return propertiesSubmitted; }
    public void setPropertiesSubmitted(boolean propertiesSubmitted) {
        this.propertiesSubmitted = propertiesSubmitted;
    }
}
