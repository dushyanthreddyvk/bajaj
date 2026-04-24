package com.vidalhealthtpa.quiz.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import java.util.List;

/**
 * DTO representing the submission request payload.
 * Sent via POST request to the quiz submit endpoint with the final leaderboard.
 */
public class SubmissionRequest {

    /**
     * Registration number for the submission
     */
    @JsonProperty("regNo")
    private String regNo;

    /**
     * Leaderboard entries sorted by total score in descending order
     */
    @JsonProperty("leaderboard")
    private List<LeaderboardEntry> leaderboard;

    /**
     * Optional field: total score across all participants
     */
    @JsonProperty("totalScore")
    private Integer totalScore;

    /**
     * Optional field: number of unique participants
     */
    @JsonProperty("participantCount")
    private Integer participantCount;

    // Constructors
    public SubmissionRequest() {}

    public SubmissionRequest(String regNo, List<LeaderboardEntry> leaderboard, Integer totalScore, Integer participantCount) {
        this.regNo = regNo;
        this.leaderboard = leaderboard;
        this.totalScore = totalScore;
        this.participantCount = participantCount;
    }

    // Getters and Setters
    public String getRegNo() {
        return regNo;
    }

    public void setRegNo(String regNo) {
        this.regNo = regNo;
    }

    public List<LeaderboardEntry> getLeaderboard() {
        return leaderboard;
    }

    public void setLeaderboard(List<LeaderboardEntry> leaderboard) {
        this.leaderboard = leaderboard;
    }

    public Integer getTotalScore() {
        return totalScore;
    }

    public void setTotalScore(Integer totalScore) {
        this.totalScore = totalScore;
    }

    public Integer getParticipantCount() {
        return participantCount;
    }

    public void setParticipantCount(Integer participantCount) {
        this.participantCount = participantCount;
    }

    // Builder
    public static SubmissionRequestBuilder builder() {
        return new SubmissionRequestBuilder();
    }

    public static class SubmissionRequestBuilder {
        private String regNo;
        private List<LeaderboardEntry> leaderboard;
        private Integer totalScore;
        private Integer participantCount;

        public SubmissionRequestBuilder regNo(String regNo) {
            this.regNo = regNo;
            return this;
        }

        public SubmissionRequestBuilder leaderboard(List<LeaderboardEntry> leaderboard) {
            this.leaderboard = leaderboard;
            return this;
        }

        public SubmissionRequestBuilder totalScore(Integer totalScore) {
            this.totalScore = totalScore;
            return this;
        }

        public SubmissionRequestBuilder participantCount(Integer participantCount) {
            this.participantCount = participantCount;
            return this;
        }

        public SubmissionRequest build() {
            return new SubmissionRequest(this.regNo, this.leaderboard, this.totalScore, this.participantCount);
        }
    }
}
