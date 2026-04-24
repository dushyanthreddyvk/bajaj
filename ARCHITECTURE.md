# Architecture & Design Documentation

## System Architecture Overview

```
┌─────────────────────────────────────────────────────────────────┐
│                    Spring Boot Application                       │
│                (QuizLeaderboardApplication)                      │
└───────────────────────────────┬─────────────────────────────────┘
                                │
                    CommandLineRunner
                    (Auto-executes on startup)
                                │
                ┌───────────────┴───────────────┐
                │                               │
                ▼                               ▼
    ┌─────────────────────────┐    ┌───────────────────────┐
    │ LeaderboardService      │    │ ApplicationConfig     │
    │ (Business Logic)        │    │ (RestTemplate Bean)   │
    └────────────┬────────────┘    └───────────────────────┘
                 │
                 │ Uses
                 │
                 ▼
    ┌─────────────────────────────────────┐
    │ QuizApiClient                       │
    │ (HTTP Communication)                │
    └────────────┬────────────────────────┘
                 │
                 │ Makes HTTP calls to
                 │
    ┌────────────┴────────────────────────────────┐
    │                                             │
    ▼                                             ▼
GET /quiz/messages                          POST /quiz/submit
(poll=0,1,2...9)                           (leaderboard submission)
```

## Design Patterns Used

### 1. Service Layer Pattern
**Purpose**: Encapsulates business logic separate from HTTP concerns

```
Controller/Application → Service → Client → External API
```

**Files**:
- `QuizLeaderboardApplication`: Entry point and orchestration
- `LeaderboardService`: Business logic (polling, deduplication, aggregation)
- `QuizApiClient`: HTTP communication layer

**Benefit**: Easy to test, modify, and maintain logic independently

### 2. Data Transfer Objects (DTOs)
**Purpose**: Safely transfer data between layers with type safety

```
API JSON → Jackson → DTO → Service Logic → Response
```

**Files**: `dto/Event.java`, `dto/ApiResponse.java`, etc.

**Benefit**: 
- JSON validation at deserialization
- Clear contract between layers
- Easy schema evolution
- IDE autocomplete support

### 3. Dependency Injection (Spring IoC)
**Purpose**: Manage object creation and dependency resolution

```java
@Service
public class LeaderboardService {
    private final QuizApiClient quizApiClient;  // Injected by Spring
    
    public LeaderboardService(QuizApiClient quizApiClient) {
        this.quizApiClient = quizApiClient;
    }
}
```

**Benefit**:
- Loose coupling
- Easy to mock for testing
- Centralized configuration
- Automatic lifecycle management

### 4. Command Pattern (via CommandLineRunner)
**Purpose**: Execute business logic automatically on application startup

```java
@SpringBootApplication
public class QuizLeaderboardApplication implements CommandLineRunner {
    @Override
    public void run(String... args) throws Exception {
        // Execute quiz flow
    }
}
```

**Benefit**:
- Clean separation of concerns
- Automatic execution without explicit scheduling
- Access to Spring context and beans
- Graceful exception handling

### 5. Set-based Deduplication
**Purpose**: Efficiently identify and remove duplicate events

```
Events → Composite Key (roundId|participant) → HashSet
         (Check if seen) → Keep or Skip
```

**Benefit**:
- O(1) average lookup time
- Natural handling of duplicates
- Clear and maintainable logic

## Class Responsibilities

### QuizLeaderboardApplication
- **Responsibility**: Application entry point and orchestration
- **Key Method**: `run()` - executes on startup
- **Interactions**: Calls LeaderboardService
- **Logging**: High-level flow and submission results

### LeaderboardService
- **Responsibility**: Orchestrate quiz flow and business logic
- **Key Methods**:
  - `executeQuizFlow()`: Main orchestration
  - `pollApiWithDelay()`: Fetch events with delays
  - `deduplicateEvents()`: Remove duplicates
  - `aggregateScores()`: Sum scores per participant
  - `generateAndSortLeaderboard()`: Sort by score DESC

### QuizApiClient
- **Responsibility**: HTTP communication with external API
- **Key Methods**:
  - `pollMessages()`: GET /quiz/messages
  - `submitLeaderboard()`: POST /quiz/submit
- **Error Handling**: Wraps HTTP exceptions with context

### ApplicationConfig
- **Responsibility**: Spring Bean configuration
- **Key Method**: `restTemplate()` - creates configured HTTP client
- **Timeouts**: Connection (10s), Read (30s)

## Data Flow Diagram

