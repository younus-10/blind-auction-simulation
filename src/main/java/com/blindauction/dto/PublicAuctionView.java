package com.blindauction.dto;

import com.blindauction.entity.Auction;
import com.blindauction.entity.AuctionStatus;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

/**
 * Privacy-safe auction card/detail DTO for public visitors and bidders.
 *
 * <p>Strictly excludes all other bidders' bids, highest/lowest bid values,
 * rankings, and identities while an auction is Upcoming or Active.</p>
 */
public record PublicAuctionView(
        Long id,
        String title,
        String itemName,
        String category,
        String description,
        String imageUrl,
        BigDecimal startingBid,
        LocalDateTime startTime,
        LocalDateTime endTime,
        AuctionStatus status,
        boolean acceptingBids,
        String startTimeIso,
        String endTimeIso
) {
    private static final DateTimeFormatter ISO = DateTimeFormatter.ISO_LOCAL_DATE_TIME;

    public static PublicAuctionView from(Auction a, LocalDateTime now) {
        return new PublicAuctionView(
                a.getId(),
                a.getTitle(),
                a.getItemName(),
                a.getCategory() != null && !a.getCategory().isBlank() ? a.getCategory() : "Collectible",
                a.getDescription(),
                a.getImageUrl() != null && !a.getImageUrl().isBlank() ? a.getImageUrl() : "/images/lot-default.svg",
                a.getStartingBid(),
                a.getStartTime(),
                a.getEndTime(),
                a.getStatus(),
                a.isAcceptingBids(now),
                a.getStartTime().format(ISO),
                a.getEndTime().format(ISO)
        );
    }
}
