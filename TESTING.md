# Testing & Implementation Guide

## Unit Test Examples

### 1. Deduplication Logic Test

```java
package com.vidalhealthtpa.quiz.service;

import com.vidalhealthtpa.quiz.dto.Event;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.BeforeEach;
import java.util.ArrayList;
import java.util.List;
import static org.junit.jupiter.api.Assertions.*;

public class DeduplicationTest {

    private List<Event> createTestEvents() {
        List<Event> events = new ArrayList<>();
        
        // First poll results
        events.add(Event.builder()
            .roundId("R001")
            .participant("Alice")
            .score(50)
            .build());
        
        events.add(Event.builder()
            .roundId("R001")
            .participant("Bob")
            .score(45)
            .build());
        
        // Second poll results (contains duplicate)
        events.add(Event.builder()
            .roundId("R001")
            .participant("Alice")  // DUPLICATE - same roundId and participant
            .score(50)
            .build());
        
        // New event in second poll
        events.add(Event.builder()
            .roundId("R002")
            .participant("Alice")
            .score(55)
            .build());
        
        // Third poll results (contains duplicates)
        events.add(Event.builder()
            .roundId("R001")
            .participant("Bob")     // DUPLICATE - same roundId and participant
            .score(45)
            .build());
        
        return events;
    }

    @Test
    public void testDeduplicationRemovesDuplicatesCorrectly() {
        // Arrange
        List<Event> events = createTestEvents();
        assertEquals(5, events.size(), "Should have 5 total events");
        
        // Act - Simulate deduplication
        Set<String> seenKeys = new HashSet<>();
        List<Event> deduplicated = new ArrayList<>();
        
        for (Event event : events) {
            String key = event.getDeduplicationKey();
            if (seenKeys.add(key)) {
                deduplicated.add(event);
            }
        }
        
        // Assert
        assertEquals(3, deduplicated.size(), "Should have 3 unique events after dedup");
        
        // Verify specific events are present
        assertTrue(deduplicated.stream()
            .anyMatch(e -> e.getRoundId().equals("R001") && e.getParticipant().equals("Alice")),
            "Should contain R001|Alice");
        
        assertTrue(deduplicated.stream()
            .anyMatch(e -> e.getRoundId().equals("R001") && e.getParticipant().equals("Bob")),
            "Should contain R001|Bob");
        
        assertTrue(deduplicated.stream()
            .anyMatch(e -> e.getRoundId().equals("R002") && e.getParticipant().equals("Alice")),
            "Should contain R002|Alice");
    }

    @Test
    public void testDeduplicationKeyIsCorrect() {
        Event event = Event.builder()
            .roundId("R123")
            .participant("TestUser")
            .score(100)
            .build();
        
        String key = event.getDeduplicationKey();
        assertEquals("R123|TestUser", key, "Key should be roundId|participant");
    }

    @Test
    public void testDeduplicationPreservesFirstOccurrence() {
        List<Event> events = new ArrayList<>();
        
        // Add same key with different score
        events.add(Event.builder()
            .roundId("R001")
            .participant("Alice")
            .score(100)  // First occurrence
            .build());
        
        events.add(Event.builder()
            .roundId("R001")
            .participant("Alice")
            .score(200)  // Duplicate - different score
            .build());
        
        // Deduplicate
        Set<String> seenKeys = new HashSet<>();
        List<Event> deduplicated = new ArrayList<>();
        
        for (Event event : events) {
            if (seenKeys.add(event.getDeduplicationKey())) {
                deduplicated.add(event);
            }
        }
        
        // Assert - first occurrence preserved
        assertEquals(1, deduplicated.size());
        assertEquals(100, deduplicated.get(0).getScore(), 
            "Should preserve first occurrence with score 100");
    }
}
```

### 2. Score Aggregation Test

