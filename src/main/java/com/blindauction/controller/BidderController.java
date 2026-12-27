package com.blindauction.controller;

import com.blindauction.dto.PasswordChangeDto;
import com.blindauction.dto.ProfileUpdateDto;
import com.blindauction.dto.PublicAuctionView;
import com.blindauction.entity.AuctionStatus;
import com.blindauction.entity.User;
import com.blindauction.exception.BusinessException;
import com.blindauction.security.CustomUserDetails;
import com.blindauction.service.AuctionResultService;
import com.blindauction.service.AuctionService;
import com.blindauction.service.BidService;
import com.blindauction.service.DashboardService;
import com.blindauction.service.UserService;
import jakarta.validation.Valid;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

/**
 * Handles all authenticated bidder portal views.
 * Every query is strictly scoped to {@code user.getId()} so no bidder can ever
 * inspect another bidder's private bids or history.
 */
@Controller
@RequestMapping("/bidder")
@PreAuthorize("hasRole('BIDDER')")
public class BidderController {

    private final DashboardService dashboardService;
    private final AuctionService auctionService;
    private final BidService bidService;
    private final AuctionResultService resultService;
    private final UserService userService;

    public BidderController(DashboardService dashboardService,
                            AuctionService auctionService,
                            BidService bidService,
                            AuctionResultService resultService,
                            UserService userService) {
        this.dashboardService = dashboardService;
        this.auctionService = auctionService;
        this.bidService = bidService;
        this.resultService = resultService;
        this.userService = userService;
    }

    @GetMapping("/dashboard")
    public String dashboard(@AuthenticationPrincipal CustomUserDetails user, Model model) {
        Long bidderId = user.getId();
        model.addAttribute("stats", dashboardService.getBidderStats(bidderId));
        model.addAttribute("activeAuctions", auctionService.searchPublicAuctions(AuctionStatus.ACTIVE, null, null, "endSoon"));
        model.addAttribute("recentBids", bidService.getRecentMyBids(bidderId, 6));
        model.addAttribute("winningResults", resultService.getWinningResultsForBidder(bidderId));
        model.addAttribute("activeNav", "dashboard");
        return "bidder/dashboard";
    }

    @GetMapping("/auctions")
    public String browseAuctions(@RequestParam(required = false) AuctionStatus status,
                                 @RequestParam(required = false) String category,
                                 @RequestParam(required = false) String q,
                                 @RequestParam(required = false, defaultValue = "endSoon") String sort,
                                 Model model) {
        model.addAttribute("auctions", auctionService.searchPublicAuctions(status, category, q, sort));
        model.addAttribute("categories", auctionService.getCategories());
        model.addAttribute("statuses", AuctionStatus.values());
        model.addAttribute("selectedStatus", status);
        model.addAttribute("selectedCategory", category);
        model.addAttribute("searchQuery", q);
        model.addAttribute("selectedSort", sort);
        model.addAttribute("activeNav", "auctions");
        return "bidder/auctions";
    }

    @GetMapping("/auctions/{id}")
    public String auctionDetail(@PathVariable Long id,
                                @AuthenticationPrincipal CustomUserDetails user,
                                Model model) {
        PublicAuctionView auction = auctionService.getPublicView(id, false);
        model.addAttribute("auction", auction);
        model.addAttribute("myActiveBid", bidService.getMyActiveBid(id, user.getId()).orElse(null));
        model.addAttribute("myBidHistory", bidService.getMyBidHistoryForAuction(id, user.getId()));
        if (auction.status() == AuctionStatus.COMPLETED) {
            model.addAttribute("publicResult", resultService.getPublicResultIfCompleted(id).orElse(null));
        }
        model.addAttribute("activeNav", "auctions");
        return "bidder/auction-details";
    }

    @GetMapping("/my-active-bids")
    public String myActiveBids(@AuthenticationPrincipal CustomUserDetails user, Model model) {
        model.addAttribute("activeBids", bidService.getAllMyActiveBids(user.getId()));
        model.addAttribute("activeNav", "active-bids");
        return "bidder/my-active-bids";
    }

