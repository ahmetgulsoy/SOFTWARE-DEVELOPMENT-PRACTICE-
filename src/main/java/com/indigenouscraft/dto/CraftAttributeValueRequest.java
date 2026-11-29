
package com.indigenouscraft.dto;

import java.math.BigDecimal;
import java.util.List;

public class CraftAttributeValueRequest {

    private Long attributeId;
    private List<Long> optionIds;
    private List<String> otherValues;
    private String valueText;
    private BigDecimal valueNumber;
    private List<String> valueHexes;
    private Long unitId;

    // Getters and Setters

    public Long getAttributeId() {
        return attributeId;
    }

    public void setAttributeId(Long attributeId) {
        this.attributeId = attributeId;
    }

    public List<Long> getOptionIds() {
        return optionIds;
    }

    public void setOptionIds(List<Long> optionIds) {
        this.optionIds = optionIds;
    }

    public List<String> getOtherValues() {
        return otherValues;
    }

    public void setOtherValues(List<String> otherValues) {
        this.otherValues = otherValues;
    }

    public String getValueText() {
        return valueText;
    }

    public void setValueText(String valueText) {
        this.valueText = valueText;
    }

    public BigDecimal getValueNumber() {
        return valueNumber;
    }

    public void setValueNumber(BigDecimal valueNumber) {
        this.valueNumber = valueNumber;
    }

    public List<String> getValueHexes() {
        return valueHexes;
    }

    public void setValueHexes(List<String> valueHexes) {
        this.valueHexes = valueHexes;
    }

    public Long getUnitId() {
        return unitId;
    }

    public void setUnitId(Long unitId) {
        this.unitId = unitId;
    }
}