```java
public class ScoreAggregationTest {

    @Test
    public void testScoreAggregationCalculatesTotalsCorrectly() {
        // Arrange
        List<Event> events = new ArrayList<>();
        events.add(Event.builder().participant("Alice").score(50).build());
        events.add(Event.builder().participant("Bob").score(45).build());
        events.add(Event.builder().participant("Alice").score(55).build()); // Alice's 2nd event
        events.add(Event.builder().participant("Charlie").score(60).build());
        
        // Act
        Map<String, Integer> aggregated = new HashMap<>();
        for (Event event : events) {
            String participant = event.getParticipant();
            Integer score = event.getScore() != null ? event.getScore() : 0;
            aggregated.put(participant, aggregated.getOrDefault(participant, 0) + score);
        }
        
        // Assert
        assertEquals(105, aggregated.get("Alice"), "Alice should have total 105");
        assertEquals(45, aggregated.get("Bob"), "Bob should have total 45");
        assertEquals(60, aggregated.get("Charlie"), "Charlie should have total 60");
        assertEquals(3, aggregated.size(), "Should have 3 unique participants");
    }

    @Test
    public void testScoreAggregationHandlesNullScores() {
        Map<String, Integer> aggregated = new HashMap<>();
        
        // Handle null score
        Integer score = null;
        Integer normalizedScore = score != null ? score : 0;
        
        aggregated.put("Player1", normalizedScore);
        
        assertEquals(0, aggregated.get("Player1"), "Should treat null as 0");
    }

    @Test
    public void testTotalScoreCalculation() {
        Map<String, Integer> participantScores = new HashMap<>();
        participantScores.put("Alice", 105);
        participantScores.put("Bob", 45);
        participantScores.put("Charlie", 60);
        
        int totalScore = participantScores.values().stream()
            .mapToInt(Integer::intValue)
            .sum();
        
        assertEquals(210, totalScore, "Total score should be 210");
    }
}
```

### 3. Leaderboard Sorting Test

```java
public class LeaderboardSortingTest {

    @Test
    public void testLeaderboardSortedInDescendingOrder() {
        // Arrange
        List<LeaderboardEntry> entries = new ArrayList<>();
        entries.add(LeaderboardEntry.builder().participant("Alice").totalScore(105).build());
        entries.add(LeaderboardEntry.builder().participant("Bob").totalScore(45).build());
        entries.add(LeaderboardEntry.builder().participant("Charlie").totalScore(60).build());
        entries.add(LeaderboardEntry.builder().participant("Diana").totalScore(90).build());
        
        // Act
        List<LeaderboardEntry> sorted = entries.stream()
            .sorted((e1, e2) -> e2.getTotalScore().compareTo(e1.getTotalScore()))
            .collect(Collectors.toList());
        
        // Assert
        assertEquals("Alice", sorted.get(0).getParticipant(), "Rank 1: Alice (105)");
        assertEquals("Diana", sorted.get(1).getParticipant(), "Rank 2: Diana (90)");
        assertEquals("Charlie", sorted.get(2).getParticipant(), "Rank 3: Charlie (60)");
        assertEquals("Bob", sorted.get(3).getParticipant(), "Rank 4: Bob (45)");
        
        // Verify descending order
        for (int i = 0; i < sorted.size() - 1; i++) {
            assertTrue(sorted.get(i).getTotalScore() >= sorted.get(i + 1).getTotalScore(),
                "Scores should be in descending order");
        }
    }

    @Test
    public void testLeaderboardWithTies() {
        List<LeaderboardEntry> entries = new ArrayList<>();
        entries.add(LeaderboardEntry.builder().participant("Alice").totalScore(100).build());
        entries.add(LeaderboardEntry.builder().participant("Bob").totalScore(100).build());
        entries.add(LeaderboardEntry.builder().participant("Charlie").totalScore(90).build());
        
        List<LeaderboardEntry> sorted = entries.stream()
            .sorted((e1, e2) -> e2.getTotalScore().compareTo(e1.getTotalScore()))
            .collect(Collectors.toList());
        
        // Verify both 100-point participants are at top
        assertEquals(100, sorted.get(0).getTotalScore());
        assertEquals(100, sorted.get(1).getTotalScore());
        assertEquals(90, sorted.get(2).getTotalScore());
    }
}
```

### 4. API Client Test (with Mocking)

