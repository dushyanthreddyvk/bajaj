package com.vidalhealthtpa.quiz.service;

import com.vidalhealthtpa.quiz.client.QuizApiClient;
import com.vidalhealthtpa.quiz.dto.ApiResponse;
import com.vidalhealthtpa.quiz.dto.Event;
import com.vidalhealthtpa.quiz.dto.LeaderboardEntry;
import com.vidalhealthtpa.quiz.dto.SubmissionRequest;
import com.vidalhealthtpa.quiz.dto.SubmissionResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * Service for managing quiz leaderboard operations.
 * Handles polling, deduplication, aggregation, sorting, and submission.
 */
@Service
public class LeaderboardService {

    private static final Logger log = LoggerFactory.getLogger(LeaderboardService.class);

    private final QuizApiClient quizApiClient;

    @Value("${quiz.poll.count}")
    private int pollCount;

    @Value("${quiz.poll.delay-seconds}")
    private long delaySeconds;

    @Value("${quiz.api.reg-no}")
    private String regNo;

    public LeaderboardService(QuizApiClient quizApiClient) {
        this.quizApiClient = quizApiClient;
    }

    /**
     * Main orchestration method that:
     * 1. Polls the API exactly 10 times with 5-second delays
     * 2. Collects all events
     * 3. Deduplicates events based on (roundId + participant)
     * 4. Aggregates scores per participant
     * 5. Generates and sorts leaderboard
     * 6. Submits the final leaderboard
     *
     * @return SubmissionResponse from the API containing submission status
     */
    public SubmissionResponse executeQuizFlow() {
        log.info("Starting quiz leaderboard flow with {} polls", pollCount);
        
        // Step 1: Poll the API 10 times with delays
        List<Event> allEvents = pollApiWithDelay();
        log.info("Total events collected from {} polls: {}", pollCount, allEvents.size());
        
        // Step 2: Deduplicate events
        List<Event> deduplicatedEvents = deduplicateEvents(allEvents);
        log.info("Events after deduplication: {}", deduplicatedEvents.size());
        
        // Step 3: Aggregate scores per participant
        Map<String, Integer> participantScores = aggregateScores(deduplicatedEvents);
        log.info("Unique participants: {}", participantScores.size());
        
        // Step 4: Generate leaderboard and sort
        List<LeaderboardEntry> leaderboard = generateAndSortLeaderboard(participantScores);
        
        // Step 5: Calculate total score across all participants
        int totalScore = leaderboard.stream()
            .mapToInt(LeaderboardEntry::getTotalScore)
            .sum();
        
        log.info("Total score across all participants: {}", totalScore);
        
        // Step 6: Create submission request
        SubmissionRequest submissionRequest = SubmissionRequest.builder()
            .regNo(regNo)
            .leaderboard(leaderboard)
            .totalScore(totalScore)
            .participantCount(participantScores.size())
            .build();
        
        // Log leaderboard for verification
        logLeaderboard(leaderboard);
        
        // Step 7: Submit the leaderboard
        log.info("Submitting final leaderboard...");
        SubmissionResponse response = quizApiClient.submitLeaderboard(submissionRequest);
        
        return response;
    }

    /**
     * Polls the API endpoint exactly 10 times (poll values 0-9) with 5-second delays between calls.
     * Each poll retrieves a batch of events.
     *
     * LOGIC: The polling uses incrementing poll values from 0 to 9. Between each API call,
     * a mandatory 5-second delay is enforced to comply with API rate limiting requirements.
     * 
     * RESILIENCE: If a poll fails after retries, it logs a warning and continues with remaining polls
     * instead of crashing. The application completes even with partial data.
     *
     * @return combined list of all events from all 10 polls (or subset if some polls failed)
     */
    private List<Event> pollApiWithDelay() {
        List<Event> allEvents = new ArrayList<>();
        int successfulPolls = 0;
        int failedPolls = 0;
        
        for (int poll = 0; poll < pollCount; poll++) {
            try {
                // Call API for this poll iteration (includes retry logic internally)
                // May return empty events if poll failed after retries, but will NOT throw exception
                ApiResponse response = quizApiClient.pollMessages(poll);
                
                if (response != null && response.getEvents() != null) {
                    if (response.getEvents().isEmpty()) {
                        log.warn("⚠ Poll {} returned no events (failed after retries)", poll);
                        failedPolls++;
                    } else {
                        allEvents.addAll(response.getEvents());
                        successfulPolls++;
                        log.debug("Poll {} added {} events (total: {})", poll, response.getEvents().size(), allEvents.size());
                    }
                } else {
                    log.warn("⚠ Poll {} returned null response", poll);
                    failedPolls++;
                }
                
                // Add delay between polls (but not after the last poll)
                if (poll < pollCount - 1) {
                    log.debug("Applying {} second delay before next poll", delaySeconds);
                    Thread.sleep(delaySeconds * 1000L);
                }
            } catch (InterruptedException ex) {
                Thread.currentThread().interrupt();
                log.error("Poll {} interrupted during delay", poll);
                failedPolls++;
            }
        }
        
        // Log summary
        log.info("━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━");
        log.info("Polling Summary: {} successful, {} failed/skipped", successfulPolls, failedPolls);
        if (failedPolls > 0) {
            log.info("⚠ {} poll(s) failed or skipped. Proceeding with {} total events.", 
                failedPolls, allEvents.size());
        } else {
            log.info("✓ All {} polls completed successfully. {} total events.", pollCount, allEvents.size());
        }
        log.info("━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━");
        
        return allEvents;
    }

