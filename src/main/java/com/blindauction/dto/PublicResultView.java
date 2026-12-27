package com.blindauction.dto;

import com.blindauction.entity.AuctionResult;
import com.blindauction.entity.AuctionStatus;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * Privacy-safe public/bidder view of a completed auction result.
 *
 * <p>NEVER includes losing bidders' amounts, rankings, or identities.</p>
 */
public record PublicResultView(
        Long auctionId,
        String auctionTitle,
        String itemName,
        String imageUrl,
        AuctionStatus auctionStatus,
        boolean hasWinner,
        String winnerName,
        BigDecimal winningAmount,
        boolean tieBreakApplied,
        int totalBidders,
        int totalBids,
        String summaryMessage,
        LocalDateTime determinedAt
) {
    public static PublicResultView from(AuctionResult result) {
        return new PublicResultView(
                result.getAuction().getId(),
                result.getAuction().getTitle(),
                result.getAuction().getItemName(),
                result.getAuction().getImageUrl(),
                result.getAuction().getStatus(),
                result.isHasWinner(),
                result.isHasWinner() && result.getWinner() != null ? result.getWinner().getFullName() : null,
                result.isHasWinner() ? result.getWinningAmount() : null,
                result.isTieBreakApplied(),
                result.getTotalBidders(),
                result.getTotalBids(),
                result.getSummaryMessage(),
                result.getDeterminedAt()
        );
    }
}