```java
package com.vidalhealthtpa.quiz.client;

import com.vidalhealthtpa.quiz.dto.ApiResponse;
import com.vidalhealthtpa.quiz.dto.Event;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.BeforeEach;
import org.springframework.boot.test.autoconfigure.web.client.RestClientTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestTemplate;

import static org.springframework.test.web.client.match.MockRestRequestMatchers.*;
import static org.springframework.test.web.client.response.MockRestResponseCreators.*;
import static org.junit.jupiter.api.Assertions.*;

@RestClientTest(QuizApiClient.class)
public class QuizApiClientTest {

    private MockRestServiceServer mockServer;
    private QuizApiClient apiClient;
    private RestTemplate restTemplate;

    @BeforeEach
    public void setup(RestTemplate restTemplate) {
        this.restTemplate = restTemplate;
        this.mockServer = MockRestServiceServer.createServer(restTemplate);
        this.apiClient = new QuizApiClient(restTemplate);
    }

    @Test
    public void testPollMessagesReturnsEvents() {
        String mockResponse = """
            {
                "status": "success",
                "message": "Events retrieved",
                "events": [
                    {
                        "roundId": "R001",
                        "participant": "Alice",
                        "score": 50
                    },
                    {
                        "roundId": "R001",
                        "participant": "Bob",
                        "score": 45
                    }
                ]
            }
            """;

        mockServer.expect(requestTo(containsString("poll=0")))
            .andExpect(method(HttpMethod.GET))
            .andRespond(withSuccess(mockResponse, MediaType.APPLICATION_JSON));

        ApiResponse response = apiClient.pollMessages(0);

        assertNotNull(response);
        assertEquals(2, response.getEvents().size());
        assertEquals("Alice", response.getEvents().get(0).getParticipant());
        
        mockServer.verify();
    }

    @Test
    public void testPollMessagesHandlesEmptyResponse() {
        String emptyResponse = """
            {
                "status": "success",
                "message": "No events",
                "events": []
            }
            """;

        mockServer.expect(requestTo(containsString("poll=5")))
            .andRespond(withSuccess(emptyResponse, MediaType.APPLICATION_JSON));

        ApiResponse response = apiClient.pollMessages(5);

        assertNotNull(response);
        assertTrue(response.getEvents().isEmpty());
        
        mockServer.verify();
    }
}
```

## Integration Test Example

```java
package com.vidalhealthtpa.quiz;

import com.vidalhealthtpa.quiz.dto.SubmissionResponse;
import com.vidalhealthtpa.quiz.service.LeaderboardService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.test.context.TestPropertySource;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@SpringBootTest
@TestPropertySource(properties = {
    "quiz.poll.delay-seconds=0",  // No delay for testing
    "quiz.api.reg-no=TEST_REG"
})
public class LeaderboardIntegrationTest {

    @Autowired
    private LeaderboardService leaderboardService;

    @MockBean
    private QuizApiClient mockApiClient;

    @Test
    public void testCompleteFlowIntegration() {
        // Mock API responses for all 10 polls
        ApiResponse testResponse = ApiResponse.builder()
            .events(Arrays.asList(
                Event.builder().roundId("R001").participant("Alice").score(50).build(),
                Event.builder().roundId("R001").participant("Bob").score(45).build()
            ))
            .build();

        when(mockApiClient.pollMessages(anyInt()))
            .thenReturn(testResponse);

        SubmissionResponse submissionResponse = SubmissionResponse.builder()
            .statusCode(200)
            .status("success")
            .success(true)
            .build();

        when(mockApiClient.submitLeaderboard(any()))
            .thenReturn(submissionResponse);

        // Execute
        SubmissionResponse result = leaderboardService.executeQuizFlow();

        // Verify
        assertNotNull(result);
        assertTrue(result.getSuccess());
        verify(mockApiClient, times(10)).pollMessages(anyInt());
        verify(mockApiClient, times(1)).submitLeaderboard(any());
    }
}
```

## End-to-End Test Scenario

### Test Data Setup

