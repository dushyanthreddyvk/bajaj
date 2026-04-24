package com.vidalhealthtpa.quiz.dto;

import com.fasterxml.jackson.annotation.JsonProperty;

/**
 * DTO representing a single entry in the leaderboard.
 * Contains participant information with their aggregated total score.
 */
public class LeaderboardEntry {

    /**
     * Name/identifier of the participant
     */
    @JsonProperty("participant")
    private String participant;

    /**
     * Total aggregated score for this participant across all events
     */
    @JsonProperty("totalScore")
    private Integer totalScore;

    // Constructors
    public LeaderboardEntry() {}

    public LeaderboardEntry(String participant, Integer totalScore) {
        this.participant = participant;
        this.totalScore = totalScore;
    }

    // Getters and Setters
    public String getParticipant() {
        return participant;
    }

    public void setParticipant(String participant) {
        this.participant = participant;
    }

    public Integer getTotalScore() {
        return totalScore;
    }

    public void setTotalScore(Integer totalScore) {
        this.totalScore = totalScore;
    }

    // Builder
    public static LeaderboardEntryBuilder builder() {
        return new LeaderboardEntryBuilder();
    }

    public static class LeaderboardEntryBuilder {
        private String participant;
        private Integer totalScore;

        public LeaderboardEntryBuilder participant(String participant) {
            this.participant = participant;
            return this;
        }

        public LeaderboardEntryBuilder totalScore(Integer totalScore) {
            this.totalScore = totalScore;
            return this;
        }

        public LeaderboardEntry build() {
            return new LeaderboardEntry(this.participant, this.totalScore);
        }
    }

    /**
     * Comparator method for sorting leaderboard in descending order of totalScore.
     * Used for generating the final sorted leaderboard.
     *
     * @param other the other LeaderboardEntry to compare with
     * @return negative if this entry's score is greater (descending order)
     */
    public int compareByScoreDescending(LeaderboardEntry other) {
        return other.getTotalScore().compareTo(this.getTotalScore());
    }
}
