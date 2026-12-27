package com.blindauction.service;

import com.blindauction.dto.AuctionFormDto;
import com.blindauction.dto.BidFormDto;
import com.blindauction.dto.PublicResultView;
import com.blindauction.dto.RegisterRequestDto;
import com.blindauction.entity.Auction;
import com.blindauction.entity.AuctionResult;
import com.blindauction.entity.AuctionStatus;
import com.blindauction.entity.Bid;
import com.blindauction.entity.Role;
import com.blindauction.entity.User;
import com.blindauction.exception.BusinessException;
import com.blindauction.repository.AuctionRepository;
import com.blindauction.repository.AuctionResultRepository;
import com.blindauction.repository.BidRepository;
import com.blindauction.repository.UserRepository;
import com.blindauction.service.AuctionResultService;
import com.blindauction.service.AuctionScheduler;
import com.blindauction.service.AuctionService;
import com.blindauction.service.BidService;
import com.blindauction.service.DataResetService;
import com.blindauction.service.UserService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
@ActiveProfiles("test")
@Transactional
class AuctionWorkflowIntegrationTest {

    @Autowired private UserService userService;
    @Autowired private AuctionService auctionService;
    @Autowired private BidService bidService;
    @Autowired private AuctionResultService resultService;
    @Autowired private AuctionScheduler scheduler;
    @Autowired private DataResetService dataResetService;
    @Autowired private UserRepository userRepository;
    @Autowired private AuctionRepository auctionRepository;
    @Autowired private BidRepository bidRepository;
    @Autowired private AuctionResultRepository resultRepository;
    @Autowired private PasswordEncoder passwordEncoder;

    private User admin;
    private User bidderA;
    private User bidderB;

    @BeforeEach
    void initUsers() {
        admin = userRepository.save(new User(
                "Admin User", "admin@int.test", null, passwordEncoder.encode("Admin@123"), Role.ROLE_ADMIN));
        bidderA = userRepository.save(new User(
                "Alice Bidder", "alice@int.test", null, passwordEncoder.encode("Bidder@123"), Role.ROLE_BIDDER));
        bidderB = userRepository.save(new User(
                "Bob Bidder", "bob@int.test", null, passwordEncoder.encode("Bidder@123"), Role.ROLE_BIDDER));
    }

    @Test
    void registration_hashesPasswordAndRejectsDuplicateEmail() {
        RegisterRequestDto dto = new RegisterRequestDto();
        dto.setFullName("Charlie Test");
        dto.setEmail("CHARLIE@int.test");
        dto.setPassword("Secret@123");
        dto.setConfirmPassword("Secret@123");

        User created = userService.registerBidder(dto);
        assertEquals(Role.ROLE_BIDDER, created.getRole());
        assertEquals("charlie@int.test", created.getEmail());
        assertNotEquals("Secret@123", created.getPassword());
        assertTrue(passwordEncoder.matches("Secret@123", created.getPassword()));

        assertThrows(BusinessException.class, () -> userService.registerBidder(dto));
    }

    @Test
    void auctionCreationAndEdit_persistsProperly() {
        AuctionFormDto form = new AuctionFormDto();
        form.setTitle("Integration Test Watch");
        form.setItemName("Pocket Watch");
        form.setCategory("Horology");
        form.setDescription("Fine vintage watch with silver case for testing.");
        form.setStartingBid(new BigDecimal("2500.00"));
        LocalDateTime start = LocalDateTime.now().minusMinutes(5);
        LocalDateTime end = LocalDateTime.now().plusHours(5);
        form.setStartDate(start.toLocalDate());
        form.setStartTime(start.toLocalTime().withSecond(0).withNano(0));
        form.setEndDate(end.toLocalDate());
        form.setEndTime(end.toLocalTime().withSecond(0).withNano(0));
        form.setStatus(AuctionStatus.ACTIVE);
        form.setPublished(true);

        Auction created = auctionService.createAuction(form, null, admin);
        assertNotNull(created.getId());
        assertEquals(AuctionStatus.ACTIVE, created.getStatus());

        form.setTitle("Updated Watch Title");
        Auction updated = auctionService.updateAuction(created.getId(), form, null);
        assertEquals("Updated Watch Title", updated.getTitle());
    }