    @GetMapping("/my-history")
    public String myBiddingHistory(@AuthenticationPrincipal CustomUserDetails user, Model model) {
        model.addAttribute("bidHistory", bidService.getAllMyBidHistory(user.getId()));
        model.addAttribute("activeNav", "history");
        return "bidder/my-history";
    }

    @GetMapping("/my-auctions")
    public String myAuctions(@AuthenticationPrincipal CustomUserDetails user, Model model) {
        model.addAttribute("participatedAuctions", auctionService.getAuctionsParticipatedByBidder(user.getId()));
        model.addAttribute("activeBids", bidService.getAllMyActiveBids(user.getId()));
        model.addAttribute("activeNav", "my-auctions");
        return "bidder/my-auctions";
    }

    @GetMapping("/my-results")
    public String myResults(@AuthenticationPrincipal CustomUserDetails user, Model model) {
        model.addAttribute("winningResults", resultService.getWinningResultsForBidder(user.getId()));
        model.addAttribute("participatedResults", resultService.getResultsForBidderParticipation(user.getId()));
        model.addAttribute("activeNav", "results");
        return "bidder/my-results";
    }

    @GetMapping("/profile")
    public String profilePage(@AuthenticationPrincipal CustomUserDetails user, Model model) {
        User entity = userService.getById(user.getId());
        if (!model.containsAttribute("profileForm")) {
            ProfileUpdateDto profileForm = new ProfileUpdateDto();
            profileForm.setFullName(entity.getFullName());
            profileForm.setPhone(entity.getPhone());
            profileForm.setBio(entity.getBio());
            model.addAttribute("profileForm", profileForm);
        }
        if (!model.containsAttribute("passwordForm")) {
            model.addAttribute("passwordForm", new PasswordChangeDto());
        }
        model.addAttribute("userAccount", entity);
        model.addAttribute("activeNav", "profile");
        return "bidder/profile";
    }

    @PostMapping("/profile")
    public String updateProfile(@AuthenticationPrincipal CustomUserDetails user,
                                @Valid @ModelAttribute("profileForm") ProfileUpdateDto profileForm,
                                BindingResult bindingResult,
                                RedirectAttributes redirectAttributes,
                                Model model) {
        if (bindingResult.hasErrors()) {
            model.addAttribute("userAccount", userService.getById(user.getId()));
            model.addAttribute("passwordForm", new PasswordChangeDto());
            model.addAttribute("activeNav", "profile");
            return "bidder/profile";
        }
        userService.updateProfile(user.getId(), profileForm);
        redirectAttributes.addFlashAttribute("successMessage", "Your profile has been updated.");
        return "redirect:/bidder/profile";
    }

    @PostMapping("/profile/password")
    public String changePassword(@AuthenticationPrincipal CustomUserDetails user,
                                 @Valid @ModelAttribute("passwordForm") PasswordChangeDto passwordForm,
                                 BindingResult bindingResult,
                                 RedirectAttributes redirectAttributes,
                                 Model model) {
        if (bindingResult.hasErrors()) {
            User entity = userService.getById(user.getId());
            ProfileUpdateDto profileForm = new ProfileUpdateDto();
            profileForm.setFullName(entity.getFullName());
            profileForm.setPhone(entity.getPhone());
            profileForm.setBio(entity.getBio());
            model.addAttribute("profileForm", profileForm);
            model.addAttribute("userAccount", entity);
            model.addAttribute("activeNav", "profile");
            return "bidder/profile";
        }
        try {
            userService.changePassword(user.getId(), passwordForm);
            redirectAttributes.addFlashAttribute("successMessage", "Your password has been changed securely.");
        } catch (BusinessException ex) {
            redirectAttributes.addFlashAttribute("errorMessage", ex.getMessage());
        }
        return "redirect:/bidder/profile";
    }
}
