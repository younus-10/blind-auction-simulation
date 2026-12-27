package com.blindauction.dto;

import com.blindauction.entity.AuctionStatus;
import com.blindauction.entity.Bid;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * Privacy-safe DTO representing a bidder's OWN bid record.
 */
public record BidderBidView(
        Long id,
        Long auctionId,
        String auctionTitle,
        String itemName,
        String imageUrl,
        AuctionStatus auctionStatus,
        BigDecimal amount,
        boolean active,
        String note,
        LocalDateTime submittedAt,
        LocalDateTime auctionEndTime
) {
    public static BidderBidView from(Bid bid) {
        return new BidderBidView(
                bid.getId(),
                bid.getAuction().getId(),
                bid.getAuction().getTitle(),
                bid.getAuction().getItemName(),
                bid.getAuction().getImageUrl() != null && !bid.getAuction().getImageUrl().isBlank()
                        ? bid.getAuction().getImageUrl() : "/images/lot-default.svg",
                bid.getAuction().getStatus(),
                bid.getAmount(),
                bid.isActive(),
                bid.getNote(),
                bid.getSubmittedAt(),
                bid.getAuction().getEndTime()
        );
    }
}
