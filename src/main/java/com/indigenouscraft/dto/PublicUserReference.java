package com.indigenouscraft.dto;

import com.indigenouscraft.enums.UserStatus;

public record PublicUserReference(Long id, String displayName) {

    public static PublicUserReference from(Long id, String name, String surname, UserStatus status) {
        return switch (status) {
            case ACTIVE -> new PublicUserReference(id, (name + " " + surname).strip());
            case DEACTIVATED -> new PublicUserReference(null, "Deactivated user");
            case PENDING -> new PublicUserReference(null, "Unavailable user");
        };
    }
}
