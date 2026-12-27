package com.blindauction.controller;

import com.blindauction.dto.AuctionFormDto;
import com.blindauction.dto.PasswordChangeDto;
import com.blindauction.dto.ProfileUpdateDto;
import com.blindauction.entity.Auction;
import com.blindauction.entity.AuctionStatus;
import com.blindauction.entity.Role;
import com.blindauction.entity.User;
import com.blindauction.exception.BusinessException;
import com.blindauction.security.CustomUserDetails;
import com.blindauction.service.AuctionResultService;
import com.blindauction.service.AuctionService;
import com.blindauction.service.BidService;
import com.blindauction.service.DashboardService;
import com.blindauction.service.DataResetService;
import com.blindauction.service.UserService;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.time.LocalDate;
import java.time.LocalTime;

/**
 * Handles all Administrator Console pages and auction/user management actions.
 * Strictly protected by {@code ROLE_ADMIN}.
 */
@Controller
@RequestMapping("/admin")
@PreAuthorize("hasRole('ADMIN')")
public class AdminController {

    private final DashboardService dashboardService;
    private final AuctionService auctionService;
    private final BidService bidService;
    private final AuctionResultService resultService;
    private final UserService userService;
    private final DataResetService dataResetService;

    @Value("${app.scheduler.interval-ms:15000}")
    private long schedulerIntervalMs;

    @Value("${app.timezone:Asia/Kolkata}")
    private String appTimezone;

    @Value("${spring.datasource.url:jdbc:mysql://localhost:3306/blind_auction_db}")
    private String datasourceUrl;

    public AdminController(DashboardService dashboardService,
                           AuctionService auctionService,
                           BidService bidService,
                           AuctionResultService resultService,
                           UserService userService,
                           DataResetService dataResetService) {
        this.dashboardService = dashboardService;
        this.auctionService = auctionService;
        this.bidService = bidService;
        this.resultService = resultService;
        this.userService = userService;
        this.dataResetService = dataResetService;
    }

    @GetMapping("/dashboard")
    public String dashboard(Model model) {
        model.addAttribute("stats", dashboardService.getAdminStats());
        model.addAttribute("recentAuctions", auctionService.getRecentAuctionsForAdmin());
        model.addAttribute("recentUsers", userService.getRecentUsers());
        model.addAttribute("recentBids", bidService.getRecentBidsForAdmin(8));
        model.addAttribute("activeNav", "dashboard");
        return "admin/dashboard";
    }

    // ------------------------------------------------------------------
    // Auction Management
    // ------------------------------------------------------------------

    @GetMapping("/auctions")
    public String manageAuctions(@RequestParam(required = false) AuctionStatus status,
                                 @RequestParam(required = false) String category,
                                 @RequestParam(required = false) String q,
                                 @RequestParam(required = false, defaultValue = "newest") String sort,
                                 Model model) {
        model.addAttribute("auctions", auctionService.searchAllAuctionsForAdmin(status, category, q, sort));
        model.addAttribute("categories", auctionService.getCategories());
        model.addAttribute("statuses", AuctionStatus.values());
        model.addAttribute("selectedStatus", status);
        model.addAttribute("selectedCategory", category);
        model.addAttribute("searchQuery", q);
        model.addAttribute("selectedSort", sort);
        model.addAttribute("activeNav", "auctions");
        return "admin/auctions";
    }

    @GetMapping("/auctions/new")
    public String createAuctionForm(Model model) {
        if (!model.containsAttribute("auctionForm")) {
            AuctionFormDto form = new AuctionFormDto();
            form.setStartDate(LocalDate.now());
            form.setStartTime(LocalTime.now().withSecond(0).withNano(0));
            form.setEndDate(LocalDate.now().plusDays(1));
            form.setEndTime(LocalTime.now().withSecond(0).withNano(0));
            form.setPublished(true);
            model.addAttribute("auctionForm", form);
        }
        model.addAttribute("isEdit", false);
        model.addAttribute("activeNav", "create-auction");
        return "admin/auction-form";
    }

