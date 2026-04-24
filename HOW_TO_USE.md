# How to Use This Application

A practical, step-by-step guide for running and using the Quiz Leaderboard Application.

## First Run: Complete Walkthrough

### Step 1: Verify Prerequisites (2 minutes)

Check you have the required tools:

```bash
# Check Java version (should show 17 or higher)
java -version

# Check Maven version (should show 3.6 or higher)
mvn -version
```

**Not installed?** Download from:
- Java: https://adoptium.net/ (download Java 17+)
- Maven: https://maven.apache.org/download.cgi

### Step 2: Navigate to Project (1 minute)

```bash
cd quiz-leaderboard-app
```

Verify you're in the right directory:
```bash
ls -la
# Should show: pom.xml, README.md, src/, target/ (maybe)
```

### Step 3: Update Registration Number (1 minute)

Edit the configuration file:
```bash
# macOS/Linux
nano src/main/resources/application.properties

# Or use your preferred editor
```

Find and update this line:
```properties
quiz.api.reg-no=TEST_REG_001
```

Change to your actual registration number:
```properties
quiz.api.reg-no=YOUR_REGISTRATION_NUMBER
```

Save and close the file.

### Step 4: Build the Project (30-60 seconds)

```bash
mvn clean package
```

**Expected output:**
```
[INFO] Building jar: target/quiz-leaderboard-app-1.0.0.jar
[INFO] BUILD SUCCESS
```

**If build fails:**
- Run `mvn clean` first
- Check for typos in properties file
- Ensure internet connectivity (for Maven dependencies)

### Step 5: Run the Application (45-50 seconds)

```bash
java -jar target/quiz-leaderboard-app-1.0.0.jar
```

**Watch for these in the output:**
- "Starting quiz leaderboard flow with 10 polls"
- Poll 0, 1, 2... 9 messages
- Deduplication count
- Leaderboard entries
- "Submission successful"

**Expected total time:** ~50 seconds (due to 5-second delays between polls)

### Step 6: Verify Success

Check the final output includes:
- ✅ All 10 polls completed
- ✅ Final leaderboard displayed
- ✅ Submission status shown
- ✅ Application exits cleanly

## Common Tasks

### Task 1: Run in Debug Mode

See detailed information about deduplication and processing:

**Edit configuration:**
```properties
logging.level.com.vidalhealthtpa.quiz=DEBUG
```

**Rebuild and run:**
```bash
mvn clean package
java -jar target/quiz-leaderboard-app-1.0.0.jar
```

**Output includes:**
- Every deduplication decision
- Score calculations
- Detailed flow information

### Task 2: Save Output to File

Capture all output to a file:

```bash
java -jar target/quiz-leaderboard-app-1.0.0.jar > output.log 2>&1
```

Then review:
```bash
cat output.log
```

### Task 3: Run in Background

Execute without blocking terminal:

**macOS/Linux:**
```bash
java -jar target/quiz-leaderboard-app-1.0.0.jar &
```

**Windows:**
```cmd
start java -jar target/quiz-leaderboard-app-1.0.0.jar
```

### Task 4: Change API Delay (for Testing)

**Warning:** Only for testing, not production.

Edit configuration:
```properties
quiz.poll.delay-seconds=1
```

Rebuild and run. Execution will be faster (~10 seconds instead of ~50).

### Task 5: Increase Logging

See even more detailed information:

Edit configuration:
```properties
logging.level.root=DEBUG
logging.level.org.springframework.web.client=DEBUG
```

Rebuild and run for detailed HTTP logs.

### Task 6: Reduce Logging Output

For cleaner output:

Edit configuration:
```properties
logging.level.root=WARN
logging.level.com.vidalhealthtpa.quiz=INFO
```

## Troubleshooting Guide

### Problem: "Could not find a version..."

**Cause:** Maven trying to download dependencies but no internet

