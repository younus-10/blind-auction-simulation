package com.blindauction.controller;

import jakarta.servlet.RequestDispatcher;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.boot.web.servlet.error.ErrorController;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.RequestMapping;

/**
 * Custom error controller rendering branded 404, 403, and generic error views.
 */
@Controller
public class CustomErrorController implements ErrorController {

    @RequestMapping("/error")
    public String handleError(HttpServletRequest request, Model model) {
        Object statusAttr = request.getAttribute(RequestDispatcher.ERROR_STATUS_CODE);
        int statusCode = 500;
        if (statusAttr != null) {
            try {
                statusCode = Integer.parseInt(statusAttr.toString());
            } catch (NumberFormatException ignored) {
                statusCode = 500;
            }
        }

        model.addAttribute("statusCode", statusCode);

        if (statusCode == HttpStatus.NOT_FOUND.value()) {
            model.addAttribute("errorTitle", "Page Not Found");
            model.addAttribute("errorMessage", "The page or auction lot you requested could not be found.");
            return "error/404";
        }
        if (statusCode == HttpStatus.FORBIDDEN.value()) {
            model.addAttribute("errorTitle", "Access Restricted");
            model.addAttribute("errorMessage", "You do not have permission to access this resource.");
            return "error/403";
        }
        model.addAttribute("errorTitle", "Something Went Wrong");
        model.addAttribute("errorMessage", "We could not complete that request right now. Please try again shortly.");
        return "error/error";
    }
}
