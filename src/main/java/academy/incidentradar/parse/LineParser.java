package academy.incidentradar.parse;

import academy.incidentradar.model.DateRange;
import academy.incidentradar.model.LogRecord;
import java.util.stream.Stream;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public final class LineParser {
    private static final Logger LOG = LoggerFactory.getLogger(LineParser.class);

    private LineParser() {}

    public static Stream<LogRecord> lineParse(Stream<String> lines, DateRange dateRange) {
        return lines.map(LogParser::parse)
                .flatMap(parsedLine -> {
                    if (parsedLine.isEmpty()) {
                        LOG.warn("skipped malformed log line");
                    }
                    return parsedLine.stream();
                })
                .filter(r -> dateRange.includes(r.timestamp().toLocalDate()));
    }
}
