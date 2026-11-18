package academy.incidentradar.statistics;

import academy.incidentradar.model.LogRecord;
import academy.incidentradar.model.Statistics;
import java.util.stream.Stream;

public final class StatisticCollector {
    private StatisticCollector() {}

    public static Statistics collect(Stream<LogRecord> logRecordStream) {
        return logRecordStream
                .collect(StatisticsAccumulator::new, StatisticsAccumulator::accept, StatisticsAccumulator::combine)
                .toStatistics();
    }
}
