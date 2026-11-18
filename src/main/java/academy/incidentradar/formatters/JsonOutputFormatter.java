package academy.incidentradar.formatters;

import academy.incidentradar.model.Statistics;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

public class JsonOutputFormatter implements OutputFormatter {

    private static final ObjectMapper MAPPER = new ObjectMapper();

    @Override
    public String format(Statistics stat) {
        Map<String, Object> result = new LinkedHashMap<>();

        result.put("totalRequestsCount", stat.totalRequestsCount());
        result.put("codesDistribution", new TreeMap<>(stat.codesDistribution()));

        List<Map<String, Object>> top10 = new ArrayList<>();

        for (Map.Entry<String, Long> entry : stat.top10()) {
            Map<String, Object> resource = new LinkedHashMap<>();

            resource.put("resource", entry.getKey());
            resource.put("requests", entry.getValue());

            top10.add(resource);
        }

        result.put("top10", top10);

        result.put(
                "averageResponseSize",
                BigDecimal.valueOf(stat.averageResponseSize()).setScale(2, RoundingMode.HALF_UP));

        result.put("maxResponseSize", stat.maxResponseSize());
        result.put("p95ResponseSize", stat.p95ResponseSize());

        try {
            return MAPPER.writerWithDefaultPrettyPrinter().writeValueAsString(result);
        } catch (JsonProcessingException e) {
            throw new IllegalStateException("Failed to generate JSON report", e);
        }
    }
}
