package com.blindauction.service;

import com.blindauction.dto.AdminDashboardStats;
import com.blindauction.dto.BidderDashboardStats;
import com.blindauction.entity.AuctionStatus;
import com.blindauction.entity.Role;
import com.blindauction.repository.AuctionRepository;
import com.blindauction.repository.AuctionResultRepository;
import com.blindauction.repository.BidRepository;
import com.blindauction.repository.UserRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Aggregates KPI metrics for the Administrator and Bidder dashboards.
 */
@Service
public class DashboardService {

    private final UserRepository userRepository;
    private final AuctionRepository auctionRepository;
    private final BidRepository bidRepository;
    private final AuctionResultRepository resultRepository;

    public DashboardService(UserRepository userRepository,
                            AuctionRepository auctionRepository,
                            BidRepository bidRepository,
                            AuctionResultRepository resultRepository) {
        this.userRepository = userRepository;
        this.auctionRepository = auctionRepository;
        this.bidRepository = bidRepository;
        this.resultRepository = resultRepository;
    }

    @Transactional(readOnly = true)
    public AdminDashboardStats getAdminStats() {
        return new AdminDashboardStats(
                userRepository.count(),
                userRepository.countByRole(Role.ROLE_BIDDER),
                auctionRepository.count(),
                auctionRepository.countByStatus(AuctionStatus.ACTIVE),
                auctionRepository.countByStatus(AuctionStatus.UPCOMING),
                auctionRepository.countByStatus(AuctionStatus.COMPLETED),
                auctionRepository.countByStatus(AuctionStatus.CANCELLED),
                bidRepository.count(),
                resultRepository.countByHasWinnerTrue()
        );
    }

    @Transactional(readOnly = true)
    public BidderDashboardStats getBidderStats(Long bidderId) {
        return new BidderDashboardStats(
                auctionRepository.countAuctionsParticipatedByBidder(bidderId),
                auctionRepository.countByPublishedTrueAndStatus(AuctionStatus.ACTIVE),
                auctionRepository.countByPublishedTrueAndStatus(AuctionStatus.UPCOMING),
                auctionRepository.countByPublishedTrueAndStatus(AuctionStatus.COMPLETED),
                bidRepository.countByBidderIdAndActiveTrue(bidderId),
                bidRepository.countByBidderId(bidderId),
                resultRepository.countByWinnerId(bidderId)
        );
    }
}
