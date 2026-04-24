package com.vidalhealthtpa.quiz.dto;

import com.fasterxml.jackson.annotation.JsonProperty;

/**
 * DTO representing a single event from the API response.
 * Contains quiz event details including round ID, participant info, and score.
 */
public class Event {

    /**
     * Unique identifier for the quiz round
     */
    @JsonProperty("roundId")
    private String roundId;

    /**
     * Name/identifier of the quiz participant
     */
    @JsonProperty("participant")
    private String participant;

    /**
     * Score obtained by the participant in this event
     */
    @JsonProperty("score")
    private Integer score;

    // Constructors
    public Event() {}

    public Event(String roundId, String participant, Integer score) {
        this.roundId = roundId;
        this.participant = participant;
        this.score = score;
    }

    // Getters and Setters
    public String getRoundId() {
        return roundId;
    }

    public void setRoundId(String roundId) {
        this.roundId = roundId;
    }

    public String getParticipant() {
        return participant;
    }

    public void setParticipant(String participant) {
        this.participant = participant;
    }

    public Integer getScore() {
        return score;
    }

    public void setScore(Integer score) {
        this.score = score;
    }

    // Builder pattern
    public static EventBuilder builder() {
        return new EventBuilder();
    }

    public static class EventBuilder {
        private String roundId;
        private String participant;
        private Integer score;

        public EventBuilder roundId(String roundId) {
            this.roundId = roundId;
            return this;
        }

        public EventBuilder participant(String participant) {
            this.participant = participant;
            return this;
        }

        public EventBuilder score(Integer score) {
            this.score = score;
            return this;
        }

        public Event build() {
            return new Event(this.roundId, this.participant, this.score);
        }
    }

    /**
     * Generates a unique key for deduplication purposes.
     * Key is composed of roundId and participant to ensure uniqueness.
     *
     * @return composite key for identifying duplicate events
     */
    public String getDeduplicationKey() {
        return roundId + "|" + participant;
    }

    @Override
    public String toString() {
        return "Event{" +
                "roundId='" + roundId + '\'' +
                ", participant='" + participant + '\'' +
                ", score=" + score +
                '}';
    }
}
