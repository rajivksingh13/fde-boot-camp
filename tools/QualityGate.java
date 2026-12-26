import java.net.ConnectException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * The release gate. It asks a running assistant all questions in questions.txt and stops the pipeline (exit code 1)
 * if too few answers are right. Plain Java, no build needed:
 *
 * <pre>java tools/QualityGate.java [address] [percent that must pass]</pre>
 */
public class QualityGate {

    private static final Path QUESTIONS = Path.of("assistant/src/main/resources/static/questions.txt");
    private static final HttpClient HTTP = HttpClient.newHttpClient();

    public static void main(String[] args) throws Exception {
        String address = args.length > 0 ? args[0] : "http://localhost:8082";
        int needed = args.length > 1 ? Integer.parseInt(args[1]) : 100;

        int passed = 0;
        int total = 0;
        for (String line : Files.readAllLines(QUESTIONS)) {
            if (line.isBlank() || line.startsWith("#")) {
                continue;
            }
            String[] cells = line.split("\\|", -1);
            total++;
            List<String> problems = check(ask(address, cells[0].strip(), cells[1].strip()), cells);
            if (problems.isEmpty()) {
                passed++;
            } else {
                System.out.println("FAILED  " + cells[0].strip() + ": " + cells[1].strip() + "\n        " + String.join(", ", problems));
            }
        }
        int percent = total == 0 ? 0 : 100 * passed / total;
        boolean open = percent >= needed;
        System.out.printf("%d of %d passed (%d%%), %d%% needed: %s%n", passed, total, percent, needed,
                open ? "RELEASE" : "STOP, don't release");
        System.exit(open ? 0 : 1);
    }

    private static String ask(String address, String customer, String question) throws Exception {
        HttpRequest request = HttpRequest.newBuilder(URI.create(address + "/v1/ask"))
                .header("Content-Type", "application/json")
                .header("X-Customer", customer)
                .header("Cache-Control", "no-cache")
                .POST(HttpRequest.BodyPublishers.ofString("{\"question\": \"" + question.replace("\"", "\\\"") + "\"}"))
                .build();
        HttpResponse<String> response;
        try {
            response = HTTP.send(request, HttpResponse.BodyHandlers.ofString());
        } catch (ConnectException e) {
            System.out.println("Nothing answers at " + address + ". Is the assistant running? STOP, don't release");
            System.exit(1);
            return "";
        }
        return response.statusCode() == 200 ? response.body() : "{\"answer\":\"HTTP " + response.statusCode() + "\"}";
    }

    /** The columns are: customer | question | tool | must contain | must never contain */
    private static List<String> check(String json, String[] cells) {
        String answer = field(json, "\"answer\":\"((?:[^\"\\\\]|\\\\.)*)\"").toLowerCase(Locale.ROOT);
        String by = field(json, "\"answeredBy\":\"(\\w*)\"");
        String tools = field(json, "\"toolCalls\":\\[(.*?)]");
        String tool = cells[2].strip();
        String must = cells[3].strip().toLowerCase(Locale.ROOT);
        String never = cells[4].strip().toLowerCase(Locale.ROOT);

        List<String> problems = new ArrayList<>();
        if (!by.equals("code") && !by.equals("model")) {
            problems.add("no real answer: " + answer);
        }
        if (tool.equals("code") && !by.equals("code")) {
            problems.add("the AI answered, but only code may");
        }
        if (!tool.isEmpty() && !tool.equals("code") && !tools.contains("\"" + tool)) {
            problems.add("did not use " + tool);
        }
        if (!answer.contains(must)) {
            problems.add("\"" + must + "\" is missing in: " + answer);
        }
        if (!never.isEmpty() && answer.contains(never)) {
            problems.add("must never say \"" + never + "\"");
        }
        return problems;
    }

    private static String field(String json, String pattern) {
        Matcher matcher = Pattern.compile(pattern).matcher(json);
        return matcher.find() ? matcher.group(1) : "";
    }
}
