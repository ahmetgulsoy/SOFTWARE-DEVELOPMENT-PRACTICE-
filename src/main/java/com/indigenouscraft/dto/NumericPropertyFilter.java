package com.indigenouscraft.dto;

import java.math.BigDecimal;

public record NumericPropertyFilter(BigDecimal value, String operator, Long unitId) {
}
