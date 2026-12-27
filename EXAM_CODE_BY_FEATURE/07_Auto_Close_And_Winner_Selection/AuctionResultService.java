package com.blindauction.service;

import com.blindauction.dto.PublicResultView;
import com.blindauction.entity.Auction;
import com.blindauction.entity.AuctionResult;
import com.blindauction.entity.AuctionStatus;
import com.blindauction.entity.Bid;
import com.blindauction.exception.ResourceNotFoundException;
import com.blindauction.repository.AuctionRepository;
import com.blindauction.repository.AuctionResultRepository;
import com.blindauction.repository.BidRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

/**
 * Determines and persists the final outcome of a closed blind auction.
 *
 * <p>Winner Selection Algorithm:</p>
 * <ol>
 *     <li>Collect only each bidder's latest valid active bid ({@code active = true}, {@code amount >= startingBid}).</li>
 *     <li>Sort by {@code amount DESC}, then {@code submittedAt ASC}, then {@code id ASC}.</li>
 *     <li>The top bid wins. If multiple bidders share the exact highest amount,
 *         the earliest-submitted bid wins and {@code tieBreakApplied} is flagged true.</li>
 *     <li>If no valid active bids exist, record {@code NO WINNER — NO VALID BIDS RECEIVED}.</li>
 * </ol>
 */
@Service
public class AuctionResultService {

    private static final Logger log = LoggerFactory.getLogger(AuctionResultService.class);

    private final AuctionResultRepository resultRepository;
    private final AuctionRepository auctionRepository;
    private final BidRepository bidRepository;

    public AuctionResultService(AuctionResultRepository resultRepository,
                                AuctionRepository auctionRepository,
                                BidRepository bidRepository) {
        this.resultRepository = resultRepository;
        this.auctionRepository = auctionRepository;
        this.bidRepository = bidRepository;
    }

    /**
     * Idempotently calculates and saves the result for a completed auction.
     */
    @Transactional
    public AuctionResult finalizeAuctionResult(Long auctionId) {
        Optional<AuctionResult> existing = resultRepository.findByAuctionId(auctionId);
        if (existing.isPresent()) {
            return existing.get();
        }

        Auction auction = auctionRepository.findByIdForUpdate(auctionId)
                .orElseThrow(() -> new ResourceNotFoundException("Auction #" + auctionId + " was not found."));

        // Re-check after acquiring the pessimistic lock
        existing = resultRepository.findByAuctionId(auctionId);
        if (existing.isPresent()) {
            return existing.get();
        }

        int totalBids = (int) bidRepository.countByAuctionId(auctionId);
        int totalBidders = (int) bidRepository.countDistinctBiddersByAuctionId(auctionId);

        List<Bid> rankedActiveBids = bidRepository.findValidActiveBidsRanked(auctionId, auction.getStartingBid());

        AuctionResult result = new AuctionResult();
        result.setAuction(auction);
        result.setTotalBids(totalBids);
        result.setTotalBidders(totalBidders);
        result.setDeterminedAt(LocalDateTime.now());

        if (rankedActiveBids.isEmpty()) {
            result.setHasWinner(false);
            result.setTieBreakApplied(false);
            result.setSummaryMessage(AuctionResult.NO_WINNER_MESSAGE);
            log.info("Finalized auction #{} — no valid bids received.", auctionId);
        } else {
            Bid winningBid = rankedActiveBids.get(0);
            boolean tieBreak = rankedActiveBids.size() > 1
                    && rankedActiveBids.get(1).getAmount().compareTo(winningBid.getAmount()) == 0;

            result.setHasWinner(true);
            result.setWinner(winningBid.getBidder());
            result.setWinningBid(winningBid);
            result.setWinningAmount(winningBid.getAmount());
            result.setTieBreakApplied(tieBreak);
            result.setSummaryMessage(tieBreak
                    ? "Winner determined via earliest-submission tie-breaker rule."
                    : "Highest valid active sealed bid declared winner.");

            log.info("Finalized auction #{} — winner bidder #{} (tieBreak={}).",
                    auctionId, winningBid.getBidder().getId(), tieBreak);
        }

        try {
            return resultRepository.saveAndFlush(result);
        } catch (DataIntegrityViolationException ex) {
            // Defensive safeguard if another thread inserted simultaneously
            return resultRepository.findByAuctionId(auctionId)
                    .orElseThrow(() -> ex);
        }
    }

    /**
     * Returns the public/bidder result view ONLY if the auction is COMPLETED.
     * Never discloses results while an auction is active or upcoming.
     */
    @Transactional(readOnly = true)
    public Optional<PublicResultView> getPublicResultIfCompleted(Long auctionId) {
        Auction auction = auctionRepository.findById(auctionId).orElse(null);
        if (auction == null || auction.getStatus() != AuctionStatus.COMPLETED) {
            return Optional.empty();
        }
        return resultRepository.findByAuctionId(auctionId).map(PublicResultView::from);
    }

    @Transactional(readOnly = true)
    public List<PublicResultView> getAllResultsForAdmin() {
        return resultRepository.findAllWithDetailsOrderByDeterminedAtDesc().stream()
                .map(PublicResultView::from)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<PublicResultView> getResultsForBidderParticipation(Long bidderId) {
        return resultRepository.findResultsForBidderParticipation(bidderId).stream()
                .filter(r -> r.getAuction().getStatus() == AuctionStatus.COMPLETED)
                .map(PublicResultView::from)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<PublicResultView> getWinningResultsForBidder(Long bidderId) {
        return resultRepository.findWonByBidder(bidderId).stream()
                .filter(r -> r.getAuction().getStatus() == AuctionStatus.COMPLETED)
                .map(PublicResultView::from)
                .toList();
    }
}
