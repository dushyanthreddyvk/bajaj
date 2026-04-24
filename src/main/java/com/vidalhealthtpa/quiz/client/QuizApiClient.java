package com.vidalhealthtpa.quiz.client;

import com.vidalhealthtpa.quiz.dto.ApiResponse;
import com.vidalhealthtpa.quiz.dto.SubmissionRequest;
import com.vidalhealthtpa.quiz.dto.SubmissionResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.HttpServerErrorException;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestTemplate;

/**
 * Service for interacting with the Quiz API.
 * Handles polling the GET /quiz/messages endpoint and submitting results via POST /quiz/submit.
 * Implements retry logic for transient failures and graceful error handling.
 */
@Service
public class QuizApiClient {

    private static final Logger log = LoggerFactory.getLogger(QuizApiClient.class);
    
    private static final int MAX_RETRIES = 10;  // Keep retrying up to 10 times for each poll
    private static final int RETRY_DELAY_MS = 3000;  // 3 seconds between retries

    private final RestTemplate restTemplate;

    @Value("${quiz.api.base-url}")
    private String baseUrl;

    @Value("${quiz.api.reg-no}")
    private String regNo;

    public QuizApiClient(RestTemplate restTemplate) {
        this.restTemplate = restTemplate;
    }

    /**
     * Polls the GET /quiz/messages endpoint with retry logic and graceful degradation.
     *
     * RETRY LOGIC:
     * - Attempts up to 10 retries on failure
     * - 3-second delay between retries
     * - If poll fails after max retries: logs warning and returns empty events (does NOT crash)
     * - Retries on server errors (5xx) and timeouts, not on client errors (4xx)
     *
     * @param pollValue the poll iteration number (0-9)
     * @return ApiResponse containing events (or empty if poll failed)
     */
    public ApiResponse pollMessages(int pollValue) {
        int retryCount = 0;
        
        while (retryCount <= MAX_RETRIES) {
            try {
                String url = String.format("%s/quiz/messages?regNo=%s&poll=%d", 
                    baseUrl, regNo, pollValue);

                if (retryCount == 0) {
                    log.debug("Polling API: poll={}", pollValue);
                } else {
                    log.warn("Poll {} - Retry attempt {}/{}", pollValue, retryCount, MAX_RETRIES);
                }
                
                ApiResponse response = restTemplate.getForObject(url, ApiResponse.class);
                
                if (response != null && response.getEvents() != null) {
                    if (retryCount > 0) {
                        log.info("✓ Poll {} successful after {} retry/retries", pollValue, retryCount);
                    } else {
                        log.info("Poll {} retrieved {} events", pollValue, response.getEvents().size());
                    }
                    return response;
                } else {
                    log.warn("Poll {} returned null/empty response", pollValue);
                    return ApiResponse.builder().events(java.util.List.of()).build();
                }
                
            } catch (HttpServerErrorException ex) {
                // 5xx server errors - retryable
                if (retryCount < MAX_RETRIES) {
                    log.warn("Poll {} failed (HTTP {}), retrying attempt {}...", 
                        pollValue, ex.getStatusCode(), retryCount + 1);
                    
                    try {
                        Thread.sleep(RETRY_DELAY_MS);
                    } catch (InterruptedException ie) {
                        Thread.currentThread().interrupt();
                        log.error("Poll {} - Interrupted during retry delay", pollValue);
                        return ApiResponse.builder().events(java.util.List.of()).build();
                    }
                    
                    retryCount++;
                } else {
                    // Max retries exceeded - log warning and continue with empty events
                    log.warn("⚠ Poll {} failed after {} retries (HTTP {}). Continuing with remaining polls...", 
                        pollValue, MAX_RETRIES, ex.getStatusCode());
                    return ApiResponse.builder().events(java.util.List.of()).build();
                }
                
            } catch (ResourceAccessException ex) {
                // Timeout/connection errors - retryable
                if (retryCount < MAX_RETRIES) {
                    log.warn("Poll {} failed (timeout/connection), retrying attempt {}...", 
                        pollValue, retryCount + 1);
                    
                    try {
                        Thread.sleep(RETRY_DELAY_MS);
                    } catch (InterruptedException ie) {
                        Thread.currentThread().interrupt();
                        log.error("Poll {} - Interrupted during retry delay", pollValue);
                        return ApiResponse.builder().events(java.util.List.of()).build();
                    }
                    
                    retryCount++;
                } else {
                    // Max retries exceeded - log warning and continue with empty events
                    log.warn("⚠ Poll {} failed after {} retries (timeout/connection). Continuing with remaining polls...", 
                        pollValue, MAX_RETRIES);
                    return ApiResponse.builder().events(java.util.List.of()).build();
                }
                
            } catch (HttpClientErrorException ex) {
                // Client errors (4xx) - not retryable, skip this poll
                log.warn("⚠ Poll {} - HTTP {} error (client error, not retryable). Skipping...", 
                    pollValue, ex.getStatusCode());
                return ApiResponse.builder().events(java.util.List.of()).build();
                
            } catch (Exception ex) {
                // Unexpected errors - log and skip
                log.warn("⚠ Poll {} - Unexpected error: {}. Skipping...", 
                    pollValue, ex.getMessage());
                return ApiResponse.builder().events(java.util.List.of()).build();
            }
        }
        
        // Should not reach here, but return empty response as fallback
        return ApiResponse.builder().events(java.util.List.of()).build();
    }

