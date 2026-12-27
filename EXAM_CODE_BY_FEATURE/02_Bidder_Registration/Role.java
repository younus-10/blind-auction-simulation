package com.blindauction.entity;

/**
 * Defines user authorization roles used by Spring Security.
 */
public enum Role {
    ROLE_ADMIN("Administrator"),
    ROLE_BIDDER("Bidder");

    private final String displayName;

    Role(String displayName) {
        this.displayName = displayName;
    }

    public String getDisplayName() {
        return displayName;
    }
}