```java
public class E2ETestScenario {
    
    /**
     * Simulates a real-world scenario with:
     * - 10 polls returning events
     * - Duplicates across polls
     * - Variable participant counts
     */
    public static List<ApiResponse> generateTestResponses() {
        List<ApiResponse> responses = new ArrayList<>();
        
        // Poll 0: Initial events
        responses.add(ApiResponse.builder().events(Arrays.asList(
            Event.builder().roundId("R001").participant("Alice").score(50).build(),
            Event.builder().roundId("R001").participant("Bob").score(45).build(),
            Event.builder().roundId("R002").participant("Charlie").score(60).build()
        )).build());
        
        // Poll 1: Some duplicates, some new
        responses.add(ApiResponse.builder().events(Arrays.asList(
            Event.builder().roundId("R001").participant("Alice").score(50).build(),  // Dup
            Event.builder().roundId("R002").participant("Diana").score(55).build()   // New
        )).build());
        
        // Poll 2-9: Mix of known and new
        for (int i = 2; i < 10; i++) {
            responses.add(ApiResponse.builder().events(Arrays.asList(
                Event.builder().roundId("R00" + (i+1)).participant("Alice").score(40 + i).build(),
                Event.builder().roundId("R00" + (i+1)).participant("Bob").score(35 + i).build()
            )).build());
        }
        
        return responses;
    }
    
    /**
     * Expected results after processing
     */
    public static Map<String, Integer> getExpectedAggregation() {
        Map<String, Integer> expected = new HashMap<>();
        expected.put("Alice", 50 + 40 + 41 + 42 + 43 + 44 + 45 + 46 + 47);  // 398
        expected.put("Bob", 45 + 35 + 36 + 37 + 38 + 39 + 40 + 41 + 42);    // 353
        expected.put("Charlie", 60);
        expected.put("Diana", 55);
        return expected;
    }
}
```

## Manual Testing Checklist

### Pre-Execution Checklist
- [ ] Java 17+ installed: `java -version`
- [ ] Maven 3.6+ installed: `mvn -version`
- [ ] Network connectivity verified
- [ ] API endpoint is accessible
- [ ] Registration number is correct in properties
- [ ] Sufficient disk space (< 100MB)

### Execution Checklist
- [ ] Code compiles without errors: `mvn clean package`
- [ ] No compilation warnings
- [ ] JAR file created successfully
- [ ] Application starts: `java -jar target/*.jar`
- [ ] First poll executes successfully
- [ ] 5-second delay observed between polls
- [ ] All 10 polls complete
- [ ] Leaderboard displayed with participants and scores
- [ ] Submission completed with HTTP 200 status

### Verification Checklist
- [ ] Total events logged matches API responses
- [ ] Deduplicated events < Total events (if duplicates exist)
- [ ] All participants appear in leaderboard
- [ ] Leaderboard sorted in descending order
- [ ] Total score calculation is correct: sum of all participant scores
- [ ] JSON submission format is correct
- [ ] No exceptions in logs
- [ ] Application exits gracefully

### Troubleshooting Checklist
- [ ] Check network connectivity: `ping devapigw.vidalhealthtpa.com`
- [ ] Verify API response format in logs
- [ ] Check for 5-second delays in timestamps
- [ ] Verify deduplication count (should decrease total)
- [ ] Check score aggregation math
- [ ] Verify leaderboard sort order

## Performance Testing

### Load Characteristics
```
Scenario: 1000 total events, 950 unique after dedup, 100 participants

Expected Results:
- Deduplication: ~50ms
- Aggregation: ~30ms
- Sorting: ~5ms
- Total processing: ~100ms
- Network (10 polls): ~45-50 seconds
```

### Memory Profiling
```
Heap Usage by Component:
- Event objects: ~200 bytes each × 1000 = 200KB
- Deduplication set: ~16 bytes per key × 950 = 15KB
- Aggregation map: ~32 bytes per entry × 100 = 3.2KB
- Leaderboard list: ~50 bytes each × 100 = 5KB

Total Heap: ~230KB (well within available memory)
```

---

**Test Document Version**: 1.0.0  
**Last Updated**: April 2024
