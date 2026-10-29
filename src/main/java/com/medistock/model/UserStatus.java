package com.medistock.model;

/**
 * Account lifecycle and registration approval statuses.
 */
public enum UserStatus {
    PENDING("Pending Approval"),
    ACTIVE("Active"),
    DISABLED("Disabled"),
    REJECTED("Rejected");

    private final String displayName;

    UserStatus(String displayName) {
        this.displayName = displayName;
    }

    public String getDisplayName() {
        return displayName;
    }
}
