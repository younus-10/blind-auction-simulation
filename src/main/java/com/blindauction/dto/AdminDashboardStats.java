package com.blindauction.dto;

/**
 * KPI summary metrics displayed on the Administrator Dashboard.
 */
public record AdminDashboardStats(
        long totalUsers,
        long totalBidders,
        long totalAuctions,
        long activeAuctions,
        long upcomingAuctions,
        long completedAuctions,
        long cancelledAuctions,
        long totalBids,
        long totalWinners
) {
}