```
┌────────────────────┐
│ API Response Poll 0│
│  - R001|Alice:50   │
│  - R001|Bob:45     │
└─────────┬──────────┘
          │
          ├─────────────────┐
          │                 │ (with other polls...)
          ▼                 ▼
    ┌─────────────────────────────────┐
    │ Combined Events (with duplicates)│
    │ - R001|Alice:50 (poll 0)        │
    │ - R001|Bob:45 (poll 0)          │
    │ - R001|Alice:50 (poll 1) ← DUP  │
    │ - R002|Alice:55 (poll 1)        │
    │ - ... (more events)             │
    └─────────┬───────────────────────┘
              │
              │ Deduplication
              │ (HashSet tracking keys)
              ▼
    ┌─────────────────────────────────┐
    │ Deduplicated Events             │
    │ - R001|Alice:50 ✓               │
    │ - R001|Bob:45 ✓                 │
    │ - R001|Alice:50 ✗ (duplicate)   │
    │ - R002|Alice:55 ✓               │
    └─────────┬───────────────────────┘
              │
              │ Score Aggregation
              │ (Sum per participant)
              ▼
    ┌─────────────────────────────────┐
    │ Aggregated Scores               │
    │ Alice: 50 + 55 = 105            │
    │ Bob: 45 = 45                    │
    └─────────┬───────────────────────┘
              │
              │ Sorting DESC
              │
              ▼
    ┌─────────────────────────────────┐
    │ Final Leaderboard               │
    │ 1. Alice - 105                  │
    │ 2. Bob - 45                     │
    └─────────┬───────────────────────┘
              │
              │ POST Submission
              │
              ▼
    ┌─────────────────────────────────┐
    │ Server Acknowledges Receipt     │
    │ Status: 200 OK                  │
    └─────────────────────────────────┘
```

## Deduplication Algorithm (Detailed)

### Pseudocode
```
seenKeys = empty Set
deduplicatedEvents = empty List

for each event in allEvents:
    key = event.roundId + "|" + event.participant
    
    if key not in seenKeys:
        seenKeys.add(key)
        deduplicatedEvents.add(event)
        log("Added: " + event)
    else:
        log("Skipped duplicate: " + event)

return deduplicatedEvents
```

### Real Example
```
Input:  [A(R1,50), B(R1,45), A(R1,50), C(R2,55), A(R2,60), B(R1,45)]
Keys:   [R1|A,    R1|B,    R1|A,    R2|C,    R2|A,    R1|B]

Step 1: R1|A → Not seen → Add A(R1,50), seenKeys={R1|A}
Step 2: R1|B → Not seen → Add B(R1,45), seenKeys={R1|A, R1|B}
Step 3: R1|A → SEEN    → Skip (duplicate)
Step 4: R2|C → Not seen → Add C(R2,55), seenKeys={R1|A, R1|B, R2|C}
Step 5: R2|A → Not seen → Add A(R2,60), seenKeys={R1|A, R1|B, R2|C, R2|A}
Step 6: R1|B → SEEN    → Skip (duplicate)

Output: [A(R1,50), B(R1,45), C(R2,55), A(R2,60)]
```

### Score Aggregation from Output
```
A: 50 (R1) + 60 (R2) = 110
B: 45 (R1) = 45
C: 55 (R2) = 55

Total: 110 + 45 + 55 = 210
```

### Sorted Leaderboard (DESC)
```
1. Alice    - 110
2. Charlie  - 55
3. Bob      - 45
```

## Polling Mechanism

### Sequential Polling with Delays
```
Time: 0s    Poll 0 start ─→ receive ─→ 0.5s complete
      0.5s  Start 5s delay
      5.5s  Poll 1 start ─→ receive ─→ 6s complete
      6s    Start 5s delay
      11s   Poll 2 start ─→ receive ─→ 11.5s complete
      ...
      45s   Poll 9 start ─→ receive ─→ 45.5s complete
      45.5s ✓ Done (no delay after last poll)
```

**Why Sequential (not parallel)**:
1. ✓ Maintains strict delay requirement
2. ✓ Simpler logic and debugging
3. ✓ Respects API rate limiting
4. ✓ Prevents thread coordination issues
5. ✓ Deterministic behavior

## Error Handling Strategy

### Layered Approach
```
Client Layer (QuizApiClient)
    ↓ [Catches HTTP exceptions]
    ↓ [Wraps with context]
    ↓ [Throws RuntimeException]
    ↓
Service Layer (LeaderboardService)
    ↓ [Catches InterruptedException]
    ↓ [Re-interrupts thread]
    ↓ [Throws RuntimeException]
    ↓
Application Layer (QuizLeaderboardApplication)
    ↓ [Catches all exceptions]
    ↓ [Logs error with traceback]
    ↓ [Exit with error code]
```

