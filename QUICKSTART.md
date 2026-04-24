# Quick Start Guide

## 5-Minute Setup

### Prerequisites Check
```bash
# Check Java version (should be 17+)
java -version

# Check Maven version (should be 3.6+)
mvn -version
```

### Step 1: Navigate to Project
```bash
cd quiz-leaderboard-app
```

### Step 2: Update Configuration (Important!)
Edit `src/main/resources/application.properties`:
```properties
quiz.api.reg-no=YOUR_REGISTRATION_NUMBER
```

### Step 3: Build
```bash
mvn clean package
```

### Step 4: Run
```bash
java -jar target/quiz-leaderboard-app-1.0.0.jar
```

The application will:
- Poll the API 10 times
- Process and deduplicate events
- Generate leaderboard
- Submit results
- Exit automatically

## Expected Output Structure

```
[Timestamp] Starting Quiz Leaderboard Application
[Timestamp] Starting quiz leaderboard flow with 10 polls
[Timestamp] Poll 0 retrieved X events
[Timestamp] Poll 1 retrieved Y events
... (polls 2-9) ...
[Timestamp] Total events collected from 10 polls: Z
[Timestamp] Events after deduplication: A
[Timestamp] Unique participants: B
[Timestamp] Total score across all participants: C
[Timestamp] ======== FINAL LEADERBOARD ========
[Timestamp] Rank | Participant | Total Score
[Timestamp] ...leaderboard entries...
[Timestamp] Submitting final leaderboard with B entries
[Timestamp] Submission successful: success
[Timestamp] ✓ Quiz flow completed successfully!
```

## Troubleshooting Quick Fixes

| Problem | Solution |
|---------|----------|
| Build fails | Run `mvn clean` first, then `mvn package` |
| "Connection refused" | Check network, verify API URL in properties |
| "Empty response" | Some polls may return no events, continue |
| Takes longer than 1 minute | Expected with 5-second delays between 10 polls |

## File Structure Essentials

```
quiz-leaderboard-app/
├── pom.xml                    ← Maven config, NO CHANGES NEEDED
├── README.md                  ← Full documentation
├── src/main/java/...          ← All source code
└── src/main/resources/
    └── application.properties ← ONLY CHANGE THIS FILE
```

## Key Numbers to Remember

- **Polls**: Exactly 10 (values 0-9)
- **Delay**: 5 seconds between polls
- **Min Runtime**: ~45 seconds
- **Java Version**: 17+

## Advanced: Change Delay (if needed)

Edit `src/main/resources/application.properties`:
```properties
quiz.poll.delay-seconds=3    # Change from 5 to 3 seconds (not recommended)
```

Then rebuild:
```bash
mvn clean package
java -jar target/quiz-leaderboard-app-1.0.0.jar
```

## For Developers

### Understanding Deduplication

The core logic removes duplicates using this key:
```java
String key = roundId + "|" + participant;
```

Same event across multiple polls → Same key → Only counted once ✓

### Debugging

Enable debug logging by editing `src/main/resources/application.properties`:
```properties
logging.level.com.vidalhealthtpa.quiz=DEBUG
```

This shows every deduplication decision and score calculation.

## One-Liner Execution

After first build, run with:
```bash
java -jar target/quiz-leaderboard-app-1.0.0.jar
```

No other commands needed!
