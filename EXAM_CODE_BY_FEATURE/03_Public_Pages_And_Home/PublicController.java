package com.blindauction.controller;

import com.blindauction.dto.PublicAuctionView;
import com.blindauction.entity.AuctionStatus;
import com.blindauction.security.CustomUserDetails;
import com.blindauction.service.AuctionResultService;
import com.blindauction.service.AuctionService;
import com.blindauction.service.BidService;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestParam;

/**
 * Handles all public website routes and the role-aware dashboard redirect.
 */
@Controller
public class PublicController {

    private final AuctionService auctionService;
    private final BidService bidService;
    private final AuctionResultService resultService;

    public PublicController(AuctionService auctionService,
                            BidService bidService,
                            AuctionResultService resultService) {
        this.auctionService = auctionService;
        this.bidService = bidService;
        this.resultService = resultService;
    }

    @GetMapping("/")
    public String home(Model model) {
        model.addAttribute("featuredAuctions", auctionService.getFeaturedAuctions());
        model.addAttribute("activeCount", auctionService.searchPublicAuctions(AuctionStatus.ACTIVE, null, null, null).size());
        model.addAttribute("upcomingCount", auctionService.searchPublicAuctions(AuctionStatus.UPCOMING, null, null, null).size());
        model.addAttribute("completedCount", auctionService.searchPublicAuctions(AuctionStatus.COMPLETED, null, null, null).size());
        return "public/index";
    }

    @GetMapping("/about")
    public String about() {
        return "public/about";
    }

    @GetMapping("/auctions")
    public String listAuctions(@RequestParam(required = false) AuctionStatus status,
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
        return "public/auctions";
    }

    @GetMapping("/auctions/{id}")
    public String auctionDetails(@PathVariable Long id,
                                 @AuthenticationPrincipal CustomUserDetails user,
                                 Model model) {
        boolean isAdmin = user != null && user.getRole().name().equals("ROLE_ADMIN");
        PublicAuctionView auction = auctionService.getPublicView(id, isAdmin);
        model.addAttribute("auction", auction);

        // If authenticated as a bidder, load ONLY their own active bid and own history
        if (user != null && user.getRole().name().equals("ROLE_BIDDER")) {
            model.addAttribute("myActiveBid", bidService.getMyActiveBid(id, user.getId()).orElse(null));
            model.addAttribute("myBidHistory", bidService.getMyBidHistoryForAuction(id, user.getId()));
        }

        // Results are strictly revealed ONLY after an auction is COMPLETED
        if (auction.status() == AuctionStatus.COMPLETED) {
            model.addAttribute("publicResult", resultService.getPublicResultIfCompleted(id).orElse(null));
        }

        return "public/auction-details";
    }

    @GetMapping("/dashboard")
    public String dashboardRedirect(@AuthenticationPrincipal CustomUserDetails user) {
        if (user == null) {
            return "redirect:/login";
        }
        if (user.getRole().name().equals("ROLE_ADMIN")) {
            return "redirect:/admin/dashboard";
        }
        return "redirect:/bidder/dashboard";
    }

    @GetMapping("/access-denied")
    public String accessDenied(Model model) {
        model.addAttribute("statusCode", 403);
        model.addAttribute("errorTitle", "Access Restricted");
        model.addAttribute("errorMessage", "You do not have permission to open this page with your current account role.");
        return "error/403";
    }
}
