package com.blindauction.repository;

import com.blindauction.entity.Auction;
import com.blindauction.entity.AuctionStatus;
import jakarta.persistence.LockModeType;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@Repository
public interface AuctionRepository extends JpaRepository<Auction, Long> {

    /**
     * Acquires a pessimistic write lock on an auction row to prevent race
     * conditions between simultaneous bid submissions and automatic closing.
     */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT a FROM Auction a WHERE a.id = :id")
    Optional<Auction> findByIdForUpdate(@Param("id") Long id);

    long countByStatus(AuctionStatus status);

    long countByPublishedTrueAndStatus(AuctionStatus status);

    List<Auction> findTop6ByOrderByCreatedAtDesc();

    List<Auction> findTop6ByPublishedTrueOrderByStartTimeDesc();

    List<Auction> findByPublishedTrueAndStatusAndStartTimeLessThanEqualAndEndTimeGreaterThan(
            AuctionStatus status, LocalDateTime startCutoff, LocalDateTime endCutoff);

    List<Auction> findByPublishedTrueAndStatusInAndEndTimeLessThanEqual(
            List<AuctionStatus> statuses, LocalDateTime now);

    List<Auction> findByPublishedTrueAndStatusOrderByEndTimeAsc(AuctionStatus status);

    List<Auction> findByPublishedTrueAndStatusOrderByStartTimeAsc(AuctionStatus status);

    @Query("SELECT a FROM Auction a WHERE " +
           "(:onlyPublished = false OR a.published = true) AND " +
           "(:status IS NULL OR a.status = :status) AND " +
           "(:category IS NULL OR :category = '' OR LOWER(a.category) = LOWER(:category)) AND " +
           "(:keyword IS NULL OR :keyword = '' OR " +
           "LOWER(a.title) LIKE LOWER(CONCAT('%', :keyword, '%')) OR " +
           "LOWER(a.itemName) LIKE LOWER(CONCAT('%', :keyword, '%')) OR " +
           "LOWER(a.description) LIKE LOWER(CONCAT('%', :keyword, '%')))")
    List<Auction> searchAuctions(@Param("onlyPublished") boolean onlyPublished,
                                 @Param("status") AuctionStatus status,
                                 @Param("category") String category,
                                 @Param("keyword") String keyword,
                                 Sort sort);

    @Query("SELECT DISTINCT a.category FROM Auction a WHERE a.category IS NOT NULL AND a.category <> '' ORDER BY a.category ASC")
    List<String> findDistinctCategories();

    @Query("SELECT DISTINCT a FROM Auction a JOIN a.bids b WHERE b.bidder.id = :bidderId ORDER BY a.endTime DESC")
    List<Auction> findAuctionsParticipatedByBidder(@Param("bidderId") Long bidderId);

    @Query("SELECT COUNT(DISTINCT b.auction.id) FROM Bid b WHERE b.bidder.id = :bidderId")
    long countAuctionsParticipatedByBidder(@Param("bidderId") Long bidderId);

    /**
     * Completed auctions without a saved result yet (defensive fallback).
     */
    @Query("SELECT a FROM Auction a WHERE a.status = 'COMPLETED' AND a.result IS NULL")
    List<Auction> findCompletedWithoutResult();
}