    @Test
    void multipleBidsBySameBidder_onlyLatestIsActiveAndHistoryRetained() {
        Auction auction = createActiveAuction(new BigDecimal("1000.00"));

        BidFormDto bid1 = new BidFormDto();
        bid1.setAmount(new BigDecimal("2000.00"));
        bidService.submitBid(auction.getId(), bidderA.getId(), bid1);

        // Second LOWER bid still becomes the bidder's latest active valid bid!
        BidFormDto bid2 = new BidFormDto();
        bid2.setAmount(new BigDecimal("1400.00"));
        bidService.submitBid(auction.getId(), bidderA.getId(), bid2);

        List<Bid> history = bidRepository.findByAuctionIdAndBidderIdOrderBySubmittedAtDescIdDesc(
                auction.getId(), bidderA.getId());
        assertEquals(2, history.size());
        assertEquals(1, history.stream().filter(Bid::isActive).count());
        assertEquals(new BigDecimal("1400.00"), bidService.getMyActiveBid(auction.getId(), bidderA.getId()).orElseThrow().amount());

        // Bidder B places 1800 -> B beats A's active 1400 (not A's archived 2000!)
        BidFormDto bidB = new BidFormDto();
        bidB.setAmount(new BigDecimal("1800.00"));
        bidService.submitBid(auction.getId(), bidderB.getId(), bidB);

        // Privacy check: Bidder A must see ZERO of Bidder B's bids
        assertEquals(2, bidService.getMyBidHistoryForAuction(auction.getId(), bidderA.getId()).size());
        assertEquals(1, bidService.getMyBidHistoryForAuction(auction.getId(), bidderB.getId()).size());

        // Result must be hidden while ACTIVE
        assertTrue(resultService.getPublicResultIfCompleted(auction.getId()).isEmpty());

        // Close and confirm Bidder B wins using active-only rule
        auctionService.closeAuctionAndDetermineWinner(auction.getId());
        PublicResultView result = resultService.getPublicResultIfCompleted(auction.getId()).orElseThrow();
        assertTrue(result.hasWinner());
        assertEquals(bidderB.getFullName(), result.winnerName());
        assertEquals(0, new BigDecimal("1800.00").compareTo(result.winningAmount()));
        assertFalse(result.tieBreakApplied());
    }

    @Test
    void tieBreaking_earliestSubmittedHighestActiveBidWins() {
        Auction auction = createActiveAuction(new BigDecimal("1000.00"));

        Bid early = new Bid(auction, bidderA, new BigDecimal("5000.00"), "Earlier", true);
        early.setSubmittedAt(LocalDateTime.now().minusMinutes(30));
        bidRepository.save(early);

        Bid late = new Bid(auction, bidderB, new BigDecimal("5000.00"), "Later", true);
        late.setSubmittedAt(LocalDateTime.now().minusMinutes(5));
        bidRepository.save(late);

        auctionService.closeAuctionAndDetermineWinner(auction.getId());
        // Calling finalize again must be idempotent (never duplicate)
        AuctionResult r1 = resultService.finalizeAuctionResult(auction.getId());
        AuctionResult r2 = resultService.finalizeAuctionResult(auction.getId());

        assertEquals(r1.getId(), r2.getId());
        assertTrue(r1.isHasWinner());
        assertTrue(r1.isTieBreakApplied());
        assertEquals(bidderA.getId(), r1.getWinner().getId());
        assertEquals(1, resultRepository.count());
    }

    @Test
    void noBidAuction_recordsExactNoWinnerMessage() {
        Auction auction = createActiveAuction(new BigDecimal("1000.00"));
        auctionService.closeAuctionAndDetermineWinner(auction.getId());

        PublicResultView result = resultService.getPublicResultIfCompleted(auction.getId()).orElseThrow();
        assertFalse(result.hasWinner());
        assertNull(result.winnerName());
        assertNull(result.winningAmount());
        assertEquals(AuctionResult.NO_WINNER_MESSAGE, result.summaryMessage());
    }

