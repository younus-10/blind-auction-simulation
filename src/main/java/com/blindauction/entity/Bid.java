package com.blindauction.entity;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * Represents a single secret bid submitted by a bidder for an auction.
 *
 * <p>Business Rule: A bidder may submit multiple bids for the same auction.
 * Only their latest valid bid has {@code active = true}. Older bids remain
 * persisted with {@code active = false} as historical audit records.</p>
 */
@Entity
@Table(name = "bids", indexes = {
        @Index(name = "idx_bids_auction_bidder_active", columnList = "auction_id, bidder_id, is_active"),
        @Index(name = "idx_bids_auction_active_rank", columnList = "auction_id, is_active, amount, submitted_at"),
        @Index(name = "idx_bids_bidder_submitted", columnList = "bidder_id, submitted_at")
})
public class Bid {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "auction_id", nullable = false)
    private Auction auction;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "bidder_id", nullable = false)
    private User bidder;

    @Column(name = "amount", nullable = false, precision = 15, scale = 2)
    private BigDecimal amount;

    @Column(name = "is_active", nullable = false)
    private boolean active = true;

    @Column(name = "note", length = 250)
    private String note;

    @Column(name = "submitted_at", nullable = false, updatable = false)
    private LocalDateTime submittedAt;

    public Bid() {
    }

    public Bid(Auction auction, User bidder, BigDecimal amount, String note, boolean active) {
        this.auction = auction;
        this.bidder = bidder;
        this.amount = amount;
        this.note = note;
        this.active = active;
    }

    @PrePersist
    protected void onCreate() {
        if (this.submittedAt == null) {
            this.submittedAt = LocalDateTime.now();
        }
    }

    // Getters and setters
    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public Auction getAuction() { return auction; }
    public void setAuction(Auction auction) { this.auction = auction; }

    public User getBidder() { return bidder; }
    public void setBidder(User bidder) { this.bidder = bidder; }

    public BigDecimal getAmount() { return amount; }
    public void setAmount(BigDecimal amount) { this.amount = amount; }

    public boolean isActive() { return active; }
    public void setActive(boolean active) { this.active = active; }

    public String getNote() { return note; }
    public void setNote(String note) { this.note = note; }

    public LocalDateTime getSubmittedAt() { return submittedAt; }
    public void setSubmittedAt(LocalDateTime submittedAt) { this.submittedAt = submittedAt; }
}
