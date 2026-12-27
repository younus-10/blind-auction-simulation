package com.blindauction.config;

import com.blindauction.entity.Auction;
import com.blindauction.entity.AuctionStatus;
import com.blindauction.entity.Bid;
import com.blindauction.entity.Role;
import com.blindauction.entity.User;
import com.blindauction.repository.AuctionRepository;
import com.blindauction.repository.BidRepository;
import com.blindauction.repository.UserRepository;
import com.blindauction.service.AuctionResultService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * Seeds initial academic demonstration data when the database is empty.
 * Disabled automatically in production via {@code app.seed.enabled=false}.
 *
 * <p>Demo Credentials:</p>
 * <ul>
 *     <li>Administrator: {@code admin@blindauction.edu} / {@code Admin@123}</li>
 *     <li>Bidder 1: {@code ananya@example.com} / {@code Bidder@123}</li>
 *     <li>Bidder 2: {@code rohan@example.com} / {@code Bidder@123}</li>
 *     <li>Bidder 3: {@code priya@example.com} / {@code Bidder@123}</li>
 * </ul>
 */
@Component
@ConditionalOnProperty(name = "app.seed.enabled", havingValue = "true", matchIfMissing = false)
public class DataInitializer implements CommandLineRunner {

    private static final Logger log = LoggerFactory.getLogger(DataInitializer.class);

    private final UserRepository userRepository;
    private final AuctionRepository auctionRepository;
    private final BidRepository bidRepository;
    private final AuctionResultService resultService;
    private final PasswordEncoder passwordEncoder;

    public DataInitializer(UserRepository userRepository,
                           AuctionRepository auctionRepository,
                           BidRepository bidRepository,
                           AuctionResultService resultService,
                           PasswordEncoder passwordEncoder) {
        this.userRepository = userRepository;
        this.auctionRepository = auctionRepository;
        this.bidRepository = bidRepository;
        this.resultService = resultService;
        this.passwordEncoder = passwordEncoder;
    }

