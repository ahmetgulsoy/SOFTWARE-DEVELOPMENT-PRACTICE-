package com.indigenouscraft.dto;

import java.util.List;

public record PropertyDisplay(String name, List<PropertyValueDisplay> values) {
    public record PropertyValueDisplay(String label, String colorHex, String description) {}
}
