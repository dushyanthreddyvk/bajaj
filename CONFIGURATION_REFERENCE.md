# Configuration Reference Guide

## Overview

All configuration options for the Quiz Leaderboard Application can be set in `src/main/resources/application.properties`.

## Quiz Configuration

### API Settings

#### `quiz.api.base-url`
- **Type**: String
- **Default**: `https://devapigw.vidalhealthtpa.com/srm-quiz-task`
- **Description**: Base URL for the quiz API endpoint
- **Example**: 
  ```properties
  quiz.api.base-url=https://devapigw.vidalhealthtpa.com/srm-quiz-task
  ```
- **Usage**: Used in constructing poll and submit endpoints
- **Notes**: Must be a valid HTTPS URL

#### `quiz.api.reg-no`
- **Type**: String
- **Default**: `TEST_REG_001`
- **Description**: Registration number to identify the submission
- **Example**: 
  ```properties
  quiz.api.reg-no=BAJAJ_2024_001
  ```
- **Usage**: Sent as `regNo` parameter in all API requests
- **Important**: ⚠️ UPDATE THIS WITH YOUR ACTUAL REGISTRATION NUMBER

### Poll Settings

#### `quiz.poll.count`
- **Type**: Integer
- **Default**: `10`
- **Description**: Number of API polls to execute
- **Allowed Values**: 10 (as per requirement)
- **Example**: 
  ```properties
  quiz.poll.count=10
  ```
- **Notes**: 
  - ✅ Keep this as 10 (requirement)
  - Changing this will break the specification
  - Each poll uses values 0 to (count-1)

#### `quiz.poll.delay-seconds`
- **Type**: Long
- **Default**: `5`
- **Description**: Delay in seconds between consecutive polls
- **Allowed Values**: Any positive integer
- **Example**: 
  ```properties
  quiz.poll.delay-seconds=5
  ```
- **Notes**:
  - ✅ Keep this as 5 (requirement)
  - Enforced via Thread.sleep()
  - No delay after the last poll
  - Total execution time ≈ (count - 1) × delay-seconds + network time

### Calculation Examples

**Total Execution Time**
```
Total Time = (poll.count - 1) × poll.delay-seconds + network overhead
           = (10 - 1) × 5 + 2-3 seconds
           = 45 + 2-3
           ≈ 47-48 seconds minimum
```

## Spring Boot Configuration

### Server Configuration

#### `server.port`
- **Type**: Integer
- **Default**: `8080`
- **Description**: HTTP server port (application starts a web server)
- **Example**: 
  ```properties
  server.port=8080
  ```
- **Notes**:
  - This app doesn't expose HTTP endpoints
  - Port setting is inherited from Spring Boot
  - Can be any available port
  - Application exits after execution

#### `spring.application.name`
- **Type**: String
- **Default**: `quiz-leaderboard-app`
- **Description**: Application name used in logs and monitoring
- **Example**: 
  ```properties
  spring.application.name=quiz-leaderboard-app
  ```

## Logging Configuration

### Log Levels

#### `logging.level.root`
- **Type**: String
- **Default**: `INFO`
- **Allowed Values**: `OFF`, `FATAL`, `ERROR`, `WARN`, `INFO`, `DEBUG`, `TRACE`
- **Description**: Default logging level for all components
- **Example**: 
  ```properties
  logging.level.root=INFO
  ```

#### `logging.level.com.vidalhealthtpa.quiz`
- **Type**: String
- **Default**: `DEBUG`
- **Allowed Values**: `OFF`, `FATAL`, `ERROR`, `WARN`, `INFO`, `DEBUG`, `TRACE`
- **Description**: Logging level for quiz application code
- **Example**: 
  ```properties
  logging.level.com.vidalhealthtpa.quiz=DEBUG
  ```
- **Usage**: 
  - `INFO`: Key milestones only
  - `DEBUG`: Detailed flow including deduplication decisions
  - `TRACE`: Most verbose (rarely needed)

#### `logging.level.org.springframework`
- **Type**: String
- **Default**: Not specified (inherits from root)
- **Description**: Logging level for Spring Framework
- **Example**: 
  ```properties
  logging.level.org.springframework=INFO
  ```
- **Usage**: Suppress Spring startup logs if too verbose

#### `logging.level.org.springframework.web.client.RestTemplate`
- **Type**: String
- **Default**: Not specified
- **Description**: Logging level for HTTP client
- **Example**: 
  ```properties
  logging.level.org.springframework.web.client.RestTemplate=DEBUG
  ```
- **Usage**: Enable for detailed HTTP request/response logging

### Log Output Format

