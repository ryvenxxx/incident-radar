package academy.incidentradar.parse;

import academy.incidentradar.model.LogRecord;
import java.time.OffsetDateTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.Locale;
import java.util.Optional;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public final class LogParser {

    private static final int HTTP_STATUS_CODE_LENGTH = 3;

    private static final Pattern LOG_PATTERN =
            Pattern.compile("""
        ^
        (?<remoteAddr>\\S+)
        \\s+-\\s+
        (?<remoteUser>\\S+)
        \\s+\\[(?<timeLocal>[^]]+)]
        \\s+"(?<request>[^"]*)"
        \\s+(?<status>\\d{%d})
        \\s+(?<bodyBytesSent>\\d+)
        \\s+"(?<httpReferer>[^"]*)"
        \\s+"(?<httpUserAgent>[^"]*)"
        $
        """.formatted(HTTP_STATUS_CODE_LENGTH), Pattern.COMMENTS);

    private static final Pattern REQUEST_PATTERN = Pattern.compile("""
        ^
        (?<method>\\S+)
        \\s+
        (?<resource>\\S+)
        \\s+
        (?<protocol>\\S+)
        $
        """, Pattern.COMMENTS);

    private static final DateTimeFormatter TIME_FORMAT =
            DateTimeFormatter.ofPattern("dd/MMM/uuuu:HH:mm:ss Z", Locale.ENGLISH);

    private LogParser() {}

    public static Optional<LogRecord> parse(String line) {
        Matcher logMatcher = LOG_PATTERN.matcher(line);

        if (!logMatcher.matches()) {
            return Optional.empty();
        }

        Matcher requestMatcher =
                REQUEST_PATTERN.matcher(logMatcher.group("request").trim());

        if (!requestMatcher.matches()) {
            return Optional.empty();
        }

        try {
            return Optional.of(new LogRecord(
                    logMatcher.group("remoteAddr"),
                    logMatcher.group("remoteUser"),
                    OffsetDateTime.parse(logMatcher.group("timeLocal"), TIME_FORMAT),
                    requestMatcher.group("method"),
                    requestMatcher.group("resource"),
                    requestMatcher.group("protocol"),
                    Integer.parseInt(logMatcher.group("status")),
                    Long.parseLong(logMatcher.group("bodyBytesSent")),
                    logMatcher.group("httpReferer"),
                    logMatcher.group("httpUserAgent")));
        } catch (DateTimeParseException | NumberFormatException e) {
            return Optional.empty();
        }
    }
}
