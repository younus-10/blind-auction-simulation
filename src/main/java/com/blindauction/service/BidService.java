package com.blindauction.service;

import com.blindauction.dto.AdminBidView;
import com.blindauction.dto.BidFormDto;
import com.blindauction.dto.BidderBidView;
import com.blindauction.entity.Auction;
import com.blindauction.entity.Bid;
import com.blindauction.entity.Role;
import com.blindauction.entity.User;
import com.blindauction.exception.BusinessException;
import com.blindauction.exception.ResourceNotFoundException;
import com.blindauction.repository.AuctionRepository;
import com.blindauction.repository.BidRepository;
import com.blindauction.repository.UserRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

/**
 * Implements the core SEALED-BID / BLIND BIDDING engine.
 *
 * <p>Key Guarantees:</p>
 * <ul>
 *     <li>Acquires a pessimistic write lock on the {@link Auction} row inside a transaction
 *         to prevent concurrent race conditions.</li>
 *     <li>A bidder may submit multiple bids; only the latest valid bid remains {@code active = true}.</li>
 *     <li>All previous bids remain persisted as historical records ({@code active = false}).</li>
 *     <li>Bidder query methods always scope strictly by {@code bidderId} so no bidder can ever
 *         access another bidder's bid amount or history.</li>
 * </ul>
 */
@Service
public class BidService {

    private static final Logger log = LoggerFactory.getLogger(BidService.class);

    private final BidRepository bidRepository;
    private final AuctionRepository auctionRepository;
    private final UserRepository userRepository;

    public BidService(BidRepository bidRepository,
                      AuctionRepository auctionRepository,
                      UserRepository userRepository) {
        this.bidRepository = bidRepository;
        this.auctionRepository = auctionRepository;
        this.userRepository = userRepository;
    }

    /**
     * Submits a new secret bid for the given auction and bidder.
     * Validates authentication/role, auction status/window, and amount server-side.
     */
    @Transactional
    public Bid submitBid(Long auctionId, Long bidderId, BidFormDto form) {
        User bidder = userRepository.findById(bidderId)
                .orElseThrow(() -> new ResourceNotFoundException("Bidder account not found."));

        if (!bidder.isEnabled()) {
            throw new BusinessException("Your account is currently disabled and cannot place bids.");
        }
        if (bidder.getRole() != Role.ROLE_BIDDER) {
            throw new BusinessException("Only registered bidders are permitted to submit secret bids.");
        }

        if (form == null || form.getAmount() == null) {
            throw new BusinessException("Bid amount is required.");
        }
        BigDecimal amount = form.getAmount();
        if (amount.compareTo(BigDecimal.ZERO) <= 0) {
            throw new BusinessException("Bid amount must be greater than zero.");
        }

        // Lock auction row to serialize concurrent submissions and closing operations
        Auction auction = auctionRepository.findByIdForUpdate(auctionId)
                .orElseThrow(() -> new ResourceNotFoundException("Auction #" + auctionId + " was not found."));

        LocalDateTime now = LocalDateTime.now();
        if (!auction.isPublished()) {
            throw new BusinessException("This auction is not published for bidding.");
        }
        if (auction.getStatus() == com.blindauction.entity.AuctionStatus.UPCOMING || now.isBefore(auction.getStartTime())) {
            throw new BusinessException("This auction has not started yet. Bidding is closed.");
        }
        if (auction.getStatus() == com.blindauction.entity.AuctionStatus.CANCELLED) {
            throw new BusinessException("This auction has been cancelled and is no longer accepting bids.");
        }
        if (auction.getStatus() == com.blindauction.entity.AuctionStatus.COMPLETED || !now.isBefore(auction.getEndTime())) {
            throw new BusinessException("This auction has already ended. Late bids are not accepted.");
        }
        if (amount.compareTo(auction.getStartingBid()) < 0) {
            throw new BusinessException(
                    "Your bid must be at least the starting bid of \u20B9" + auction.getStartingBid().toPlainString() + ".");
        }

        // Mark previous active bid(s) by THIS bidder on THIS auction as historical
        bidRepository.deactivatePreviousBids(auction.getId(), bidder.getId());

        String note = (form.getNote() != null && !form.getNote().isBlank()) ? form.getNote().trim() : null;
        Bid bid = new Bid(auction, bidder, amount, note, true);
        bid.setSubmittedAt(now);

        Bid saved = bidRepository.save(bid);
        log.info("Recorded secret bid #{} for auction #{} by bidder #{} (active=true)",
                saved.getId(), auction.getId(), bidder.getId());
        return saved;
    }

    // ------------------------------------------------------------------
    // Privacy-Safe Bidder Read Methods (always scoped to bidderId)
    // ------------------------------------------------------------------

    @Transactional(readOnly = true)
    public Optional<BidderBidView> getMyActiveBid(Long auctionId, Long bidderId) {
        return bidRepository.findFirstByAuctionIdAndBidderIdAndActiveTrueOrderBySubmittedAtDescIdDesc(auctionId, bidderId)
                .map(BidderBidView::from);
    }

    @Transactional(readOnly = true)
    public List<BidderBidView> getMyBidHistoryForAuction(Long auctionId, Long bidderId) {
        return bidRepository.findByAuctionIdAndBidderIdOrderBySubmittedAtDescIdDesc(auctionId, bidderId)
                .stream()
                .map(BidderBidView::from)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<BidderBidView> getAllMyActiveBids(Long bidderId) {
        return bidRepository.findActiveBidsByBidderWithAuction(bidderId)
                .stream()
                .map(BidderBidView::from)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<BidderBidView> getAllMyBidHistory(Long bidderId) {
        return bidRepository.findAllBidsByBidderWithAuction(bidderId)
                .stream()
                .map(BidderBidView::from)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<BidderBidView> getRecentMyBids(Long bidderId, int limit) {
        return bidRepository.findRecentBidsByBidder(bidderId, PageRequest.of(0, limit))
                .stream()
                .map(BidderBidView::from)
                .toList();
    }

    // ------------------------------------------------------------------
    // Administrator-Only Audit Methods (protected by ROLE_ADMIN routes)
    // ------------------------------------------------------------------

    @Transactional(readOnly = true)
    public List<AdminBidView> getAllBidsForAdmin(Long auctionId, boolean onlyActive) {
        return bidRepository.findAllBidsForAdmin(auctionId, onlyActive)
                .stream()
                .map(AdminBidView::from)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<AdminBidView> getAuctionBidsForAdmin(Long auctionId) {
        return bidRepository.findAllByAuctionIdForAdmin(auctionId)
                .stream()
                .map(AdminBidView::from)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<AdminBidView> getRecentBidsForAdmin(int limit) {
        return bidRepository.findRecentBidsForAdmin(PageRequest.of(0, limit))
                .stream()
                .map(AdminBidView::from)
                .toList();
    }
}