#### `logging.pattern.console`
- **Type**: String
- **Default**: `%d{yyyy-MM-dd HH:mm:ss} - %msg%n`
- **Description**: Console output format
- **Example**: 
  ```properties
  logging.pattern.console=%d{yyyy-MM-dd HH:mm:ss} - %logger{0} - %msg%n
  ```
- **Placeholders**:
  - `%d{...}`: Timestamp
  - `%logger`: Logger name
  - `%msg`: Log message
  - `%n`: Newline
  - `%level`: Log level
  - `%thread`: Thread name

#### `logging.pattern.file`
- **Type**: String
- **Description**: File output format
- **Example**: 
  ```properties
  logging.pattern.file=%d{yyyy-MM-dd HH:mm:ss} [%thread] %-5level %logger{36} - %msg%n
  ```

### File Logging

#### `logging.file.name`
- **Type**: String (file path)
- **Default**: Not specified (logs to console only)
- **Description**: Path to log file
- **Example**: 
  ```properties
  logging.file.name=logs/quiz-leaderboard.log
  ```
- **Notes**: If specified, logs will be written to file
- **Path**: Relative to application working directory

#### `logging.file.max-size`
- **Type**: String
- **Default**: `10MB`
- **Description**: Max size before log rotation
- **Example**: 
  ```properties
  logging.file.max-size=50MB
  ```

#### `logging.file.max-history`
- **Type**: Integer
- **Default**: `10`
- **Description**: Number of rotated log files to keep
- **Example**: 
  ```properties
  logging.file.max-history=30
  ```

## HTTP Client Configuration

### RestTemplate Timeouts (in ApplicationConfig.java)

Note: These are hardcoded in `ApplicationConfig.java`, not in properties:

```java
restTemplate()
    .setConnectTimeout(Duration.ofSeconds(10))
    .setReadTimeout(Duration.ofSeconds(30))
    .build();
```

**To Change:**
1. Edit `src/main/java/com/vidalhealthtpa/quiz/config/ApplicationConfig.java`
2. Modify timeout values
3. Rebuild: `mvn clean package`

### Connection Timeout
- **Current**: 10 seconds
- **Meaning**: Max time to establish connection to server
- **When to increase**: Slow network, distant server
- **When to decrease**: Fast, local network only

### Read Timeout
- **Current**: 30 seconds
- **Meaning**: Max time to read response from server
- **When to increase**: Slow API, large responses
- **When to decrease**: Fast API guaranteed

## Environment Variables Override

Any property can be overridden via environment variables:

```bash
# Override registration number via environment variable
export QUIZ_API_REG_NO="MY_REG_NUMBER"
java -jar target/quiz-leaderboard-app-1.0.0.jar

# Override poll delay
export QUIZ_POLL_DELAY_SECONDS=3
java -jar target/quiz-leaderboard-app-1.0.0.jar
```

**Conversion Rule**:
- Property: `quiz.api.reg-no`
- Environment: `QUIZ_API_REG_NO` (uppercase, dots → underscores)

## Command Line Arguments Override

Properties can be overridden via command line:

```bash
java -jar target/quiz-leaderboard-app-1.0.0.jar \
    --quiz.api.reg-no=MY_REG \
    --quiz.poll.delay-seconds=3 \
    --logging.level.com.vidalhealthtpa.quiz=DEBUG
```

## Configuration Precedence

Properties are loaded in this order (later overrides earlier):

1. **Default in code** (ApplicationConfig.java)
2. **application.properties** file
3. **Environment variables** (QUIZ_API_REG_NO format)
4. **Command line arguments** (--key=value format)

## Configuration Examples

### Example 1: Minimal Setup (Only Required Change)
```properties
quiz.api.base-url=https://devapigw.vidalhealthtpa.com/srm-quiz-task
quiz.api.reg-no=YOUR_REGISTRATION_NUMBER
quiz.poll.count=10
quiz.poll.delay-seconds=5
logging.level.root=INFO
logging.level.com.vidalhealthtpa.quiz=DEBUG
```

### Example 2: Development Setup (Debug Mode)
```properties
quiz.api.base-url=https://devapigw.vidalhealthtpa.com/srm-quiz-task
quiz.api.reg-no=DEV_TEST_001
quiz.poll.count=10
quiz.poll.delay-seconds=5
logging.level.root=INFO
logging.level.com.vidalhealthtpa.quiz=DEBUG
logging.level.org.springframework=WARN
logging.file.name=logs/quiz-leaderboard.log
logging.pattern.console=%d{HH:mm:ss.SSS} [%thread] %-5level %logger{36} - %msg%n
```

### Example 3: Production Setup (Minimal Logging)
```properties
quiz.api.base-url=https://devapigw.vidalhealthtpa.com/srm-quiz-task
quiz.api.reg-no=PROD_BAJAJ_001
quiz.poll.count=10
quiz.poll.delay-seconds=5
logging.level.root=WARN
logging.level.com.vidalhealthtpa.quiz=INFO
logging.file.name=/var/log/quiz-leaderboard/app.log
logging.file.max-size=100MB
logging.file.max-history=30
```

