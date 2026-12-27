package com.blindauction.dto;

/**
 * KPI summary metrics displayed on the Bidder Dashboard.
 */
public record BidderDashboardStats(
        long participatedAuctions,
        long activeAuctions,
        long upcomingAuctions,
        long completedAuctions,
        long myActiveBids,
        long myTotalBids,
        long myWinningAuctions
) {
}
