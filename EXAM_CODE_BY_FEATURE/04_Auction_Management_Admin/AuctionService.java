package com.blindauction.service;

import com.blindauction.dto.AuctionFormDto;
import com.blindauction.dto.PublicAuctionView;
import com.blindauction.entity.Auction;
import com.blindauction.entity.AuctionStatus;
import com.blindauction.entity.User;
import com.blindauction.exception.BusinessException;
import com.blindauction.exception.ResourceNotFoundException;
import com.blindauction.repository.AuctionRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.math.BigDecimal;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Set;
import java.util.UUID;

/**
 * Core service managing auction CRUD, lifecycle state transitions, image uploads,
 * and search/filter/sort operations.
 */
@Service
public class AuctionService {

    private static final Logger log = LoggerFactory.getLogger(AuctionService.class);
    private static final Set<String> ALLOWED_EXTENSIONS = Set.of("png", "jpg", "jpeg", "webp", "gif", "svg");

    private final AuctionRepository auctionRepository;
    private final AuctionResultService auctionResultService;
    private final Path uploadDir;

    public AuctionService(AuctionRepository auctionRepository,
                          AuctionResultService auctionResultService,
                          @Value("${app.upload.dir:uploads}") String uploadDirPath) {
        this.auctionRepository = auctionRepository;
        this.auctionResultService = auctionResultService;
        this.uploadDir = Paths.get(uploadDirPath).toAbsolutePath().normalize();
    }

    @Transactional(readOnly = true)
    public Auction getById(Long id) {
        return auctionRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Auction #" + id + " was not found."));
    }

    @Transactional(readOnly = true)
    public PublicAuctionView getPublicView(Long id, boolean includeUnpublished) {
        Auction auction = getById(id);
        if (!includeUnpublished && !auction.isPublished()) {
            throw new ResourceNotFoundException("Auction #" + id + " is not currently available.");
        }
        return PublicAuctionView.from(auction, LocalDateTime.now());
    }

    @Transactional(readOnly = true)
    public List<PublicAuctionView> searchPublicAuctions(AuctionStatus status, String category,
                                                        String keyword, String sortKey) {
        LocalDateTime now = LocalDateTime.now();
        Sort sort = resolveSort(sortKey);
        return auctionRepository.searchAuctions(true, status, clean(category), clean(keyword), sort)
                .stream()
                .map(a -> PublicAuctionView.from(a, now))
                .toList();
    }

    @Transactional(readOnly = true)
    public List<Auction> searchAllAuctionsForAdmin(AuctionStatus status, String category,
                                                   String keyword, String sortKey) {
        return auctionRepository.searchAuctions(false, status, clean(category), clean(keyword), resolveSort(sortKey));
    }

    @Transactional(readOnly = true)
    public List<String> getCategories() {
        return auctionRepository.findDistinctCategories();
    }

    @Transactional(readOnly = true)
    public List<PublicAuctionView> getFeaturedAuctions() {
        LocalDateTime now = LocalDateTime.now();
        List<Auction> active = auctionRepository.findByPublishedTrueAndStatusOrderByEndTimeAsc(AuctionStatus.ACTIVE);
        if (active.size() >= 6) {
            return active.subList(0, 6).stream().map(a -> PublicAuctionView.from(a, now)).toList();
        }
        return auctionRepository.findTop6ByPublishedTrueOrderByStartTimeDesc().stream()
                .map(a -> PublicAuctionView.from(a, now))
                .toList();
    }

    @Transactional(readOnly = true)
    public List<Auction> getRecentAuctionsForAdmin() {
        return auctionRepository.findTop6ByOrderByCreatedAtDesc();
    }

    @Transactional(readOnly = true)
    public List<PublicAuctionView> getAuctionsParticipatedByBidder(Long bidderId) {
        LocalDateTime now = LocalDateTime.now();
        return auctionRepository.findAuctionsParticipatedByBidder(bidderId).stream()
                .map(a -> PublicAuctionView.from(a, now))
                .toList();
    }

    @Transactional
    public Auction createAuction(AuctionFormDto form, MultipartFile imageFile, User admin) {
        validateScheduleAndPricing(form);

        Auction auction = new Auction();
        applyFormFields(auction, form, imageFile);
        auction.setCreatedBy(admin);
        auction.setStatus(resolveInitialStatus(form.getStatus(), form.getStartDateTime(), form.getEndDateTime()));

        Auction saved = auctionRepository.save(auction);
        log.info("Created auction #{} '{}' with status {}", saved.getId(), saved.getTitle(), saved.getStatus());
        return saved;
    }

