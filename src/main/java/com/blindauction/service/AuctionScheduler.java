package com.blindauction.service;

import com.blindauction.entity.Auction;
import com.blindauction.entity.AuctionStatus;
import com.blindauction.repository.AuctionRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

/**
 * Automated auction lifecycle scheduler.
 *
 * <p>Runs on application startup and periodically thereafter (default every 15s)
 * even when no administrator is logged in:</p>
 * <ul>
 *     <li>Transitions published UPCOMING auctions to ACTIVE once startTime arrives.</li>
 *     <li>Transitions published ACTIVE (or overdue UPCOMING) auctions to COMPLETED once endTime passes,
 *         triggering automatic winner determination.</li>
 *     <li>Ensures every COMPLETED auction has a finalized {@code AuctionResult}.</li>
 * </ul>
 */
@Component
public class AuctionScheduler {

    private static final Logger log = LoggerFactory.getLogger(AuctionScheduler.class);

    private final AuctionRepository auctionRepository;
    private final AuctionResultService auctionResultService;

    public AuctionScheduler(AuctionRepository auctionRepository,
                            AuctionResultService auctionResultService) {
        this.auctionRepository = auctionRepository;
        this.auctionResultService = auctionResultService;
    }

    @EventListener(ApplicationReadyEvent.class)
    public void onStartup() {
        try {
            processScheduledTransitions();
        } catch (Exception ex) {
            log.warn("Initial scheduled auction check encountered an issue: {}", ex.getMessage());
        }
    }

    @Scheduled(fixedDelayString = "${app.scheduler.interval-ms:15000}")
    public void runScheduledCheck() {
        try {
            processScheduledTransitions();
        } catch (Exception ex) {
            log.error("Scheduled auction lifecycle update failed: {}", ex.getMessage(), ex);
        }
    }

    @Transactional
    public void processScheduledTransitions() {
        LocalDateTime now = LocalDateTime.now();

        // 1. Activate upcoming auctions whose start time has arrived
        List<Auction> toStart = auctionRepository
                .findByPublishedTrueAndStatusAndStartTimeLessThanEqualAndEndTimeGreaterThan(
                        AuctionStatus.UPCOMING, now, now);
        for (Auction auction : toStart) {
            auction.setStatus(AuctionStatus.ACTIVE);
            auctionRepository.save(auction);
            log.info("Auto-started auction #{} '{}'", auction.getId(), auction.getTitle());
        }

        // 2. Close active (or overdue upcoming) auctions whose end time has passed
        List<Auction> toClose = auctionRepository
                .findByPublishedTrueAndStatusInAndEndTimeLessThanEqual(
                        List.of(AuctionStatus.ACTIVE, AuctionStatus.UPCOMING), now);
        for (Auction auction : toClose) {
            Auction locked = auctionRepository.findByIdForUpdate(auction.getId()).orElse(null);
            if (locked == null || locked.getStatus() == AuctionStatus.COMPLETED
                    || locked.getStatus() == AuctionStatus.CANCELLED) {
                continue;
            }
            locked.setStatus(AuctionStatus.COMPLETED);
            auctionRepository.saveAndFlush(locked);
            auctionResultService.finalizeAuctionResult(locked.getId());
            log.info("Auto-closed auction #{} '{}'", locked.getId(), locked.getTitle());
        }

        // 3. Safeguard: finalize any completed auctions missing a result record
        List<Auction> missingResults = auctionRepository.findCompletedWithoutResult();
        for (Auction auction : missingResults) {
            auctionResultService.finalizeAuctionResult(auction.getId());
        }
    }
}
