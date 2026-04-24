package com.vidalhealthtpa.quiz.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import java.util.List;

/**
 * DTO representing the API response from the quiz endpoint.
 * Contains a list of events returned by a single API poll.
 */
public class ApiResponse {

    /**
     * List of events returned by the API
     */
    @JsonProperty("events")
    private List<Event> events;

    /**
     * Status code of the API response (if provided)
     */
    @JsonProperty("status")
    private String status;

    /**
     * Message from the API response (if provided)
     */
    @JsonProperty("message")
    private String message;

    // Constructors
    public ApiResponse() {}

    public ApiResponse(List<Event> events, String status, String message) {
        this.events = events;
        this.status = status;
        this.message = message;
    }

    // Getters and Setters
    public List<Event> getEvents() {
        return events;
    }

    public void setEvents(List<Event> events) {
        this.events = events;
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }

    public String getMessage() {
        return message;
    }

    public void setMessage(String message) {
        this.message = message;
    }

    // Builder
    public static ApiResponseBuilder builder() {
        return new ApiResponseBuilder();
    }

    public static class ApiResponseBuilder {
        private List<Event> events;
        private String status;
        private String message;

        public ApiResponseBuilder events(List<Event> events) {
            this.events = events;
            return this;
        }

        public ApiResponseBuilder status(String status) {
            this.status = status;
            return this;
        }

        public ApiResponseBuilder message(String message) {
            this.message = message;
            return this;
        }

        public ApiResponse build() {
            return new ApiResponse(this.events, this.status, this.message);
        }
    }
}
