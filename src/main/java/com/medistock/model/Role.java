package com.medistock.model;

/**
 * User roles for Role-Based Access Control (RBAC).
 */
public enum Role {
    ADMIN("Administrator"),
    PHARMACIST("Pharmacist");

    private final String displayName;

    Role(String displayName) {
        this.displayName = displayName;
    }

    public String getDisplayName() {
        return displayName;
    }
}
