package com.blindauction.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;

/**
 * Form DTO for submitting a secret bid.
 */
public class BidFormDto {

    @NotNull(message = "Please enter your secret bid amount.")
    @DecimalMin(value = "0.01", message = "Bid amount must be greater than zero.")
    @Digits(integer = 12, fraction = 2, message = "Enter a valid amount with up to 2 decimal places.")
    private BigDecimal amount;

    @Size(max = 250, message = "Note cannot exceed 250 characters.")
    private String note;

    public BigDecimal getAmount() { return amount; }
    public void setAmount(BigDecimal amount) { this.amount = amount; }

    public String getNote() { return note; }
    public void setNote(String note) { this.note = note; }
}
