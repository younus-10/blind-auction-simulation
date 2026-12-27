package com.blindauction.validation;

import jakarta.validation.Constraint;
import jakarta.validation.Payload;

import java.lang.annotation.*;

/**
 * Class-level validation annotation ensuring an auction's end date/time is
 * strictly after its start date/time.
 */
@Target(ElementType.TYPE)
@Retention(RetentionPolicy.RUNTIME)
@Constraint(validatedBy = AuctionWindowValidator.class)
@Documented
public @interface ValidAuctionWindow {
    String message() default "Auction end date and time must be after the start date and time.";
    Class<?>[] groups() default {};
    Class<? extends Payload>[] payload() default {};
}
