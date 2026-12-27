package com.blindauction.controller;

import com.blindauction.dto.BidFormDto;
import com.blindauction.dto.PublicAuctionView;
import com.blindauction.exception.BusinessException;
import com.blindauction.security.CustomUserDetails;
import com.blindauction.service.AuctionService;
import com.blindauction.service.BidService;
import jakarta.validation.Valid;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

/**
 * Dedicated controller for the secret (blind) bid submission workflow.
 */
@Controller
@RequestMapping("/bidder/auctions/{auctionId}/bid")
@PreAuthorize("hasRole('BIDDER')")
public class BidController {

    private final AuctionService auctionService;
    private final BidService bidService;

    public BidController(AuctionService auctionService, BidService bidService) {
        this.auctionService = auctionService;
        this.bidService = bidService;
    }

    @GetMapping
    public String showSubmitBidPage(@PathVariable Long auctionId,
                                    @AuthenticationPrincipal CustomUserDetails user,
                                    Model model) {
        PublicAuctionView auction = auctionService.getPublicView(auctionId, false);
        model.addAttribute("auction", auction);
        model.addAttribute("myActiveBid", bidService.getMyActiveBid(auctionId, user.getId()).orElse(null));
        model.addAttribute("myBidHistory", bidService.getMyBidHistoryForAuction(auctionId, user.getId()));
        if (!model.containsAttribute("bidForm")) {
            model.addAttribute("bidForm", new BidFormDto());
        }
        model.addAttribute("activeNav", "auctions");
        return "bidder/submit-bid";
    }

    @PostMapping
    public String submitBid(@PathVariable Long auctionId,
                            @AuthenticationPrincipal CustomUserDetails user,
                            @Valid @ModelAttribute("bidForm") BidFormDto bidForm,
                            BindingResult bindingResult,
                            RedirectAttributes redirectAttributes,
                            Model model) {
        if (bindingResult.hasErrors()) {
            PublicAuctionView auction = auctionService.getPublicView(auctionId, false);
            model.addAttribute("auction", auction);
            model.addAttribute("myActiveBid", bidService.getMyActiveBid(auctionId, user.getId()).orElse(null));
            model.addAttribute("myBidHistory", bidService.getMyBidHistoryForAuction(auctionId, user.getId()));
            model.addAttribute("activeNav", "auctions");
            return "bidder/submit-bid";
        }

        try {
            bidService.submitBid(auctionId, user.getId(), bidForm);
            redirectAttributes.addFlashAttribute("successMessage",
                    "Your secret bid has been sealed and recorded as your active bid. Previous bids remain archived in your private history.");
            return "redirect:/bidder/auctions/" + auctionId + "/bid";
        } catch (BusinessException ex) {
            redirectAttributes.addFlashAttribute("errorMessage", ex.getMessage());
            return "redirect:/bidder/auctions/" + auctionId + "/bid";
        }
    }
}
