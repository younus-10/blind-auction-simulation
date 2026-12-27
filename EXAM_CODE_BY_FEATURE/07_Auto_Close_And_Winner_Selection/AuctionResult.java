package com.blindauction.entity;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * Stores the final, immutable outcome of a completed blind auction.
 *
 * <p>The unique constraint on {@code auction_id} guarantees at the database
 * level that a result can never be generated twice for the same auction.</p>
 */
@Entity
@Table(name = "auction_results", uniqueConstraints = {
        @UniqueConstraint(name = "uk_auction_results_auction", columnNames = "auction_id")
})
public class AuctionResult {

    public static final String NO_WINNER_MESSAGE = "NO WINNER — NO VALID BIDS RECEIVED";

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @OneToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "auction_id", nullable = false, unique = true)
    private Auction auction;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "winner_id")
    private User winner;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "winning_bid_id")
    private Bid winningBid;

    @Column(name = "winning_amount", precision = 15, scale = 2)
    private BigDecimal winningAmount;

    @Column(name = "total_bids", nullable = false)
    private int totalBids;

    @Column(name = "total_bidders", nullable = false)
    private int totalBidders;

    @Column(name = "has_winner", nullable = false)
    private boolean hasWinner;

    @Column(name = "tie_break_applied", nullable = false)
    private boolean tieBreakApplied;

    @Column(name = "summary_message", nullable = false, length = 255)
    private String summaryMessage;

    @Column(name = "determined_at", nullable = false, updatable = false)
    private LocalDateTime determinedAt;

    public AuctionResult() {
    }

    @PrePersist
    protected void onCreate() {
        if (this.determinedAt == null) {
            this.determinedAt = LocalDateTime.now();
        }
    }

    // Getters and setters
    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public Auction getAuction() { return auction; }
    public void setAuction(Auction auction) { this.auction = auction; }

    public User getWinner() { return winner; }
    public void setWinner(User winner) { this.winner = winner; }

    public Bid getWinningBid() { return winningBid; }
    public void setWinningBid(Bid winningBid) { this.winningBid = winningBid; }

    public BigDecimal getWinningAmount() { return winningAmount; }
    public void setWinningAmount(BigDecimal winningAmount) { this.winningAmount = winningAmount; }

    public int getTotalBids() { return totalBids; }
    public void setTotalBids(int totalBids) { this.totalBids = totalBids; }

    public int getTotalBidders() { return totalBidders; }
    public void setTotalBidders(int totalBidders) { this.totalBidders = totalBidders; }

    public boolean isHasWinner() { return hasWinner; }
    public void setHasWinner(boolean hasWinner) { this.hasWinner = hasWinner; }

    public boolean isTieBreakApplied() { return tieBreakApplied; }
    public void setTieBreakApplied(boolean tieBreakApplied) { this.tieBreakApplied = tieBreakApplied; }

    public String getSummaryMessage() { return summaryMessage; }
    public void setSummaryMessage(String summaryMessage) { this.summaryMessage = summaryMessage; }

    public LocalDateTime getDeterminedAt() { return determinedAt; }
    public void setDeterminedAt(LocalDateTime determinedAt) { this.determinedAt = determinedAt; }
}
