package com.vidalhealthtpa.quiz.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.fasterxml.jackson.annotation.JsonSetter;

/**
 * DTO representing the submission response from the API.
 * Contains the result/status of the leaderboard submission with validation details.
 */
public class SubmissionResponse {

    /**
     * Indicates if the submitted leaderboard is correct
     */
    @JsonProperty("isCorrect")
    private Boolean isCorrect;

    /**
     * Indicates if the submission is idempotent (already submitted before)
     */
    @JsonProperty("isIdempotent")
    private Boolean isIdempotent;

    /**
     * Total score that was submitted
     */
    @JsonProperty("submittedTotal")
    private Integer submittedTotal;

    /**
     * Expected total score according to server records
     */
    @JsonProperty("expectedTotal")
    private Integer expectedTotal;

    /**
     * Detailed message from the server
     */
    @JsonProperty("message")
    private String message;

    // Constructors
    public SubmissionResponse() {}

    public SubmissionResponse(Boolean isCorrect, Boolean isIdempotent, Integer submittedTotal, 
                             Integer expectedTotal, String message) {
        this.isCorrect = isCorrect;
        this.isIdempotent = isIdempotent;
        this.submittedTotal = submittedTotal;
        this.expectedTotal = expectedTotal;
        this.message = message;
    }

    // Getters and Setters
    public Boolean getIsCorrect() {
        return isCorrect;
    }

    @JsonSetter("isCorrect")
    public void setIsCorrect(Boolean isCorrect) {
        this.isCorrect = isCorrect;
    }

    public Boolean getIsIdempotent() {
        return isIdempotent;
    }

    @JsonSetter("isIdempotent")
    public void setIsIdempotent(Boolean isIdempotent) {
        this.isIdempotent = isIdempotent;
    }

    public Integer getSubmittedTotal() {
        return submittedTotal;
    }

    @JsonSetter("submittedTotal")
    public void setSubmittedTotal(Integer submittedTotal) {
        this.submittedTotal = submittedTotal;
    }

    public Integer getExpectedTotal() {
        return expectedTotal;
    }

    @JsonSetter("expectedTotal")
    public void setExpectedTotal(Integer expectedTotal) {
        this.expectedTotal = expectedTotal;
    }

    public String getMessage() {
        return message;
    }

    @JsonSetter("message")
    public void setMessage(String message) {
        this.message = message;
    }

    // Builder
    public static SubmissionResponseBuilder builder() {
        return new SubmissionResponseBuilder();
    }

    public static class SubmissionResponseBuilder {
        private Boolean isCorrect;
        private Boolean isIdempotent;
        private Integer submittedTotal;
        private Integer expectedTotal;
        private String message;

        public SubmissionResponseBuilder isCorrect(Boolean isCorrect) {
            this.isCorrect = isCorrect;
            return this;
        }

        public SubmissionResponseBuilder isIdempotent(Boolean isIdempotent) {
            this.isIdempotent = isIdempotent;
            return this;
        }

        public SubmissionResponseBuilder submittedTotal(Integer submittedTotal) {
            this.submittedTotal = submittedTotal;
            return this;
        }

        public SubmissionResponseBuilder expectedTotal(Integer expectedTotal) {
            this.expectedTotal = expectedTotal;
            return this;
        }

        public SubmissionResponseBuilder message(String message) {
            this.message = message;
            return this;
        }

        public SubmissionResponse build() {
            return new SubmissionResponse(this.isCorrect, this.isIdempotent, this.submittedTotal, 
                                         this.expectedTotal, this.message);
        }
    }
}

