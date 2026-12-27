package com.blindauction;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

/**
 * Entry point for the Blind Auction Simulation Spring Boot web application.
 *
 * <p>{@code @EnableScheduling} activates automatic background tasks that open
 * upcoming auctions, close expired auctions, and determine winners even when
 * no administrator is logged in.</p>
 */
@SpringBootApplication
@EnableScheduling
public class BlindAuctionApplication {

    public static void main(String[] args) {
        SpringApplication.run(BlindAuctionApplication.class, args);
    }
}
