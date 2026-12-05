package com.indigenouscraft.dto;

import com.indigenouscraft.enums.ReportReason;
import jakarta.validation.constraints.NotNull;

public record ReportForm(@NotNull ReportReason reason, String description) {
}
