package com.blindauction.validation;

import com.blindauction.dto.AuctionFormDto;
import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;

import java.time.LocalDateTime;

/**
 * Validates that {@link AuctionFormDto} defines a valid start/end window.
 */
public class AuctionWindowValidator implements ConstraintValidator<ValidAuctionWindow, AuctionFormDto> {

    @Override
    public boolean isValid(AuctionFormDto form, ConstraintValidatorContext context) {
        if (form == null) {
            return true;
        }
        LocalDateTime start = form.getStartDateTime();
        LocalDateTime end = form.getEndDateTime();
        if (start == null || end == null) {
            return true; // Individual @NotNull field validations report missing parts
        }
        boolean valid = end.isAfter(start);
        if (!valid) {
            context.disableDefaultConstraintViolation();
            context.buildConstraintViolationWithTemplate(
                    "Auction end date and time must be strictly after start date and time."
            ).addPropertyNode("endDate").addConstraintViolation();
        }
        return valid;
    }
}