    @Transactional
    public Auction updateAuction(Long id, AuctionFormDto form, MultipartFile imageFile) {
        Auction auction = auctionRepository.findByIdForUpdate(id)
                .orElseThrow(() -> new ResourceNotFoundException("Auction #" + id + " was not found."));

        if (auction.getStatus() == AuctionStatus.COMPLETED) {
            throw new BusinessException("Completed auctions cannot be edited because their results are finalized.");
        }

        validateScheduleAndPricing(form);
        applyFormFields(auction, form, imageFile);

        // Preserve explicit cancellation; otherwise keep sensible status aligned with schedule
        if (form.getStatus() == AuctionStatus.CANCELLED) {
            auction.setStatus(AuctionStatus.CANCELLED);
        } else {
            auction.setStatus(resolveInitialStatus(form.getStatus(), form.getStartDateTime(), form.getEndDateTime()));
        }

        Auction saved = auctionRepository.save(auction);
        log.info("Updated auction #{} '{}'", saved.getId(), saved.getTitle());
        return saved;
    }

    @Transactional
    public Auction togglePublish(Long id) {
        Auction auction = auctionRepository.findByIdForUpdate(id)
                .orElseThrow(() -> new ResourceNotFoundException("Auction #" + id + " was not found."));
        auction.setPublished(!auction.isPublished());
        return auctionRepository.save(auction);
    }

    @Transactional
    public Auction startAuctionNow(Long id) {
        Auction auction = auctionRepository.findByIdForUpdate(id)
                .orElseThrow(() -> new ResourceNotFoundException("Auction #" + id + " was not found."));
        if (auction.getStatus() == AuctionStatus.COMPLETED || auction.getStatus() == AuctionStatus.CANCELLED) {
            throw new BusinessException("Cannot start an auction that is already " + auction.getStatus().getDisplayName() + ".");
        }
        LocalDateTime now = LocalDateTime.now();
        if (!auction.getEndTime().isAfter(now)) {
            throw new BusinessException("Auction end time is already in the past. Please edit the end time before starting.");
        }
        if (auction.getStartTime().isAfter(now)) {
            auction.setStartTime(now);
        }
        auction.setPublished(true);
        auction.setStatus(AuctionStatus.ACTIVE);
        return auctionRepository.save(auction);
    }

    @Transactional
    public Auction closeAuctionAndDetermineWinner(Long id) {
        Auction auction = auctionRepository.findByIdForUpdate(id)
                .orElseThrow(() -> new ResourceNotFoundException("Auction #" + id + " was not found."));
        if (auction.getStatus() == AuctionStatus.CANCELLED) {
            throw new BusinessException("Cancelled auctions cannot be completed or scored.");
        }
        if (auction.getStatus() == AuctionStatus.COMPLETED) {
            // Ensure result exists idempotently
            auctionResultService.finalizeAuctionResult(auction.getId());
            return auction;
        }
        auction.setStatus(AuctionStatus.COMPLETED);
        LocalDateTime now = LocalDateTime.now();
        if (auction.getEndTime().isAfter(now)) {
            auction.setEndTime(now);
        }
        auctionRepository.saveAndFlush(auction);
        auctionResultService.finalizeAuctionResult(auction.getId());
        log.info("Closed auction #{} '{}' and determined winner", auction.getId(), auction.getTitle());
        return auction;
    }

    @Transactional
    public Auction cancelAuction(Long id) {
        Auction auction = auctionRepository.findByIdForUpdate(id)
                .orElseThrow(() -> new ResourceNotFoundException("Auction #" + id + " was not found."));
        if (auction.getStatus() == AuctionStatus.COMPLETED) {
            throw new BusinessException("Completed auctions cannot be cancelled.");
        }
        auction.setStatus(AuctionStatus.CANCELLED);
        return auctionRepository.save(auction);
    }

    public AuctionFormDto toFormDto(Auction auction) {
        AuctionFormDto dto = new AuctionFormDto();
        dto.setId(auction.getId());
        dto.setTitle(auction.getTitle());
        dto.setItemName(auction.getItemName());
        dto.setCategory(auction.getCategory());
        dto.setDescription(auction.getDescription());
        dto.setImageUrl(auction.getImageUrl());
        dto.setStartingBid(auction.getStartingBid());
        dto.setStartDate(auction.getStartTime().toLocalDate());
        dto.setStartTime(auction.getStartTime().toLocalTime());
        dto.setEndDate(auction.getEndTime().toLocalDate());
        dto.setEndTime(auction.getEndTime().toLocalTime());
        dto.setStatus(auction.getStatus());
        dto.setPublished(auction.isPublished());
        return dto;
    }

