# Quiz Leaderboard Application

A Spring Boot application that polls a quiz API 10 times, deduplicates events, aggregates scores, and generates a sorted leaderboard.

## Features

- ✅ Polls API exactly 10 times (poll values 0-9)
- ✅ Enforces 5-second delay between polls
- ✅ Deduplicates events using composite key (roundId + participant)
- ✅ Aggregates scores per participant
- ✅ Generates sorted leaderboard (highest score first)
- ✅ Submits final leaderboard via API
- ✅ Retry logic for API failures (up to 10 retries)
- ✅ Graceful error handling

## Prerequisites

- Java 17 or higher
- Maven 3.6+

## Quick Start

### 1. Configure API

Edit `src/main/resources/application.properties`:

```properties
quiz.api.reg-no=YOUR_REGISTRATION_NUMBER
```

### 2. Build

```bash
mvn clean package
```

### 3. Run

```bash
java -jar target/quiz-leaderboard-app-1.0.0.jar
```

## How It Works

### Deduplication Logic

Events are deduplicated using a composite key: `roundId + "|" + participant`

- Each event from each poll is checked against all previously seen events
- Duplicates are skipped, only first occurrence is counted
- Prevents double-counting when same event appears in multiple polls
- Uses HashSet for O(1) lookup performance

**Example:**
```
Poll 0: [Alice/R1, Bob/R1]
Poll 1: [Alice/R1 (duplicate), Charlie/R2]

Result: [Alice/R1, Bob/R1, Charlie/R2]
        ↑ counted once
```

### Processing Flow

```
1. Poll API 10 times (0-9) with 5-sec delays
   ↓
2. Collect all events (may have duplicates)
   ↓
3. Deduplicate using (roundId + participant)
   ↓
4. Aggregate scores per participant (sum)
   ↓
5. Sort leaderboard by score (descending)
   ↓
6. Submit final leaderboard
```

## Project Structure

```
quiz-leaderboard-app/
├── src/main/java/com/vidalhealthtpa/quiz/
│   ├── QuizLeaderboardApplication.java    # Entry point
│   ├── client/QuizApiClient.java          # API communication
│   ├── service/LeaderboardService.java    # Business logic
│   ├── config/ApplicationConfig.java      # Spring config
│   └── dto/                                # Data models
├── src/main/resources/
│   └── application.properties              # Configuration
└── pom.xml                                 # Dependencies
```

## Configuration

Edit `src/main/resources/application.properties`:

```properties
# API endpoint
quiz.api.base-url=https://devapigw.vidalhealthtpa.com/srm-quiz-task
quiz.api.reg-no=YOUR_REGISTRATION_NUMBER

# Polling
quiz.poll.count=10                 # Number of polls (do not change)
quiz.poll.delay-seconds=5          # Delay between polls (do not change)

# Logging
logging.level.com.vidalhealthtpa.quiz=DEBUG
```

## Retry Logic

- **Polling retries**: Up to 10 retries per poll on server errors or timeouts
- **Submission retries**: Up to 10 retries on server errors or timeouts
- **Delay**: 3 seconds between retries
- **Application continues** even if some polls fail
- **Only fails on client errors** (4xx status codes)

## Dependencies

- Spring Boot 3.1.5
- Spring Web (RestTemplate)
- Jackson (JSON processing)
- SLF4J + Logback (Logging)

## API Endpoints Used

**Polling:**
```
GET /quiz/messages?regNo={registration}&poll={0-9}
```

**Submission:**
```
POST /quiz/submit
```

## Building & Deployment

**Build:**
```bash
mvn clean package -DskipTests
```

**Output:** `target/quiz-leaderboard-app-1.0.0.jar` (18 MB)

**Run:**
```bash
java -jar target/quiz-leaderboard-app-1.0.0.jar
```

## Logging

Output messages show:
- Poll progress: `Poll X retrieved Y events`
- Deduplication: `Removed duplicate event: participant=X, roundId=Y`
- Score aggregation: `Updated score for X: +Y = Z`
- Final leaderboard with rankings
- Submission status

## Example Output

```
Poll 0 retrieved 5 events
Poll 1 retrieved 4 events
...
Events after deduplication: 38
Total score across all participants: 2290
======== FINAL LEADERBOARD ========
Rank | Participant | Total Score
  1  | George      | 795
  2  | Hannah      | 750
  3  | Ivan        | 745
====================================
✓ Submission successful!
```

## Version

**1.0.0** - April 2026

## Author

Vidal Health TPA
