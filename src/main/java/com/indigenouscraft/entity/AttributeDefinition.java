
package com.indigenouscraft.entity;

import com.indigenouscraft.enums.ApplicableLevel;
import com.indigenouscraft.enums.AttributeType;
import jakarta.persistence.*;
import java.util.Set;
import java.util.HashSet;
import java.util.List;
import java.util.ArrayList;

import java.time.LocalDateTime;

@Entity
@Table(
        name = "attribute_definition",
        uniqueConstraints = {
                @UniqueConstraint(
                        name = "uk_attribute_definition_name",
                        columnNames = "name"
                )
        }
)
public class AttributeDefinition {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private String name;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private AttributeType type;

    @Column(name = "multi_select", nullable = false)
    private boolean multiSelect = false;

    @Column(name = "allow_other", nullable = false)
    private boolean allowOther = false;

    @Column(name = "is_common", nullable = false)
    private boolean common = false;

    @Enumerated(EnumType.STRING)
    @Column(name = "applicable_level", nullable = false)
    private ApplicableLevel applicableLevel;

    @Column(name = "is_active", nullable = false)
    private boolean active = true;

    @Column(name = "sort_order", nullable = false)
    private Integer sortOrder = 0;

    @Column(name = "created_at", nullable = false)
    private LocalDateTime createdAt;

    @ManyToMany(mappedBy = "attributes")
    private Set<Category> categories = new HashSet<>();

    @OneToMany(
            mappedBy = "attribute",
            cascade = CascadeType.ALL,
            orphanRemoval = true
    )
    private List<AttributeOption> options = new ArrayList<>();

    @ManyToMany
    @JoinTable(
            name = "attribute_unit",
            joinColumns = @JoinColumn(name = "attribute_id"),
            inverseJoinColumns = @JoinColumn(name = "unit_id")
    )
    private Set<Unit> supportedUnits = new HashSet<>();

    @PrePersist
    protected void onCreate() {
        createdAt = LocalDateTime.now();
    }

    // Getters and Setters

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

    public AttributeType getType() {
        return type;
    }

    public void setType(AttributeType type) {
        this.type = type;
    }

    public boolean isMultiSelect() {
        return multiSelect;
    }

    public void setMultiSelect(boolean multiSelect) {
        this.multiSelect = multiSelect;
    }

    public boolean isAllowOther() {
        return allowOther;
    }

    public void setAllowOther(boolean allowOther) {
        this.allowOther = allowOther;
    }

    public boolean isCommon() {
        return common;
    }

    public void setCommon(boolean common) {
        this.common = common;
    }

    public ApplicableLevel getApplicableLevel() {
        return applicableLevel;
    }

    public void setApplicableLevel(ApplicableLevel applicableLevel) {
        this.applicableLevel = applicableLevel;
    }

    public boolean isActive() {
        return active;
    }

    public void setActive(boolean active) {
        this.active = active;
    }

    public Integer getSortOrder() {
        return sortOrder;
    }

    public void setSortOrder(Integer sortOrder) {
        this.sortOrder = sortOrder;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }

    public Set<Category> getCategories() {
        return categories;
    }

    public void setCategories(Set<Category> categories) {
        this.categories = categories;
    }

    public List<AttributeOption> getOptions() {
        return options;
    }

    public void setOptions(List<AttributeOption> options) {
        this.options = options;
    }

    public Set<Unit> getSupportedUnits() {
        return supportedUnits;
    }

    public void setSupportedUnits(Set<Unit> supportedUnits) {
        this.supportedUnits = supportedUnits;
    }
}
