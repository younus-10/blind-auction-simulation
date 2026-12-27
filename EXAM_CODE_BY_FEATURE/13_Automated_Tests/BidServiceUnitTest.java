package com.blindauction.service;

import com.blindauction.dto.BidFormDto;
import com.blindauction.entity.Auction;
import com.blindauction.entity.AuctionStatus;
import com.blindauction.entity.Bid;
import com.blindauction.entity.Role;
import com.blindauction.entity.User;
import com.blindauction.exception.BusinessException;
import com.blindauction.repository.AuctionRepository;
import com.blindauction.repository.BidRepository;
import com.blindauction.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class BidServiceUnitTest {

    @Mock private BidRepository bidRepository;
    @Mock private AuctionRepository auctionRepository;
    @Mock private UserRepository userRepository;

    @InjectMocks private BidService bidService;

    private User bidder;
    private User admin;
    private Auction activeAuction;

    @BeforeEach
    void setUp() {
        bidder = new User("Ananya", "ananya@test.com", null, "hashed", Role.ROLE_BIDDER);
        bidder.setId(10L);

        admin = new User("Admin", "admin@test.com", null, "hashed", Role.ROLE_ADMIN);
        admin.setId(1L);

        activeAuction = new Auction();
        activeAuction.setId(100L);
        activeAuction.setTitle("Test Chronometer");
        activeAuction.setStartingBid(new BigDecimal("1000.00"));
        activeAuction.setStartTime(LocalDateTime.now().minusHours(1));
        activeAuction.setEndTime(LocalDateTime.now().plusHours(2));
        activeAuction.setStatus(AuctionStatus.ACTIVE);
        activeAuction.setPublished(true);
    }

    @Test
    void submitBid_deactivatesPreviousBidAndSavesNewActiveBid() {
        BidFormDto form = new BidFormDto();
        form.setAmount(new BigDecimal("1500.00"));
        form.setNote("Final sealed offer");

        when(userRepository.findById(10L)).thenReturn(Optional.of(bidder));
        when(auctionRepository.findByIdForUpdate(100L)).thenReturn(Optional.of(activeAuction));
        when(bidRepository.save(any(Bid.class))).thenAnswer(inv -> {
            Bid b = inv.getArgument(0);
            b.setId(99L);
            return b;
        });

        Bid saved = bidService.submitBid(100L, 10L, form);

        assertNotNull(saved);
        assertTrue(saved.isActive());
        assertEquals(new BigDecimal("1500.00"), saved.getAmount());
        verify(bidRepository).deactivatePreviousBids(100L, 10L);
        verify(bidRepository).save(any(Bid.class));
    }

    @Test
    void submitBid_rejectsAdminRole() {
        BidFormDto form = new BidFormDto();
        form.setAmount(new BigDecimal("1500.00"));
        when(userRepository.findById(1L)).thenReturn(Optional.of(admin));

        BusinessException ex = assertThrows(BusinessException.class,
                () -> bidService.submitBid(100L, 1L, form));
        assertTrue(ex.getMessage().contains("Only registered bidders"));
        verifyNoInteractions(bidRepository);
    }

    @Test
    void submitBid_rejectsZeroOrNegativeAmount() {
        BidFormDto form = new BidFormDto();
        form.setAmount(BigDecimal.ZERO);
        when(userRepository.findById(10L)).thenReturn(Optional.of(bidder));

        assertThrows(BusinessException.class, () -> bidService.submitBid(100L, 10L, form));

        form.setAmount(new BigDecimal("-50.00"));
        assertThrows(BusinessException.class, () -> bidService.submitBid(100L, 10L, form));
    }

    @Test
    void submitBid_rejectsAmountBelowStartingBid() {
        BidFormDto form = new BidFormDto();
        form.setAmount(new BigDecimal("500.00"));
        when(userRepository.findById(10L)).thenReturn(Optional.of(bidder));
        when(auctionRepository.findByIdForUpdate(100L)).thenReturn(Optional.of(activeAuction));

        BusinessException ex = assertThrows(BusinessException.class,
                () -> bidService.submitBid(100L, 10L, form));
        assertTrue(ex.getMessage().contains("starting bid"));
    }

    @Test
    void submitBid_rejectsUpcomingAuction() {
        activeAuction.setStatus(AuctionStatus.UPCOMING);
        activeAuction.setStartTime(LocalDateTime.now().plusHours(2));
        BidFormDto form = new BidFormDto();
        form.setAmount(new BigDecimal("1500.00"));

        when(userRepository.findById(10L)).thenReturn(Optional.of(bidder));
        when(auctionRepository.findByIdForUpdate(100L)).thenReturn(Optional.of(activeAuction));

        assertThrows(BusinessException.class, () -> bidService.submitBid(100L, 10L, form));
    }

    @Test
    void submitBid_rejectsExpiredAuction() {
        activeAuction.setEndTime(LocalDateTime.now().minusMinutes(5));
        BidFormDto form = new BidFormDto();
        form.setAmount(new BigDecimal("1500.00"));

        when(userRepository.findById(10L)).thenReturn(Optional.of(bidder));
        when(auctionRepository.findByIdForUpdate(100L)).thenReturn(Optional.of(activeAuction));

        assertThrows(BusinessException.class, () -> bidService.submitBid(100L, 10L, form));
    }

    @Test
    void submitBid_rejectsCancelledAuction() {
        activeAuction.setStatus(AuctionStatus.CANCELLED);
        BidFormDto form = new BidFormDto();
        form.setAmount(new BigDecimal("1500.00"));

        when(userRepository.findById(10L)).thenReturn(Optional.of(bidder));
        when(auctionRepository.findByIdForUpdate(100L)).thenReturn(Optional.of(activeAuction));

        assertThrows(BusinessException.class, () -> bidService.submitBid(100L, 10L, form));
    }
}
