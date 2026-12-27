package com.blindauction.entity;

/**
 * Lifecycle states of an auction.
 *
 * <ul>
 *     <li>{@link #UPCOMING} — scheduled to start in the future; bidding closed.</li>
 *     <li>{@link #ACTIVE} — currently open for secret bids.</li>
 *     <li>{@link #COMPLETED} — closed after end time or by admin; result finalized.</li>
 *     <li>{@link #CANCELLED} — cancelled by administrator; no winner declared.</li>
 * </ul>
 */
public enum AuctionStatus {
    UPCOMING("Upcoming"),
    ACTIVE("Active"),
    COMPLETED("Completed"),
    CANCELLED("Cancelled");

    private final String displayName;

    AuctionStatus(String displayName) {
        this.displayName = displayName;
    }

    public String getDisplayName() {
        return displayName;
    }
}
