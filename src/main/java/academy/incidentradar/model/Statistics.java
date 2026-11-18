package academy.incidentradar.model;

import java.util.List;
import java.util.Map;

public record Statistics(
        long totalRequestsCount,
        Map<Integer, Long> codesDistribution,
        List<Map.Entry<String, Long>> top10,
        double averageResponseSize,
        long maxResponseSize,
        long p95ResponseSize) {}