    @PostMapping("/auctions")
    public String handleCreateAuction(@Valid @ModelAttribute("auctionForm") AuctionFormDto form,
                                      BindingResult bindingResult,
                                      @RequestParam(value = "imageFile", required = false) MultipartFile imageFile,
                                      @AuthenticationPrincipal CustomUserDetails adminUser,
                                      RedirectAttributes redirectAttributes,
                                      Model model) {
        if (bindingResult.hasErrors()) {
            model.addAttribute("isEdit", false);
            model.addAttribute("activeNav", "create-auction");
            return "admin/auction-form";
        }
        try {
            User admin = userService.getById(adminUser.getId());
            Auction created = auctionService.createAuction(form, imageFile, admin);
            redirectAttributes.addFlashAttribute("successMessage",
                    "Auction '" + created.getTitle() + "' created successfully.");
            return "redirect:/admin/auctions/" + created.getId();
        } catch (BusinessException ex) {
            model.addAttribute("errorMessage", ex.getMessage());
            model.addAttribute("isEdit", false);
            model.addAttribute("activeNav", "create-auction");
            return "admin/auction-form";
        }
    }

    @GetMapping("/auctions/{id}/edit")
    public String editAuctionForm(@PathVariable Long id, Model model, RedirectAttributes redirectAttributes) {
        Auction auction = auctionService.getById(id);
        if (auction.getStatus() == AuctionStatus.COMPLETED) {
            redirectAttributes.addFlashAttribute("errorMessage",
                    "Completed auctions cannot be edited because their results are finalized.");
            return "redirect:/admin/auctions/" + id;
        }
        model.addAttribute("auctionForm", auctionService.toFormDto(auction));
        model.addAttribute("isEdit", true);
        model.addAttribute("auctionId", id);
        model.addAttribute("activeNav", "auctions");
        return "admin/auction-form";
    }

    @PostMapping("/auctions/{id}")
    public String handleEditAuction(@PathVariable Long id,
                                    @Valid @ModelAttribute("auctionForm") AuctionFormDto form,
                                    BindingResult bindingResult,
                                    @RequestParam(value = "imageFile", required = false) MultipartFile imageFile,
                                    RedirectAttributes redirectAttributes,
                                    Model model) {
        if (bindingResult.hasErrors()) {
            model.addAttribute("isEdit", true);
            model.addAttribute("auctionId", id);
            model.addAttribute("activeNav", "auctions");
            return "admin/auction-form";
        }
        try {
            Auction updated = auctionService.updateAuction(id, form, imageFile);
            redirectAttributes.addFlashAttribute("successMessage",
                    "Auction '" + updated.getTitle() + "' updated successfully.");
            return "redirect:/admin/auctions/" + id;
        } catch (BusinessException ex) {
            model.addAttribute("errorMessage", ex.getMessage());
            model.addAttribute("isEdit", true);
            model.addAttribute("auctionId", id);
            model.addAttribute("activeNav", "auctions");
            return "admin/auction-form";
        }
    }

    @GetMapping("/auctions/{id}")
    public String viewAuctionDetails(@PathVariable Long id, Model model) {
        Auction auction = auctionService.getById(id);
        model.addAttribute("auction", auction);
        model.addAttribute("bids", bidService.getAuctionBidsForAdmin(id));
        model.addAttribute("result", resultService.getPublicResultIfCompleted(id).orElse(null));
        model.addAttribute("activeNav", "auctions");
        return "admin/auction-details";
    }

    @PostMapping("/auctions/{id}/publish")
    public String togglePublish(@PathVariable Long id, RedirectAttributes redirectAttributes) {
        try {
            Auction a = auctionService.togglePublish(id);
            redirectAttributes.addFlashAttribute("successMessage",
                    a.isPublished() ? "Auction published and visible to bidders." : "Auction moved to draft mode.");
        } catch (BusinessException ex) {
            redirectAttributes.addFlashAttribute("errorMessage", ex.getMessage());
        }
        return "redirect:/admin/auctions/" + id;
    }

