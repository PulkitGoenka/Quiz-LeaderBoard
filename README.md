# 🏆 Quiz Leaderboard System — SRM Internship Assignment

> A Java application that polls a quiz API 10 times, deduplicates events, aggregates scores, and submits a correct leaderboard.

---

## 📁 Project Structure

```
quiz-leaderboard/
├── pom.xml
├── README.md
└── src/
    └── main/
        └── java/
            └── com/
                └── quiz/
                    └── QuizLeaderboardApp.java
```

---

## ⚙️ Platform & Requirements

| Requirement     | Version       |
|----------------|---------------|
| Java JDK       | 17 or higher  |
| Maven          | 3.8+          |
| OS             | Windows / Mac / Linux |
| Internet       | Required (calls live API) |

---

## 🚀 Step-by-Step: How to Run

### Step 1 — Install Java 17

**Windows / Mac / Linux:**
Download from: https://adoptium.net/

Verify install:
```bash
java -version
```
Expected output:
```
openjdk version "17.x.x" ...
```

---

### Step 2 — Install Maven

Download from: https://maven.apache.org/download.cgi

Verify install:
```bash
mvn -version
```
Expected output:
```
Apache Maven 3.x.x ...
```

---

### Step 3 — Clone / Download the Project

```bash
git clone https://github.com/your-username/quiz-leaderboard.git
cd quiz-leaderboard
```

Or just download and unzip the folder.

---

### Step 4 — Set Your Registration Number

Open this file:
```
src/main/java/com/quiz/QuizLeaderboardApp.java
```

Find line 12 and change the `REG_NO`:
```java
// BEFORE
private static final String REG_NO = "2024CS101";

// AFTER — put YOUR actual reg number
private static final String REG_NO = "YOUR_REG_NUMBER_HERE";
```

---

### Step 5 — Build the Project

```bash
mvn clean package
```

You will see:
```
[INFO] BUILD SUCCESS
[INFO] ------------------------------------------------------------------------
```

This creates: `target/quiz-leaderboard-1.0.0-jar-with-dependencies.jar`

---

### Step 6 — Run the Application

```bash
java -jar target/quiz-leaderboard-1.0.0-jar-with-dependencies.jar
```

> ⚠️ The program takes **~50 seconds** to complete because it waits 5 seconds between each of the 10 polls (as required).

---

## 📤 Expected Output

```
========================================
   Quiz Leaderboard System — Starting  
========================================
Registration No : 2024CS101
Total Polls     : 10
Delay Between   : 5 seconds

--- Poll 0 ---
GET https://devapigw.vidalhealthtpa.com/srm-quiz-task/quiz/messages?regNo=2024CS101&poll=0
Response Status: 200
Body: {"regNo":"2024CS101","setId":"SET_1","pollIndex":0,"events":[{"roundId":"R1","participant":"Alice","score":10},{"roundId":"R1","participant":"Bob","score":20}]}
  NEW event → Alice +10 (Round: R1)
  NEW event → Bob +20 (Round: R1)
  Summary: 2 new, 0 duplicates skipped.
Waiting 5 seconds before next poll...

--- Poll 1 ---
...
  DUPLICATE ignored → R1|Alice
  DUPLICATE ignored → R1|Bob
  Summary: 0 new, 2 duplicates skipped.
Waiting 5 seconds before next poll...

--- Poll 2 ---
...
  NEW event → Alice +30 (Round: R2)
  NEW event → Charlie +50 (Round: R2)
  Summary: 2 new, 0 duplicates skipped.

... (polls 3–9 continue) ...

========================================
          FINAL LEADERBOARD             
========================================
Rank  Participant          Total Score
----------------------------------------
1     Charlie              150
2     Bob                  120
3     Alice                100
----------------------------------------
GRAND TOTAL SCORE: 370
========================================

Submitting leaderboard...
POST https://devapigw.vidalhealthtpa.com/srm-quiz-task/quiz/submit
Payload: {"regNo":"2024CS101","leaderboard":[{"participant":"Charlie","totalScore":150},{"participant":"Bob","totalScore":120},{"participant":"Alice","totalScore":100}]}

========================================
         SUBMISSION RESULT              
========================================
Status Code : 200
Response    : {"isCorrect":true,"isIdempotent":true,"submittedTotal":370,"expectedTotal":370,"message":"Correct!"}
========================================
```

---

## 🧠 How It Works (Logic Explained)

### Problem: Duplicate Events
The API may return the same event data in multiple polls. If we add the score every time, our total will be wrong.

### Solution: Deduplication using a Set
```java
Set<String> seenEvents = new HashSet<>();

String key = roundId + "|" + participant;  // e.g., "R1|Alice"

if (seenEvents.contains(key)) {
    // SKIP — already counted this event
} else {
    seenEvents.add(key);
    scoreMap.merge(participant, score, Integer::sum);  // Add score
}
```

### Flow
```
Poll 0–9 (every 5 sec)
    → Parse JSON events
    → Check (roundId + participant) key in Set
    → If NEW  → Add to Set, add score to Map
    → If SEEN → Skip (duplicate)

After all polls:
    → Sort scoreMap by totalScore (descending)
    → Print leaderboard
    → POST to /quiz/submit
    → Print result
```

---

## ✅ Checklist

- [x] 10 polls executed (poll=0 to poll=9)
- [x] 5-second delay between polls
- [x] Duplicates detected and skipped
- [x] Scores aggregated correctly
- [x] Leaderboard sorted by totalScore descending
- [x] Total score computed
- [x] Submit called exactly once

---

## 📦 Dependencies

| Library | Purpose |
|---------|---------|
| `jackson-databind 2.15.2` | JSON parsing |
| Java 17 `HttpClient` | HTTP GET and POST requests (built-in) |

---

## 👤 Author

- **Name:** Your Name
- **Reg No:** Your Registration Number
- **Institution:** SRM Institute