### Exception Types Handled
- `HttpClientErrorException`: Network/API errors
- `InterruptedException`: Thread interruption during delays
- `NullPointerException`: Safeguarded with null checks
- `Generic Exception`: Wrapped with context information

## Logging Strategy

### Log Levels Usage
- **DEBUG**: Detailed flow, deduplication decisions, score calculations
- **INFO**: Major milestones, poll completions, submission results
- **WARN**: Unexpected but recoverable situations
- **ERROR**: Failed operations requiring attention

### Key Log Points
```
QuizLeaderboardApplication:
  - Application startup/shutdown
  - Submission result summary

LeaderboardService:
  - Flow start/completion
  - Poll count tracking
  - Event count at each stage
  - Leaderboard output
  - Deduplication decisions

QuizApiClient:
  - Individual API calls
  - Response sizes
  - HTTP errors with status codes

Application:
  - RestTemplate configuration
```

## Thread Safety

### Thread-Safe Components
- ✓ `HashSet` in deduplication (single-threaded usage)
- ✓ `HashMap` in aggregation (single-threaded usage)
- ✓ RestTemplate (thread-safe, Spring managed)
- ✓ Jackson ObjectMapper (thread-safe for parsing)

### No Concurrent Access
- ✓ All operations are sequential
- ✓ No shared mutable state across threads
- ✓ Single main thread execution
- ✓ Thread.sleep() for delays (not parallel)

## Performance Characteristics

### Time Complexity
| Operation | Complexity | Details |
|-----------|-----------|---------|
| Deduplication | O(n) | n = total events, O(1) HashSet operations |
| Aggregation | O(n) | n = unique events after dedup |
| Sorting | O(m log m) | m = unique participants |
| Overall | O(n + m log m) | n >> m typically |

### Space Complexity
| Component | Space | Details |
|-----------|-------|---------|
| Events Storage | O(n) | All events from all polls |
| Seen Keys Set | O(n) | Up to n unique keys |
| Aggregation Map | O(m) | m = unique participants |
| Overall | O(n) | n dominates |

### Example Performance
- 1000 total events from polls
- 900 after deduplication
- 100 unique participants
- Sorting: 100 * log(100) ≈ 664 comparisons
- **Total time**: Dominated by network delays (~45s)

## Configuration Management

### Spring Properties Loading
```
1. application.properties (file-based defaults)
2. Environment variables (OS-level overrides)
3. Command-line arguments (runtime overrides)

Precedence: CLI Args > Env Vars > Properties File
```

### Configurable Parameters
```properties
quiz.api.base-url         # API endpoint
quiz.api.reg-no           # Registration number
quiz.poll.count           # Number of polls (keep = 10)
quiz.poll.delay-seconds   # Delay between polls (keep = 5)
logging.level.root        # Root logging level
logging.level.quiz        # Quiz module logging level
```

## Testing Approach (Recommendations)

### Unit Testing
```java
// Test deduplication
@Test
void testDeduplicationRemovesCorrectDuplicates() { ... }

// Test aggregation
@Test
void testScoreAggregationCalculatesCorrectTotals() { ... }

// Test sorting
@Test
void testLeaderboardSortedDescending() { ... }
```

### Integration Testing
```java
// Mock API responses
@Test
void testCompleteFlowWithMockedAPI() { ... }

// Test with real API (careful!)
@Test
void testCompleteFlowWithRealAPI() { ... }
```

### Example Mock Setup
```java
@SpringBootTest
@AutoConfigureMockMvc
public class LeaderboardServiceTest {
    
    @MockBean
    private QuizApiClient mockApiClient;
    
    @Test
    public void testDeduplication() {
        // Setup mock responses
        // Call service
        // Assert results
    }
}
```

## Deployment Recommendations

### Local Development
```bash
mvn spring-boot:run
```

### Production JAR
```bash
java -Xmx512m -jar app.jar
```

### Docker Container
```dockerfile
FROM openjdk:17-slim
COPY target/app.jar /app.jar
ENTRYPOINT ["java", "-jar", "/app.jar"]
```

### Kubernetes Deployment
```yaml
apiVersion: v1
kind: Pod
metadata:
  name: quiz-leaderboard
spec:
  containers:
  - name: app
    image: quiz-leaderboard:1.0.0
    env:
    - name: SPRING_APPLICATION_NAME
      value: "quiz-leaderboard"
```

---

**Document Version**: 1.0.0  
**Last Updated**: April 2024
