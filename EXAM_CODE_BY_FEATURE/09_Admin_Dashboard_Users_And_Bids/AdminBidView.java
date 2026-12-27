package com.blindauction.dto;

import com.blindauction.entity.AuctionStatus;
import com.blindauction.entity.Bid;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * ADMIN-ONLY DTO exposing full bid records across all bidders for auditing
 * and administration. Must never be passed to bidder or public views.
 */
public record AdminBidView(
        Long id,
        Long auctionId,
        String auctionTitle,
        AuctionStatus auctionStatus,
        Long bidderId,
        String bidderName,
        String bidderEmail,
        BigDecimal amount,
        boolean active,
        String note,
        LocalDateTime submittedAt
) {
    public static AdminBidView from(Bid bid) {
        return new AdminBidView(
                bid.getId(),
                bid.getAuction().getId(),
                bid.getAuction().getTitle(),
                bid.getAuction().getStatus(),
                bid.getBidder().getId(),
                bid.getBidder().getFullName(),
                bid.getBidder().getEmail(),
                bid.getAmount(),
                bid.isActive(),
                bid.getNote(),
                bid.getSubmittedAt()
        );
    }
}
