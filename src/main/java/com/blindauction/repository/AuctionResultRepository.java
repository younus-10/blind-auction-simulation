package com.blindauction.repository;

import com.blindauction.entity.AuctionResult;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface AuctionResultRepository extends JpaRepository<AuctionResult, Long> {

    Optional<AuctionResult> findByAuctionId(Long auctionId);

    boolean existsByAuctionId(Long auctionId);

    long countByHasWinnerTrue();

    @Query("SELECT r FROM AuctionResult r JOIN FETCH r.auction a LEFT JOIN FETCH r.winner w " +
           "ORDER BY r.determinedAt DESC")
    List<AuctionResult> findAllWithDetailsOrderByDeterminedAtDesc();

    @Query("SELECT r FROM AuctionResult r JOIN FETCH r.auction a LEFT JOIN FETCH r.winner w " +
           "WHERE r.winner.id = :bidderId ORDER BY r.determinedAt DESC")
    List<AuctionResult> findWonByBidder(@Param("bidderId") Long bidderId);

    @Query("SELECT r FROM AuctionResult r JOIN FETCH r.auction a LEFT JOIN FETCH r.winner w " +
           "WHERE a.id IN (SELECT DISTINCT b.auction.id FROM Bid b WHERE b.bidder.id = :bidderId) " +
           "ORDER BY r.determinedAt DESC")
    List<AuctionResult> findResultsForBidderParticipation(@Param("bidderId") Long bidderId);

    long countByWinnerId(Long winnerId);
}
