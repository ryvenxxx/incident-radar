package academy.incidentradar.statistics;

import academy.incidentradar.model.LogRecord;
import academy.incidentradar.model.Statistics;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class StatisticsAccumulator {
    public static final int TOP_LIMIT = 10;
    private static final int DECIMAL_PLACES = 2;
    public static final double PERCENTILE = 0.95;

    private long totalRequestsCount = 0;
    private final Map<Integer, Long> statusCodeDistribution = new HashMap<>();
    private final Map<String, Long> resourceCounts = new HashMap<>();
    private final List<Long> responseSizes = new ArrayList<>();
    private long responseSizeSum = 0;
    private long maxResponseSize = 0;

    public void accept(LogRecord record) {
        long recordSize = record.bodyBytesSent();

        totalRequestsCount++;
        statusCodeDistribution.merge(record.statusCode(), 1L, Long::sum);
        resourceCounts.merge(record.resource(), 1L, Long::sum);
        responseSizes.add(recordSize);
        responseSizeSum += recordSize;
        maxResponseSize = Math.max(maxResponseSize, recordSize);
    }

    public void combine(StatisticsAccumulator other) {
        other.statusCodeDistribution.forEach(
                (codeStatus, count) -> statusCodeDistribution.merge(codeStatus, count, Long::sum));

        other.resourceCounts.forEach((resource, count) -> resourceCounts.merge(resource, count, Long::sum));

        totalRequestsCount += other.totalRequestsCount;
        responseSizes.addAll(other.responseSizes);
        responseSizeSum += other.responseSizeSum;
        maxResponseSize = Math.max(maxResponseSize, other.maxResponseSize);
    }

    public Statistics toStatistics() {
        return new Statistics(
                totalRequestsCount,
                statusCodeDistribution,
                top(resourceCounts),
                avgResponseSize(),
                maxResponseSize,
                percentile(responseSizes));
    }

    private long percentile(List<Long> data) {
        if (responseSizes.isEmpty()) {
            return 0;
        }

        List<Long> sorted = new ArrayList<>(data);
        sorted.sort(Long::compareTo);

        int rank = (int) Math.ceil(sorted.size() * PERCENTILE);

        int index = Math.max(0, rank - 1);

        return sorted.get(index);
    }

    private double avgResponseSize() {
        if (responseSizes.isEmpty()) {
            return 0.0;
        }

        return BigDecimal.valueOf(responseSizeSum)
                .divide(BigDecimal.valueOf(responseSizes.size()), DECIMAL_PLACES, RoundingMode.HALF_UP)
                .doubleValue();
    }

    private List<Map.Entry<String, Long>> top(Map<String, Long> resourceCounts) {
        return resourceCounts.entrySet().stream()
                .sorted(Map.Entry.<String, Long>comparingByValue().reversed().thenComparing(Map.Entry.comparingByKey()))
                .limit(TOP_LIMIT)
                .toList();
    }
}
