package com.blindauction.security;

import com.blindauction.entity.Auction;
import com.blindauction.entity.AuctionStatus;
import com.blindauction.entity.Bid;
import com.blindauction.entity.Role;
import com.blindauction.entity.User;
import com.blindauction.repository.AuctionRepository;
import com.blindauction.repository.BidRepository;
import com.blindauction.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestBuilders.formLogin;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
class SecurityAndPrivacyWebTest {

    @Autowired private MockMvc mockMvc;
    @Autowired private UserRepository userRepository;
    @Autowired private AuctionRepository auctionRepository;
    @Autowired private BidRepository bidRepository;
    @Autowired private PasswordEncoder passwordEncoder;

    private User admin;
    private User bidderA;
    private User bidderB;
    private Auction activeAuction;

    @BeforeEach
    void setup() {
        admin = userRepository.save(new User("Admin", "admin@sec.test", null, passwordEncoder.encode("Admin@123"), Role.ROLE_ADMIN));
        bidderA = userRepository.save(new User("Bidder A", "a@sec.test", null, passwordEncoder.encode("Bidder@123"), Role.ROLE_BIDDER));
        bidderB = userRepository.save(new User("Bidder B", "b@sec.test", null, passwordEncoder.encode("Bidder@123"), Role.ROLE_BIDDER));

        activeAuction = new Auction();
        activeAuction.setTitle("Confidential Lot");
        activeAuction.setItemName("Secret Vase");
        activeAuction.setCategory("Art");
        activeAuction.setDescription("Testing HTML source privacy guarantees.");
        activeAuction.setStartingBid(new BigDecimal("1000.00"));
        activeAuction.setStartTime(LocalDateTime.now().minusHours(1));
        activeAuction.setEndTime(LocalDateTime.now().plusHours(4));
        activeAuction.setStatus(AuctionStatus.ACTIVE);
        activeAuction.setPublished(true);
        activeAuction.setCreatedBy(admin);
        activeAuction = auctionRepository.save(activeAuction);

        // Secret bid from Bidder B with a distinctive amount
        bidRepository.save(new Bid(activeAuction, bidderB, new BigDecimal("98765.43"), "Top secret", true));
    }

    @Test
    void publicPages_areAccessible() throws Exception {
        mockMvc.perform(get("/")).andExpect(status().isOk());
        mockMvc.perform(get("/about")).andExpect(status().isOk());
        mockMvc.perform(get("/auctions")).andExpect(status().isOk());
        mockMvc.perform(get("/auctions/" + activeAuction.getId())).andExpect(status().isOk());
        mockMvc.perform(get("/login")).andExpect(status().isOk());
        mockMvc.perform(get("/register")).andExpect(status().isOk());
    }

    @Test
    void login_redirectsByRole() throws Exception {
        mockMvc.perform(formLogin("/login").userParameter("email").user("admin@sec.test").password("Admin@123"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/admin/dashboard"));

        mockMvc.perform(formLogin("/login").userParameter("email").user("a@sec.test").password("Bidder@123"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/bidder/dashboard"));
    }

    @Test
    void bidder_cannotAccessAdminRoutes() throws Exception {
        CustomUserDetails detailsA = new CustomUserDetails(bidderA);
        mockMvc.perform(get("/admin/dashboard").with(user(detailsA)))
                .andExpect(status().isForbidden());
        mockMvc.perform(get("/admin/bids").with(user(detailsA)))
                .andExpect(status().isForbidden());
    }

    @Test
    void activeAuctionHtml_neverLeaksOtherBiddersSecretAmount() throws Exception {
        CustomUserDetails detailsA = new CustomUserDetails(bidderA);

        // Public page must NOT contain Bidder B's bid amount or identity
        mockMvc.perform(get("/auctions/" + activeAuction.getId()))
                .andExpect(status().isOk())
                .andExpect(content().string(not(containsString("98765"))))
                .andExpect(content().string(not(containsString("98,765"))))
                .andExpect(content().string(not(containsString("Bidder B"))));

        // Bidder A's portal page must NOT contain Bidder B's secret amount or note
        mockMvc.perform(get("/bidder/auctions/" + activeAuction.getId()).with(user(detailsA)))
                .andExpect(status().isOk())
                .andExpect(content().string(not(containsString("98765"))))
                .andExpect(content().string(not(containsString("98,765"))))
                .andExpect(content().string(not(containsString("Top secret"))));

        // Admin CAN see all bids
        CustomUserDetails adminDetails = new CustomUserDetails(admin);
        mockMvc.perform(get("/admin/bids").with(user(adminDetails)))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("98,765.43")));
    }

    @Test
    void postWithoutCsrf_isRejected() throws Exception {
        CustomUserDetails detailsA = new CustomUserDetails(bidderA);
        mockMvc.perform(post("/bidder/auctions/" + activeAuction.getId() + "/bid")
                        .with(user(detailsA))
                        .param("amount", "2000"))
                .andExpect(status().isForbidden());
    }

    @Test
    void bidder_canSubmitValidSecretBidWithCsrf() throws Exception {
        CustomUserDetails detailsA = new CustomUserDetails(bidderA);
        mockMvc.perform(post("/bidder/auctions/" + activeAuction.getId() + "/bid")
                        .with(user(detailsA))
                        .with(csrf())
                        .param("amount", "2500.00")
                        .param("note", "My private bid"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/bidder/auctions/" + activeAuction.getId() + "/bid"));
    }
}
