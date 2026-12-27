package com.blindauction.controller;

import com.blindauction.security.CustomUserDetails;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ModelAttribute;

/**
 * Adds common non-sensitive branding and authenticated user metadata to all views.
 */
@ControllerAdvice
public class GlobalModelAdvice {

    @Value("${app.name:BLIND AUCTION SIMULATION}")
    private String appName;

    @Value("${app.currency.symbol:\u20B9}")
    private String currencySymbol;

    @ModelAttribute
    public void populateCommonAttributes(Model model) {
        model.addAttribute("appName", appName);
        model.addAttribute("currencySymbol", currencySymbol);

        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth != null && auth.isAuthenticated() && auth.getPrincipal() instanceof CustomUserDetails user) {
            model.addAttribute("currentUserName", user.getFullName());
            model.addAttribute("currentUserEmail", user.getEmail());
            model.addAttribute("currentUserRole", user.getRole().name());
            model.addAttribute("isAdminUser", user.getRole().name().equals("ROLE_ADMIN"));
            model.addAttribute("isBidderUser", user.getRole().name().equals("ROLE_BIDDER"));
        } else {
            model.addAttribute("isAdminUser", false);
            model.addAttribute("isBidderUser", false);
        }
    }
}
