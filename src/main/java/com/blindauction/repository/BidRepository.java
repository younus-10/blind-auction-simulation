package com.blindauction.repository;

import com.blindauction.entity.Bid;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

@Repository
public interface BidRepository extends JpaRepository<Bid, Long> {

    /**
     * Deactivates any previous active bids by this bidder on this auction
     * while preserving them in the database as historical records.
     */
    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query("UPDATE Bid b SET b.active = false WHERE b.auction.id = :auctionId AND b.bidder.id = :bidderId AND b.active = true")
    int deactivatePreviousBids(@Param("auctionId") Long auctionId, @Param("bidderId") Long bidderId);

    /**
     * Returns only the specified bidder's active bid for an auction (privacy-safe).
     */
    Optional<Bid> findFirstByAuctionIdAndBidderIdAndActiveTrueOrderBySubmittedAtDescIdDesc(Long auctionId, Long bidderId);

    /**
     * Returns only the specified bidder's full bid history for an auction (privacy-safe).
     */
    List<Bid> findByAuctionIdAndBidderIdOrderBySubmittedAtDescIdDesc(Long auctionId, Long bidderId);

    /**
     * Returns all active bids owned by the given bidder across all auctions.
     */
    @Query("SELECT b FROM Bid b JOIN FETCH b.auction a WHERE b.bidder.id = :bidderId AND b.active = true ORDER BY b.submittedAt DESC")
    List<Bid> findActiveBidsByBidderWithAuction(@Param("bidderId") Long bidderId);

    /**
     * Returns complete bidding history owned by the given bidder across all auctions.
     */
    @Query("SELECT b FROM Bid b JOIN FETCH b.auction a WHERE b.bidder.id = :bidderId ORDER BY b.submittedAt DESC, b.id DESC")
    List<Bid> findAllBidsByBidderWithAuction(@Param("bidderId") Long bidderId);

    /**
     * Returns top recent bids by the given bidder.
     */
    @Query("SELECT b FROM Bid b JOIN FETCH b.auction a WHERE b.bidder.id = :bidderId ORDER BY b.submittedAt DESC, b.id DESC")
    List<Bid> findRecentBidsByBidder(@Param("bidderId") Long bidderId, org.springframework.data.domain.Pageable pageable);

    long countByBidderId(Long bidderId);

    long countByBidderIdAndActiveTrue(Long bidderId);

    long countByAuctionId(Long auctionId);

    @Query("SELECT COUNT(DISTINCT b.bidder.id) FROM Bid b WHERE b.auction.id = :auctionId")
    long countDistinctBiddersByAuctionId(@Param("auctionId") Long auctionId);

    /**
     * Used ONLY for winner determination inside AuctionResultService after close.
     * Orders strictly by highest amount first, then earliest submission time, then lowest ID.
     */
    @Query("SELECT b FROM Bid b JOIN FETCH b.bidder u " +
           "WHERE b.auction.id = :auctionId AND b.active = true AND b.amount >= :minAmount " +
           "ORDER BY b.amount DESC, b.submittedAt ASC, b.id ASC")
    List<Bid> findValidActiveBidsRanked(@Param("auctionId") Long auctionId, @Param("minAmount") BigDecimal minAmount);

    /**
     * ADMIN ONLY: returns all bids across all auctions (never expose to bidders).
     */
    @Query("SELECT b FROM Bid b JOIN FETCH b.auction a JOIN FETCH b.bidder u " +
           "WHERE (:auctionId IS NULL OR a.id = :auctionId) AND " +
           "(:onlyActive = false OR b.active = true) " +
           "ORDER BY b.submittedAt DESC, b.id DESC")
    List<Bid> findAllBidsForAdmin(@Param("auctionId") Long auctionId, @Param("onlyActive") boolean onlyActive);

    /**
     * ADMIN ONLY: returns recent bidding activity.
     */
    @Query("SELECT b FROM Bid b JOIN FETCH b.auction a JOIN FETCH b.bidder u ORDER BY b.submittedAt DESC, b.id DESC")
    List<Bid> findRecentBidsForAdmin(org.springframework.data.domain.Pageable pageable);

    /**
     * ADMIN ONLY: returns all bids for a single auction sorted by status/amount/time.
     */
    @Query("SELECT b FROM Bid b JOIN FETCH b.bidder u WHERE b.auction.id = :auctionId " +
           "ORDER BY b.active DESC, b.amount DESC, b.submittedAt ASC, b.id ASC")
    List<Bid> findAllByAuctionIdForAdmin(@Param("auctionId") Long auctionId);
}
