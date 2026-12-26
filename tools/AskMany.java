import java.net.ConnectException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.util.Map;
import java.util.TreeMap;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Asks the same question many times through the gateway and counts who answered. Plain Java, no build needed:
 *
 * <pre>
 * java tools/AskMany.java fast 10    one customer in a hurry, to see the rate limit
 * java tools/AskMany.java slow 30    three customers, one question a second, to see the canary release
 * </pre>
 */
public class AskMany {

    private static final String[] CUSTOMERS = {"asha", "kiran", "ravi"};
    private static final Pattern TOKEN = Pattern.compile("\"token\":\"([^\"]*)\"");
    private static final Pattern VERSION = Pattern.compile("\"version\":\"?([^\",}]*)");

    public static void main(String[] args) throws Exception {
        boolean slow = args.length > 0 && args[0].equals("slow");
        int count = args.length > 1 ? Integer.parseInt(args[1]) : 10;

        HttpClient http = HttpClient.newHttpClient();
        Map<String, String> tokens = new TreeMap<>();
        for (String customer : CUSTOMERS) {
            tokens.put(customer, signIn(http, customer));
        }
        Map<String, Integer> results = new TreeMap<>();
        for (int i = 0; i < count; i++) {
            HttpRequest request = HttpRequest.newBuilder(URI.create("http://localhost:8090/v1/ask"))
                    .header("Content-Type", "application/json")
                    .header("Authorization", "Bearer " + tokens.get(slow ? CUSTOMERS[i % CUSTOMERS.length] : "kiran"))
                    .POST(HttpRequest.BodyPublishers.ofString("{\"question\": \"When do you open?\"}"))
                    .build();
            HttpResponse<String> response = http.send(request, HttpResponse.BodyHandlers.ofString());
            Matcher version = VERSION.matcher(response.body());
            String result = response.statusCode() == 200 && version.find()
                    ? "answered by version " + version.group(1)
                    : response.statusCode() == 429 ? "429, too many questions" : "error " + response.statusCode();
            System.out.println((i + 1) + ". " + result);
            results.merge(result, 1, Integer::sum);
            if (slow) {
                Thread.sleep(1050);
            }
        }
        System.out.println("\nTogether: " + results);
    }

    /** With the password of the training. The gateway counts the questions for each token. */
    private static String signIn(HttpClient http, String person) throws Exception {
        HttpRequest request = HttpRequest.newBuilder(URI.create("http://localhost:8090/login"))
                .header("Content-Type", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString("{\"person\": \"" + person + "\", \"password\": \"pizza\"}"))
                .build();
        try {
            HttpResponse<String> response = http.send(request, HttpResponse.BodyHandlers.ofString());
            Matcher token = TOKEN.matcher(response.body());
            if (token.find()) {
                return token.group(1);
            }
            System.out.println("Can't sign in as " + person + ": HTTP " + response.statusCode() + ". Wait a minute and try again.");
        } catch (ConnectException e) {
            System.out.println("Nothing answers at http://localhost:8090. Start it with: docker compose --profile app up -d");
        }
        System.exit(1);
        return "";
    }
}
