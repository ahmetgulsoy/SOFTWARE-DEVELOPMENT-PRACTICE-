package com.indigenouscraft.enums;

public enum NumericComparisonOperator {
    EQUAL("="), LESS_THAN("<"), LESS_THAN_OR_EQUAL("<="),
    GREATER_THAN(">"), GREATER_THAN_OR_EQUAL(">=");

    private final String sqlToken;

    NumericComparisonOperator(String sqlToken) {
        this.sqlToken = sqlToken;
    }

    public String sqlToken() {
        return sqlToken;
    }

    public static NumericComparisonOperator fromToken(String token) {
        for (NumericComparisonOperator operator : values()) {
            if (operator.sqlToken.equals(token)) return operator;
        }
        throw new IllegalArgumentException("Invalid numeric comparison operator.");
    }
}