    @PostMapping("/auctions/{id}/start")
    public String startAuction(@PathVariable Long id, RedirectAttributes redirectAttributes) {
        try {
            auctionService.startAuctionNow(id);
            redirectAttributes.addFlashAttribute("successMessage", "Auction is now ACTIVE and accepting secret bids.");
        } catch (BusinessException ex) {
            redirectAttributes.addFlashAttribute("errorMessage", ex.getMessage());
        }
        return "redirect:/admin/auctions/" + id;
    }

    @PostMapping("/auctions/{id}/close")
    public String closeAuction(@PathVariable Long id, RedirectAttributes redirectAttributes) {
        try {
            auctionService.closeAuctionAndDetermineWinner(id);
            redirectAttributes.addFlashAttribute("successMessage",
                    "Auction closed and final winner determined automatically.");
        } catch (BusinessException ex) {
            redirectAttributes.addFlashAttribute("errorMessage", ex.getMessage());
        }
        return "redirect:/admin/auctions/" + id;
    }

    @PostMapping("/auctions/{id}/cancel")
    public String cancelAuction(@PathVariable Long id, RedirectAttributes redirectAttributes) {
        try {
            auctionService.cancelAuction(id);
            redirectAttributes.addFlashAttribute("successMessage", "Auction has been cancelled.");
        } catch (BusinessException ex) {
            redirectAttributes.addFlashAttribute("errorMessage", ex.getMessage());
        }
        return "redirect:/admin/auctions/" + id;
    }

    // ------------------------------------------------------------------
    // Users & Bidders
    // ------------------------------------------------------------------

    @GetMapping("/users")
    public String manageUsers(@RequestParam(required = false) Role role,
                              @RequestParam(required = false) String q,
                              Model model) {
        model.addAttribute("users", userService.searchUsers(role, q));
        model.addAttribute("selectedRole", role);
        model.addAttribute("searchQuery", q);
        model.addAttribute("pageTitle", "Manage Users");
        model.addAttribute("activeNav", "users");
        return "admin/users";
    }

    @GetMapping("/bidders")
    public String manageBidders(@RequestParam(required = false) String q, Model model) {
        model.addAttribute("users", userService.searchUsers(Role.ROLE_BIDDER, q));
        model.addAttribute("selectedRole", Role.ROLE_BIDDER);
        model.addAttribute("searchQuery", q);
        model.addAttribute("pageTitle", "Manage Bidders");
        model.addAttribute("activeNav", "bidders");
        return "admin/users";
    }

    @PostMapping("/users/{id}/toggle-status")
    public String toggleUserStatus(@PathVariable Long id,
                                   @AuthenticationPrincipal CustomUserDetails adminUser,
                                   @RequestParam(value = "redirectTo", defaultValue = "/admin/users") String redirectTo,
                                   RedirectAttributes redirectAttributes) {
        try {
            User updated = userService.toggleUserEnabled(id, adminUser.getId());
            redirectAttributes.addFlashAttribute("successMessage",
                    "Account for " + updated.getFullName() + " is now " + (updated.isEnabled() ? "ACTIVE." : "DISABLED."));
        } catch (BusinessException ex) {
            redirectAttributes.addFlashAttribute("errorMessage", ex.getMessage());
        }
        return "redirect:" + (redirectTo.startsWith("/admin/") ? redirectTo : "/admin/users");
    }

    // ------------------------------------------------------------------
    // All Bids & Results
    // ------------------------------------------------------------------

    @GetMapping("/bids")
    public String viewAllBids(@RequestParam(required = false) Long auctionId,
                              @RequestParam(required = false, defaultValue = "false") boolean onlyActive,
                              Model model) {
        model.addAttribute("bids", bidService.getAllBidsForAdmin(auctionId, onlyActive));
        model.addAttribute("auctions", auctionService.searchAllAuctionsForAdmin(null, null, null, "newest"));
        model.addAttribute("selectedAuctionId", auctionId);
        model.addAttribute("onlyActive", onlyActive);
        model.addAttribute("activeNav", "bids");
        return "admin/bids";
    }