    private void validateScheduleAndPricing(AuctionFormDto form) {
        if (form.getStartingBid() == null || form.getStartingBid().compareTo(BigDecimal.ZERO) <= 0) {
            throw new BusinessException("Starting bid must be greater than zero.");
        }
        LocalDateTime start = form.getStartDateTime();
        LocalDateTime end = form.getEndDateTime();
        if (start == null || end == null) {
            throw new BusinessException("Start and end dates and times are required.");
        }
        if (!end.isAfter(start)) {
            throw new BusinessException("Auction end date and time must be after the start date and time.");
        }
    }

    private void applyFormFields(Auction auction, AuctionFormDto form, MultipartFile imageFile) {
        auction.setTitle(form.getTitle().trim());
        auction.setItemName(form.getItemName().trim());
        auction.setCategory(clean(form.getCategory()) != null ? form.getCategory().trim() : "Collectible");
        auction.setDescription(form.getDescription().trim());
        auction.setStartingBid(form.getStartingBid());
        auction.setStartTime(form.getStartDateTime());
        auction.setEndTime(form.getEndDateTime());
        auction.setPublished(form.isPublished());

        if (imageFile != null && !imageFile.isEmpty()) {
            auction.setImageUrl(storeUploadedImage(imageFile));
        } else if (clean(form.getImageUrl()) != null) {
            String url = form.getImageUrl().trim();
            if (isSafeImageUrl(url)) {
                auction.setImageUrl(url);
            } else {
                throw new BusinessException("Please provide a valid http(s) or local image path.");
            }
        } else if (auction.getImageUrl() == null || auction.getImageUrl().isBlank()) {
            auction.setImageUrl("/images/lot-default.svg");
        }
    }

    private AuctionStatus resolveInitialStatus(AuctionStatus requested, LocalDateTime start, LocalDateTime end) {
        if (requested == AuctionStatus.CANCELLED) {
            return AuctionStatus.CANCELLED;
        }
        LocalDateTime now = LocalDateTime.now();
        if (!now.isBefore(end)) {
            return AuctionStatus.UPCOMING; // Scheduler / admin close handles completion cleanly
        }
        if (!now.isBefore(start)) {
            return AuctionStatus.ACTIVE;
        }
        return AuctionStatus.UPCOMING;
    }

    private String storeUploadedImage(MultipartFile file) {
        String original = file.getOriginalFilename() == null ? "" : file.getOriginalFilename();
        int dot = original.lastIndexOf('.');
        String ext = dot >= 0 ? original.substring(dot + 1).toLowerCase() : "";
        if (!ALLOWED_EXTENSIONS.contains(ext)) {
            throw new BusinessException("Unsupported image format. Please upload PNG, JPG, JPEG, WEBP, GIF, or SVG.");
        }
        try {
            Files.createDirectories(uploadDir);
            String filename = "lot-" + UUID.randomUUID() + "." + ext;
            Path target = uploadDir.resolve(filename).normalize();
            if (!target.startsWith(uploadDir)) {
                throw new BusinessException("Invalid upload file path.");
            }
            Files.copy(file.getInputStream(), target, StandardCopyOption.REPLACE_EXISTING);
            return "/uploads/" + filename;
        } catch (IOException ex) {
            log.error("Failed to store uploaded image: {}", ex.getMessage());
            throw new BusinessException("Unable to save the uploaded image. Please try again.");
        }
    }

    private boolean isSafeImageUrl(String url) {
        String lower = url.toLowerCase();
        return lower.startsWith("/") || lower.startsWith("https://") || lower.startsWith("http://");
    }

    private Sort resolveSort(String sortKey) {
        if (sortKey == null) {
            return Sort.by(Sort.Order.asc("endTime"));
        }
        return switch (sortKey) {
            case "newest" -> Sort.by(Sort.Order.desc("createdAt"));
            case "startingBidAsc" -> Sort.by(Sort.Order.asc("startingBid"));
            case "startingBidDesc" -> Sort.by(Sort.Order.desc("startingBid"));
            case "startSoon" -> Sort.by(Sort.Order.asc("startTime"));
            case "title" -> Sort.by(Sort.Order.asc("title"));
            default -> Sort.by(Sort.Order.asc("endTime"));
        };
    }

    private String clean(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        return value.trim();
    }
}