### Example 4: Testing Setup (Fast Delays)
```properties
quiz.api.base-url=https://devapigw.vidalhealthtpa.com/srm-quiz-task
quiz.api.reg-no=TEST_REGISTRATION
quiz.poll.count=10
quiz.poll.delay-seconds=1
logging.level.root=DEBUG
logging.level.com.vidalhealthtpa.quiz=DEBUG
logging.level.org.springframework=DEBUG
```

## Properties by Category

### Required (Must Update)
```properties
quiz.api.reg-no=YOUR_REGISTRATION_NUMBER  # ⚠️ MUST CHANGE
```

### Locked (Must Not Change)
```properties
quiz.poll.count=10              # ✅ Keep as 10
quiz.poll.delay-seconds=5       # ✅ Keep as 5
quiz.api.base-url=...           # ✅ Keep as specified
```

### Recommended (Optional)
```properties
logging.level.com.vidalhealthtpa.quiz=DEBUG  # For troubleshooting
logging.file.name=logs/app.log               # For file logging
```

### Advanced (Optional)
```properties
logging.level.org.springframework=WARN       # Reduce Spring logs
server.port=9000                            # Change port if 8080 used
```

## Validation

### After Changing Configuration

1. **Syntax Check**: Properties file must be valid
   ```bash
   # Maven will catch syntax errors during build
   mvn clean package
   ```

2. **Required Values Check**: 
   - `quiz.api.reg-no` must be set to your registration number
   - `quiz.api.base-url` must be a valid URL

3. **Value Range Check**:
   - `quiz.poll.count` should be 10
   - `quiz.poll.delay-seconds` should be 5
   - Logging levels must be valid

4. **Network Check**: 
   - API endpoint must be reachable
   - Test before running: `curl -I <base-url>`

## Troubleshooting Configuration Issues

### Issue: "Could not connect to API"
- Check: `quiz.api.base-url` is correct
- Check: Network connectivity
- Check: API endpoint is accessible

### Issue: "Registration number rejected"
- Check: `quiz.api.reg-no` is set correctly
- Check: No extra spaces or special characters
- Check: Format matches API expectations

### Issue: "Not enough output in logs"
- Change: `logging.level.com.vidalhealthtpa.quiz=DEBUG`
- Rebuild: `mvn clean package`
- Run: `java -jar target/quiz-leaderboard-app-1.0.0.jar`

### Issue: "Too much output in logs"
- Change: `logging.level.root=WARN`
- Change: `logging.level.com.vidalhealthtpa.quiz=INFO`
- Rebuild: `mvn clean package`

### Issue: "Port 8080 already in use"
- Change: `server.port=9000` (or any free port)
- Or: Kill process using port 8080
- Note: This app doesn't expose HTTP endpoints

## Performance Tuning

### For Slower Network
```properties
# Increase timeouts in ApplicationConfig.java
# Change setReadTimeout from 30 to 60 seconds
```

### For Faster Execution (Testing Only)
```properties
quiz.poll.delay-seconds=1
# ⚠️ WARNING: Not recommended for production
# ⚠️ May violate API rate limiting
```

### For Large Event Processing
```properties
# Increase JVM heap memory when running:
# java -Xmx1024m -jar target/quiz-leaderboard-app-1.0.0.jar
```

## Configuration Checklist

- [ ] `quiz.api.reg-no` updated with your registration number
- [ ] `quiz.api.base-url` is correct (no typos)
- [ ] `quiz.poll.count` is 10
- [ ] `quiz.poll.delay-seconds` is 5
- [ ] Logging level set appropriately
- [ ] No syntax errors in properties file
- [ ] File paths are valid (if using logging)
- [ ] No conflicting environment variables set
- [ ] Network connectivity verified
- [ ] All required values present

## Default Configuration

Here's the default `application.properties` file:

```properties
# Spring Boot Application Configuration
spring.application.name=quiz-leaderboard-app

# Logging Configuration
logging.level.root=INFO
logging.level.com.vidalhealthtpa.quiz=DEBUG
logging.pattern.console=%d{yyyy-MM-dd HH:mm:ss} - %msg%n

# API Configuration
quiz.api.base-url=https://devapigw.vidalhealthtpa.com/srm-quiz-task
quiz.api.reg-no=TEST_REG_001
quiz.poll.count=10
quiz.poll.delay-seconds=5

# HTTP Client Configuration
server.port=8080
```

---

**Configuration Reference Version**: 1.0.0  
**Last Updated**: April 2024