    @GetMapping("/results")
    public String auctionResults(Model model) {
        model.addAttribute("results", resultService.getAllResultsForAdmin());
        model.addAttribute("activeNav", "results");
        return "admin/results";
    }

    // ------------------------------------------------------------------
    // Admin Profile & Settings
    // ------------------------------------------------------------------

    @GetMapping("/profile")
    public String profilePage(@AuthenticationPrincipal CustomUserDetails adminUser, Model model) {
        User entity = userService.getById(adminUser.getId());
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
        return "admin/profile";
    }

    @PostMapping("/profile")
    public String updateProfile(@AuthenticationPrincipal CustomUserDetails adminUser,
                                @Valid @ModelAttribute("profileForm") ProfileUpdateDto profileForm,
                                BindingResult bindingResult,
                                RedirectAttributes redirectAttributes,
                                Model model) {
        if (bindingResult.hasErrors()) {
            model.addAttribute("userAccount", userService.getById(adminUser.getId()));
            model.addAttribute("passwordForm", new PasswordChangeDto());
            model.addAttribute("activeNav", "profile");
            return "admin/profile";
        }
        userService.updateProfile(adminUser.getId(), profileForm);
        redirectAttributes.addFlashAttribute("successMessage", "Administrator profile updated successfully.");
        return "redirect:/admin/profile";
    }

    @PostMapping("/profile/password")
    public String changePassword(@AuthenticationPrincipal CustomUserDetails adminUser,
                                 @Valid @ModelAttribute("passwordForm") PasswordChangeDto passwordForm,
                                 BindingResult bindingResult,
                                 RedirectAttributes redirectAttributes,
                                 Model model) {
        if (bindingResult.hasErrors()) {
            User entity = userService.getById(adminUser.getId());
            ProfileUpdateDto profileForm = new ProfileUpdateDto();
            profileForm.setFullName(entity.getFullName());
            profileForm.setPhone(entity.getPhone());
            profileForm.setBio(entity.getBio());
            model.addAttribute("profileForm", profileForm);
            model.addAttribute("userAccount", entity);
            model.addAttribute("activeNav", "profile");
            return "admin/profile";
        }
        try {
            userService.changePassword(adminUser.getId(), passwordForm);
            redirectAttributes.addFlashAttribute("successMessage", "Password updated securely.");
        } catch (BusinessException ex) {
            redirectAttributes.addFlashAttribute("errorMessage", ex.getMessage());
        }
        return "redirect:/admin/profile";
    }

    @GetMapping("/settings")
    public String settingsPage(Model model) {
        model.addAttribute("schedulerSeconds", schedulerIntervalMs / 1000);
        model.addAttribute("appTimezone", appTimezone);
        model.addAttribute("dbMode", datasourceUrl.contains("jdbc:h2:") ? "H2 (MySQL Compatibility Profile)" : "MySQL Database");
        model.addAttribute("stats", dashboardService.getAdminStats());
        model.addAttribute("activeNav", "settings");
        return "admin/settings";
    }

    @PostMapping("/settings/reset-data")
    public String resetPlatformData(@AuthenticationPrincipal CustomUserDetails adminUser,
                                    @RequestParam("confirmText") String confirmText,
                                    @RequestParam("adminPassword") String adminPassword,
                                    RedirectAttributes redirectAttributes) {
        try {
            DataResetService.ResetSummary summary = dataResetService.resetAllExceptAdmin(
                    adminUser.getId(), confirmText, adminPassword);
            redirectAttributes.addFlashAttribute("successMessage",
                    "Platform data cleared successfully ("
                            + summary.auctionsDeleted() + " auctions, "
                            + summary.bidsDeleted() + " bids, "
                            + summary.resultsDeleted() + " results, and "
                            + summary.usersDeleted() + " other users removed). Your admin account remains active.");
        } catch (BusinessException ex) {
            redirectAttributes.addFlashAttribute("errorMessage", ex.getMessage());
        }
        return "redirect:/admin/settings";
    }
}