    /**
     * Deduplicates events based on the composite key (roundId + participant).
     * This ensures that the same event appearing in multiple polls is only counted once.
     *
     * DEDUPLICATION LOGIC:
     * - A unique key is created by combining roundId and participant with a delimiter
     * - A Set is used to track which keys have been seen (Set naturally handles duplicates)
     * - Only the first occurrence of each key is kept in the result
     * - This preserves the order of first occurrence while removing duplicates
     *
     * @param events the list of events that may contain duplicates
     * @return deduplicated list of events maintaining insertion order
     */
    private List<Event> deduplicateEvents(List<Event> events) {
        log.info("Starting deduplication process for {} events", events.size());
        
        Set<String> seenKeys = new HashSet<>();
        List<Event> deduplicatedEvents = new ArrayList<>();
        
        for (Event event : events) {
            // Generate unique key for this event (roundId + participant)
            String deduplicationKey = event.getDeduplicationKey();
            
            // If this key hasn't been seen before, add it
            if (seenKeys.add(deduplicationKey)) {
                deduplicatedEvents.add(event);
                log.debug("Added event: participant={}, roundId={}, score={}", 
                    event.getParticipant(), event.getRoundId(), event.getScore());
            } else {
                // This is a duplicate
                log.debug("Removed duplicate event: participant={}, roundId={}", 
                    event.getParticipant(), event.getRoundId());
            }
        }
        
        log.info("Deduplication complete: {} -> {} events", events.size(), deduplicatedEvents.size());
        return deduplicatedEvents;
    }

    /**
     * Aggregates scores per participant by summing all scores for each participant.
     * Each participant's total score is the sum of all their event scores.
     *
     * @param events the deduplicated list of events
     * @return map of participant name to their aggregated total score
     */
    private Map<String, Integer> aggregateScores(List<Event> events) {
        log.info("Starting score aggregation for {} events", events.size());
        
        Map<String, Integer> participantScores = new HashMap<>();
        
        for (Event event : events) {
            String participant = event.getParticipant();
            Integer score = event.getScore() != null ? event.getScore() : 0;
            
            participantScores.put(
                participant,
                participantScores.getOrDefault(participant, 0) + score
            );
            
            log.debug("Updated score for {}: +{} = {}", 
                participant, score, participantScores.get(participant));
        }
        
        log.info("Score aggregation complete: {} unique participants", participantScores.size());
        return participantScores;
    }

    /**
     * Generates leaderboard entries from participant scores and sorts them in descending order.
     * Higher scores appear first in the final leaderboard.
     *
     * SORTING LOGIC:
     * - Uses Java Streams to transform Map entries to LeaderboardEntry objects
     * - Sorts by totalScore in descending order (highest score first)
     * - This is the standard leaderboard ranking format
     *
     * @param participantScores map of participant names to their aggregated scores
     * @return sorted list of LeaderboardEntry objects (highest score first)
     */
    private List<LeaderboardEntry> generateAndSortLeaderboard(Map<String, Integer> participantScores) {
        log.info("Generating leaderboard from {} participants", participantScores.size());
        
        List<LeaderboardEntry> leaderboard = participantScores.entrySet().stream()
            .map(entry -> LeaderboardEntry.builder()
                .participant(entry.getKey())
                .totalScore(entry.getValue())
                .build())
            .sorted((e1, e2) -> e2.getTotalScore().compareTo(e1.getTotalScore())) // Descending order
            .collect(Collectors.toList());
        
        log.info("Leaderboard generated and sorted with {} entries", leaderboard.size());
        return leaderboard;
    }

    /**
     * Logs the final leaderboard in a formatted manner for verification and auditing.
     *
     * @param leaderboard the sorted leaderboard to display
     */
    private void logLeaderboard(List<LeaderboardEntry> leaderboard) {
        log.info("======== FINAL LEADERBOARD ========");
        log.info("Rank | Participant | Total Score");
        log.info("-----|-------------|------------");
        
        for (int i = 0; i < leaderboard.size(); i++) {
            LeaderboardEntry entry = leaderboard.get(i);
            log.info(" {}   | {}  | {}", 
                String.format("%2d", i + 1),
                String.format("%-20s", entry.getParticipant()),
                entry.getTotalScore());
        }
        
        log.info("====================================");
    }
}