    @Override
    @Transactional
    public void run(String... args) {
        if (userRepository.count() > 0) {
            return;
        }

        log.info("Seeding initial Blind Auction Simulation demo data...");

        User admin = new User(
                "Dr. Vikram Nair",
                "admin@blindauction.edu",
                "+91 98765 00001",
                passwordEncoder.encode("Admin@123"),
                Role.ROLE_ADMIN
        );
        admin.setBio("Faculty Auction Administrator overseeing sealed-bid academic simulations.");
        admin = userRepository.save(admin);

        User ananya = new User(
                "Ananya Sharma",
                "ananya@example.com",
                "+91 98765 11101",
                passwordEncoder.encode("Bidder@123"),
                Role.ROLE_BIDDER
        );
        ananya.setBio("Vintage horology and fine manuscript collector.");
        ananya = userRepository.save(ananya);

        User rohan = new User(
                "Rohan Deshmukh",
                "rohan@example.com",
                "+91 98765 11102",
                passwordEncoder.encode("Bidder@123"),
                Role.ROLE_BIDDER
        );
        rohan.setBio("Enthusiast of rare academic instruments and mechanical timepieces.");
        rohan = userRepository.save(rohan);

        User priya = new User(
                "Priya Menon",
                "priya@example.com",
                "+91 98765 11103",
                passwordEncoder.encode("Bidder@123"),
                Role.ROLE_BIDDER
        );
        priya.setBio("Collector of heritage art prints and antique editions.");
        priya = userRepository.save(priya);

        LocalDateTime now = LocalDateTime.now();

        // 1. Active Auction — Vintage Brass Chronometer
        Auction active1 = createAuction(admin,
                "Heritage Brass Marine Chronometer (1928)",
                "Brass Marine Chronometer",
                "Horology",
                "An heirloom gimbaled brass marine chronometer originally calibrated in London. Features an engraved silvered dial, intact rosewood display box, and original winding key. Sealed bids remain strictly confidential until closing.",
                "/images/lot-chronometer.svg",
                new BigDecimal("15000.00"),
                now.minusHours(4),
                now.plusHours(18),
                AuctionStatus.ACTIVE,
                true);

        // Multiple bids from Ananya (history + active) and one from Rohan
        saveBid(active1, ananya, new BigDecimal("16500.00"), "Initial appraisal estimate", false, now.minusHours(3));
        saveBid(active1, ananya, new BigDecimal("19200.00"), "Revised sealed maximum", true, now.minusHours(1));
        saveBid(active1, rohan, new BigDecimal("18500.00"), "Personal ceiling offer", true, now.minusMinutes(45));

        // 2. Active Auction — First Edition Architectural Monograph
        Auction active2 = createAuction(admin,
                "First Edition Modernist Architecture Folio",
                "Architectural Monograph (1956)",
                "Rare Books",
                "Clothbound folio featuring 120 archival halftone plates of mid-century concrete pavilions, hand-numbered copy #42 of 300. Clean spine and original slipcase preserved in climate-controlled archive.",
                "/images/lot-manuscript.svg",
                new BigDecimal("8000.00"),
                now.minusHours(2),
                now.plusHours(26),
                AuctionStatus.ACTIVE,
                true);
        saveBid(active2, priya, new BigDecimal("9500.00"), "Archival collection bid", true, now.minusMinutes(50));

        // 3. Active Auction — Vintage Rangefinder Camera (short window great for live demo)
        createAuction(admin,
                "Restored 35mm Brass Rangefinder Camera",
                "Classic Rangefinder Camera",
                "Photography",
                "Fully serviced mechanical 35mm rangefinder with 50mm f/2 prime lens, clean viewfinder patch, leather half-case, and silk shutter curtains replaced in 2024.",
                "/images/lot-camera.svg",
                new BigDecimal("22000.00"),
                now.minusMinutes(30),
                now.plusDays(2),
                AuctionStatus.ACTIVE,
                true);

        // 4. Upcoming Auction — Antique Brass Astrolabe
        createAuction(admin,
                "19th-Century Engraved Brass Astrolabe",
                "Planispheric Astrolabe",
                "Scientific",
                "Precision-engraved reproduction of a 19th-century observatory planispheric astrolabe with interchangeable latitude plates and velvet-lined display stand.",
                "/images/lot-astrolabe.svg",
                new BigDecimal("12000.00"),
                now.plusDays(1),
                now.plusDays(4),
                AuctionStatus.UPCOMING,
                true);

        // 5. Upcoming Auction — Abstract Botanical Lithograph
        createAuction(admin,
                "Signed Botanical Relief Lithograph Series",
                "Framed Lithograph Triptych",
                "Fine Art",
                "Museum-framed limited edition botanical lithograph series printed on cotton rag paper with subtle forest-green mineral pigment accents. Signed by the artist in pencil.",
                "/images/lot-art.svg",
                new BigDecimal("9500.00"),
                now.plusHours(12),
                now.plusDays(3),
                AuctionStatus.UPCOMING,
                true);

        // 6. Completed Auction — Tie-break demonstration!
        Auction completedTie = createAuction(admin,
                "Handcrafted Walnut Chess Set (Weighted Staunton)",
                "Staunton Tournament Chess Set",
                "Collectibles",
                "Double-weighted tournament chess pieces hand-turned from aged walnut and boxwood with a leather-inlaid folding board. Finalized automatically using the earliest-submission tie-breaker rule.",
                "/images/lot-chess.svg",
                new BigDecimal("5000.00"),
                now.minusDays(5),
                now.minusDays(2),
                AuctionStatus.COMPLETED,
                true);
        saveBid(completedTie, ananya, new BigDecimal("7200.00"), "First early bid", false, now.minusDays(4));
        saveBid(completedTie, ananya, new BigDecimal("8500.00"), "Revised final offer", true, now.minusDays(3).minusHours(4));
        saveBid(completedTie, rohan, new BigDecimal("8500.00"), "Matched offer submitted later", true, now.minusDays(3).minusHours(1));
        saveBid(completedTie, priya, new BigDecimal("7800.00"), "Third sealed bid", true, now.minusDays(3));
        resultService.finalizeAuctionResult(completedTie.getId());

        // 7. Completed Auction — No valid bids received demonstration
        Auction completedEmpty = createAuction(admin,
                "Ceremonial Silver Calligrapher Inkwell",
                "Engraved Sterling Inkwell",
                "Heritage",
                "Minimalist octagonal desk inkwell with hinged brass lid and cut-glass liner. Closed with zero sealed submissions to demonstrate the no-winner state.",
                "/images/lot-default.svg",
                new BigDecimal("18000.00"),
                now.minusDays(6),
                now.minusDays(3),
                AuctionStatus.COMPLETED,
                true);
        resultService.finalizeAuctionResult(completedEmpty.getId());

        log.info("Demo seed complete: 4 users, 7 auctions, finalized sample results ready.");
    }

    private Auction createAuction(User admin, String title, String itemName, String category,
                                  String description, String imageUrl, BigDecimal startingBid,
                                  LocalDateTime start, LocalDateTime end, AuctionStatus status, boolean published) {
        Auction a = new Auction();
        a.setTitle(title);
        a.setItemName(itemName);
        a.setCategory(category);
        a.setDescription(description);
        a.setImageUrl(imageUrl);
        a.setStartingBid(startingBid);
        a.setStartTime(start);
        a.setEndTime(end);
        a.setStatus(status);
        a.setPublished(published);
        a.setCreatedBy(admin);
        return auctionRepository.save(a);
    }

    private void saveBid(Auction auction, User bidder, BigDecimal amount, String note,
                         boolean active, LocalDateTime submittedAt) {
        Bid bid = new Bid(auction, bidder, amount, note, active);
        bid.setSubmittedAt(submittedAt);
        bidRepository.save(bid);
    }
}
