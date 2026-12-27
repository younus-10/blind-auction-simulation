package com.blindauction.service;

import com.blindauction.entity.User;
import com.blindauction.exception.BusinessException;
import com.blindauction.exception.ResourceNotFoundException;
import com.blindauction.repository.AuctionRepository;
import com.blindauction.repository.AuctionResultRepository;
import com.blindauction.repository.BidRepository;
import com.blindauction.repository.UserRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.List;
import java.util.stream.Stream;

/**
 * Allows an authenticated Administrator to wipe all auction data, bids, results,
 * and other user accounts from inside the Admin Settings page while safely
 * keeping their own administrator account intact so they are never locked out.
 */
@Service
public class DataResetService {

    private static final Logger log = LoggerFactory.getLogger(DataResetService.class);
    public static final String CONFIRMATION_PHRASE = "RESET";

    private final AuctionResultRepository resultRepository;
    private final BidRepository bidRepository;
    private final AuctionRepository auctionRepository;
    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final Path uploadDir;

    public DataResetService(AuctionResultRepository resultRepository,
                            BidRepository bidRepository,
                            AuctionRepository auctionRepository,
                            UserRepository userRepository,
                            PasswordEncoder passwordEncoder,
                            @Value("${app.upload.dir:uploads}") String uploadDirPath) {
        this.resultRepository = resultRepository;
        this.bidRepository = bidRepository;
        this.auctionRepository = auctionRepository;
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.uploadDir = Paths.get(uploadDirPath).toAbsolutePath().normalize();
    }

    /**
     * Permanently deletes all auction results, bids, auctions, and every user
     * except the currently logged-in administrator.
     */
    @Transactional
    public ResetSummary resetAllExceptAdmin(Long currentAdminId, String confirmationText, String adminPassword) {
        if (confirmationText == null || !CONFIRMATION_PHRASE.equals(confirmationText.trim())) {
            throw new BusinessException("Confirmation failed. Please type RESET exactly to confirm.");
        }

        User currentAdmin = userRepository.findById(currentAdminId)
                .orElseThrow(() -> new ResourceNotFoundException("Administrator account not found."));

        if (!currentAdmin.isAdmin()) {
            throw new BusinessException("Only an authorized administrator can reset platform data.");
        }

        if (adminPassword == null || !passwordEncoder.matches(adminPassword, currentAdmin.getPassword())) {
            throw new BusinessException("Incorrect administrator password. No data was deleted.");
        }

        long resultsDeleted = resultRepository.count();
        long bidsDeleted = bidRepository.count();
        long auctionsDeleted = auctionRepository.count();

        // Delete in strict foreign-key safe order: results -> bids -> auctions -> other users
        resultRepository.deleteAllInBatch();
        bidRepository.deleteAllInBatch();
        auctionRepository.deleteAllInBatch();

        List<User> otherUsers = userRepository.findAll().stream()
                .filter(u -> !u.getId().equals(currentAdminId))
                .toList();
        long usersDeleted = otherUsers.size();
        if (!otherUsers.isEmpty()) {
            userRepository.deleteAllInBatch(otherUsers);
        }

        cleanUploadedImages();

        log.warn("Admin #{} ({}) executed full data reset: {} auctions, {} bids, {} results, {} users removed.",
                currentAdminId, currentAdmin.getEmail(), auctionsDeleted, bidsDeleted, resultsDeleted, usersDeleted);

        return new ResetSummary(auctionsDeleted, bidsDeleted, resultsDeleted, usersDeleted);
    }

    private void cleanUploadedImages() {
        if (!Files.exists(uploadDir) || !Files.isDirectory(uploadDir)) {
            return;
        }
        try (Stream<Path> paths = Files.list(uploadDir)) {
            paths.filter(Files::isRegularFile).forEach(file -> {
                try {
                    Files.deleteIfExists(file);
                } catch (IOException ex) {
                    log.warn("Could not delete uploaded file {}: {}", file.getFileName(), ex.getMessage());
                }
            });
        } catch (IOException ex) {
            log.warn("Could not scan upload directory during reset: {}", ex.getMessage());
        }
    }

    public record ResetSummary(long auctionsDeleted, long bidsDeleted, long resultsDeleted, long usersDeleted) {
    }
}
