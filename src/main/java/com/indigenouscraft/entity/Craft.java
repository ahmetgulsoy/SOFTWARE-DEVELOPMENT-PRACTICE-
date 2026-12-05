
package com.indigenouscraft.entity;
import com.indigenouscraft.entity.Category;
import com.indigenouscraft.enums.CraftStatus;

import jakarta.persistence.*;
import java.time.LocalDateTime;
import com.indigenouscraft.entity.Category;
import jakarta.persistence.ManyToMany;
import jakarta.persistence.JoinTable;
import jakarta.persistence.JoinColumn;
import java.util.Set;
import java.util.HashSet;
import java.util.List;
import java.util.ArrayList;
import jakarta.persistence.OrderBy;



@Entity
@Table(name = "craft")
public class Craft {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 150)
    private String title;

    @Column(nullable = false, columnDefinition = "TEXT")
    private String description;

    @OneToMany(mappedBy = "craft")
    private List<Backstory> backstories = new ArrayList<>();

    private Double latitude;

    private Double longitude;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id", nullable = false)
    private User user;

    @ManyToMany
    @JoinTable(
            name = "craft_category",
            joinColumns = @JoinColumn(name = "craft_id"),
            inverseJoinColumns = @JoinColumn(name = "category_id")
    )
    private Set<Category> categories = new HashSet<>();

    @OneToMany(
            mappedBy = "craft",
            cascade = CascadeType.ALL,
            orphanRemoval = true
    )
    private List<CraftAttributeValue> attributeValues = new ArrayList<>();

    @OneToMany(
            mappedBy = "craft",
            cascade = CascadeType.ALL,
            orphanRemoval = true
    )
    @OrderBy("position ASC")
    private List<CraftImage> craftImages = new ArrayList<>();

    @OneToMany(
            mappedBy = "craft",
            cascade = CascadeType.ALL,
            orphanRemoval = true
    )
    @OrderBy("sortOrder ASC")
    private List<CraftPart> parts = new ArrayList<>();

    @Column(nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private CraftStatus status = CraftStatus.ACTIVE;

    // Getters and Setters

    public Set<Category> getCategories() {
        return categories;
    }

    public void setCategories(Set<Category> categories) {
        this.categories = categories;
    }

    public List<CraftAttributeValue> getAttributeValues() {
        return attributeValues;
    }

    public void setAttributeValues(List<CraftAttributeValue> attributeValues) {
        this.attributeValues = attributeValues;
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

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

    public List<Backstory> getBackstories() {
        return backstories;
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

    public User getUser() {
        return user;
    }

    public void setUser(User user) {
        this.user = user;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }

    public LocalDateTime getUpdatedAt() {
        return updatedAt;
    }

    public void setUpdatedAt(LocalDateTime updatedAt) {
        this.updatedAt = updatedAt;
    }

    private LocalDateTime updatedAt;

    @PrePersist
    protected void onCreate() {
        LocalDateTime now = LocalDateTime.now();
        createdAt = now;
        updatedAt = now;
    }

    @PreUpdate
    protected void onUpdate() {
        updatedAt = LocalDateTime.now();
    }

    public boolean isActive() {
        return status == CraftStatus.ACTIVE;
    }

    public CraftStatus getStatus() {
        return status;
    }

    public void setStatus(CraftStatus status) {
        this.status = status;
    }

    public boolean isSuspended() {
        return status == CraftStatus.SUSPENDED;
    }

    public List<CraftImage> getCraftImages() {
        return craftImages;
    }

    public void setCraftImages(List<CraftImage> craftImages) {
        this.craftImages = craftImages;
    }

    public void addCraftImage(CraftImage image) {
        craftImages.add(image);
        image.setCraft(this);
    }

    public void removeCraftImage(CraftImage image) {
        craftImages.remove(image);
        image.setCraft(null);
    }

    public List<CraftPart> getParts() {
        return parts;
    }

    public void setParts(List<CraftPart> parts) {
        this.parts = parts;
    }

    public void addPart(CraftPart part) {
        parts.add(part);
        part.setCraft(this);
    }

    public void removePart(CraftPart part) {
        parts.remove(part);
        part.setCraft(null);
    }
}
