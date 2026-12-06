package com.indigenouscraft.dto;
import java.util.ArrayList;
import java.util.List;
import com.indigenouscraft.dto.CraftAttributeValueRequest;
import jakarta.validation.Valid;

public class CraftRequest {

    private String title;
    private String description;
    private String backstory;
    private Double latitude;
    private Double longitude;
    private List<Long> categoryIds;
    private List<String> newCategoryNames;
    private List<CraftAttributeValueRequest> attributeValues;
    @Valid
    private List<CraftPartRequest> parts = new ArrayList<>();

    // Getters and Setters


    public String getTitle() {
        return title;
    }

    public void setTitle(String title) {
        this.title = title;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public String getBackstory() {
        return backstory;
    }

    public void setBackstory(String backstory) {
        this.backstory = backstory;
    }

    public Double getLatitude() {
        return latitude;
    }

    public void setLatitude(Double latitude) {
        this.latitude = latitude;
    }

    public Double getLongitude() {
        return longitude;
    }

    public void setLongitude(Double longitude) {
        this.longitude = longitude;
    }
    public List<Long> getCategoryIds() {
        return categoryIds;
    }

    public void setCategoryIds(List<Long> categoryIds) {
        this.categoryIds = categoryIds;
    }

    public List<String> getNewCategoryNames() {
        return newCategoryNames;
    }

    public void setNewCategoryNames(List<String> newCategoryNames) {
        this.newCategoryNames = newCategoryNames;
    }

    public List<CraftAttributeValueRequest> getAttributeValues() {
        return attributeValues;
    }

    public void setAttributeValues(List<CraftAttributeValueRequest> attributeValues) {
        this.attributeValues = attributeValues;
    }

    public List<CraftPartRequest> getParts() {
        return parts;
    }

    public void setParts(List<CraftPartRequest> parts) {
        this.parts = parts;
    }
}