    @Test
    void scheduler_autoStartsUpcomingAndAutoClosesExpiredAuctions() {
        Auction upcoming = new Auction();
        upcoming.setTitle("Auto Start Lot");
        upcoming.setItemName("Item A");
        upcoming.setDescription("Scheduled to start automatically.");
        upcoming.setStartingBid(new BigDecimal("500.00"));
        upcoming.setStartTime(LocalDateTime.now().minusMinutes(2));
        upcoming.setEndTime(LocalDateTime.now().plusHours(2));
        upcoming.setStatus(AuctionStatus.UPCOMING);
        upcoming.setPublished(true);
        upcoming = auctionRepository.save(upcoming);

        Auction expiring = new Auction();
        expiring.setTitle("Auto Close Lot");
        expiring.setItemName("Item B");
        expiring.setDescription("Scheduled to close automatically.");
        expiring.setStartingBid(new BigDecimal("500.00"));
        expiring.setStartTime(LocalDateTime.now().minusHours(2));
        expiring.setEndTime(LocalDateTime.now().minusSeconds(10));
        expiring.setStatus(AuctionStatus.ACTIVE);
        expiring.setPublished(true);
        expiring = auctionRepository.save(expiring);

        Bid b = new Bid(expiring, bidderA, new BigDecimal("750.00"), null, true);
        b.setSubmittedAt(LocalDateTime.now().minusMinutes(30));
        bidRepository.save(b);

        scheduler.processScheduledTransitions();

        Auction started = auctionRepository.findById(upcoming.getId()).orElseThrow();
        Auction closed = auctionRepository.findById(expiring.getId()).orElseThrow();

        assertEquals(AuctionStatus.ACTIVE, started.getStatus());
        assertEquals(AuctionStatus.COMPLETED, closed.getStatus());

        Optional<PublicResultView> res = resultService.getPublicResultIfCompleted(closed.getId());
        assertTrue(res.isPresent());
        assertEquals(bidderA.getFullName(), res.get().winnerName());
    }

    @Test
    void adminDataReset_requiresPhraseAndPasswordAndPreservesCurrentAdmin() {
        Auction auction = createActiveAuction(new BigDecimal("1000.00"));
        bidRepository.save(new Bid(auction, bidderA, new BigDecimal("1500.00"), "Demo bid", true));
        auctionService.closeAuctionAndDetermineWinner(auction.getId());

        // Reject wrong confirmation phrase
        assertThrows(BusinessException.class,
                () -> dataResetService.resetAllExceptAdmin(admin.getId(), "WRONG", "Admin@123"));
        // Reject wrong password
        assertThrows(BusinessException.class,
                () -> dataResetService.resetAllExceptAdmin(admin.getId(), "RESET", "WrongPass"));
        assertEquals(1, auctionRepository.count());

        // Valid reset clears everything except current admin
        DataResetService.ResetSummary summary =
                dataResetService.resetAllExceptAdmin(admin.getId(), "RESET", "Admin@123");

        assertEquals(1, summary.auctionsDeleted());
        assertEquals(1, summary.bidsDeleted());
        assertEquals(1, summary.resultsDeleted());
        assertEquals(2, summary.usersDeleted());
        assertEquals(0, auctionRepository.count());
        assertEquals(0, bidRepository.count());
        assertEquals(0, resultRepository.count());
        assertEquals(1, userRepository.count());
        assertTrue(userRepository.existsById(admin.getId()));
    }

    private Auction createActiveAuction(BigDecimal startingBid) {
        Auction a = new Auction();
        a.setTitle("Test Sealed Lot");
        a.setItemName("Rare Artifact");
        a.setCategory("Collectibles");
        a.setDescription("Test artifact description for automated integration testing.");
        a.setStartingBid(startingBid);
        a.setStartTime(LocalDateTime.now().minusHours(1));
        a.setEndTime(LocalDateTime.now().plusHours(2));
        a.setStatus(AuctionStatus.ACTIVE);
        a.setPublished(true);
        a.setCreatedBy(admin);
        return auctionRepository.save(a);
    }
}