**Solution:**
1. Check internet connection
2. Try again: `mvn clean package`
3. Or use existing JAR if available

### Problem: "Command not found: java"

**Cause:** Java not installed or not in PATH

**Solution:**
1. Install Java: https://adoptium.net/
2. Verify installation: `java -version`
3. Add to PATH if needed

### Problem: "Connection refused"

**Cause:** Cannot reach API endpoint

**Solution:**
1. Check network: `ping google.com`
2. Try with VPN if behind corporate firewall
3. Verify API endpoint in properties file
4. Check if endpoint is currently available

### Problem: "Registration number rejected"

**Cause:** Invalid registration number

**Solution:**
1. Double-check registration number
2. Ensure no extra spaces: `quiz.api.reg-no=REG_NO_HERE`
3. Contact API provider for correct format

### Problem: "Takes forever to run"

**Cause:** Expected! 5-second delays between 10 polls

**Solution:**
1. Normal execution is 45-50 seconds
2. Patient waiting (grab coffee ☕)
3. Or test with reduced delay (not recommended)

### Problem: "Port 8080 already in use"

**Cause:** Another application using port 8080

**Solution:**
```properties
server.port=9000  # Change to different port
```

Or kill the process using port 8080.

### Problem: "Build Success but JAR not found"

**Cause:** JAR not created in expected location

**Solution:**
```bash
# Find the JAR file
find . -name "*.jar" -type f

# Run the correct JAR
java -jar [path/to/jar/file]
```

## Output Interpretation

### What to Look For

**Good Output:**
```
Poll 0 retrieved 5 events
Poll 1 retrieved 5 events
...
Events after deduplication: 42
Unique participants: 8
Total score across all participants: 3450
FINAL LEADERBOARD
Rank | Participant | Total Score
   1  | Alice       | 450
   2  | Bob         | 420
...
Submission successful: success
✓ Quiz flow completed successfully!
```

**Warning Signs:**
```
Poll X returned empty response    # OK, some polls may be empty
Events after deduplication: 50    # If equals total events, no dups (OK)
Submission failed                 # NOT OK, check registration number
Connection refused                # NOT OK, check network/API
```

**Error Signs:**
```
Failed to poll API                # NOT OK, check connectivity
HTTP error                        # NOT OK, check API status
Exception/Error stack trace       # NOT OK, check logs
Application did not exit          # NOT OK, something hung
```

## File Management

### After Running

```bash
# Files created:
target/                           # Build directory (can delete)
target/quiz-leaderboard-app-1.0.0.jar  # Executable JAR
output.log                        # If you saved output
logs/quiz-leaderboard.log        # If logging to file enabled

# Safe to delete:
target/          # Will be recreated on next build
*.class         # Compiled class files
output.log      # Backup copy of output
```

### Cleaning Up

```bash
# Remove build artifacts
mvn clean

# Remove target directory
rm -rf target/

# Start fresh
mvn clean package
```

## Performance Tips

### For Faster Development Iteration

1. **Skip tests** (if any):
   ```bash
   mvn clean package -DskipTests
   ```

2. **Skip build, use existing JAR**:
   ```bash
   java -jar target/quiz-leaderboard-app-1.0.0.jar
   ```

3. **Compile only, no JAR**:
   ```bash
   mvn compile
   ```

### For Production Deployment

1. **Build once**:
   ```bash
   mvn clean package
   ```

2. **Copy JAR**:
   ```bash
   cp target/quiz-leaderboard-app-1.0.0.jar /deployment/location/
   ```

3. **Increase heap memory if needed**:
   ```bash
   java -Xmx1024m -jar quiz-leaderboard-app-1.0.0.jar
   ```

## Advanced Usage

### Using Environment Variables

```bash
# Override registration number
export QUIZ_API_REG_NO="PRODUCTION_REG"
java -jar target/quiz-leaderboard-app-1.0.0.jar
```

### Using Command Line Arguments

