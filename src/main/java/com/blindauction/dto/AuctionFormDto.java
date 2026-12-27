package com.blindauction.dto;

import com.blindauction.entity.AuctionStatus;
import com.blindauction.validation.ValidAuctionWindow;
import jakarta.validation.constraints.*;
import org.springframework.format.annotation.DateTimeFormat;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;

/**
 * Form DTO used by administrators to create or edit an auction.
 * Separates start/end date and time fields as requested in the specification.
 */
@ValidAuctionWindow
public class AuctionFormDto {

    private Long id;

    @NotBlank(message = "Auction title is required.")
    @Size(min = 3, max = 180, message = "Title must be between 3 and 180 characters.")
    private String title;

    @NotBlank(message = "Item name is required.")
    @Size(min = 2, max = 160, message = "Item name must be between 2 and 160 characters.")
    private String itemName;

    @Size(max = 80, message = "Category must be under 80 characters.")
    private String category;

    @NotBlank(message = "Description is required.")
    @Size(min = 10, max = 5000, message = "Description must be between 10 and 5000 characters.")
    private String description;

    @Size(max = 500, message = "Image path/URL is too long.")
    private String imageUrl;

    @NotNull(message = "Starting bid amount is required.")
    @DecimalMin(value = "0.01", message = "Starting bid must be greater than zero.")
    @Digits(integer = 12, fraction = 2, message = "Enter a valid monetary amount (up to 2 decimal places).")
    private BigDecimal startingBid;

    @NotNull(message = "Start date is required.")
    @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
    private LocalDate startDate;

    @NotNull(message = "Start time is required.")
    @DateTimeFormat(pattern = "HH:mm")
    private LocalTime startTime;

    @NotNull(message = "End date is required.")
    @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
    private LocalDate endDate;

    @NotNull(message = "End time is required.")
    @DateTimeFormat(pattern = "HH:mm")
    private LocalTime endTime;

    private AuctionStatus status = AuctionStatus.UPCOMING;

    private boolean published = true;

    public LocalDateTime getStartDateTime() {
        if (startDate == null || startTime == null) {
            return null;
        }
        return LocalDateTime.of(startDate, startTime);
    }

    public LocalDateTime getEndDateTime() {
        if (endDate == null || endTime == null) {
            return null;
        }
        return LocalDateTime.of(endDate, endTime);
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }

    public String getItemName() { return itemName; }
    public void setItemName(String itemName) { this.itemName = itemName; }

    public String getCategory() { return category; }
    public void setCategory(String category) { this.category = category; }

    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }

    public String getImageUrl() { return imageUrl; }
    public void setImageUrl(String imageUrl) { this.imageUrl = imageUrl; }

    public BigDecimal getStartingBid() { return startingBid; }
    public void setStartingBid(BigDecimal startingBid) { this.startingBid = startingBid; }

    public LocalDate getStartDate() { return startDate; }
    public void setStartDate(LocalDate startDate) { this.startDate = startDate; }

    public LocalTime getStartTime() { return startTime; }
    public void setStartTime(LocalTime startTime) { this.startTime = startTime; }

    public LocalDate getEndDate() { return endDate; }
    public void setEndDate(LocalDate endDate) { this.endDate = endDate; }

    public LocalTime getEndTime() { return endTime; }
    public void setEndTime(LocalTime endTime) { this.endTime = endTime; }

    public AuctionStatus getStatus() { return status; }
    public void setStatus(AuctionStatus status) { this.status = status; }

    public boolean isPublished() { return published; }
    public void setPublished(boolean published) { this.published = published; }
}