    /**
     * Submits the final leaderboard to the POST /quiz/submit endpoint with retry logic.
     * Sends the aggregated and deduplicated leaderboard data for final submission.
     *
     * RETRY LOGIC:
     * - Attempts up to 10 retries on server errors (5xx) and timeouts
     * - 3-second delay between retries
     * - Does NOT retry on client errors (4xx)
     *
     * @param submissionRequest the submission payload containing regNo and leaderboard
     * @return SubmissionResponse containing the submission result
     * @throws RuntimeException if submission fails after all retries
     */
    public SubmissionResponse submitLeaderboard(SubmissionRequest submissionRequest) {
        int retryCount = 0;
        
        while (retryCount <= MAX_RETRIES) {
            try {
                String url = String.format("%s/quiz/submit", baseUrl);
                
                if (retryCount == 0) {
                    log.info("Submitting leaderboard with {} entries", 
                        submissionRequest.getLeaderboard().size());
                } else {
                    log.warn("Submission retry attempt {}/{}", retryCount, MAX_RETRIES);
                }
                
                log.debug("Submission payload: regNo={}, totalScore={}, participantCount={}", 
                    submissionRequest.getRegNo(), 
                    submissionRequest.getTotalScore(),
                    submissionRequest.getParticipantCount());
                
                SubmissionResponse response = restTemplate.postForObject(
                    url, 
                    submissionRequest, 
                    SubmissionResponse.class
                );
                
                if (response != null) {
                    if (retryCount > 0) {
                        log.info("✓ Submission successful after {} retry/retries!", retryCount);
                    } else {
                        log.info("✓ Submission successful!");
                    }
                    log.info("  isCorrect: {}", response.getIsCorrect());
                    log.info("  isIdempotent: {}", response.getIsIdempotent());
                    log.info("  submittedTotal: {}", response.getSubmittedTotal());
                    log.info("  expectedTotal: {}", response.getExpectedTotal());
                    log.info("  message: {}", response.getMessage());
                    return response;
                } else {
                    log.warn("⚠ No response received from submission endpoint. Retrying...");
                    if (retryCount < MAX_RETRIES) {
                        try {
                            Thread.sleep(RETRY_DELAY_MS);
                        } catch (InterruptedException ie) {
                            Thread.currentThread().interrupt();
                            throw new RuntimeException("Submission interrupted", ie);
                        }
                        retryCount++;
                    }
                }
                
            } catch (HttpServerErrorException ex) {
                // 5xx server errors - retryable
                if (retryCount < MAX_RETRIES) {
                    log.warn("Submission failed (HTTP {}), retrying attempt {}...", 
                        ex.getStatusCode(), retryCount + 1);
                    
                    try {
                        Thread.sleep(RETRY_DELAY_MS);
                    } catch (InterruptedException ie) {
                        Thread.currentThread().interrupt();
                        log.error("Submission - Interrupted during retry delay");
                        throw new RuntimeException("Submission interrupted", ie);
                    }
                    
                    retryCount++;
                } else {
                    // Max retries exceeded
                    log.error("✗ Submission failed after {} retries (HTTP {}). Aborting submission.", 
                        MAX_RETRIES, ex.getStatusCode());
                    throw new RuntimeException("Failed to submit leaderboard after " + MAX_RETRIES + " retries", ex);
                }
                
            } catch (ResourceAccessException ex) {
                // Timeout/connection errors - retryable
                if (retryCount < MAX_RETRIES) {
                    log.warn("Submission failed (timeout/connection), retrying attempt {}...", 
                        retryCount + 1);
                    
                    try {
                        Thread.sleep(RETRY_DELAY_MS);
                    } catch (InterruptedException ie) {
                        Thread.currentThread().interrupt();
                        log.error("Submission - Interrupted during retry delay");
                        throw new RuntimeException("Submission interrupted", ie);
                    }
                    
                    retryCount++;
                } else {
                    // Max retries exceeded
                    log.error("✗ Submission timeout after {} retries. Aborting submission.", MAX_RETRIES);
                    throw new RuntimeException("Submission timeout after " + MAX_RETRIES + " retries", ex);
                }
                
            } catch (HttpClientErrorException ex) {
                // Client errors (4xx) - not retryable, fail immediately
                log.error("✗ Submission failed (HTTP {} - client error, not retryable)", 
                    ex.getStatusCode());
                log.error("Response: {}", ex.getResponseBodyAsString());
                throw new RuntimeException("Submission client error: " + ex.getStatusCode(), ex);
                
            } catch (Exception ex) {
                // Unexpected errors
                log.error("✗ Unexpected error during submission: {}", ex.getMessage());
                throw new RuntimeException("Unexpected submission error: " + ex.getMessage(), ex);
            }
        }
        
        // Should not reach here
        throw new RuntimeException("Submission failed - max retries exceeded");
    }
}