```bash
java -jar target/quiz-leaderboard-app-1.0.0.jar \
    --quiz.api.reg-no=MY_REG \
    --logging.level.com.vidalhealthtpa.quiz=DEBUG
```

### Using Different Configuration Files

```bash
# Create custom config
cp src/main/resources/application.properties application-prod.properties
# Edit application-prod.properties

# Run with custom config
java -jar -Dspring.config.name=application-prod target/quiz-leaderboard-app-1.0.0.jar
```

## Verification Checklist

After running the application, verify:

- [ ] Application started successfully
- [ ] First poll executed
- [ ] 5-second delays observed between polls
- [ ] All 10 polls completed (0-9)
- [ ] Leaderboard displayed
- [ ] Participants listed with scores
- [ ] Leaderboard sorted correctly (highest first)
- [ ] Submission completed
- [ ] HTTP 200 status returned
- [ ] Application exited cleanly

## Getting Help

1. **For setup issues**: Read [QUICKSTART.md](QUICKSTART.md)
2. **For understanding logic**: Read [README.md](README.md)
3. **For architecture**: Read [ARCHITECTURE.md](ARCHITECTURE.md)
4. **For testing**: Read [TESTING.md](TESTING.md)
5. **For configuration**: Read [CONFIGURATION_REFERENCE.md](CONFIGURATION_REFERENCE.md)
6. **For navigation**: Read [INDEX.md](INDEX.md)

## Useful Commands Reference

```bash
# Build only
mvn clean package

# Build and run (combined)
mvn clean package && java -jar target/quiz-leaderboard-app-1.0.0.jar

# Run with output to file
java -jar target/quiz-leaderboard-app-1.0.0.jar > results.log 2>&1

# Run with custom registration
java -jar target/quiz-leaderboard-app-1.0.0.jar --quiz.api.reg-no=MY_REG

# View results
tail -f results.log

# Check if JAR exists
ls -lh target/quiz-leaderboard-app-1.0.0.jar

# View recent logs
tail -100 output.log
```

## Quick Decision Tree

```
Want to run the app?
├─ First time?
│  ├─ Read: QUICKSTART.md
│  └─ Then: Run Step 1-6 above
│
├─ Changed config?
│  ├─ Rebuild: mvn clean package
│  └─ Run: java -jar target/*.jar
│
└─ Something broken?
   ├─ Check: Troubleshooting section above
   └─ Read: README.md or ARCHITECTURE.md

Want to understand the code?
├─ Overall: README.md
├─ Design: ARCHITECTURE.md
├─ Testing: TESTING.md
└─ Navigation: INDEX.md

Want to customize?
├─ Configuration: CONFIGURATION_REFERENCE.md
├─ Edit: src/main/resources/application.properties
└─ Rebuild: mvn clean package
```

## Typical Execution Timeline

```
Time  Activity
----  --------
0:00  mvn clean package                 (30-60s)
1:00  java -jar command starts          (instant)
1:05  First poll response               (5-10s from start)
1:10  Delay to poll 2
1:15  Poll 2 response
...
45:00 Last poll (9) response
45:05 Processing and deduplication      (2-3s)
45:07 Leaderboard generation            (1s)
45:08 JSON serialization                (< 1s)
45:09 Submission request                (1-2s)
45:11 Submission response received
45:12 Results displayed                 (< 1s)
45:13 Application exits                 (instant)

Total time: ~2 minutes
- Build: ~45s
- Execution: ~50s
```

## One-Liner Quick Start

After updating registration number:

```bash
mvn clean package && java -jar target/quiz-leaderboard-app-1.0.0.jar
```

That's it! The application will:
1. Build
2. Run automatically
3. Poll 10 times
4. Generate leaderboard
5. Submit results
6. Exit

---

**Guide Version**: 1.0.0  
**Last Updated**: April 2024  
**Status**: Production Ready ✅

Happy coding! 🚀
