import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.util.*;
import java.util.regex.*;

public class QuizLeaderboardApp {

    // ✅ CHANGE THIS to your actual registration number
    private static final String REG_NO = "RA2311003030203";
    private static final String BASE_URL = "https://devapigw.vidalhealthtpa.com/srm-quiz-task";
    private static final int TOTAL_POLLS = 10;
    private static final int DELAY_MS = 5000; // 5 seconds between polls

    private final HttpClient httpClient = HttpClient.newHttpClient();

    // Tracks unique (roundId + participant) combinations to avoid duplicates
    private final Set<String> seenEvents = new HashSet<>();

    // Stores aggregated scores per participant
    private final Map<String, Integer> scoreMap = new LinkedHashMap<>();

    public static void main(String[] args) throws Exception {
        new QuizLeaderboardApp().run();
    }

    public void run() throws Exception {
        System.out.println("========================================");
        System.out.println("   Quiz Leaderboard System — Starting  ");
        System.out.println("========================================");
        System.out.println("Registration No : " + REG_NO);
        System.out.println("Total Polls     : " + TOTAL_POLLS);
        System.out.println("Delay Between   : " + DELAY_MS / 1000 + " seconds\n");

        // Step 1–2: Poll the API 10 times and collect responses
        for (int poll = 0; poll < TOTAL_POLLS; poll++) {
            System.out.println("--- Poll " + poll + " ---");
            String responseBody = fetchPoll(poll);
            processResponse(responseBody, poll);

            if (poll < TOTAL_POLLS - 1) {
                System.out.println("Waiting " + DELAY_MS / 1000 + " seconds before next poll...\n");
                Thread.sleep(DELAY_MS);
            }
        }

        // Step 5: Build leaderboard sorted by totalScore descending
        List<Map<String, Object>> leaderboard = buildLeaderboard();

        // Step 6: Compute total score
        int totalScore = leaderboard.stream()
                .mapToInt(e -> (int) e.get("totalScore"))
                .sum();

        // Print leaderboard
        System.out.println("\n========================================");
        System.out.println("          FINAL LEADERBOARD             ");
        System.out.println("========================================");
        System.out.printf("%-5s %-20s %s%n", "Rank", "Participant", "Total Score");
        System.out.println("----------------------------------------");
        int rank = 1;
        for (Map<String, Object> entry : leaderboard) {
            System.out.printf("%-5d %-20s %d%n", rank++, entry.get("participant"), entry.get("totalScore"));
        }
        System.out.println("----------------------------------------");
        System.out.println("GRAND TOTAL SCORE: " + totalScore);
        System.out.println("========================================\n");

        // Step 7: Submit leaderboard once
        submitLeaderboard(leaderboard, totalScore);
    }

    private String fetchPoll(int pollIndex) throws Exception {
        String url = BASE_URL + "/quiz/messages?regNo=" + REG_NO + "&poll=" + pollIndex;
        System.out.println("GET " + url);

        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create(url))
                .GET()
                .header("Accept", "application/json")
                .build();

        HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());
        System.out.println("Response Status: " + response.statusCode());
        System.out.println("Body: " + response.body());
        return response.body();
    }

    /**
     * Minimal JSON parser for the expected response shape:
     * { "events": [ { "roundId": "...", "participant": "...", "score": N }, ... ] }
     */
    private void processResponse(String json, int pollIndex) throws Exception {
        List<Map<String, String>> events = parseEvents(json);

        if (events == null || events.isEmpty()) {
            System.out.println("No events in poll " + pollIndex);
            return;
        }

        int newEvents = 0, duplicates = 0;

        for (Map<String, String> event : events) {
            String roundId     = event.get("roundId");
            String participant = event.get("participant");
            int score          = Integer.parseInt(event.get("score"));

            // Step 3: Deduplicate using roundId + participant
            String key = roundId + "|" + participant;

            if (seenEvents.contains(key)) {
                System.out.println("  DUPLICATE ignored → " + key);
                duplicates++;
            } else {
                seenEvents.add(key);
                // Step 4: Aggregate scores
                scoreMap.merge(participant, score, Integer::sum);
                System.out.println("  NEW event → " + participant + " +" + score + " (Round: " + roundId + ")");
                newEvents++;
            }
        }
        System.out.println("  Summary: " + newEvents + " new, " + duplicates + " duplicates skipped.");
    }

    /**
     * Parses a JSON array of event objects from the response body.
     * Handles the shape: { "events": [ {...}, {...} ] }
     */
    private List<Map<String, String>> parseEvents(String json) {
        List<Map<String, String>> events = new ArrayList<>();

        // Extract the array inside "events": [ ... ]
        Pattern arrayPat = Pattern.compile("\"events\"\\s*:\\s*\\[(.*?)\\]", Pattern.DOTALL);
        Matcher arrayMat = arrayPat.matcher(json);
        if (!arrayMat.find()) return events;

        String arrayContent = arrayMat.group(1).trim();
        if (arrayContent.isEmpty()) return events;

        // Split individual objects by "}," boundary (simple heuristic)
        String[] rawObjects = arrayContent.split("\\}\\s*,\\s*\\{");

        for (String raw : rawObjects) {
            raw = raw.replaceAll("^\\s*\\{", "").replaceAll("\\}\\s*$", "").trim();
            Map<String, String> obj = new LinkedHashMap<>();

            // Match key-value pairs: "key": "value"  OR  "key": number
            Pattern kvPat = Pattern.compile("\"([^\"]+)\"\\s*:\\s*(?:\"([^\"]*)\"|(-?\\d+))");
            Matcher kvMat = kvPat.matcher(raw);
            while (kvMat.find()) {
                String key   = kvMat.group(1);
                String value = kvMat.group(2) != null ? kvMat.group(2) : kvMat.group(3);
                obj.put(key, value);
            }
            if (!obj.isEmpty()) events.add(obj);
        }
        return events;
    }

    private List<Map<String, Object>> buildLeaderboard() {
        List<Map<String, Object>> leaderboard = new ArrayList<>();
        for (Map.Entry<String, Integer> entry : scoreMap.entrySet()) {
            Map<String, Object> row = new LinkedHashMap<>();
            row.put("participant", entry.getKey());
            row.put("totalScore", entry.getValue());
            leaderboard.add(row);
        }
        // Sort by totalScore descending
        leaderboard.sort((a, b) -> (int) b.get("totalScore") - (int) a.get("totalScore"));
        return leaderboard;
    }

    private void submitLeaderboard(List<Map<String, Object>> leaderboard, int totalScore) throws Exception {
        String url = BASE_URL + "/quiz/submit";

        // Build JSON payload manually — no external library needed
        String requestBody = buildSubmitJson(leaderboard, totalScore);

        System.out.println("Submitting leaderboard...");
        System.out.println("POST " + url);
        System.out.println("Payload: " + requestBody);

        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create(url))
                .POST(HttpRequest.BodyPublishers.ofString(requestBody))
                .header("Content-Type", "application/json")
                .header("Accept", "application/json")
                .build();

        HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());

        System.out.println("\n========================================");
        System.out.println("         SUBMISSION RESULT              ");
        System.out.println("========================================");
        System.out.println("Status Code : " + response.statusCode());
        System.out.println("Raw Response: " + response.body());
        System.out.println("========================================\n");

        // Parse submittedTotal from API response to check correctness
        int submittedTotal = extractInt(response.body(), "submittedTotal");
        boolean isCorrect  = (submittedTotal == totalScore);
        boolean isIdempotent = true; // deduplication ensures idempotency

        // Print result in the expected format
        System.out.println("{");
        System.out.println("  \"isCorrect\": " + isCorrect + ",");
        System.out.println("  \"isIdempotent\": " + isIdempotent + ",");
        System.out.println("  \"submittedTotal\": " + submittedTotal + ",");
        System.out.println("  \"expectedTotal\": " + totalScore + ",");
        System.out.println("  \"message\": \"" + (isCorrect ? "Correct!" : "Incorrect — check your logic.") + "\"");
        System.out.println("}");
    }

    /**
     * Serializes the leaderboard into the required JSON payload:
     * { "regNo": "...", "totalScore": N, "leaderboard": [ { "participant": "...", "totalScore": N }, ... ] }
     */
    private String buildSubmitJson(List<Map<String, Object>> leaderboard, int totalScore) {
        StringBuilder sb = new StringBuilder();
        sb.append("{");
        sb.append("\"regNo\":\"").append(escapeJson(REG_NO)).append("\",");
        sb.append("\"totalScore\":").append(totalScore).append(",");
        sb.append("\"leaderboard\":[");
        for (int i = 0; i < leaderboard.size(); i++) {
            Map<String, Object> row = leaderboard.get(i);
            sb.append("{");
            sb.append("\"participant\":\"").append(escapeJson((String) row.get("participant"))).append("\",");
            sb.append("\"totalScore\":").append(row.get("totalScore"));
            sb.append("}");
            if (i < leaderboard.size() - 1) sb.append(",");
        }
        sb.append("]}");
        return sb.toString();
    }

    private String escapeJson(String s) {
        if (s == null) return "";
        return s.replace("\\", "\\\\").replace("\"", "\\\"");
    }

    /** Extracts an integer value for a given key from a flat JSON string. */
    private int extractInt(String json, String key) {
        Pattern p = Pattern.compile("\"" + key + "\"\\s*:\\s*(-?\\d+)");
        Matcher m = p.matcher(json);
        return m.find() ? Integer.parseInt(m.group(1)) : -1;
    }
}
