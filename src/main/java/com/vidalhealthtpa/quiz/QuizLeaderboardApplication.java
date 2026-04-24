package com.vidalhealthtpa.quiz;

import com.vidalhealthtpa.quiz.dto.SubmissionResponse;
import com.vidalhealthtpa.quiz.service.LeaderboardService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/**
 * Main Spring Boot Application for Quiz Leaderboard System.
 * 
 * This application:
 * 1. Polls the Vidal Health TPA quiz API endpoint 10 times (poll values 0-9)
 * 2. Collects events from each poll with 5-second delays between calls
 * 3. Deduplicates events based on (roundId + participant) composite key
 * 4. Aggregates scores per participant
 * 5. Generates a leaderboard sorted by total score in descending order
 * 6. Submits the final leaderboard via POST request
 * 
 * Execution: Run as a Spring Boot application. The CommandLineRunner will automatically
 * execute the quiz flow on startup and then exit.
 */
@SpringBootApplication
public class QuizLeaderboardApplication implements CommandLineRunner {

    private static final Logger log = LoggerFactory.getLogger(QuizLeaderboardApplication.class);

    private final LeaderboardService leaderboardService;

    public QuizLeaderboardApplication(LeaderboardService leaderboardService) {
        this.leaderboardService = leaderboardService;
    }


    /**
     * Main entry point for the Spring Boot application.
     *
     * @param args command line arguments
     */
    public static void main(String[] args) {
        log.info("Starting Quiz Leaderboard Application");
        SpringApplication.run(QuizLeaderboardApplication.class, args);
    }

    /**
     * Implements CommandLineRunner to execute the quiz flow immediately after application startup.
     * This ensures the polling, deduplication, aggregation, and submission happen automatically.
     *
     * @param args command line arguments (not used in this implementation)
     * @throws Exception if the quiz flow fails
     */
    @Override
    public void run(String... args) throws Exception {
        try {
            log.info("╔════════════════════════════════════════════════════════════╗");
            log.info("║        Quiz Leaderboard Processing Started                 ║");
            log.info("╚════════════════════════════════════════════════════════════╝");

            // Execute the complete quiz flow
            SubmissionResponse response = leaderboardService.executeQuizFlow();

            // Log the submission result
            if (response != null) {
                log.info("╔════════════════════════════════════════════════════════════╗");
                log.info("║        API Submission Result                               ║");
                log.info("╚════════════════════════════════════════════════════════════╝");
                
                // Display submission validation results
                Boolean isCorrect = response.getIsCorrect();
                Boolean isIdempotent = response.getIsIdempotent();
                Integer submittedTotal = response.getSubmittedTotal();
                Integer expectedTotal = response.getExpectedTotal();
                String message = response.getMessage();
                
                log.info("isCorrect: {}", isCorrect != null ? isCorrect : "null");
                log.info("isIdempotent: {}", isIdempotent != null ? isIdempotent : "null");
                log.info("submittedTotal: {}", submittedTotal != null ? submittedTotal : "null");
                log.info("expectedTotal: {}", expectedTotal != null ? expectedTotal : "null");
                log.info("message: {}", message != null ? message : "null");
                
                log.info("╔════════════════════════════════════════════════════════════╗");
                
                // Determine overall success
                if (isCorrect != null && isCorrect) {
                    log.info("✓ Quiz flow completed successfully! Leaderboard is correct.");
                } else if (isIdempotent != null && isIdempotent) {
                    log.warn("⚠ Submission is idempotent (already submitted). Check API for details.");
                } else {
                    log.warn("⚠ Submission validation failed. Check response details above.");
                }
            } else {
                log.error("✗ No response received from submission endpoint");
            }

        } catch (Exception ex) {
            log.error("✗ Quiz flow failed with error", ex);
            throw ex;
        } finally {
            log.info("Application execution complete. Exiting...");
        }
    }
}
