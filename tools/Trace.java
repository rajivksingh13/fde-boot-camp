import java.nio.charset.StandardCharsets;
import java.nio.file.DirectoryStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Instant;
import java.util.List;
import java.util.TreeMap;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Shows the way of one question through all services. It searches the log files for the request ID.
 * Splunk does the same for millions of lines. Plain Java, no build needed:
 *
 * <pre>java tools/Trace.java demo-1</pre>
 */
public class Trace {

    public static void main(String[] args) throws Exception {
        if (args.length == 0) {
            System.out.println("Usage: java tools/Trace.java <request ID>");
            return;
        }
        Path folder = Path.of(System.getProperty("user.home"), "pizza-logs");
        TreeMap<String, String> lines = new TreeMap<>();     // sorted by time
        try (DirectoryStream<Path> files = Files.newDirectoryStream(folder, "*.json")) {
            for (Path file : files) {
                String service = file.getFileName().toString().replace(".json", "");
                List<String> all = Files.readAllLines(file, StandardCharsets.UTF_8);
                for (int i = 0; i < all.size(); i++) {
                    if (field(all.get(i), "requestId").equals(args[0])) {
                        Instant time = Instant.parse(field(all.get(i), "@timestamp"));
                        lines.put(String.format("%s %s %09d", time, service, i),
                                String.format("%s  %-14s %s", time.toString().substring(11, 23), service, field(all.get(i), "message")));
                    }
                }
            }
        }
        lines.values().forEach(System.out::println);
        System.out.println(lines.isEmpty() ? "Nothing found for " + args[0] + " in " + folder : lines.size() + " lines");
    }

    private static String field(String json, String name) {
        Matcher matcher = Pattern.compile("\"" + Pattern.quote(name) + "\":\"((?:[^\"\\\\]|\\\\.)*)\"").matcher(json);
        return matcher.find() ? matcher.group(1).replace("\\\"", "\"") : "";
    }
}
